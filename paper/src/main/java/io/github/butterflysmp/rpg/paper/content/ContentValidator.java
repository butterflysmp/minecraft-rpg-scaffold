package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.mining.OreDefinition;
import io.github.butterflysmp.rpg.core.mining.VeinSizeRegistry;
import io.github.butterflysmp.rpg.core.mob.MobDefinition;
import io.github.butterflysmp.rpg.core.weapon.CraftResultToken;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.bukkit.NamespacedKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Checks, once at startup, that every cross-reference between content files
 * actually resolves. Without this a typo in the 200th ability's visual_id is not
 * discovered until a player casts it, and then it is a silent no-visual plus one
 * runtime log line nobody reads.
 *
 * Warns; never throws. A typo in the 400th weapon must not take the server down.
 * The ability still loads and still deals its damage -- it just says so out loud.
 *
 * The registry lookups (does this potion effect exist? does this sound exist?)
 * need a live Bukkit Registry, so they arrive as predicates rather than being
 * called directly. That keeps the interesting logic -- the walk -- unit-testable
 * with no server, which is the same trade the loaders make.
 */
public final class ContentValidator {

    private final VisualRegistry visuals;
    private final StatusRegistry statuses;
    private final ElementRegistry elements;
    private final Predicate<NamespacedKey> potionEffectExists;
    private final Predicate<NamespacedKey> soundExists;

    public ContentValidator(VisualRegistry visuals, StatusRegistry statuses, ElementRegistry elements,
                            Predicate<NamespacedKey> potionEffectExists,
                            Predicate<NamespacedKey> soundExists) {
        this.visuals = visuals;
        this.statuses = statuses;
        this.elements = elements;
        this.potionEffectExists = potionEffectExists;
        this.soundExists = soundExists;
    }

    /** @return every problem found, each naming the file or id at fault. Empty is good. */
    public List<String> validate(AbilityRegistry abilities) {
        List<String> problems = new ArrayList<>();
        for (AbilityDefinition ability : abilities.all()) {
            checkElement(ability.element(), "ability '" + ability.id() + "'", problems);
            checkCast(ability.cast(), "ability '" + ability.id() + "'", problems);
            checkCooldownFloor(ability, "ability '" + ability.id() + "'", problems);
            for (EffectSpec effect : ability.onHit()) {
                checkEffect(effect, "ability '" + ability.id() + "'", problems);
            }
            // on_cast dangles a visual_id exactly the way on_hit does, and is exactly as invisible
            // when it does: the cast still fires, it just makes no noise.
            for (EffectSpec effect : ability.onCast()) {
                checkEffect(effect, "ability '" + ability.id() + "' on_cast", problems);
            }
        }
        for (StatusDefinition status : statuses.all()) {
            if (status instanceof StatusDefinition.Potion potion
                    && !potionEffectExists.test(potion.potionType())) {
                problems.add("status '" + potion.id() + "' names potion_type '"
                        + potion.potionType() + "', which is not a potion effect");
            }
        }
        for (VisualDefinition visual : visuals.all()) {
            for (VisualSpec step : visual.steps()) {
                if (step instanceof VisualSpec.Sound sound && !soundExists.test(sound.namespacedKey())) {
                    problems.add("visual '" + visual.id() + "' names sound '"
                            + sound.key() + "', which is not a sound event");
                }
            }
        }
        return problems;
    }

    /**
     * The pool -> element cross-reference. It REPLACES the kit check that stood here, because kits
     * are gone (PLAN-build-system.md section 3.2).
     *
     * <p>What it carries over is the ELEMENT half only. The kit check's other halves -- a dangling
     * ability id, and a cell that grants nothing -- are {@code PoolLoader}'s now, and there they are
     * REFUSALS rather than warnings: a pool naming an unknown ability is not loaded at all, and a pool
     * too thin to fill a loadout is refused by {@code PoolDefinition}. What is left for a boot warning
     * is the one reference the loader cannot see: whether the element a pool is filed under exists.
     *
     * @return every problem found, each naming the pool at fault. Empty is good.
     */
    /**
     * Every aspect's appended effects (slice 5): a dangling visual or status id in {@code add_on_hit} or
     * {@code add_on_cast} is named, the same check an ability's {@code on_hit} and {@code on_cast} get.
     */
    public List<String> validateAspects(Collection<io.github.butterflysmp.rpg.core.build.AspectDefinition> aspects) {
        List<String> problems = new ArrayList<>();
        for (var aspect : aspects) {
            for (EffectSpec effect : aspect.addOnHit()) checkEffect(effect, "aspect '" + aspect.id() + "'", problems);
            for (EffectSpec effect : aspect.addOnCast()) {
                checkEffect(effect, "aspect '" + aspect.id() + "' add_on_cast", problems);
            }
            // U5 (Thrash): an on_land append dangles a visual_id or element exactly as on_hit does.
            for (EffectSpec effect : aspect.addOnLand()) {
                checkEffect(effect, "aspect '" + aspect.id() + "' add_on_land", problems);
            }
            // Update 7's Time Bomb: an on_end append, likewise.
            for (EffectSpec effect : aspect.addOnEnd()) {
                checkEffect(effect, "aspect '" + aspect.id() + "' add_on_end", problems);
            }
        }
        return problems;
    }

    /**
     * Every BEHAVIOUR fragment's appended effects (section 7.3): the aspects' check, for the second door into a
     * cast. A stat fragment appends nothing and passes by construction.
     */
    public List<String> validateFragments(Collection<io.github.butterflysmp.rpg.core.build.FragmentDefinition> fragments) {
        List<String> problems = new ArrayList<>();
        for (var fragment : fragments) {
            for (EffectSpec effect : fragment.addOnHit()) {
                checkEffect(effect, "fragment '" + fragment.id() + "'", problems);
            }
        }
        return problems;
    }

    public List<String> validatePools(Collection<PoolDefinition> pools) {
        List<String> problems = new ArrayList<>();
        for (PoolDefinition pool : pools) {
            checkElement(pool.cell().elementId(),
                    "pool '" + pool.cell().classId() + "/" + pool.cell().elementId() + "'", problems);
        }
        return problems;
    }

