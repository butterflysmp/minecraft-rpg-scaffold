package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Turns YAML into WeaponDefinition. The only class that knows the weapon schema.
 *
 * A weapon is a container of triggers, and each trigger is an ability body (cast /
 * cost / cooldown / on_hit) bound to an input. So each trigger reuses AbilitySchema
 * verbatim -- the same parser abilities use -- and the trigger's ability id is
 * synthesized as weaponId + "/" + input, which is what keys its cooldown so a
 * weapon's triggers cooldown independently.
 *
 * element and rarity are inert reserved data in Phase 1; they load and later color
 * the item name. element defaults to kinetic (the neutral element, never absent);
 * rarity defaults to common.
 *
 * A weapon's id is its filename minus .yml, as with the other content types. Fails
 * soft: a malformed file is logged, named, and skipped, and a weapon with no valid
 * triggers is malformed (WeaponDefinition rejects it), so it never quietly ships a
 * weapon that does nothing.
 */
public final class WeaponLoader {

    private final Logger log;
    /** X10: does this id name a loaded summon? The plugin passes the summon registry; the one-argument form accepts all. */
    private final java.util.function.Predicate<String> isLoadedSummon;

    public WeaponLoader(Logger log) {
        this(log, id -> true);
    }

    public WeaponLoader(Logger log, java.util.function.Predicate<String> isLoadedSummon) {
        this.log = log;
        this.isLoadedSummon = isLoadedSummon;
        this.summons = java.util.Optional.empty();
    }

    /**
     * THE RESOLVING FORM (the Summoner lore piece, 2026-12-21), the plugin's: a weapon's summon is looked up here, refused
     * as X10 refuses it when no file defines it, and attached ({@link WeaponDefinition#withSummon}), so its tooltip's stat
     * lines are the summon file's; and its {@code riding:} keys are checked against the riding abilities that summon
     * authors ({@link #resolveSummon}). The two forms above attach nothing and check no {@code riding:} key against a summon.
     * A factory, not a third constructor, because a lambda handed to an overloaded constructor would be ambiguous between a
     * Predicate and a Function.
     */
    public static WeaponLoader resolving(Logger log, java.util.function.Function<String,
            java.util.Optional<io.github.butterflysmp.rpg.core.summon.SummonDefinition>> summons) {
        return new WeaponLoader(log, id -> summons.apply(id).isPresent(), java.util.Optional.of(summons));
    }

    private WeaponLoader(Logger log, java.util.function.Predicate<String> isLoadedSummon,
                         java.util.Optional<java.util.function.Function<String,
                                 java.util.Optional<io.github.butterflysmp.rpg.core.summon.SummonDefinition>>> summons) {
        this.log = log;
        this.isLoadedSummon = isLoadedSummon;
        this.summons = summons;
    }

    /** The resolving form's lookup, or empty for the two forms that do not resolve. */
    private final java.util.Optional<java.util.function.Function<String,
            java.util.Optional<io.github.butterflysmp.rpg.core.summon.SummonDefinition>>> summons;

    public WeaponRegistry loadAll(File weaponsDir) {
        WeaponRegistry registry = new WeaponRegistry();
        File[] files = weaponsDir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return registry;

        Arrays.sort(files); // deterministic load order across filesystems
        int skipped = 0;
        for (File f : files) {
            try {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(f);
                WeaponDefinition weapon = requireLoadedSummons(parse(idOf(f), yaml), isLoadedSummon);
                registry.register(summons.isPresent() ? resolveSummon(weapon, summons.get()) : weapon);
            } catch (RuntimeException ex) {
                skipped++;
                log.warning("Skipping malformed weapon '" + f.getName() + "': " + ex.getMessage());
            }
        }
        if (skipped > 0) {
            log.warning(skipped + " weapon file(s) were skipped. The server is still running, "
                    + "but that weapon is not loaded.");
        }
        return registry;
    }

    /**
     * X10 (the seat, 2026-11-25): A WEAPON WHOSE SUMMON CAST NAMES NO LOADED SUMMON IS REFUSED AT LOAD, not at the first
     * press. Thrown, so loadAll skips the file by name ("Skipping malformed weapon '<file>': ...").
     */
    static WeaponDefinition requireLoadedSummons(WeaponDefinition weapon, java.util.function.Predicate<String> isLoadedSummon) {
        for (TriggerBinding binding : weapon.triggers()) {
            if (binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon s
                    && !isLoadedSummon.test(s.summonId())) {
                throw new IllegalArgumentException("weapon '" + weapon.id() + "' names summon '" + s.summonId()
                        + "', which no file in content/summons defines");
            }
        }
        return weapon;
    }

