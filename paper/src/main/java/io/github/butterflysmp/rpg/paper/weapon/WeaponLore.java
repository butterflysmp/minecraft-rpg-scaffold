package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastTunes;
import io.github.butterflysmp.rpg.core.weapon.BehaviourBlocks;
import io.github.butterflysmp.rpg.core.weapon.DescriptionTokens;
import io.github.butterflysmp.rpg.core.weapon.GrantedTriggers;
import io.github.butterflysmp.rpg.core.weapon.ItemEnchantTerms;
import io.github.butterflysmp.rpg.core.weapon.GearLoreLines;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.ability.BasicMelee;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.weapon.QuiverState;
import io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines;
import io.github.butterflysmp.rpg.paper.content.ElementDefinition;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.ArrayList;
import java.util.OptionalInt;
import java.util.List;
import java.util.Locale;

/**
 * The colour/layout half of the weapon tooltip: wraps the plain strings/numbers from
 * {@link WeaponLoreLines} (core) in Adventure Components, plus the class label {@link WeaponClassLabel}
 * owns. Pure Adventure, no Bukkit / no ItemStack -- mirrors {@code NameplateText} -- so the string
 * logic stays reddening-tested in core and only the look-at-it layout is boot-witnessed.
 *
 * <b>Every number here is a function of the DEFINITION and the ITEM'S OWN STORED STATE, and never of
 * whoever is holding it.</b> This is the POINTER; the account -- what the invariant used to be, why
 * slice 12c retired it, and what the weaker form protects -- is {@link WeaponLoreLines}' class
 * javadoc. <b>It said "STATIC content ... mint-time only and cannot drift" until 2026-09-21</b>, and
 * that was surrendered on purpose rather than falsified by accident.
 * Layout top to bottom (the seat's O1, 2026-12-12, BEN's order; {@link Tooltip} assembles it and places every blank):
 * the HEAD (gear score, element, and the enchant names {@code WeaponItems} adds), the STATS (magazine, then the
 * basic-attack stat lines), one ABILITY BLOCK per remaining trigger (name+input, authored description, class-labelled
 * damage, cadence), the weapon-level flavour, and the "<Rarity> <Class> Weapon" footer.
 *
 * A basic attack is a stat, not an ability, so it renders as two stat lines rather than a section
 * with a name and prose. The split is by {@link DamagePayload.DamageSource} -- an effect that
 * READS the attack-damage stat is a basic attack; one carrying its own literal is an ability --
 * never by the input name.
 *
 * <p><b>EVERY DAMAGE LINE IS LABELLED BY THE WEAPON'S CLASS ({@link WeaponClassLabel#damageLabel}): OVERTURNED BY BEN,
 * 2026-11-26</b> (TT19: <i>"I want the damage type in the tool tip to match the class not the element. Ie Ranged
 * Damage, Magic Damage, Melee Damage etc"</i>). The superseded rule, kept as the record: <i>"the class label ("Melee
 * Damage") goes only on the stat-reading line a "+N Melee Damage" modifier could actually reach, and ability payloads are
 * labelled by their element ("Fire Damage")."</i> Its reason (a class label promised a modifier that cannot reach a
 * literal payload) was overruled on what the label is FOR, not refuted. No shipped ability's damage element differs
 * from its weapon's element (READ 2026-11-26), so the element line at the top still names every hit's element.
 *
 * Two colour axes, owned by two different places on purpose: the ELEMENT line wears the element's
 * own colour from its content file (open axis -> content owns it), and the footer wears the rarity
 * tier's colour from {@link RarityColors} (closed enum -> code owns it). The element line used to
 * be rarity-coloured, which meant a weapon's element never showed its own identity.
 */
public final class WeaponLore {

    private WeaponLore() {}