    /**
     * The weapon -> visual/status cross-reference, the same walk as abilities. A weapon's
     * triggers are ability bodies, so their on_hit effects can dangle a visual_id or
     * status_id exactly the way an ability can, and are checked the identical way. The
     * owner label names the weapon AND the trigger, so the warning points at the file and
     * the input, not just "somewhere in ironblade (deleted 2026-11)".
     *
     * @return every problem found, each naming the weapon and trigger at fault. Empty is good.
     */
    /**
     * A3 (2026-12-03): an armor set's STRIKE names an element and two visuals, each of which can dangle as an ability's
     * does. Checked once per set (its four pieces carry the same list), naming the set. The bolt is drawn along segments,
     * so a SOUND step in it would play once per segment, and is named as a problem, as a beam's is.
     */
    public List<String> validateArmorStrikes(Collection<io.github.butterflysmp.rpg.core.weapon.ArmorDefinition> armor) {
        List<String> problems = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (io.github.butterflysmp.rpg.core.weapon.ArmorDefinition piece : armor) {
            if (piece.set().isEmpty() || !seen.add(piece.set().get())) continue;
            for (io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus b : piece.setBonus()) {
                if (b.strike().isEmpty()) continue;
                var s = b.strike().get();
                String label = "armor set '" + piece.set().get() + "' strike (" + b.pieces() + " pieces)";
                checkElement(s.element(), label, problems);
                VisualDefinition bolt = visuals.find(s.boltVisual()).orElse(null);
                if (bolt == null) {
                    problems.add(label + " names bolt_visual '" + s.boltVisual() + "', which no visual defines");
                } else if (bolt.steps().stream().anyMatch(step -> !(step instanceof VisualSpec.Particles))) {
                    problems.add(label + "'s bolt_visual '" + s.boltVisual() + "' has a step that is not particles;"
                            + " it is drawn once per segment, so only particles are drawn");
                }
                if (visuals.find(s.soundVisual()).isEmpty()) {
                    problems.add(label + " names sound_visual '" + s.soundVisual() + "', which no visual defines");
                }
            }
        }
        return problems;
    }

    public List<String> validateWeapons(Collection<WeaponDefinition> weapons) {
        List<String> problems = new ArrayList<>();
        for (WeaponDefinition weapon : weapons) {
            checkElement(weapon.element(), "weapon '" + weapon.id() + "'", problems);
            for (TriggerBinding binding : weapon.triggers()) {
                String label = "weapon '" + weapon.id() + "' trigger '" + binding.input() + "'";
                checkCast(binding.ability().cast(), label, problems);
                checkCooldownFloor(binding.ability(), label, problems);
                for (EffectSpec effect : binding.ability().onHit()) {
                    checkEffect(effect, label, problems);
                }
                for (EffectSpec effect : binding.ability().onCast()) {
                    checkEffect(effect, label + " on_cast", problems);
                }
            }
        }
        return problems;
    }
    /**
     * An enchant's {@code icon} must name a real Material.
     *
     * <p>The loader cannot check this and deliberately does not try: resolving a name to a
     * {@code Material} needs the Bukkit registry, and {@link EnchantDefinition} is kept free of
     * Bukkit so it stays unit-testable. So the check arrives as a predicate seam, exactly as the
     * potion, sound and entity checks do.
     *
     * <p><b>Why this is worth a boot warning at all.</b> A misspelled icon is the most INVISIBLE
     * content typo in the repo: it does not throw, it does not skip the file, and the enchant keeps
     * working perfectly -- it just renders as the fallback book, which is a picture nobody can tell
     * apart from a deliberate choice. The same instinct that makes a dangling visual_id a named
     * warning rather than a silent no-visual.
     *
     * @param materialExists does this name resolve to a Material
     * @return every problem found, each naming the enchant at fault. Empty is good.
     */
    public List<String> validateEnchants(Collection<EnchantDefinition> enchants,
                                         Predicate<String> materialExists) {
        List<String> problems = new ArrayList<>();
        for (EnchantDefinition enchant : enchants) {
            if (!materialExists.test(enchant.icon())) {
                problems.add("enchant '" + enchant.id() + "' names icon '" + enchant.icon()
                        + "', which is not a material; it will render as "
                        + EnchantDefinition.DEFAULT_ICON);
            }
        }
        return problems;
    }

    /**
     * A BEHAVIOUR'S VISUAL MUST NAME A LOADED VISUAL (B1, 2026-11-23). An unknown id would present nothing where the
     * shockwave lands, silently: the player sees damage numbers with no wave. Warned at boot, by the enchant and the id.
     */
    public static List<String> validateBehaviourVisuals(Collection<EnchantDefinition> enchants,
                                                        Predicate<String> visualExists) {
        List<String> problems = new ArrayList<>();
        for (EnchantDefinition enchant : enchants) {
            if (enchant.behaviour() instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Shockwave w
                    && w.visual() != null && !visualExists.test(w.visual())) {
                problems.add("enchant '" + enchant.id() + "' names shockwave visual '" + w.visual()
                        + "', which is not a loaded visual; the shockwave will land unseen");
            }
            // FRAGMENTATION (2026-12-21): the visual played at each mob a fragment hits.
            if (enchant.behaviour() instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Fragmentation f
                    && f.visual() != null && !visualExists.test(f.visual())) {
                problems.add("enchant '" + enchant.id() + "' names fragmentation visual '" + f.visual()
                        + "', which is not a loaded visual; its fragments will land unseen");
            }
        }
        return problems;
    }

    /**
     * THE CRYSTAL'S DRAWN LINE NEEDS A BEAM (the seat's ruling on Ben's item 4, 2026-11-23): an orb's shots are drawn with
     * the beam of the RAY that meets the orb ({@code CastExecutor.orbShots}), so every enchant granting an orb WITH a shot
     * is checked against its weapon's ray triggers, and one that names no beam is warned: its shots would land undrawn.
     */
    public static List<String> validateOrbBeams(Collection<EnchantDefinition> enchants,
                                                java.util.function.Function<String, java.util.Optional<
                                                        io.github.butterflysmp.rpg.core.weapon.WeaponDefinition>> weapons) {
        List<String> problems = new ArrayList<>();
        for (EnchantDefinition enchant : enchants) {
            if (enchant.behaviour() instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.GrantTrigger g) {
                problems.addAll(orbBeamProblems(enchant.id(), g, weapons));
            }
        }
        return problems;
    }

    /** One grant's half of {@link #validateOrbBeams}: pure, so it is a unit row. */
    static List<String> orbBeamProblems(String enchantId, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.GrantTrigger g,
                                        java.util.function.Function<String, java.util.Optional<
                                                io.github.butterflysmp.rpg.core.weapon.WeaponDefinition>> weapons) {
        if (!(g.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Orb orb) || orb.shot() == null) {
            return List.of();
        }
        var weapon = weapons.apply(g.weaponId());
        if (weapon.isEmpty()) return List.of();   // the loader's refusal, not this check's
        List<String> problems = new ArrayList<>();
        for (io.github.butterflysmp.rpg.core.weapon.TriggerBinding t : weapon.get().triggers()) {
            if (t.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Ray ray && ray.beam() == null) {
                problems.add("enchant '" + enchantId + "' grants an orb whose shots are drawn with the beam of the ray that"
                        + " meets it, but weapon '" + g.weaponId() + "' trigger '" + t.input() + "' is a ray that names no"
                        + " beam: its shots there will land undrawn");
            }
        }
        return problems;
    }