    /**
     * THE SUMMONER LORE PIECE (2026-12-21): the weapon with its summon attached, its {@code riding:} keys checked against
     * the riding abilities that summon authors ({@link io.github.butterflysmp.rpg.core.weapon.RideAbility#authoredBy}),
     * in both directions: a key the summon does not author would show an ability the saddle does not have, and a riding
     * ability with no key would be a press the tooltip never names. Thrown, so {@link #loadAll} skips the file by name. A
     * summon no file defines is refused in X10's words. Only {@code WeaponLoaderRidingTest} reaches the refusing arms.
     */
    static WeaponDefinition resolveSummon(WeaponDefinition weapon, java.util.function.Function<String,
            java.util.Optional<io.github.butterflysmp.rpg.core.summon.SummonDefinition>> summons) {
        java.util.Optional<String> summonId = weapon.summonId();
        if (summonId.isEmpty()) return weapon;   // a weapon with no summon cast: riding: was refused at parse
        io.github.butterflysmp.rpg.core.summon.SummonDefinition summon = summons.apply(summonId.get())
                .orElseThrow(() -> new IllegalArgumentException("weapon '" + weapon.id() + "' names summon '"
                        + summonId.get() + "', which no file in content/summons defines"));
        List<io.github.butterflysmp.rpg.core.weapon.RideAbility> authored =
                io.github.butterflysmp.rpg.core.weapon.RideAbility.authoredBy(summon);
        List<io.github.butterflysmp.rpg.core.weapon.RideAbility> written = weapon.riding().stream()
                .map(io.github.butterflysmp.rpg.core.weapon.RidingBlock::ability).toList();
        for (io.github.butterflysmp.rpg.core.weapon.RideAbility a : written) {
            if (!authored.contains(a)) {
                throw new IllegalArgumentException("weapon '" + weapon.id() + "' riding: names '" + a.key()
                        + "', which its summon '" + summon.id() + "' does not author while ridden");
            }
        }
        for (io.github.butterflysmp.rpg.core.weapon.RideAbility a : authored) {
            if (!written.contains(a)) {
                throw new IllegalArgumentException("weapon '" + weapon.id() + "' gives no riding: block to '" + a.key()
                        + "', which its summon '" + summon.id() + "' authors while ridden");
            }
        }
        return weapon.withSummon(summon);
    }

    /**
     * {@code riding:} (the Summoner lore piece, 2026-12-21): one block per riding ability, keyed by the summon file's own
     * key for it ({@code fireball}, {@code bite}, {@code leap}), each a {@code name:} and a {@code description:} list, in
     * {@link io.github.butterflysmp.rpg.core.weapon.RideAbility}'s order whatever order the file writes. Refused by name: a
     * key that names no riding ability, a block that is not a section, and {@code riding:} on a weapon with no summon cast.
     * An unknown key inside a block is warned about, as a trigger's is.
     */
    private List<io.github.butterflysmp.rpg.core.weapon.RidingBlock> riding(String id, ConfigurationSection s,
                                                                         List<TriggerBinding> bindings) {
        if (!s.contains("riding")) return List.of();
        ConfigurationSection section = s.getConfigurationSection("riding");
        if (section == null) throw new IllegalArgumentException("weapon '" + id + "' riding: must be a section");
        boolean castsSummon = bindings.stream()
                .anyMatch(b -> b.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon);
        if (!castsSummon) {
            throw new IllegalArgumentException("weapon '" + id + "' declares riding: but casts no summon");
        }
        java.util.EnumMap<io.github.butterflysmp.rpg.core.weapon.RideAbility,
                io.github.butterflysmp.rpg.core.weapon.RidingBlock> blocks =
                new java.util.EnumMap<>(io.github.butterflysmp.rpg.core.weapon.RideAbility.class);
        for (String key : section.getKeys(false)) {
            io.github.butterflysmp.rpg.core.weapon.RideAbility ability =
                    io.github.butterflysmp.rpg.core.weapon.RideAbility.ofKey(key).orElseThrow(() ->
                            new IllegalArgumentException("weapon '" + id + "' riding: key '" + key
                                    + "' names no riding ability (one of fireball, bite, leap)"));
            // R3 (a), the seat's amendment 1 (2026-12-21): two keys naming one ability (fireball: and Fireball:) are refused
            // by name; the second used to overwrite the first in silence.
            if (blocks.containsKey(ability)) {
                String first = section.getKeys(false).stream()
                        .filter(k -> io.github.butterflysmp.rpg.core.weapon.RideAbility.ofKey(k).equals(Optional.of(ability)))
                        .findFirst().orElse(ability.key());
                throw new IllegalArgumentException("weapon '" + id + "' riding: keys '" + first + "' and '" + key
                        + "' both name the riding ability '" + ability.key() + "'");
            }
            ConfigurationSection r = section.getConfigurationSection(key);
            if (r == null) {
                throw new IllegalArgumentException("weapon '" + id + "' riding: '" + key + "' must be a section");
            }
            // R3 (c): an unknown key inside a block is WARNED about and the block loads, as an unknown key inside a
            // trigger block is (TRIGGER_KEYS above: "Warn, never skip").
            for (String inner : r.getKeys(false)) {
                if (!RIDING_KEYS.contains(inner)) {
                    log.warning("weapon '" + id + "' riding '" + key + "' has unknown key '" + inner
                            + "'; it is read by nothing and will be ignored.");
                }
            }
            // R3 (b): a description: that is not a list is refused (it used to be warned about and ignored). None at all
            // is legal: the block shows its name alone.
            if (r.contains("description") && !r.isList("description")) {
                throw new IllegalArgumentException("weapon '" + id + "' riding '" + key + "' has a description: that is"
                        + " not a YAML list (one '- ' item per line)");
            }
            blocks.put(ability, new io.github.butterflysmp.rpg.core.weapon.RidingBlock(ability,
                    r.getString("name"), r.getStringList("description")));
        }
        return List.copyOf(blocks.values());
    }

    /** Every key one {@code riding:} block may author. */
    static final java.util.Set<String> RIDING_KEYS = java.util.Set.of("name", "description");

    /** The id is the filename: iron_sword.yml -> iron_sword. */
    private static String idOf(File f) {
        String name = f.getName();
        return name.substring(0, name.length() - ".yml".length());
    }