    /**
     * The tooltip for a weapon with no per-item state to show -- every caller that has a definition
     * but no item. Renders a quiver weapon's magazine as {@code --/N}, which is the honest answer
     * when there is no item to read a count from.
     */
    public static List<Component> build(WeaponDefinition weapon, ElementRegistry elements) {
        return build(weapon, elements, OptionalInt.empty(), OptionalInt.empty(), OptionalInt.empty());
    }

    /**
     * The tooltip, with the item's own magazine count.
     *
     * <p><b>{@code loaded} is the first per-ITEM value this builder has ever taken</b>, and it is the
     * reason the signature widened. Every other line here is a function of the definition, so two
     * copies of a weapon render identically forever; a quiver's count differs between two stacks of
     * the same weapon and changes as one is fired.
     *
     * <p>It arrives as an {@link OptionalInt} rather than an {@code int} for the reason that runs
     * through this whole feature: <b>absence is not emptiness.</b> An unstamped item renders
     * {@code --/N}, not {@code 0/N}, so a mint path that forgot to stamp looks wrong on the tooltip
     * instead of looking like a spent magazine.
     */
    public static List<Component> build(WeaponDefinition weapon, ElementRegistry elements,
                                        OptionalInt loaded, OptionalInt stampedCapacity,
                                        OptionalInt score) {
        return build(weapon, elements, loaded, stampedCapacity, score, List.of());
    }

    /**
     * The same, with the triggers the item's ACTIVE enchants GRANT it (Lapis Crystal's D1, 2026-11-23, B5): rendered
     * after the weapon's own, as any ability block is, and only while active ({@code GrantedTriggers.granted}).
     */
    public static List<Component> build(WeaponDefinition weapon, ElementRegistry elements,
                                        OptionalInt loaded, OptionalInt stampedCapacity,
                                        OptionalInt score, List<TriggerBinding> granted) {
        return build(weapon, elements, loaded, stampedCapacity, score, ItemEnchantTerms.NONE, granted);
    }

    /**
     * THE TOOLTIP OF THE EFFECTIVE ITEM (true tooltips, the seat's T1, 2026-11-26; Ben: "the stats reflect exactly what
     * you're getting"): the definition, this stack's score, and this stack's ACTIVE enchants ({@code terms}). Every number
     * comes from the resolver the engine uses for it: the cast from {@code CastTunes.tune}, a behaviour's lines from
     * {@code BehaviourBlocks} (over {@code BehaviourCasts}), a damage figure through {@link ItemEnchantTerms#itemDamage}
     * ({@code HitDamage.hitBase} with no player term), crit through {@link ItemEnchantTerms#critChance}. The granted
     * triggers are the terms' own ({@code GrantedTriggers.granted}). {@code ItemEnchantTerms.NONE} is the pre-slice
     * rendering exactly, which is why {@code golden-lore.txt}'s definitions-only section does not move.
     */
    public static List<Component> build(WeaponDefinition weapon, ElementRegistry elements,
                                        OptionalInt loaded, OptionalInt stampedCapacity,
                                        OptionalInt score, ItemEnchantTerms terms) {
        return build(weapon, elements, loaded, stampedCapacity, score, terms, List.of());
    }

    private static List<Component> build(WeaponDefinition weapon, ElementRegistry elements,
                                         OptionalInt loaded, OptionalInt stampedCapacity,
                                         OptionalInt score, ItemEnchantTerms terms, List<TriggerBinding> extraGranted) {
        return blocks(weapon, elements, loaded, stampedCapacity, score, terms, extraGranted).lines();
    }

    /**
     * THE WEAPON'S BLOCKS, for the one assembler ({@link Tooltip}; the seat's O1 and O2, 2026-12-12). {@code WeaponItems}
     * adds the enchant names to the HEAD ({@link Tooltip#withEnchants}); every {@code build} above is this with none.
     */
    public static Tooltip blocks(WeaponDefinition weapon, ElementRegistry elements,
                                 OptionalInt loaded, OptionalInt stampedCapacity,
                                 OptionalInt score, ItemEnchantTerms terms) {
        return blocks(weapon, elements, loaded, stampedCapacity, score, terms, List.of());
    }