    /**
     * A BLOCK-DISPLAY ORB BODY MUST NAME A BLOCK (Ben's item 3, 2026-11-23, PR 2). {@code AbilitySchema.parseOrb} cannot
     * ask the material registry, so the check is here, with the predicate seam every material check in this class takes.
     * A body naming no block is warned: {@code PaperCombatWorld.spawnOrbBlock} spawns no body for it (it says so in an
     * {@code ORBBODY none} line), and the orb stands, and shoots, unseen. Checked over every enchant's granted ability,
     * the one place an orb is authored today.
     *
     * <p>AND ITS PARTICLES MUST NAME A LOADED VISUAL (Ben, 2026-11-23: "Add a few particles around the lapis crystal"),
     * named by id here, as every visual reference in this class is ({@link #validateBehaviourVisuals}): an unknown one
     * would present nothing each beat.
     *
     * @param isBlock does this id resolve to a material that is a block
     * @param isVisual is this a loaded visual's id
     */
    public static List<String> validateOrbBodies(Collection<EnchantDefinition> enchants, Predicate<String> isBlock,
                                                 Predicate<String> isVisual) {
        List<String> problems = new ArrayList<>();
        for (EnchantDefinition enchant : enchants) {
            if (enchant.behaviour() instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.GrantTrigger g
                    && g.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Orb orb
                    && orb.block() != null) {
                if (!isBlock.test(orb.block().block())) {
                    problems.add("enchant '" + enchant.id() + "' grants an orb whose body block '" + orb.block().block()
                            + "' is not a block: its throw will spawn no body");
                }
                String particles = orb.block().particles();
                if (particles != null && !isVisual.test(particles)) {
                    problems.add("enchant '" + enchant.id() + "' grants an orb whose particles '" + particles
                            + "' is not a loaded visual: it will present nothing at rest");
                }
            }
        }
        return problems;
    }

    /**
     * A RING'S BODY MUST NAME A BLOCK (Inferno, I7, 2026-12-22): an ability whose cast is an orbit and whose body block is
     * not a block would spawn no bodies at its cast ({@code PaperCombatWorld.spawnOrbitBody}). A predicate seam for the
     * material registry, as {@link #validateOrbBodies} takes; the boot passes the resolver the spawn uses. No shipped
     * content reaches the refusal; {@code InfernoContentTest} causes it.
     *
     * @param isBlock does this id resolve to a material that is a block
     */
    public static List<String> validateOrbitBodies(AbilityRegistry abilities, Predicate<String> isBlock) {
        List<String> problems = new ArrayList<>();
        for (var ability : abilities.all()) {
            if (ability.cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Orbit orbit
                    && !isBlock.test(orbit.block())) {
                problems.add("ability '" + ability.id() + "' names orbit body block '" + orbit.block()
                        + "', which is not a block: its cast will spawn no bodies");
            }
        }
        return problems;
    }


    /**
     * A weapon's {@code ammo} must name an item a player can CARRY (the seat's ruling 1, 2026-11-22). A token that
     * names nothing loads nothing: the reload fails closed with a notice naming the token ({@code QuiverAmmo.ammoOf}),
     * which a player would read as a broken weapon. Named here, at boot, so the author reads it first. A predicate
     * seam for the registry, as every material check in this class takes. The default, arrow, is checked too: it is
     * the one token every shipped quiver weapon names, so a registry that could not answer it would be blind.
     *
     * @param isCarriableItem does this token resolve to a material that is an ITEM and not air
     * @return every problem found, each naming the weapon at fault. Empty is good.
     */
    public static List<String> validateAmmo(Collection<WeaponDefinition> weapons, Predicate<String> isCarriableItem) {
        List<String> problems = new ArrayList<>();
        for (WeaponDefinition weapon : weapons) {
            // Only a weapon that reloads takes ammo from him: a magazine's. A bow has none (2026-12-23), so it is not asked.
            if (!weapon.hasReload()) continue;
            if (!isCarriableItem.test(weapon.ammo())) {
                problems.add("weapon '" + weapon.id() + "' names ammo '" + weapon.ammo()
                        + "', which is not an item a player can carry; every reload of it will be refused");
            }
        }
        return problems;
    }

    /**
     * A {@code craft_result} must name a real, DURABLE material, and must equal its own
     * {@code material}.
     *
     * <p><b>Both mistakes are completely silent at runtime</b>, which is what puts them here rather
     * than anywhere else. This is the same argument {@code ArmorConsistency} makes for the same
     * reason -- a defense mismatch "is invisible from every single vantage point ... nothing throws,
     * nothing logs, no test can see it ... the ONLY moment the two numbers are in the same JVM is
     * boot" -- and these two are that shape exactly. Read them as one pattern with it, not as two
     * new inventions.
     *
     * <p><b>1. It must EQUAL the definition's own material.</b> The mint builds the item from
     * {@code material()}, not from what was crafted: {@code ArmorItems.mint} does
     * {@code new ItemStack(materialOf(armor.material(), armor.slot()))}. So a definition claiming
     * {@code iron_chestplate} while rendering as {@code diamond_chestplate} means the player crafts
     * iron and RECEIVES DIAMOND. There is no legitimate reason for the two to differ -- the crafted
     * item must look like the thing you crafted, or the recipe lies -- so this is refused rather
     * than gated.
     *
     * <p><b>2. It must be DURABLE.</b> The index is opt-in, so a claim on a material with no
     * durability -- {@code ember_staff} (deleted 2026-11) is {@code blaze_rod} -- would index perfectly
     * cleanly and then be dropped by the mint's durability gate, every time, forever. No error, no
     * warning, no mint: the author sees nothing at all. Named here instead.
     *
     * <p>Both arrive as predicate seams for the reason every check in this class does: resolving a
     * name to a {@code Material}, and asking that Material its maximum durability, both need the
     * Bukkit registry and a running server. {@code Material.getMaxDurability()} in particular throws
     * {@code ExceptionInInitializerError} headless. The WALK stays unit-testable.
     *
     * @param materialExists    does this name resolve to a Material at all
     * @param materialIsDurable does it resolve to one with durability (max &gt; 0)
     * @return every problem found, each naming the definition at fault. Empty is good.
     */
    public List<String> validateCraftResults(Collection<? extends GearDefinition> gear,
                                             Predicate<String> materialExists,
                                             Predicate<String> materialIsDurable) {
        List<String> problems = new ArrayList<>();
        for (GearDefinition definition : gear) {
            problems.addAll(craftResultProblems(definition, materialExists, materialIsDurable));
        }
        return problems;
    }