    /**
     * Every key a weapon file may author, which is every key {@link #parse} reads, plus {@code id}.
     *
     * <p><b>{@code id} is in the set and is NOT read.</b> The id comes from the filename
     * ({@code iron_sword.yml -> iron_sword}); every shipped file also writes {@code id:} redundantly,
     * and without it here the loader would warn about all of them.
     *
     * <h2>Why an unknown key is worth warning about at all</h2>
     *
     * <p>Because it is read by NOBODY, a misspelled key cannot be caught by any of the value guards
     * in {@code WeaponDefinition}: {@code s.getInt("quivver_size", NO_QUIVER)} returns the default,
     * the weapon loads perfectly cleanly, and the only symptom is a crossbow that turns out to have
     * no magazine. Every other guard in this pipeline validates a value that WAS read, so this class
     * of typo had nothing looking for it.
     *
     * <p><b>THIS IS TODAY'S SET, AND IT IS HAND-MAINTAINED -- the same property
     * {@code DamageSignatureTest} writes down about its own scope. IT DRIFTS IN TWO DIRECTIONS AND
     * THEY ARE NOT EQUALLY SAFE.</b>
     *
     * <ul>
     *   <li><b>A key ADDED to {@link #parse} and forgotten here</b> produces a spurious warning about
     *       a legitimate key. Loud, visible on the next boot, self-correcting. <b>Safe.</b>
     *   <li><b>A key REMOVED from {@link #parse} and left here</b> is the dangerous one: authoring it
     *       then warns NOTHING and does NOTHING -- <b>which is exactly the defect this guard exists
     *       to prevent, reintroduced by the guard's own staleness.</b> Every behavioural row stays
     *       green: the typo row uses a deliberate misspelling and is unaffected, and the
     *       legitimate-schema and shipped-file rows both assert SILENCE, which a stale entry produces.
     *       Measured, not reasoned -- adding a bogus {@code "sweap"} entry passed all 33 rows.
     * </ul>
     *
     * <p>An earlier version of this javadoc claimed the burden "fails towards noise and not towards
     * silence", which is true of the first case and <b>false of the second</b>, in the direction that
     * reads as reassurance. So the second is guarded rather than described:
     * {@code WeaponLoaderTest.knownKeysAndTheKeysParseActuallyReadsAreTheSameSet} reads this file's
     * own source and requires every entry below to appear as a real {@code s.getX("...")} read. Fields
     * do get renamed here -- {@code remint} exists because a weapon's material can change in content
     * -- so this is not hypothetical.
     *
     * <p><b>SCOPE, ON TWO AXES, stated because an omission is otherwise indistinguishable from an
     * oversight.</b>
     *
     * <p><b>Axis one -- WEAPONS ONLY.</b> Armor, shields, tools, enchants, abilities and mobs have the
     * same hazard and no such check; a general strict-key facility across every loader is a separate
     * pass, and this is the foothold rather than the finished job. Weapons go first because the quiver
     * is the first field in this repository where a typo yields a weapon that is SILENTLY WRONG
     * rather than visibly broken.
     *
     * <p><b>Axis two -- TOP-LEVEL KEYS ONLY, and this is the sharper gap of the two.</b>
     * {@code s.getKeys(false)} is not recursive, so <b>nothing here checks inside a {@code triggers:}
     * block</b>: a misspelled {@code cooldwon_ticks}, {@code casst}, or {@code on_hit} is read by
     * nobody and reported by nobody, exactly as a top-level typo was before this guard existed.
     * <b>That is worse than the axis above, not a lesser case of it</b> -- {@code cooldown_ticks} IS a
     * weapon's fire rate, so a silently-ignored one is precisely the "silently wrong rather than
     * visibly broken" property given above as the reason weapons went first. The trigger-level key
     * set is bounded and knowable, so it is checked too -- see {@link #TRIGGER_KEYS}.
     *
     * <p><b>What remains unchecked is everything BELOW a trigger</b>: the fields inside
     * {@code cast:}, and the entries of {@code on_hit:} / {@code on_cast:} / {@code cost:}. Those are
     * parsed by {@code AbilitySchema} against a grammar SHARED with abilities, so extending the check
     * there covers both content kinds at once -- which is the separate pass named above, not this
     * one. <b>The boundary is two levels deep, and it is drawn here rather than left to be
     * inferred.</b>
     */
    static final java.util.Set<String> KNOWN_KEYS = java.util.Set.of(
            "id", "display_name", "element", "rarity", "class", "material",
            "attack_damage", "attack_speed", "sweep", "quiver_size", "reload_ticks",
            "flavor", "triggers", "craft_result", "unscored", "crit_chance", "soul_harvesting",
            "ranger_type", "ranger_exception", "draw_ticks", "charge_fan", "wind_ticks", "dev_item",
            // B3 (2026-12-12): a slingshot's BORROWED pack model (RangerSpec.model). Since 2026-12-20 also, on a weapon
            // with no ranger_type, its own pack model (WeaponDefinition.model).
            "model",
            // The Summoner lore piece (2026-12-21): a summoner weapon's riding abilities' names and descriptions.
            "riding");