    private static Tooltip blocks(WeaponDefinition weapon, ElementRegistry elements,
                                  OptionalInt loaded, OptionalInt stampedCapacity,
                                  OptionalInt score, ItemEnchantTerms terms, List<TriggerBinding> extraGranted) {
        List<Component> head = new ArrayList<>();
        List<Component> stats = new ArrayList<>();
        List<List<Component>> abilities = new ArrayList<>();
        List<TriggerBinding> granted = new ArrayList<>(GrantedTriggers.granted(weapon, terms.behaviours()));
        granted.addAll(extraGranted);

        // *** THE COMPOSED DOOR, ASKED ONCE AND USED THREE TIMES: the score line, the class-damage
        // number and the element-damage number. *** A weapon that declares itself unscored must
        // render its AUTHORED damage and NO score line -- and neither falls out of scaledDamage,
        // which is honest arithmetic on whatever score it is handed.
        //
        // IT CANNOT BE `orAbsent` ALONE, AND THAT IS THE WHOLE POINT. Slice 12 shipped "absent key
        // means 100", so orAbsent collapses "declared unscored" with "carries no stamp" -- and the
        // exclusion lives on exactly that difference. A volley_stone (deleted 2026-11) minted since slice 12 carries
        // a REAL score in its PDC; scaledDamage(4, 400) is 16, and the stone deals 4.
        //
        // Same door the stamp and the average ask (GearScore.carriesScore), so a weapon cannot come
        // to render as one thing and behave as the other. scoreable() is package-private in core on
        // purpose, so this is the only question paper is able to ask.
        boolean scored = GearScore.carriesScore(GearItems.gearClassOf(weapon), weapon.unscored());

        // THE GEAR SCORE, THEN THE ELEMENT -- BEN, 2026-12-12 ("13. Rework the ordering of item lore: Name, GS, Element,
        // Enchant 1, ..."), and his yes to the seat's MOCK-UP 3. The score is absent on an unstamped item, a
        // definitions-only rendering and an unscored weapon, as below; the element line is always present, in the
        // ELEMENT's own colour -- not the rarity's.
        head.addAll(GearLore.scoreLines(scored ? score : OptionalInt.empty()));
        head.add(elementLine(weapon.element(), elements));

        // THE RECORD BELOW IS KEPT AS IT WAS WRITTEN, and it is now itself overturned: the score sat BELOW the element from
        // 2026-09-21 until 2026-12-12, when Ben's own order put it back above. That is a new ruling by Ben, not a
        // re-derivation from power-vs-identity, which is what the record warns against.
        //
        // THE GEAR SCORE, BELOW THE ELEMENT -- Ben's ruling, 2026-09-21.
        //
        // THE REASONING THAT WAS OVERTURNED, KEPT RATHER THAN DELETED BECAUSE A CALL WAS MADE HERE
        // AND A NEUTRAL COMMENT WOULD READ AS THOUGH THE ORDER HAD ALWAYS BEEN THIS WAY: the line
        // sat ABOVE EVERYTHING, on the argument that the score is the item POWER rating -- the
        // number a player compares two drops of the same weapon by -- so it outranked the element,
        // which is identity rather than power. That argument still describes what the score IS. It
        // was overruled on where the line BELONGS, not refuted. DO NOT RE-DERIVE THE OLD ORDER
        // FROM IT: reasoning from power-vs-identity reaches the pre-12d layout every time, which is
        // exactly why the argument is recorded here instead of being left to be rediscovered.
        //
        // Absent on an unstamped item and on every definitions-only rendering; see
        // GearLore.scoreLines for why it must not print 100 there.
        //
        // AND ABSENT ON AN UNSCORED WEAPON EVEN WHEN THE PDC HOLDS ONE. The label promises a
        // contribution to the wearer's average, and candidateScore refuses this item there, so
        // printing the number would advertise something the item does not do.

        // THE MAGAZINE, FIRST IN THE STATS BLOCK since 2026-12-12 (the seat's O1: "the Magazine or quiver line FIRST, then
        // damage"); the HEAD now holds the score, the element and the enchant names. Until then: above the stat/ability blocks -- directly under the GEAR SCORE when one
        // prints, and under the ELEMENT when it does not, because that line is conditional. (It read
        // "directly under the element" until 12d moved the score between them.) It is the
        // weapon's most volatile number and the one a player checks mid-fight, so it goes where the
        // eye lands first rather than below prose. Empty string for a weapon with no quiver, which
        // is every weapon but quiver_stone (deleted 2026-11) (the fixture) and boltor (the first shipped one).
        //
        // NOTE THE BOLTOR IS THE FIRST WEAPON TO REACH THIS LINE **AND** THE STAT BLOCK BELOW. Its
        // shot is a weapon_damage basic attack, so it renders a quiver line AND a "Ranged Damage" /
        // "Attack Speed" pair; quiver_stone (deleted 2026-11) carries a literal damage payload and renders an ability
        // block instead. The quiver line is keyed on CAPACITY alone and sits above the trigger loop,
        // so the two are independent by construction rather than by luck -- but this is the first
        // weapon on which that independence is exercised at all.
        // THE DENOMINATOR IS THE STAMP, NOT THE DEFINITION -- resolved through QuiverState.capacityOf
        // so the tooltip and the refusal logic read the SAME number. A tooltip on the stamp while the
        // refusal resolved the holder live would lie by a new mechanism. With no item (a
        // definitions-only renderer, a browser icon) the stamp is absent and capacityOf returns the
        // authored value, which is why golden-lore.txt is byte-identical across this change.
        // Q10, Q11 (2026-12-07): ONLY A WEAPON WITH ROUNDS ON ITS OWN ITEM HAS A STORE LINE. A bow has none (its arrows are the
        // player's), and an old bow's stamped count and capacity, if it still carries them, are never read: this line used to
        // draw them as "Quiver: n/8".
        String quiver = !weapon.roundStore().onItem() ? "" : WeaponLoreLines.quiverLine(weapon.storeName(),
                loaded, QuiverState.capacityOf(stampedCapacity, weapon.quiverSize()));
        if (!quiver.isEmpty()) {
            stats.add(GearLore.plain(quiver, NamedTextColor.GRAY));
        }

        // A basic attack is a STAT, not an ability: it gets two stat lines directly under the
        // element, with no name, no prose and no cadence. Everything else is an ability block.
        // The split is by DamagePayload, never by input name -- and it is the SAME call the cooldown
        // scaler makes, so a weapon cannot render as one thing and behave as the other.
        boolean statBlockPlaced = false;
        List<TriggerBinding> triggers = new ArrayList<>(weapon.triggers());
        triggers.addAll(granted);
        // T1: the weapon's own abilities AS A PRESS FIRES THEM, every active cast tune applied (CastTunes.tune, the one
        // seam CastExecutor calls at commit). A granted orb reads its beam from these.
        List<AbilityDefinition> ownTuned = new ArrayList<>();
        for (TriggerBinding own : weapon.triggers()) ownTuned.add(CastTunes.tune(own.ability(), terms.behaviours()));
        for (TriggerBinding binding : triggers) {
            AbilityDefinition ability = CastTunes.tune(binding.ability(), terms.behaviours());
            // B6 (2026-12-12): a weapon_damage hit starts from attack_damage PLUS this item's base_damage enchants
            // (terms.weaponBase), the base the stat scales, so the Ranged Damage line shows the raised number.
            var damage = WeaponLoreLines.triggerDamage(ability.onHit(), terms.weaponBase(weapon.attackDamage()));
            // FR5 (2026-12-08): a jump attack has a basic attack's payload but is an ABILITY (a name, prose and a cost), so
            // it renders as an ability block, never as the stat block and never skipped.
            // 2026-12-12: the ONE rule (TriggerNames) the weapon's cooldown line asks too, so a trigger shown by name here is
            // exactly a trigger whose cooldown shows (the cooldown-lines brief, L3 and L4).
            boolean isBasicAttack = !io.github.butterflysmp.rpg.core.weapon.TriggerNames.named(binding.input(), ability.onHit());

            // Only the FIRST basic attack becomes the stat block; a second weapon_damage trigger
            // would have nowhere to go, and no shipped weapon declares one.
            //
            // damage.isPresent() is implied by isBasicAttack (the source comes OFF that damage), and
            // is asked anyway rather than orElseThrow: the two are computed separately, and a
            // cosmetic tooltip must never be what crashes a /rpg give if that ever stops holding.
            if (isBasicAttack && !statBlockPlaced && damage.isPresent()) {
                statBlockPlaced = true;
                // The stat block: no blank of its own (the seat's O2, 2026-12-12); the assembler places one.
                stats.add(GearLore.plain(WeaponClassLabel.damageLabel(weapon.weaponClass()), NamedTextColor.GRAY)
                        .append(GearLore.plain(damageNumber(damage.get().amount(), scored, score, terms),
                                NamedTextColor.RED)));

                // Which number paces THIS basic attack? A vanilla-driven melee hit is paced by the
                // authored attack_speed written onto the wielder's vanilla attribute; a ranged one
                // is still paced by its trigger's cooldown through CooldownTracker. Branching on
                // BasicMelee -- the same predicate that routes the hit itself -- is what keeps the
                // displayed cadence and the real one from diverging for either kind.
                String speed = BasicMelee.isVanillaDriven(ability)
                        ? WeaponLoreLines.meleeAttackSpeedLabel(weapon.attackSpeed())
                        : WeaponLoreLines.rangedAttackSpeedLabel(ability.cooldownTicks());
                // N3 (Ben, 2026-12-05: "3. Draw time yes"): a drawn bow's cadence is its draw, so its line is the draw time,
                // where the short bows' Attack Speed stood. Label and place SEAT PLACEHOLDER 2026-12-05, OPEN FOR BEN.
                String draw = WeaponLoreLines.drawTimeLabel(weapon.drawTicks());
                // Ben, 2026-12-06: the Slingshot reads "Attack Speed: 0.6", its wind-up in seconds, by its own rule
                // (WeaponLoreLines.slingshotAttackSpeedLabel's javadoc: the same label means a rate on other weapons).
                String wind = WeaponLoreLines.slingshotAttackSpeedLabel(weapon.storeType(), weapon.windTicks());
                if (!wind.isBlank()) {
                    stats.add(GearLore.plain("Attack Speed: ", NamedTextColor.GRAY)
                            .append(GearLore.plain(wind, NamedTextColor.RED)));
                } else if (!draw.isBlank()) {
                    stats.add(GearLore.plain("Draw Time: ", NamedTextColor.GRAY)
                            .append(GearLore.plain(draw, NamedTextColor.RED)));
                } else if (!speed.isBlank()) {
                    stats.add(GearLore.plain("Attack Speed: ", NamedTextColor.GRAY)
                            .append(GearLore.plain(speed, NamedTextColor.RED)));
                }
                // K2 (2026-11-25): the crit chance this weapon grants while held, FLAT (never scaled by the score), under
                // its speed. SEAT PLACEHOLDER 2026-11-25 wording, open for Ben. No line for a weapon that grants none.
                // TRUE TOOLTIPS (T5): plus this item's own crit enchants (Sharpened Glass), as the stat sums them.
                String crit = WeaponLoreLines.critChanceLabel(terms.critChance(weapon));
                if (!crit.isBlank()) {
                    stats.add(GearLore.plain("Crit Chance: ", NamedTextColor.GRAY)
                            .append(GearLore.plain(crit, NamedTextColor.RED)));
                }
                // S7 (2026-11-28): the soul harvesting this weapon grants while held, FLAT, under its speed (and crit), in
                // the souls colour: "+1 Soul Harvesting". SEAT PLACEHOLDER 2026-11-28 wording. No line for one granting none.
                String souls = WeaponLoreLines.soulHarvestingLine(weapon.soulHarvesting());
                if (!souls.isBlank()) {
                    stats.add(GearLore.plain(souls, io.github.butterflysmp.rpg.paper.hud.StatsBarText.SOULS_COLOR));
                }
                continue;
            }
            if (isBasicAttack) continue;

            // An ability block: gold name + input, authored prose, the class-labelled damage number, and the cadence.
            // ONE BLOCK EACH, handed to the assembler, which places one blank between two (O1, O2, 2026-12-12).
            List<Component> block = new ArrayList<>();
            abilities.add(block);

            // Ability name (gold) with the click that fires it (yellow), e.g. "Fireball Right-Click". ONE space (BEN,
            // 2026-12-12: "Potential Double space between ability names and the cast key"); it was two until then.
            block.add(GearLore.plain(ability.displayName(), NamedTextColor.GOLD)
                    .append(GearLore.plain(" " + WeaponLoreLines.inputLabel(binding.input()), NamedTextColor.YELLOW)));

            // T7: a behaviour enchant that changes this ability rewrites its prose and its damage lines, from the same
            // resolvers the press uses; none, and the ability renders as authored (its cast already tuned above).
            var rewrite = BehaviourBlocks.rewrite(weapon, ability, terms, ownTuned);
            List<String> prose = rewrite.map(BehaviourBlocks.Block::description).orElse(ability.description());
            // D1: tokens filled from the EFFECTIVE cast, so "loose {shots_word}" reads "six" under Echo Beam III.
            for (String line : DescriptionTokens.fill(prose, ability.cast())) {
                block.add(GearLore.plain(line, NamedTextColor.GRAY));
            }

            if (rewrite.isPresent()) {
                for (BehaviourBlocks.DamageRow row : rewrite.get().rows()) {
                    String count = row.count().isPresent() ? " x " + row.count().getAsInt() : "";
                    block.add(GearLore.plain(WeaponClassLabel.damageLabel(weapon.weaponClass()), NamedTextColor.GRAY)
                            .append(GearLore.plain(damageNumber(row.authored(), scored, score, terms) + count,
                                    NamedTextColor.RED)));
                }
            } else if (damage.isPresent()) {
                // CLASS-labelled since 2026-11-26 (Ben), as every damage line: WeaponClassLabel.damageLabel.
                DamagePayload.TriggerDamage d = damage.get();
                // "x N" ONLY WHEN ONE PRESS DELIVERS N PAYLOADS SEQUENTIALLY. The criterion, its
                // interruption caveat and the reason a fan is excluded all live in
                // WeaponLoreLines.deliveredShots -- this is the pointer, that is the account.
                //
                // THE NUMBER STAYS PER-SHOT and the count is rendered beside it rather than folded
                // in. A single figure of 162 would be true of the volley and false of every shot,
                // and a player comparing two weapons needs the per-hit number to compare AT ALL.
                OptionalInt shots = WeaponLoreLines.deliveredShots(ability.cast());
                String shotsLabel = shots.isPresent() ? " x " + shots.getAsInt() : "";
                block.add(GearLore.plain(WeaponClassLabel.damageLabel(weapon.weaponClass()), NamedTextColor.GRAY)
                        .append(GearLore.plain(damageNumber(d.amount(), scored, score, terms) + shotsLabel,
                                NamedTextColor.RED)));
            }

            String cadence = WeaponLoreLines.cadenceLine(ability.cooldownTicks(), ability.cost());
            if (!cadence.isBlank()) {
                block.add(GearLore.plain(cadence, NamedTextColor.DARK_GRAY));
            }
        }

        // THE SUMMONER LORE PIECE (2026-12-21; Ben: "Stat lines at the top (Recommended)" and "Name them as abilities"):
        // a weapon whose cast names a summon shows that summon's numbers as stat lines, gray label and red value as the
        // damage line above, worked out by the cast itself (SummonLoreLines) for the score the cast is handed: the item's
        // own (WeaponFire, GearScoreItems.heldScore: BASELINE for a declared-unscored weapon, else the stamp or ABSENT),
        // and the summoner enchants this item's terms carry (Empower, Thick Skin: SummonEnchantItems.atCast, the cast's read).
        // Then one ability block per riding ability, after every trigger's, with the summon's numbers for it.
        if (weapon.summon().isPresent()) {
            var summon = weapon.summon().get();
            int castScore = scored ? GearScore.orAbsent(score) : GearScore.BASELINE;
            for (io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.Row row
                    : io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.stats(summon, castScore, terms.summon())) {
                stats.add(GearLore.plain(row.label(), NamedTextColor.GRAY)
                        .append(GearLore.plain(row.value(), NamedTextColor.RED)));
            }
            for (io.github.butterflysmp.rpg.core.weapon.RidingBlock riding : weapon.riding()) {
                // W7 (2026-12-22): the fireball's block only with this item's Fireball enchant ACTIVE (SummonLoreLines.shows).
                if (!io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.shows(riding.ability(), terms.summon())) continue;
                List<Component> block = new ArrayList<>();
                abilities.add(block);
                block.add(GearLore.plain(riding.name(), NamedTextColor.GOLD)
                        .append(GearLore.plain(" " + riding.ability().inputLabel(), NamedTextColor.YELLOW)));
                for (String line : riding.description()) block.add(GearLore.plain(line, NamedTextColor.GRAY));
                io.github.butterflysmp.rpg.core.weapon.SummonLoreLines
                        .ridingDamage(riding.ability(), summon, castScore, terms.summon())
                        .ifPresent(d -> block.add(GearLore.plain(WeaponClassLabel.damageLabel(weapon.weaponClass()),
                                NamedTextColor.GRAY).append(GearLore.plain(d, NamedTextColor.RED))));
                String ridingCadence = io.github.butterflysmp.rpg.core.weapon.SummonLoreLines
                        .ridingCadence(riding.ability(), summon);
                if (!ridingCadence.isBlank()) block.add(GearLore.plain(ridingCadence, NamedTextColor.DARK_GRAY));
            }
        }

        // Authored weapon-level flavour, italic + gray, the FLAIR block. Coexists with the per-ability descriptions.
        // Rarity + class footer at the very bottom, coloured by tier: "Rare Magic Weapon".
        return new Tooltip(head, stats, abilities, List.of(), GearLore.flavorLines(weapon), List.of(GearLore.footerLine(weapon)));
    }