    /**
     * FAIL CLOSED (the seat's ruling, 2026-11-20): every definition whose claim is REFUSED, with why. The same three
     * checks as {@link #validateCraftResults}, keyed by gear id, so the boot can log one {@code Refusing craft_result}
     * line per definition and keep the claim out of {@code CraftResultIndex}. A contested claim is the index's own
     * refusal; this map holds the three a single claim can fail on its own.
     *
     * @return gear id to its reasons (joined with {@code "; "}), in walk order. Empty is good, and shipped content
     *         must leave it empty.
     */
    public java.util.Map<String, String> refusedCraftResults(Collection<? extends GearDefinition> gear,
                                                             Predicate<String> materialExists,
                                                             Predicate<String> materialIsDurable) {
        java.util.Map<String, String> refused = new java.util.LinkedHashMap<>();
        for (GearDefinition definition : gear) {
            List<String> reasons = craftResultProblems(definition, materialExists, materialIsDurable);
            if (!reasons.isEmpty()) refused.put(definition.id(), String.join("; ", reasons));
        }
        return refused;
    }

    private static List<String> craftResultProblems(GearDefinition definition, Predicate<String> materialExists,
                                                    Predicate<String> materialIsDurable) {
        List<String> problems = new ArrayList<>();
        {
            Optional<String> claim = definition.craftResult();
            if (claim.isEmpty()) return problems;
            String result = claim.get();

            if (!materialExists.test(result)) {
                problems.add("gear '" + definition.id() + "' claims craft_result '" + result
                        + "', which is not a material; it can never be crafted and will never mint");
                return problems;   // the two checks below cannot mean anything for a name that resolves to nothing
            }

            // Compared on the NORMALISED token, so a claim spelled 'minecraft:IRON_CHESTPLATE'
            // against a material spelled 'iron_chestplate' is agreement rather than a false alarm.
            if (!result.equals(CraftResultToken.token(definition.material()))) {
                problems.add("gear '" + definition.id() + "' claims craft_result '" + result
                        + "' but mints as material '" + definition.material()
                        + "'. Crafting the first would hand the player the second. "
                        + "Make them the same, or remove the claim.");
            }

            if (!materialIsDurable.test(result)) {
                problems.add("gear '" + definition.id() + "' claims craft_result '" + result
                        + "', which has no durability. Mint-on-craft only replaces durable results, "
                        + "so this claim would never fire and nothing would say so. Remove it.");
            }
        }
        return problems;
    }

    /**
     * An ore's cross-file and registry references (PLAN-mining.md 5.3). The refusals that need no
     * server already ran in {@link OreDefinition}'s constructor; these need the vein-size registry,
     * the Bukkit registry or the plugin jar, so they are warnings at boot, like everything else here.
     *
     * <ul>
     *   <li>every {@code sizes:} entry names a LOADED vein size. An ore whose only size failed to
     *       load would otherwise be loaded and unplaceable, with nothing said;</li>
     *   <li>{@code payout.item} resolves to an ITEM (a block-only material cannot be handed over);</li>
     *   <li>{@code sounds.miss}, {@code sounds.break} and (S2) {@code sounds.denied} parse as keys and resolve in the sound
     *       registry, through the same {@code soundExists} seam the visual check uses;</li>
     *   <li>{@code particles.break} parses as a key and names a particle that needs NO data. A
     *       particle that needs data (a block particle, a dust colour) cannot be spawned without it;</li>
     *   <li>each {@code models.*} id parses as a key AND the project pack ships it, as
     *       {@code assets/<ns>/items/<path>.json} under the jar's {@code resourcepack/}. S1-a could
     *       only check the first half; the pack arrived in S1-b, and this is the half the seat ruled
     *       S1-b must add (2026-11-13). Gate row R0c depends on it.</li>
     * </ul>
     *
     * @param itemExists     does this name resolve to a Material that is an item
     * @param particleUsable does this key name a particle that needs no data
     * @param packHasModel   does the project pack ship an item model definition for this key
     * @return every problem found, each naming the ore at fault. Empty is good.
     */
    public List<String> validateMining(Collection<OreDefinition> ores, VeinSizeRegistry sizes,
                                       Predicate<String> itemExists,
                                       Predicate<NamespacedKey> particleUsable,
                                       Predicate<NamespacedKey> packHasModel) {
        List<String> problems = new ArrayList<>();
        for (OreDefinition ore : ores) {
            for (String size : ore.sizes()) {
                if (sizes.find(size).isEmpty()) {
                    problems.add("ore '" + ore.id() + "' lists vein size '" + size
                            + "', which did not load; a patch of this ore at that size can never be placed");
                }
            }
            if (!itemExists.test(ore.payoutItem())) {
                problems.add("ore '" + ore.id() + "' pays '" + ore.payoutItem()
                        + "', which is not an item; a break would hand over nothing");
            }
            checkMiningSound(ore, "sounds.miss", ore.missSound(), problems);
            checkMiningSound(ore, "sounds.break", ore.breakSound(), problems);
            checkMiningSound(ore, "sounds.denied", ore.deniedSound(), problems);   // S2, the seat's ruling 8
            NamespacedKey particle = NamespacedKey.fromString(ore.breakParticle());
            if (particle == null) {
                problems.add("ore '" + ore.id() + "' particles.break '" + ore.breakParticle()
                        + "' is not a valid particle key");
            } else if (!particleUsable.test(particle)) {
                problems.add("ore '" + ore.id() + "' particles.break '" + ore.breakParticle()
                        + "' is not a particle that can be shown without data; the break would show nothing");
            }
            // S2 (the seat's ruling 6): one patch model per size, each checked on its own.
            for (String size : ore.sizes()) {
                checkModel(ore, "models.patch." + size, ore.patchModel(size), packHasModel, problems);
            }
            checkModel(ore, "models.spot", ore.spotModel(), packHasModel, problems);
            checkModel(ore, "models.crack", ore.crackModel(), packHasModel, problems);
        }
        return problems;
    }

    private void checkMiningSound(OreDefinition ore, String key, String value, List<String> problems) {
        NamespacedKey parsed = NamespacedKey.fromString(value);
        if (parsed == null) {
            problems.add("ore '" + ore.id() + "' " + key + " '" + value + "' is not a valid sound key");
        } else if (!soundExists.test(parsed)) {
            problems.add("ore '" + ore.id() + "' " + key + " '" + value
                    + "' is not a sound; it would play nothing, silently");
        }
    }

    private static void checkModel(OreDefinition ore, String key, String value,
                                   Predicate<NamespacedKey> packHasModel, List<String> problems) {
        NamespacedKey parsed = NamespacedKey.fromString(value);
        if (parsed == null) {
            problems.add("ore '" + ore.id() + "' " + key + " '" + value + "' is not a valid item_model key");
        } else if (!packHasModel.test(parsed)) {
            problems.add("ore '" + ore.id() + "' " + key + " '" + value + "' is not in the project pack ("
                    + "no resourcepack/assets/" + parsed.getNamespace() + "/items/" + parsed.getKey()
                    + ".json); a player with the pack would see the missing-model cube");
        }
    }