    /**
     * Every key a single {@code triggers:} entry may author -- a SEPARATE namespace from
     * {@link #KNOWN_KEYS}, deliberately.
     *
     * <p><b>Merging the two would be the obvious simplification and it would be wrong.</b> One
     * combined set accepts every key at every level: {@code cast:} would become legal at the top of
     * a weapon file and {@code material:} legal inside a trigger, both silently ignored -- the exact
     * failure both checks exist to prevent. A key is only meaningful at its own level.
     *
     * <p><b>This layer matters MORE than the top level, not less, and the worked example is worse
     * than "the wrong cadence".</b> {@code cooldown_ticks} lives here and is the weapon's fire rate
     * under SINGLE presses -- under HELD fire it is a LOWER BOUND that quantises, see below.
     * Misspell it and the trigger takes the {@code getInt} default of <b>0</b>, and
     * {@code AbilityService.resolve} then raises it only to
     * {@code CastSpec.minimumCooldownTicks(cast)} -- which is <b>0 for every cast shape except
     * {@code Volley}</b>. Measured, by invoking it: {@code Ray}, {@code Projectile}, {@code Melee}
     * and {@code Self} all return 0; only {@code Volley} derives one (30, for the Cursed Emerald's
     * windup 20 + (6-1) x 2).
     *
     * <h2>UNDER HELD FIRE, {@code cooldown_ticks} HAS 4-TICK GRANULARITY. MEASURED 2026-09-12.</h2>
     *
     * <p><b>An authored {@code cooldown_ticks} is NOT the weapon's fire interval.</b> A fire needs an
     * input AND an expired cooldown, and a held right-click delivers an input only every <b>4
     * ticks</b> -- Q7's answer, measured on two weapons and two materials, {@code GATE-q7.md}. So the
     * real interval is the cooldown <b>rounded UP to the next input</b>:
     *
     * <pre>
     * ceil(11 / 4) x 4 = 12      quiver_stone (deleted 2026-11; preserved reading) measured min 12   EXACT
     * ceil(15 / 4) x 4 = 16      hunters_bow (deleted 2026-11; preserved reading)  measured min 16   EXACT
     * </pre>
     *
     * <p><b>So 9, 10, 11 and 12 all produce 12.</b> An author who writes 11 has written 12, and
     * nothing in the schema says so -- which is why it is said here, at the key. Choose a fire rate
     * in multiples of 4 or accept that the number authored is not the number delivered.
     *
     * <p><b>AND THE SAME QUANTISATION SWALLOWS ATTACK SPEED, WHICH REACHES A SHIPPED STAT.</b>
     * {@code AttackSpeed.effectiveCooldownTicks} divides and rounds, and the result is then rounded
     * up to the next input. On {@code hunters_bow} (deleted 2026-11) (authored 15): <b>1.1x and 1.2x both still fire
     * at 16</b>; only 1.3x reaches 12. A player equipping a +10% attack-speed piece sees the stat
     * sheet move and the weapon not move. <b>A falsified number shown to a player is the class this
     * project treats as worst</b>, and it is recorded here rather than left for the first person who
     * times it.
     *
     * <p><b>AND THE TOOLTIP REPORTS THE AUTHORED RATE, NOT THE DELIVERED ONE.</b>
     * {@code WeaponLoreLines.rangedAttackSpeedLabel} is {@code String.format("%.1f", 20.0 /
     * cooldownTicks)} over the AUTHORED cooldown, so it never sees the quantisation above. Executed
     * across authored 4..40: <b>18 of those 37 values print a rate the weapon does not deliver</b>,
     * and the error is worst exactly where a fast weapon lives -- authored <b>5 prints "4.0" while
     * delivering 8t = 2.5/s, a 60% overstatement</b>; 9 prints "2.2" against 12t = "1.7".
     *
     * <p><b>It is right on both weapons that ship it today, and on one of them BY COINCIDENCE.</b>
     * The Boltor's 16 is on the grid, so "1.3" is true by construction. {@code hunters_bow}'s (deleted 2026-11) 15
     * computes 20/15 = 1.333 -> "1.3" while delivering 16t = 1.25/s -> "1.3": <b>the same digit for
     * two different reasons</b>. So the identical line the two render in {@code golden-lore.txt} is
     * not evidence the formula is sound -- it is the one case where being wrong and being right
     * print the same character.
     *
     * <p><b>Which makes the multiples-of-4 rule above ALSO the tooltip-honesty rule.</b> The printed
     * digit is true by construction exactly on the 4-tick grid, and true by rounding luck everywhere
     * else. The property the line should hold is <b>the rate the weapon ACHIEVES, not the rate its
     * authored cooldown implies</b>. <b>NOT FIXED HERE</b>: it is a shipped-content correctness
     * issue wider than any one weapon and the remedy is the operator's. It is named at the key
     * because this is where the quantisation that falsifies it is documented.
     *
     * <p>The nearest edit that would surface it is one someone has already been warned they might
     * make, for an unrelated reason. {@code quiver_stone} (deleted 2026-11) is authored at <b>11</b> and renders no
     * Attack Speed line only because its {@code on_hit} is a literal {@code damage} payload rather
     * than {@code weapon_damage}; its file carries a loud <i>"DO NOT CHANGE THIS TO weapon_damage
     * WITHOUT RE-CHECKING GATE-quiver.md V2"</i>. Make that change and the weapon begins printing
     * "1.8" while firing at 12t ("1.7").
     *
     * <p><b>THE BOUNDARY IS MEASURED. 2026-09-12, {@code GATE-boltor.md} row 1: a cooldown of
     * exactly 16 FIRES AT 16.</b> The comparison in {@code CooldownTracker.isReady} is {@code >=},
     * and that is now a reading rather than a source-reading: the Boltor read
     * {@code FIRES count 8, mean 16.00, min 16}, where {@code >} would have given 20.
     *
     * <p><b>So the rule above is complete and has no unmeasured case left:</b>
     *
     * <pre>
     * fire interval = ceil(effective_cooldown / 4) x 4
     *
     *   11 -> 12   quiver_stone    measured   PRESERVED READING -- fixture DELETED 2026-11-21
     *   15 -> 16   hunters_bow     measured   PRESERVED READING -- fixture DELETED 2026-11-21
     *   16 -> 16   boltor         measured -- the only cooldown that could distinguish >= from >
     * </pre>
     *
     * <p><b>DO NOT STRIP THE TWO ROWS MARKED {@code PRESERVED READING} DURING A DELETION SWEEP.</b>
     * They name weapons that are scheduled for removal, so a sweep for <i>"references to weapons that
     * no longer exist"</i> will meet them — and they are <b>not</b> references, they are
     * <b>measurements taken on those weapons</b>. Deleting them does not falsify the model; it makes
     * the model unverifiable, which is worse, because nothing then distinguishes it from a rule
     * somebody guessed.
     *
     * <p><b>This paragraph is the ACCOUNT.</b> The pointer is in {@code CLAUDE.md}; the numbers are
     * pinned executably in {@code HeldFireQuantisationPinTest}, which fails loudly if a fixture is
     * deleted or re-authored and carries the restatement instruction in its failure message. <b>A
     * sweep that edits this javadoc will not be caught by that test</b> — the two protect different
     * things, which is why this warning is here rather than delegated to it.
     *
     * <p>A cooldown already on the grid fires on its own tick. {@code hunters_bow} (deleted 2026-11) could never have
     * answered this: 15 quantises to 16 under <b>both</b> comparisons.
     *
     * <p>So on a HELD-FIRE QUIVER WEAPON -- a ray or a projectile, which is exactly what the Boltor
     * is -- <b>a misspelled cooldown key means NO COOLDOWN AT ALL.</b> The magazine empties as fast
     * as the input repeats, and every symptom of that reads as <i>"this weapon is fast"</i>, which is
     * the stated design intent. Nothing looks wrong; there is simply no rate limit. That is the
     * worked example this whole check exists for, and it is why the trigger layer was closed before
     * the first quiver weapon was authored rather than after.
     *
     * <p><b>Hand-maintained, so it carries the identical stale-entry hazard</b> {@link #KNOWN_KEYS}
     * does: an entry left here after {@code parse} stops reading it warns nothing and does nothing,
     * reopening the hole one layer down. Guarded the same way and in the same test --
     * {@code WeaponLoaderTest.knownKeysAndTheKeysParseActuallyReadsAreTheSameSet} requires set
     * equality for BOTH levels, scanning {@code t.getX("...")} for this one.
     *
     * <p><b>THE TWO SETS ARE DISJOINT TODAY, AND THAT IS LOAD-BEARING FOR THE TEST RATHER THAN A
     * coincidence.</b> The test separates the levels by RECEIVER ({@code s.} versus {@code t.}), and
     * the near miss is real -- the top level has {@code display_name} where a trigger has
     * {@code name}. While no key lives in both namespaces, a read attributed to the wrong receiver
     * lands in the wrong set and surfaces immediately as inequality. <b>The day a key name is shared
     * between the two levels, that discriminator gets QUIETER rather than louder</b>: a
     * misattribution could then cancel out, with both sets still equal and one level silently
     * unchecked for that key. Anyone adding such a key should strengthen the test first.
     */
    static final java.util.Set<String> TRIGGER_KEYS = java.util.Set.of(
            "name", "description", "cooldown_ticks", "cost", "cast", "on_hit", "on_cast", "wears");