    /**
     * The element's own name, in the element's own colour, taken from its content file --
     * {@code content/elements/fire.yml} declares {@code display_name: "<red>Fire</red>"}, and that
     * MiniMessage IS the mapping. There is deliberately no ElementColors switch mirroring
     * {@link RarityColors}: rarity is a CLOSED enum, so a colour per tier belongs in code where a
     * new tier is a compile error; element is an OPEN, content-driven string, so a switch would
     * have to be edited for every new element yml and would silently mis-colour until it was.
     * Content is data (CLAUDE.md invariant 2) -- ask the registry.
     *
     * Fails soft on a miss: ContentValidator already rejects a weapon naming a dangling element at
     * boot, so this cannot happen in production, but a cosmetic line must never crash a give.
     */
    private static Component elementLine(String elementId, ElementRegistry elements) {
        ElementDefinition element = elements.find(elementId).orElse(null);
        if (element == null) {
            return GearLore.plain(GearLore.titleCase(elementId), NamedTextColor.GRAY);
        }
        return MiniMessage.miniMessage().deserialize(element.displayName())
                // Lore renders italic by default; every other line here opts out, so this must too.
                .decoration(TextDecoration.ITALIC, false);
    }

    /** A stat number with the trailing ".0" dropped: 8.0 -> "8", 7.5 -> "7.5". */
    private static String number(double n) {
        return GearLoreLines.trimNumber(n);
    }