    /**
     * A custom mob's {@code base_entity} must name a real, LIVING entity type.
     *
     * The loader cannot check this: resolving a name to an {@code EntityType} needs the Bukkit
     * registry, which needs a running server -- the same reason a dangling {@code visual_id} is
     * checked here rather than at parse time. So the check arrives as a predicate seam and this stays
     * unit-testable with no server.
     *
     * The {@code isAlive} half is the one that earns its keep. {@code base_entity: arrow} resolves to
     * a perfectly real EntityType and would sail past a mere existence check, then fail at spawn time
     * with a ClassCastException on the first {@code /rpg spawn} -- weeks later, to whoever tries it.
     * Named at boot instead.
     *
     * @param entityExists  does this name resolve to an entity type at all
     * @param entityIsAlive does it resolve to a LivingEntity (not an arrow, item or display)
     * @return every problem found, each naming the mob at fault. Empty is good.
     */
    public List<String> validateMobs(Collection<MobDefinition> mobs,
                                     Predicate<String> entityExists,
                                     Predicate<String> entityIsAlive) {
        List<String> problems = new ArrayList<>();
        for (MobDefinition mob : mobs) {
            String label = "mob '" + mob.id() + "'";
            if (!entityExists.test(mob.baseEntity())) {
                problems.add(label + " names base_entity '" + mob.baseEntity()
                        + "', which is not an entity type");
            } else if (!entityIsAlive.test(mob.baseEntity())) {
                problems.add(label + " names base_entity '" + mob.baseEntity()
                        + "', which is not a living entity and cannot carry health or a nameplate");
            }
            // The void implosion (2026-11-17): the blast's look is a content visual, named at boot, not at the first blast.
            if (mob.blast() != null && visuals.find(mob.blast().visual()).isEmpty()) {
                problems.add(label + " names blast visual '" + mob.blast().visual() + "', which no visual defines");
            }
        }
        return problems;
    }


    /**
     * Every element's own two properties, checked once at boot.
     *
     * <p>Warn, never throw, exactly as {@link #checkElement} and the visual_id/status_id checks do: a
     * dangling accrual costs one element its burn, not the server its boot.
     *
     * <h2>THE SECOND ARM IS THE ONE THAT EARNS ITS KEEP, AND IT IS UNREACHABLE FROM SHIPPED CONTENT</h2>
     *
     * <b>Stated here on purpose, so the next reader does not assume production covers it.</b> Every
     * bundled element declares {@code scorch} or nothing, so nothing in {@code content/} can reach
     * the "cannot accrue" arm. <b>Its only exercise is {@code ContentValidatorTest}</b>, and that test
     * CAUSES the condition -- it authors an element naming {@code rooted}, runs this walk, and reads
     * the warning back by its text -- rather than asserting the arm exists.
     *
     * <p>That distinction is not pedantry here. One commit before this was written,
     * {@code ElementLoader} shipped a {@code catch} that could never execute, under a javadoc
     * claiming it protected something. <b>An arm justified as "this case would otherwise be silent"
     * is, by construction, guarding a case nobody has produced</b> -- which is the same sentence as
     * "no shipped content reaches it". The two properties arrive together, so the guard that most
     * deserves to exist is the one most likely to be dead.
     *
     * <p><b>And it is the arm worth having.</b> {@code applies_status: rooted} resolves perfectly
     * against the status registry: the file exists, the id is right, a plain existence check passes.
     * It would then do NOTHING, forever -- rooted has no stack count and no duration of its own, so
     * accrual has nothing to apply -- and the only symptom is a fire-flavoured element that never
     * burns anything. That is the exact failure this repo keeps recording, one layer up.
     *
     * <p>The switch is EXHAUSTIVE over the sealed {@link StatusDefinition} rather than an
     * {@code instanceof} chain, so adding a status kind is a compile error here. A new kind that
     * stacks would otherwise land silently in the "cannot accrue" bucket and be reported as an
     * authoring mistake when it was a missing arm.
     *
     * @return every problem found, each naming the element at fault. Empty is good.
     */
    public List<String> validateElements(Collection<ElementDefinition> loadedElements) {
        List<String> problems = new ArrayList<>();
        for (ElementDefinition element : loadedElements) {
            String label = "element '" + element.id() + "'";

            // AN ABSENT GLYPH IS A GAP; AN EMPTY ONE IS A DECISION. Only the first is named.
            //
            // saveResource(path, false) never overwrites, so a data folder predating the field holds
            // elements with no damage_symbol at all -- and those must be reported, or an operator
            // cannot tell a stale file from an element that is unmarked ON PURPOSE. kinetic is the
            // purposeful one: it writes damage_symbol: "" and passes here silently.
            //
            // The check is `== null` rather than "renders as nothing" for exactly that reason. Both
            // draw a bare number downstream -- DamagePopupManager collapses them -- but the two are
            // different FACTS here, and this is the layer that can still tell them apart. Same rule
            // Scorch.UNDECLARED_DAMAGE (UNDECLARED_CAP until 2026-12-20) states for a different field: ABSENCE IS NOT A NEUTRAL VALUE.
            if (element.damageSymbol() == null) {
                problems.add(label + " declares no damage_symbol at all, so its damage numbers will "
                        + "be drawn unmarked. Write an EMPTY damage_symbol if that is deliberate, add a "
                        + "glyph if it is not, or run --refresh-content if this element predates the "
                        + "field");
            }

            if (element.appliesStatus() == null) continue;

            StatusDefinition status = statuses.find(element.appliesStatus()).orElse(null);
            if (status == null) {
                problems.add(label + " applies status '" + element.appliesStatus()
                        + "', which no status defines, so its damage accrues nothing");
                continue;
            }
            switch (status) {
                case StatusDefinition.Scorch ignored -> { }
                case StatusDefinition.Wither ignored -> { }
                case StatusDefinition.Fire ignored -> problems.add(cannotAccrue(label, element));
                case StatusDefinition.Potion ignored -> problems.add(cannotAccrue(label, element));
                case StatusDefinition.Immobilize ignored -> problems.add(cannotAccrue(label, element));
                case StatusDefinition.Soaked ignored -> problems.add(cannotAccrue(label, element));
            }
        }
        return problems;
    }

    /**
     * The message for a status that resolves but cannot be accrued.
     *
     * <p>Extracted so every non-scorch arm of the switch above reads as one decision rather than four
     * copies of a string, and so the switch stays a list of KINDS -- which is what makes a new sealed
     * subtype an obvious compile error rather than a line to be filled in by pattern-matching the
     * neighbours.
     */
    private static String cannotAccrue(String label, ElementDefinition element) {
        return label + " applies status '" + element.appliesStatus() + "', which exists but does "
                + "not stack, so nothing will accrue. Only scorch and wither can be accrued from damage "
                + "today; a status with no stack count and no duration of its own has nothing to apply";
    }
    /**
     * Every element named -- a weapon's, an ability's, a damage effect's -- must resolve to
     * a loaded element. Element is inert identity now, so a dangling one is not a crash, it
     * is a warning: the hit still lands, it just wears a colour nothing defines. This is the
     * same warn-not-skip shape as visual_id and status_id.
     */
    private void checkElement(String element, String ownerLabel, List<String> problems) {
        if (elements.find(element).isEmpty()) {
            problems.add(ownerLabel + " names element '" + element + "', which no element defines");
        }
    }