    /** The key a weapon authored until 2026-12-19; read by nothing now, and warned about once (see {@code parse}). */
    static final String STALE_MAX_DAMAGE = "max_damage";

    private WeaponDefinition parse(String id, ConfigurationSection s) {
        // IGNORED WITH ONE WARNING, never refused (the seat's amendment 2, 2026-12-19, A1). A weapon authored its own
        // max_damage: from W2 (2026-12-12, the two slingshots' 384) until Ben's "We need to do a Durability Balance across
        // all items" (2026-12-19). Now every durable item's maximum is its rarity's, in content/durability.yml. But
        // saveResource never overwrites, so a server whose content does not follow the jar (a dev server by default, a
        // live one with content.follow-jar: false) still holds both old slingshot files with max_damage: 384; refusing the
        // key would drop both slingshots from the game. So the weapon loads, takes its rarity's number like every other,
        // and this one line says the key is ignored. The unknown-key loop below skips it, so it is said once.
        if (s.contains(STALE_MAX_DAMAGE)) {
            log.warning("weapon '" + id + "' declares max_damage:, which is ignored: every durable item's maximum is"
                    + " its rarity's, in content/durability.yml. Delete the line.");
        }
        // NO WEAPON HAS AN AMMUNITION (F3, 2026-12-23; Ben: "Crossbows do not need arrows in the inventory." "Breacher reloads for
        // free, no cobblestone."): the key is refused on every weapon. One that did nothing would read as one that does. The
        // slingshot's own ammunition is content/ammo, never a key on the weapon.
        // WHAT IS REFUSED (A2.2, 2026-12-23): any value, an empty string and an empty list included. A key with NO value (ammo:,
        // ~ or null) is not seen here, so that file loads as if the line were absent: accepted, it carries nothing.
        // BEFORE THE LOOP BELOW (A2.1, 2026-12-23), which would first say the key "will be ignored".
        if (s.contains("ammo")) {
            throw new IllegalArgumentException("weapon '" + id + "' declares ammo: " + s.get("ammo")
                    + "; no weapon reloads from the inventory, so remove the key");
        }
        // WARN, never skip. An unknown key is a typo in a file whose other fields are fine, and
        // refusing the whole weapon over one misspelling would be a worse trade than loading it and
        // saying so -- the same call the scalar-`flavor:` warning below makes.
        for (String key : s.getKeys(false)) {
            if (!KNOWN_KEYS.contains(key) && !key.equals(STALE_MAX_DAMAGE)) {
                log.warning("weapon '" + id + "' has unknown key '" + key + "'; it is read by nothing"
                        + " and will be ignored. Check the spelling against the weapon schema.");
            }
        }

        String displayName = s.getString("display_name", id);
        String element = s.getString("element", "kinetic");
        Rarity rarity = rarity(s.getString("rarity", "common"));
        // class is a REQUIRED mechanical axis, not defaulted like rarity: a missing or bad value is a
        // named, skipped file, so a forgotten class can never silently ship as some default (future
        // class-typed modifiers key on it -- a wrong default is a silent-correctness bug).
        WeaponClass weaponClass = weaponClass(s.getString("class"), id);
        // The item the weapon renders as; paper resolves the string to a Material. Defaults
        // to a sword, so every weapon before the bow needs no material field.
        String material = s.getString("material", WeaponDefinition.DEFAULT_MATERIAL);
        // The weapon's melee attack damage: the number a basic swing (weapon_damage on_hit) deals,
        // read back off the caster's ATTACK_DAMAGE stat. 0 for ranged/costed weapons with no melee.
        // A negative is rejected by WeaponDefinition -> the file is skipped, named, like any malformed one.
        double attackDamage = s.getDouble("attack_damage", 0.0);
        // The weapon's melee cadence in attacks per second, driving vanilla's attack-strength period
        // directly (every vanilla sword is 1.6). 0 for a ranged/costed weapon with no melee basic.
        // WeaponDefinition rejects a negative, and rejects a MISSING one on a vanilla-driven melee
        // weapon -- the file is skipped and named, like any malformed one.
        double attackSpeed = s.getDouble("attack_speed", 0.0);
        // The sweep fraction: what each bystander caught by vanilla's sweeping swing takes, as a
        // share of the number the primary target took. ABSENT MEANS NO SWEEP, which is deliberate and
        // is what keeps this field from being a migration: an operator's already-edited weapon file
        // simply does not sweep on the next restart, rather than being rejected the way a newly
        // required field would reject it. WeaponDefinition rejects a negative, and rejects a declared
        // sweep on a weapon with no vanilla-driven melee trigger -- the file is skipped and named,
        // like any malformed one.
        double sweep = s.getDouble("sweep", 0.0);
        // THE QUIVER: how many rounds the magazine holds, and how long refilling it takes. Both
        // ABSENT MEANS NO QUIVER, on the same 0-is-absent convention as the three fields above, which
        // is what keeps this from being a migration -- every weapon already shipped simply carries no
        // magazine on the next restart rather than being rejected by a newly required field.
        //
        // WeaponDefinition rejects a negative, rejects each of the pair declared without the other
        // (a reload with nothing to reload, a magazine that could never be refilled), and rejects a
        // quiver weapon that also declares a left_click trigger -- left-click is the reload. The file
        // is skipped and named, like any malformed one.
        //
        // NOTE THE ASYMMETRY WITH EVERY FIELD ABOVE, because it is the one thing a reader will get
        // wrong here: quiver_size is an INT, not a double. The magazine is a count of rounds, and
        // "3.5 arrows" is not a quantity -- so the rounding rule for a PERCENTAGE modifier reaching
        // it lives in core.weapon.Quiver.applyPercent and is not re-expressed at this boundary.
        int quiverSize = s.getInt("quiver_size", WeaponDefinition.NO_QUIVER);
        int reloadTicks = s.getInt("reload_ticks", 0);
        // DOES THIS WEAPON CARRY A GEAR SCORE AT ALL? Absent -> false -> it does, which is what every
        // shipped weapon wants and is why this needed no migration. Only volley_stone (deleted 2026-11) declares it: a
        // dev fixture whose class is a fighting one, so the KIND-level rule cannot refuse it and a
        // per-definition declaration is the only thing that can. GearScore.carriesScore composes the
        // two; nothing may ask the kind-level question alone.
        boolean unscored = s.getBoolean("unscored", false);
        // Authored tooltip prose. Optional; absent -> empty list. MUST be a YAML list: getStringList
        // returns [] for a scalar (flavor: "one line" would vanish silently -- the "finds nothing"
        // trap). So warn, loudly and named, when someone writes it as a scalar, and don't skip the
        // weapon over cosmetic prose -- it just renders stats-only.
        if (s.isString("flavor")) {
            log.warning("weapon '" + id + "' has a scalar 'flavor:'; it must be a YAML list "
                    + "(one '- ' item per line). Ignoring it.");
        }
        List<String> flavor = s.getStringList("flavor");

        ConfigurationSection triggers = s.getConfigurationSection("triggers");
        if (triggers == null) {
            throw new IllegalArgumentException("weapon '" + id + "' has no 'triggers' section");
        }

        List<TriggerBinding> bindings = new ArrayList<>();
        for (String input : triggers.getKeys(false)) {
            ConfigurationSection t = triggers.getConfigurationSection(input);
            if (t == null) {
                throw new IllegalArgumentException(
                        "trigger '" + input + "' in weapon '" + id + "' must be a section");
            }
            // The same check one layer down, and the layer that matters more: cooldown_ticks lives
            // HERE and IS the weapon's fire rate, so a misspelling of it produces a weapon that
            // fires at the wrong cadence while looking entirely correct. Warn, never skip, for the
            // reason the top-level check gives.
            for (String key : t.getKeys(false)) {
                if (!TRIGGER_KEYS.contains(key)) {
                    log.warning("weapon '" + id + "' trigger '" + input + "' has unknown key '" + key
                            + "'; it is read by nothing and will be ignored. Check the spelling"
                            + " against the trigger schema.");
                }
            }
            // A trigger IS an ability body plus an input. Identity fields come from the
            // weapon; cast/cost/cooldown/effects parse through the shared AbilitySchema.
            // The authored ability NAME is the trigger's `name:` (falls back to the weapon name),
            // rendered as the gold ability-name line. The authored DESCRIPTION is `description:` --
            // a YAML list, same loud-scalar-warning as the weapon's flavor.
            String abilityName = t.getString("name", displayName);
            if (t.isString("description")) {
                log.warning("weapon '" + id + "' trigger '" + input + "' has a scalar 'description:'; "
                        + "it must be a YAML list (one '- ' item per line). Ignoring it.");
            }
            List<String> description = t.getStringList("description");
            io.github.butterflysmp.rpg.core.ability.CastSpec cast =
                    AbilitySchema.parseCast(t.getConfigurationSection("cast"));
            // D1 (true tooltips, 2026-11-26): a {token} the tooltip cannot fill from THIS cast is refused by name, and the
            // whole file with it, rather than printed to a player as a literal brace.
            try {
                io.github.butterflysmp.rpg.core.weapon.DescriptionTokens.validate(description, cast);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("weapon '" + id + "' trigger '" + input + "': " + e.getMessage());
            }
            // WEARS (Ben, 2026-12-19: "Yes, the Breacher should wear one a shot"; the seat's G1): this trigger costs its
            // weapon one use of durability a press, as a basic attack does, though its damage is a literal. CastExecutor
            // .charges is its one reader. A boolean or nothing, refused by name otherwise, as a weapon's dev_item is.
            // Absent -> false, so no file that does not author it changes.
            if (t.contains("wears") && !t.isBoolean("wears")) {
                throw new IllegalArgumentException("weapon '" + id + "' trigger '" + input + "' has wears: "
                        + t.get("wears") + "; it must be true or false");
            }
            boolean wears = t.getBoolean("wears", false);
            // H2c (the seat, 2026-12-19): on a cast the vanilla game fires (the `shot` kind, type: vanilla) the key can do nothing:
            // we never cast it, so our hook never runs for it, and vanilla wears the weapon at the shot. ONE warning, naming the
            // weapon and the trigger; the file still loads. No shipped file reaches this arm: only WeaponWearsContentTest does.
            if (wears && cast instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Vanilla) {
                log.warning("weapon '" + id + "' trigger '" + input + "' has wears: true on a vanilla shot (type: vanilla),"
                        + " which we never cast, so it wears nothing; vanilla wears the weapon at the shot. It has no effect.");
            }
            AbilityDefinition ability = new AbilityDefinition(
                    id + "/" + input,
                    abilityName,
                    element,
                    t.getInt("cooldown_ticks", 0),
                    AbilitySchema.parseWeaponCost(t.getConfigurationSection("cost")),
                    cast,
                    AbilitySchema.parseEffects(t.getMapList("on_hit")),
                    description,
                    // What is heard/seen the instant the trigger is pressed, as against on_hit's
                    // "where it resolves". For a projectile weapon those are ticks apart.
                    AbilitySchema.parseCastVisuals(t.getMapList("on_cast")),
                    wears);
            bindings.add(new TriggerBinding(input, ability));
        }

        // WeaponDefinition rejects an empty trigger list (and a negative attack_damage) -- caught above,
        // named, skipped.
        // The mint-on-craft claim. OPTIONAL and with NO default, unlike material above -- a default
        // would opt every weapon in and, since materials are contested by design (every sword-shaped
        // weapon leaves material at DEFAULT_MATERIAL), would index nothing at all. Absent is the
        // norm; a blank value is refused by the record and named as a skipped file.
        Optional<String> craftResult = Optional.ofNullable(s.getString("craft_result"));

        // K2 (2026-11-25, the Broken Bottle): a FLAT crit chance the weapon grants while it is the one in hand, a probability
        // like an accessory's (0.10 is +10%). Absent -> 0 -> none, so no shipped file changes. WeaponDefinition refuses one
        // outside [0, 1]. Accepted on any weapon; only the bottle authors one.
        double critChance = s.getDouble("crit_chance", WeaponDefinition.NO_CRIT);

        // S3/S7 (2026-11-28, the Soul Knife): the souls a credited kill grants while this weapon is in the main hand, not
        // broken. Absent -> 0 -> none, so no shipped file changes. WeaponDefinition refuses a fraction or a negative.
        double soulHarvesting = s.getDouble("soul_harvesting", WeaponDefinition.NO_SOUL_HARVESTING);

        // T1 OF THE RANGER REWORK (the seat, 2026-12-05): every Ranger weapon DECLARES its type, and a declared exception
        // is a key on the weapon. Refused here, by name, when a Ranger weapon declares none: the record holds each type's
        // shapes (WeaponDefinition.validateRanger), and RangerSpec's javadoc says why the missing type is refused here.
        Optional<io.github.butterflysmp.rpg.core.weapon.RangerSpec> ranger = rangerSpec(id, weaponClass, s);
        // B6 (u8/e-bow-refill, 2026-12-23; Ben: "Bows no longer reload."): a bow may not NAME a reload, at any value: a key that
        // does nothing would read as one that does. (Its ammo: is refused above, with every other weapon's.)
        if (ranger.isPresent() && ranger.get().type() == io.github.butterflysmp.rpg.core.weapon.RangerType.BOW) {
            if (s.contains("reload_ticks")) {
                throw new IllegalArgumentException("weapon '" + id + "' is a bow and declares reload_ticks: " + s.get("reload_ticks")
                        + "; a bow has no reload and takes no ammo, the player's quiver refills itself");
            }
        }
        // THE BLAST FUNGUS ITEM PIECE (2026-12-20): a weapon with no ranger_type may name its own pack model, worn as
        // rpg:weapon/<model> (WeaponModel). With a ranger_type, model: is the slingshot's borrowed one, read above.
        Optional<String> model = ranger.isEmpty() && s.contains("model")
                ? Optional.of(String.valueOf(s.get("model")).trim().toLowerCase(java.util.Locale.ROOT))
                : Optional.empty();

        // S11 (2026-12-06): a dev weapon, kept out of the Catalogue. A boolean or nothing, as an accessory's dev_item is.
        if (s.contains("dev_item") && !s.isBoolean("dev_item")) {
            throw new IllegalArgumentException("weapon '" + id + "' has dev_item: " + s.get("dev_item")
                    + "; it must be true or false");
        }
        boolean devItem = s.getBoolean("dev_item", false);

        return new WeaponDefinition(id, displayName, element, rarity, weaponClass, material,
                attackDamage, attackSpeed, sweep, quiverSize, reloadTicks, bindings, flavor,
                craftResult, unscored, critChance, soulHarvesting, ranger, devItem, model, riding(id, s, bindings),
                Optional.empty());
    }