    /**
     * The damage figure a player should SEE: the authored number scaled by this item's own score,
     * or the authored number untouched on a weapon that declares itself unscored.
     *
     * <h2>*** THE POINT OF THE WHOLE SLICE: THIS MUST EQUAL WHAT THE SYSTEM PRODUCES ***</h2>
     *
     * Both runtime arms scale by the same factor from the same source -- {@code WeaponAttackItems}
     * folds it into the ATTACK_DAMAGE stat for a basic hit, {@code EffectApplier} applies it to the
     * literal amount at cast -- so rendering the authored figure showed one number while the weapon
     * dealt another, from the day slice 12 merged.
     *
     * <p><b>It cannot double-scale, and that was MEASURED rather than assumed.</b> The lore reads
     * {@code WeaponDefinition.attackDamage()} / {@code EffectSpec.Damage.amount()} -- the raw
     * authored fields -- and each runtime arm multiplies a fresh local copy. There is no shared
     * mutated value, so this multiplication is the first one applied to what the tooltip shows.
     *
     * <h2>NO ROUNDING, DELIBERATELY</h2>
     *
     * {@code scaledDamage(19, 175)} is {@code 33.25} and {@code 33.25} is what the attribute
     * carries. <b>Rounding here would reintroduce the exact dishonesty this slice removes</b>, one
     * decimal place smaller. {@code trimNumber} drops a trailing {@code .0} and keeps a real
     * fraction, which is the honest rendering of both cases.
     *
     * <p><b>{@code orAbsent} is correct HERE and would be wrong as the only question.</b> An
     * unstamped item and a definitions-only rendering both resolve to the baseline, so the authored
     * number renders unchanged -- which is why {@code golden-lore.txt}'s damage figures do not move.
     * The exclusion is asked separately, by the caller, for the reason its comment gives.
     */
    private static double shown(double authored, boolean scored, OptionalInt score) {
        return scored ? GearScore.scaledDamage(authored, GearScore.orAbsent(score)) : authored;
    }