    /**
     * Descends into Area.effects() and Burst.effects(). solar_grenade (deleted 2026-12-20) nested its
     * status_id inside one of them, so a walk over only the top-level on_hit list
     * would check the visual, miss the status entirely, and pass while validating
     * nothing that matters.
     *
     * Today Area and Burst hold List<Targeted>, and no Targeted nests, so this bottoms
     * out one level down. It is written as a recursion over the sealed EffectSpec
     * anyway: if either ever admits untargeted children, the exhaustive switch drags
     * this method back into the light rather than silently skipping them.
     *
     * The switch below is checked whenever paper/ is compiled. That is the whole
     * mechanism -- there is nothing subtler to it.
     *
     * What makes a hole here survivable is that the daily loop, `./mvnw -pl core test`,
     * never compiles paper/ at all. So a missing arm sits undiscovered until somebody
     * runs a full build. That gap is what CI fills, by compiling paper/ on every push.
     *
     * This javadoc used to claim the error "only surfaces on a CLEAN build", because
     * Maven would not recompile this file when EffectSpec changed in another module.
     * That was measured on 2026-07-10 and is false. Adding a permitted record to
     * EffectSpec.Targeted (handled in EffectApplier, deliberately not handled here):
     *
     *   ./mvnw -pl paper -am compile   -> BUILD FAILURE, "does not cover all possible
     *                                     input values"
     *   ./mvnw -B compile              -> same, on a warm target/, having first printed
     *                                     "Compiling 24 source files"
     *   ./mvnw clean compile           -> same
     *
     * maven-compiler-plugin sees the changed dependency and recompiles the module.
     * `clean` catches nothing here that a plain build does not. Do not re-add the claim.
     */