    /**
     * {@code ranger_type} and {@code ranger_exception}, read and refused by name. A Ranger weapon with no type, an
     * unknown type, an unknown exception, or an exception with no type is a named, skipped file, like a bad class.
     */
    static Optional<io.github.butterflysmp.rpg.core.weapon.RangerSpec> rangerSpec(String id, WeaponClass weaponClass,
                                                                               ConfigurationSection s) {
        String rawType = s.getString("ranger_type");
        String rawException = s.getString("ranger_exception");
        if (rawType == null) {
            if (weaponClass == WeaponClass.RANGER) {
                throw new IllegalArgumentException("weapon '" + id + "' is class ranger and declares no ranger_type"
                        + " (one of bow, crossbow, slingshot)");
            }
            if (rawException != null) {
                throw new IllegalArgumentException("weapon '" + id + "' declares ranger_exception but no ranger_type");
            }
            if (s.contains("draw_ticks") || s.contains("charge_fan") || s.contains("wind_ticks")) {
                throw new IllegalArgumentException("weapon '" + id + "' declares a bow's draw or a slingshot's wind-up but no ranger_type");
            }
            // model: with no ranger_type is no longer refused here (2026-12-20, the Blast Fungus item piece): it is the
            // weapon's own pack model (WeaponDefinition.model), read by the caller. It refused "model is a slingshot's".
            return Optional.empty();
        }
        // B3 (2026-12-12): the slingshot whose pack model this one wears. RangerSpec refuses it on anything else, and blank.
        Optional<String> model = s.contains("model")
                ? Optional.of(String.valueOf(s.get("model")).trim().toLowerCase(java.util.Locale.ROOT))
                : Optional.empty();
        // T4 (2026-12-05): a bow's draw. RangerSpec refuses them on a crossbow, and charge_fan without draw_ticks.
        int drawTicks = s.getInt("draw_ticks", 0);
        boolean chargeFan = s.getBoolean("charge_fan", false);
        // S1 (2026-12-06): a slingshot's wind-up. RangerSpec requires it on a slingshot and refuses it on anything else.
        int windTicks = s.getInt("wind_ticks", 0);
        io.github.butterflysmp.rpg.core.weapon.RangerType type = io.github.butterflysmp.rpg.core.weapon.RangerType.fromName(rawType);
        if (type == null) {
            throw new IllegalArgumentException("Unknown ranger_type '" + rawType + "' in weapon '" + id
                    + "'; expected bow, crossbow or slingshot");
        }
        if (rawException == null) {
            return Optional.of(new io.github.butterflysmp.rpg.core.weapon.RangerSpec(type, Optional.empty(), drawTicks, chargeFan, windTicks, model));
        }
        io.github.butterflysmp.rpg.core.weapon.RangerException exception =
                io.github.butterflysmp.rpg.core.weapon.RangerException.fromName(rawException);
        if (exception == null) {
            throw new IllegalArgumentException("Unknown ranger_exception '" + rawException + "' in weapon '" + id
                    + "'; expected soul_fed");
        }
        return Optional.of(new io.github.butterflysmp.rpg.core.weapon.RangerSpec(type, Optional.of(exception), drawTicks, chargeFan, windTicks, model));
    }

    private static Rarity rarity(String raw) {
        Rarity parsed = Rarity.fromName(raw);
        if (parsed == null) {
            throw new IllegalArgumentException(
                    "Unknown rarity '" + raw + "'; expected one of " + Arrays.toString(Rarity.values()));
        }
        return parsed;
    }

    /** Required: a missing (null) or unknown class throws, so the file is skipped and named, like a bad rarity. */
    private static WeaponClass weaponClass(String raw, String id) {
        if (raw == null) {
            throw new IllegalArgumentException("weapon '" + id + "' is missing required 'class' (one of "
                    + Arrays.toString(WeaponClass.values()) + ")");
        }
        WeaponClass parsed = WeaponClass.fromName(raw);
        if (parsed == null) {
            throw new IllegalArgumentException(
                    "Unknown class '" + raw + "' in weapon '" + id + "'; expected one of "
                            + Arrays.toString(WeaponClass.values()));
        }
        return parsed;
    }
}