    /**
     * TRUE TOOLTIPS (T1, T4): the figure a damage line prints, the ITEM'S TERM of the hit: {@link #shown} (the authored or
     * tuned amount, scaled by this stack's score), then this item's own damage enchants ({@code HitDamage.hitBase} with no
     * player bonus). "Just the true number" (Ben): one figure, the line's own format and colour, rounded only to two
     * decimals ({@code WeaponLoreLines.damageNumber}).
     */
    private static String damageNumber(double authored, boolean scored, OptionalInt score, ItemEnchantTerms terms) {
        return WeaponLoreLines.damageNumber(terms.itemDamage(shown(authored, scored, score)));
    }

    /**
     * The tooltip with a magazine but no gear score -- a rendering driven by a DEFINITION plus a
     * stamped count, with no stack to read a score off.
     *
     * <p>Kept as its own overload for the reason {@code ArmorLore} states: the empty belongs in one
     * place rather than at every definitions-only call site, and an empty inside
     * {@code WeaponItems.applyLore} -- which always holds meta -- would be a bug rather than an
     * honest absence. An exact IDENTITY with the pre-gear-score renderer, which is why
     * {@code golden-lore.txt} is byte-identical across this slice.
     */
    public static List<Component> build(WeaponDefinition weapon, ElementRegistry elements,
                                        OptionalInt loaded, OptionalInt stampedCapacity) {
        return build(weapon, elements, loaded, stampedCapacity, OptionalInt.empty());
    }
}