    /**
     * Name an authored cooldown that the cast shape's own floor has raised.
     *
     * <p><b>THE FLOOR IS SILENT AT RUNTIME AND CORRECT TO BE; LOAD TIME IS WHAT OWES THE AUTHOR AN
     * EXPLANATION.</b> {@code AbilityService} applies {@code max(authored, derived)}, so an author
     * who writes {@code cooldown_ticks: 10} on a 30-tick volley gets 30 and is told nothing. They
     * will then tune a field that has stopped having any effect and conclude the cooldown is broken.
     * A value that was OVERRIDDEN and a value that was NEVER READ look identical from the file.
     *
     * <p>A warning rather than a refusal, like everything else in this class: the ability still
     * loads and still works, and 0 is the honest way to author "the cast shape's own guard is the
     * guard" -- which is what the volley fixture does deliberately.
     *
     * <p>Only reported when the floor STRICTLY exceeds the authored value. Equality means the author
     * wrote the same number the derivation produces, which is redundant but not wrong, and warning
     * about it would train people to ignore the message.
     *
     * <p><b>THIS ADDS A NON-DANGLING PROBLEM TO {@code problems}</b> -- the first of its kind in
     * that list. The reference resolves, and the effect does not do nothing; it enforces the floor.
     * That is why the boot summary that counts the list names no class. See the note at the
     * {@code problems} declaration in {@code RpgPlugin.validateContent} for the argument.
     */
    private void checkCooldownFloor(AbilityDefinition ability, String label, List<String> problems) {
        int floor = CastSpec.minimumCooldownTicks(ability.cast());
        if (floor > ability.cooldownTicks()) {
            problems.add(label + " authors cooldown_ticks " + ability.cooldownTicks()
                    + ", but its cast shape runs for " + floor + " ticks and cannot be re-pressed"
                    + " before then, so the effective cooldown is " + floor + ". Author " + floor
                    + " to say so, or 0 to say the cast shape owns the guard");
        }
    }
    /**
     * The visual ids a CAST names, as opposed to the ones its effects name.
     *
     * <p>Both are equally invisible when they dangle -- the cast still fires, it just draws
     * nothing -- which is the same argument the on_cast walk above is written on.
     *
     * <p><b>A BEAM MAY NOT NAME A VISUAL CONTAINING A SOUND STEP, AND THIS IS THE ONLY PLACE THAT
     * CAN SAY SO.</b> {@code presentAlong} runs once per CHUNK-COLUMN SEGMENT, so a sound in a beam
     * would play one to three times depending on how many chunk planes the aim crossed: its
     * loudness would depend on which way the player was facing, intermittently, and it would look
     * like a bug in the sound engine rather than a content mistake. {@code VisualSpec} permits
     * Particles and Sound, and leaving the bound at the full sealed set because the one beam we
     * have happens not to carry a sound is how a schema grows behaviour nobody chose -- so it is
     * narrowed here, the same move as typing {@code AbilityDefinition.onCast} as
     * {@code List<EffectSpec.Visual>} rather than {@code Untargeted}.
     *
     * <p><b>Why HERE and not in VisualLoader, which could throw.</b> "Beam" is not a property of a
     * visual. It is a RELATIONSHIP declared by a {@code cast:} in a different file, so the loader
     * that could fail the file cannot see it. This class is where every cross-file reference check
     * already lives, and it warns rather than throws on purpose -- a typo in the 400th weapon must
     * not take the server down. One case does not justify breaking that.
     *
     * <p>{@code Projectile.trail} is checked in the same walk. It was NOT checked before, and
     * validating the new field while leaving the old one dangling would make the remaining gap
     * look deliberate -- AbilitySchema's own comment warns about exactly that asymmetry. The walk
     * costs nothing once written.
     */
    private void checkCast(CastSpec cast, String ownerLabel, List<String> problems) {
        switch (cast) {
            case CastSpec.Ray ray -> {
                if (ray.beam() == null) return;
                VisualDefinition beam = visuals.find(ray.beam()).orElse(null);
                if (beam == null) {
                    problems.add(ownerLabel + " names beam visual '" + ray.beam()
                            + "', which no visual defines");
                    return;
                }
                if (beam.steps().stream().anyMatch(s -> s instanceof VisualSpec.Sound)) {
                    problems.add(ownerLabel + " names beam visual '" + ray.beam()
                            + "', which contains a sound step. A beam is drawn once per chunk-column"
                            + " segment, so the sound would play once per segment and its loudness"
                            + " would depend on which way the caster is facing. Put the sound in"
                            + " on_cast or on_hit instead");
                }
            }
            case CastSpec.Projectile projectile -> {
                if (projectile.trail() != null && visuals.find(projectile.trail()).isEmpty()) {
                    problems.add(ownerLabel + " names trail visual '" + projectile.trail()
                            + "', which no visual defines");
                }
                // A BURST (Solar Flare, F3) is a pulse front, so its ring and pulse take the pulses arm's checks, through
                // that arm rather than a second copy of it.
                if (projectile.burst() != null) checkCast(projectile.burst(), ownerLabel + " burst", problems);
                // `item` IS DELIBERATELY NOT VALIDATED, and its absence here is a decision rather
                // than the arm being half-written. It names a MATERIAL, not a visual, and the
                // Flint Staff slice established the rule: adding material validation for a
                // projectile's body while leaving EffectSpec.ThrowEmbers.itemId unchecked is worse
                // than checking neither, because the remaining gap then looks deliberate to a
                // reader who has no way to tell. Both fall back with a warnOnce in the adapter.
                // Material validation is one change covering both call sites, or it is not made.
            }
            // THIS ARM RECURSES, AND THE THREE EMPTY ONES BELOW IT ARE WHY THAT NEEDS SAYING. A
            // volley's beam and trail references live on its INNER cast, so `case Volley ignored
            // -> { }` would compile, read as native beside Self/Melee/Dash, and silently stop
            // validating every volley ever authored. The only thing separating a correct empty arm
            // from an incorrect one here is ContentValidatorTest's mutation row.
            //
            // A nested volley cannot arrive: CastSpec.Volley's compact constructor refuses one at
            // construction, so this recursion is one level deep by the type, not by luck.
            case CastSpec.Volley volley -> {
                checkCast(volley.of(), ownerLabel + " volley inner cast", problems);
                // The warning line (2026-11-21, the Knell Beam) is a beam drawn along a line, so it takes the ray
                // beam's check, unchanged: the id must name a visual, and that visual may hold no sound step. Checked
                // through the ray arm rather than a second copy of it.
                if (volley.warning() != null) {
                    checkCast(new CastSpec.Ray(1, volley.warning().beam()), ownerLabel + " volley warning", problems);
                }
            }
            // A DASH NAMES NO VISUAL ITSELF, BUT ITS on_land IS AN EFFECT LIST (Sunder's slam), and it
            // dangles a visual_id, status_id or element exactly as on_hit does. This arm was `{ }`
            // until Sunder shipped the first non-empty on_land: the volley hazard above, realised.
            case CastSpec.Dash dash -> {
                for (EffectSpec effect : dash.onLand()) {
                    checkEffect(effect, ownerLabel + " on_land", problems);
                }
            }
            case CastSpec.Self ignored -> { }
            case CastSpec.Melee ignored -> { }
            case CastSpec.Vanilla ignored -> { }   // names no visual; its placement is WeaponDefinition's to refuse
            case CastSpec.Orb ignored -> { }       // names no visual; its item is a marker material, resolved at spawn as any marker's
            // Names no visual. Its summon id is resolved against the summon registry when 3b wires one into the boot; until
            // then no shipped content names a summon (none ships before PR 5).
            case CastSpec.Summon ignored -> { }
            case CastSpec.DirectSummon ignored -> { }   // names no visual
            // A WINDOW names no visual itself (its bar_color is AbilitySchema's to refuse), but its ATTACK (part 3) does: the
            // fireball's trail, burst and cast visuals and the crash's blast visual. Each is checked through the arm its
            // cast takes in the engine (the fireball's a projectile with a burst, the crash's a pulses front), not a copy.
            case CastSpec.Window window -> {
                if (window.attack() == null) return;
                var attack = window.attack();
                var fireball = io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.fireballAbility("check", "check", attack.fireball());
                checkCast(fireball.cast(), ownerLabel + " attack fireball", problems);
                for (EffectSpec effect : fireball.onCast()) checkEffect(effect, ownerLabel + " attack fireball cast", problems);
                checkCast(io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.crashAbility("check", "check", attack.crash()).cast(),
                        ownerLabel + " attack crash", problems);
            }
            // A RING (Inferno, I7, 2026-12-22): its trail is drawn at every body on every tick and its flash at every body on
            // its ticks, so each must name a visual and neither may hold a sound (the ring's and the spiral's reason: it
            // would play that many times a tick; the cast's sound belongs in on_cast). Its block needs the server's
            // material registry, so it is checked by validateOrbitBodies, through a predicate, as an orb's body is.
            case CastSpec.Orbit orbit -> {
                java.util.Map<String, String> drawn = new java.util.LinkedHashMap<>();
                drawn.put("trail", orbit.trail());
                drawn.put("flash", orbit.flash());
                drawn.forEach((key, id) -> {
                    if (id == null) return;
                    VisualDefinition v = visuals.find(id).orElse(null);
                    if (v == null) {
                        problems.add(ownerLabel + " names orbit " + key + " visual '" + id + "', which no visual defines");
                    } else if (v.steps().stream().anyMatch(s -> s instanceof VisualSpec.Sound)) {
                        problems.add(ownerLabel + " names orbit " + key + " visual '" + id + "', which contains a sound"
                                + " step. It is drawn at every body on every tick it is drawn, so the sound would play that"
                                + " many times. Put the sound in on_cast instead");
                    }
                });
            }
            // THE HELD-SHIFT POUNCE (K2, 2026-12-18): five optional visuals, each presented at his feet (none along a line,
            // so a sound in any is played once where it is presented). Each must name a loaded visual.
            case CastSpec.Pounce pounce -> {
                java.util.Map<String, String> named = new java.util.LinkedHashMap<>();
                named.put("charge_visual", pounce.chargeVisual());
                named.put("start_visual", pounce.startVisual());
                named.put("full_visual", pounce.fullVisual());
                named.put("launch_visual", pounce.launchVisual());
                named.put("land_visual", pounce.landVisual());
                named.forEach((key, id) -> {
                    if (id != null && visuals.find(id).isEmpty()) {
                        problems.add(ownerLabel + " names pounce " + key + " '" + id + "', which no visual defines");
                    }
                });
            }
            // A DECOY (update 7's Levitate, O10): its two optional visuals, presented at the cast and where the body stood.
            case CastSpec.Decoy decoy -> {
                java.util.Map<String, String> named = new java.util.LinkedHashMap<>();
                named.put("cast_visual", decoy.castVisual());
                named.put("end_visual", decoy.endVisual());
                named.forEach((key, id) -> {
                    if (id != null && visuals.find(id).isEmpty()) {
                        problems.add(ownerLabel + " names decoy " + key + " '" + id + "', which no visual defines");
                    }
                });
            }
            // A CONSUMED BURST (Harvester, U3): its visual is presented once at the cast (a sound belongs there), and its
            // element is a damage effect's element, checked through the damage effect's own arm rather than a copy.
            case CastSpec.ConsumedBurst burst -> {
                if (burst.visual() != null && visuals.find(burst.visual()).isEmpty()) {
                    problems.add(ownerLabel + " names consumed burst visual '" + burst.visual()
                            + "', which no visual defines");
                }
                checkEffect(new EffectSpec.Damage(1, burst.element()), ownerLabel + " consumed burst", problems);
            }
            // A DEVOUR (Hunger, U4): the consumed burst's two checks, for the same reasons.
            case CastSpec.Devour devour -> {
                if (devour.visual() != null && visuals.find(devour.visual()).isEmpty()) {
                    problems.add(ownerLabel + " names devour visual '" + devour.visual() + "', which no visual defines");
                }
                checkEffect(new EffectSpec.Damage(1, devour.element()), ownerLabel + " devour", problems);
            }
            // A cone's front (2026-11-22, the Living Lantern): the id must name a visual, and that visual may hold no
            // sound. The ray beam's rule, with its own reason: the ray arm's message names chunk-column segments, which
            // is not why a front may not carry a sound.
            // PULSES (Smolder, Z7, 2026-11-27): the ring's id names a visual with no sound (drawn at every point of the ring
            // on every tick, the cone front's reason), and the pulse's id names a visual (presented once per pulse, so a
            // sound belongs there).
            case CastSpec.Pulses pulses -> {
                if (pulses.ring() != null) {
                    VisualDefinition ring = visuals.find(pulses.ring()).orElse(null);
                    if (ring == null) {
                        problems.add(ownerLabel + " names pulses ring visual '" + pulses.ring()
                                + "', which no visual defines");
                    } else if (ring.steps().stream().anyMatch(s -> s instanceof VisualSpec.Sound)) {
                        problems.add(ownerLabel + " names pulses ring visual '" + pulses.ring()
                                + "', which contains a sound step. A ring is drawn at every point round it on every tick"
                                + " of its travel, so the sound would play that many times a tick. Put the sound in the"
                                + " pulse visual instead");
                    }
                }
                // THE SPIRAL (M2, 2026-11-28): drawn at every point of every arm on every tick of the travel, so the
                // ring's rule, for the ring's reason.
                if (pulses.spiral() != null) {
                    String id = pulses.spiral().visual();
                    VisualDefinition spiral = visuals.find(id).orElse(null);
                    if (spiral == null) {
                        problems.add(ownerLabel + " names pulses spiral visual '" + id + "', which no visual defines");
                    } else if (spiral.steps().stream().anyMatch(s -> s instanceof VisualSpec.Sound)) {
                        problems.add(ownerLabel + " names pulses spiral visual '" + id + "', which contains a sound"
                                + " step. A spiral is drawn at every point of every arm on every tick of its travel, so the"
                                + " sound would play that many times a tick. Put the sound in the pulse visual instead");
                    }
                }
                if (pulses.pulse() != null && visuals.find(pulses.pulse()).isEmpty()) {
                    problems.add(ownerLabel + " names pulses pulse visual '" + pulses.pulse()
                            + "', which no visual defines");
                }
            }
            case CastSpec.Cone cone -> {
                if (cone.front() == null) return;
                VisualDefinition front = visuals.find(cone.front()).orElse(null);
                if (front == null) {
                    problems.add(ownerLabel + " names cone front visual '" + cone.front()
                            + "', which no visual defines");
                    return;
                }
                if (front.steps().stream().anyMatch(s -> s instanceof VisualSpec.Sound)) {
                    problems.add(ownerLabel + " names cone front visual '" + cone.front()
                            + "', which contains a sound step. A front is drawn at "
                            + (1 + io.github.butterflysmp.rpg.core.combat.ConeShell.FRONT_RING_POINTS)
                            + " points on every tick of its travel, so the sound would play that many times a tick."
                            + " Put the sound in on_cast or on_hit instead");
                }
            }
        }
    }

    private void checkEffect(EffectSpec effect, String ownerLabel, List<String> problems) {
        switch (effect) {
            case EffectSpec.Visual visual -> {
                if (visuals.find(visual.visualId()).isEmpty()) {
                    problems.add(ownerLabel + " names visual_id '"
                            + visual.visualId() + "', which no visual defines");
                }
            }
            case EffectSpec.Status status -> {
                if (statuses.find(status.statusId()).isEmpty()) {
                    problems.add(ownerLabel + " names status_id '"
                            + status.statusId() + "', which no status defines");
                }
            }
            case EffectSpec.Area area -> {
                for (EffectSpec.Targeted nested : area.effects()) {
                    checkEffect(nested, ownerLabel, problems);
                }
            }
            // Update 6 (2026-12-20): the Ember Step trail names a visual, checked as an implosion's is, and nests damage.
            case EffectSpec.Purify purify -> {
                if (purify.visual() != null && visuals.find(purify.visual()).isEmpty()) {
                    problems.add(ownerLabel + " names purify visual '" + purify.visual() + "', which no visual defines");
                }
            }
            case EffectSpec.Trail trail -> {
                if (trail.visual() != null && visuals.find(trail.visual()).isEmpty()) {
                    problems.add(ownerLabel + " names trail visual '" + trail.visual() + "', which no visual defines");
                }
                for (EffectSpec.Targeted nested : trail.effects()) {
                    checkEffect(nested, ownerLabel, problems);
                }
            }
            case EffectSpec.Burst burst -> {
                for (EffectSpec.Targeted nested : burst.effects()) {
                    checkEffect(nested, ownerLabel, problems);
                }
            }
            case EffectSpec.ThrowEmbers embers -> {
                if (embers.visual() != null && visuals.find(embers.visual()).isEmpty()) {
                    problems.add(ownerLabel + " names throw_embers visual '"
                            + embers.visual() + "', which no visual defines");
                }
                if (embers.trail() != null && visuals.find(embers.trail()).isEmpty()) {
                    problems.add(ownerLabel + " names throw_embers trail visual '"
                            + embers.trail() + "', which no visual defines");
                }
                checkEffect(embers.burst(), ownerLabel, problems);
            }
            case EffectSpec.Implosion implosion -> {
                if (implosion.visual() != null && visuals.find(implosion.visual()).isEmpty()) {
                    problems.add(ownerLabel + " names implosion visual '"
                            + implosion.visual() + "', which no visual defines");
                }
                if (implosion.damage() != null) checkEffect(implosion.damage(), ownerLabel, problems);
            }
            case EffectSpec.Damage damage -> checkElement(damage.element(), ownerLabel, problems);
            case EffectSpec.RecordedDamage recorded -> checkElement(recorded.element(), ownerLabel, problems);   // Time Bomb
            case EffectSpec.WeaponDamage weaponDamage -> checkElement(weaponDamage.element(), ownerLabel, problems);
            case EffectSpec.Heal ignored -> { }
            case EffectSpec.Knockback ignored -> { }
            case EffectSpec.AmmoImpact ignored -> { }   // S6: never authored, so content cannot carry one to check
            // R1 (2026-12-18): the Whisper of the Void's pull names a visual, checked as an implosion's is.
            case EffectSpec.ShotPull pull -> {
                if (pull.visual() != null && visuals.find(pull.visual()).isEmpty()) {
                    problems.add(ownerLabel + " names void_pull visual '" + pull.visual() + "', which no visual defines");
                }
            }
        }
    }
}
