package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;

import java.util.List;

/**
 * One custom enchant: identity, bounds, and WHICH mechanism it binds to.
 *
 * <b>The behaviour field Pass 1 deferred to Pass 2 is {@link #effect}</b>, and the rule it was
 * deferred to protect is unchanged: content NAMES an effect and bounds it; it never DEFINES one.
 * {@code effect: durability} names {@code core/enchant/Unbreaking.java}; {@code effect: damage}
 * names {@code core/enchant/DamageEnchants.java}. Neither file contains a mechanism, and the
 * {@code durability_skip: 0.25} key the old javadoc warned about is still refused -- an enchant
 * cannot describe HOW it works, only which of the known ways it does.
 *
 * <p><b>Why {@code value_by_level} is data when Unbreaking's curve is Java.</b> The question is
 * not numbers-versus-code, it is how many enchants share one mechanism. Unbreaking is one enchant
 * with one curve, so its curve IS its mechanism. Sharpness, Power and Attunement are three enchants
 * sharing ONE mechanism, differing only in a class gate and three percentages -- a Java class each
 * would be three copies of the same arithmetic, and the fourth would be a recompile, which
 * invariant 2 forbids. So the mechanism is named and its parameters are authored, exactly as
 * {@code max_level} was already an authored bound rather than a mechanism. See {@link EnchantEffect}.
 *
 * <p>The list is explicit ({@code [5, 10, 15]}) rather than a linear scalar so that a future
 * non-linear curve is not blocked by this pass's schema.
 *
 * <p><b>Every rule here THROWS rather than defaulting or clamping.</b> These are content-authored
 * mechanical axes: the loader names the file and skips it, which is a mistake someone can fix. Only
 * {@code EnchantCodec} repairs, because only it reads something a different build may have written.
 * The precedent is {@code WeaponLoader}'s treatment of {@code class} -- required, never defaulted,
 * because a wrong default on a gate is a silent-correctness bug rather than a visible one.
 *
 * <p>Lives in {@code paper/content} beside {@link ElementDefinition} and {@code StatusDefinition},
 * not in core: core reasons about enchant STATE and about the mechanisms, and never needs to know
 * which enchants exist. The durability seam proves it -- it compares an id and never consults a
 * registry.
 *
 * @param gearClass      the GEAR this enchant may sit on, or {@code null} for {@code universal} (no
 *                       gate). Null rather than a fifth enum constant, because "valid everywhere" is
 *                       the absence of a gate rather than a kind of gear.
 *                       <p>
 *                       <b>This was {@code WeaponClass} until Slice 2, and the javadoc here argued
 *                       for keeping it that way:</b> "a parallel enum would need SUMMONER adding in
 *                       two places the day that class lands, and the exhaustive-switch discipline
 *                       that makes such an addition a compile error only works with one enum." The
 *                       first half is true and was accepted. The second half was wrong, and the
 *                       compiler settled it: {@code GearClass.of(WeaponClass)} is itself an
 *                       exhaustive switch with no default arm, so deleting an arm gives <i>"the
 *                       switch expression does not cover all possible input values"</i>. SUMMONER
 *                       lands in two places, one of which the compiler names.
 *                       <p>
 *                       What forced the split is that a shield has no fighting class and never will.
 *                       Adding SHIELD to {@code WeaponClass} would drive it through every exhaustive
 *                       weapon switch -- starting with {@code WeaponClassLabel.of}, which has no
 *                       default arm and no words for it -- to make one enchant gate expressible.
 * @param icon           the Material name this enchant renders as in the enchant table, e.g.
 *                       {@code iron_sword}. Presentational identity, so it is CONTENT rather than an
 *                       id->Material map in Java: the 500th enchant must not need a recompile to have
 *                       a picture. Kept as a String, not a Material, so this record stays free of
 *                       Bukkit and therefore unit-testable; it is resolved at render time exactly as
 *                       {@code WeaponItems.materialOf} resolves a weapon material.
 * @param valueByLevel the VALUE this enchant grants at levels 1..n, or an EMPTY list for a durability
 *                       enchant. Its size is held equal to {@code maxLevel}, which is what makes
 *                       level -> value total. What the value MEANS is the mechanism's business: a
 *                       percent for damage, block and reflect; flat POINTS for defense and max
 *                       health. The curve itself never divides, which is why it is not "percent".
 */
public record EnchantDefinition(String id, String displayName, int maxLevel,
                                EnchantEffect effect, GearClass gearClass,
                                List<Integer> valueByLevel, String icon,
                                io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires,
                                String element, List<String> weapons,
                                io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour,
                                boolean guaranteed,
                                io.github.butterflysmp.rpg.core.weapon.ArmorSlot armorSlot,
                                List<String> abilityDescription,
                                boolean rollable,
                                List<GearClass> gearClasses,
                                List<Integer> bowRefillByLevel) {

    /**
     * WHAT DEFT HANDS GIVES A BOW (u8/e-bow-refill, B4; YAML {@code bow_refill_by_level:}): arrows a second added to the
     * player's quiver's refill, by level. Ben, 2026-12-23: <i>"Deft Hands on a bow: +1/2/3 arrows a second."</i> One enchant,
     * two quantities: {@code value_by_level} is the percent off a crossbow's reload, this is a bow's, and neither is
     * converted from the other. Empty for every other enchant, and refused on one. The loader refuses a {@code reload_time}
     * file without it, since {@code requires: reload} rolls that enchant on bows.
     *
     * <p>At most {@link #MOST_BOW_REFILL}, so the base and the bonus together stay within one arrow a tick
     * ({@code QuiverRefill}).
     */
    public static final int MOST_BOW_REFILL = io.github.butterflysmp.rpg.core.weapon.QuiverRefill.CREDIT_PER_ARROW
            - io.github.butterflysmp.rpg.core.combat.QuiverSize.PLAYER_REFILL_PER_SECOND;

    /** The shape before {@code bow_refill_by_level} (2026-12-23): none. */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             List<String> weapons, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour,
                             boolean guaranteed, io.github.butterflysmp.rpg.core.weapon.ArmorSlot armorSlot,
                             List<String> abilityDescription, boolean rollable, List<GearClass> gearClasses) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, weapons, behaviour,
                guaranteed, armorSlot, abilityDescription, rollable, gearClasses, List.of());
    }

    /**
     * {@code class:} AS A LIST (the seat's brief of 2026-12-20, L1, for Looting): the classes an enchant may roll on when
     * its file names SEVERAL, e.g. {@code class: [melee, ranger, mage, summoner]}; EMPTY for every file that names one class
     * or {@code universal}, which {@link #gearClass} carries as before. Non-empty only with {@code gearClass} null, two or
     * more distinct classes, and an effect in {@link #CLASS_LIST_EFFECTS}. The roll reads it ({@code EnchantRollItems.roster},
     * one entry per class, as B6 made one entry per weapon); {@link #allows} answers for both shapes.
     */
    public static final java.util.Set<EnchantEffect> CLASS_LIST_EFFECTS = java.util.EnumSet.of(EnchantEffect.LOOTING,
            EnchantEffect.SCORCH_BOOST);   // + Mana Burn, 2026-12-22 (Y1): its readers (BehaviourHits.scorchStamp, SummonEnchants.manaBurn) never read the class

    /**
     * EVERY ENCHANT BEFORE 2026-12-20 IS ROLLABLE: the record's shape until then, with {@code rollable} true. {@code
     * rollable} (YAML {@code rollable: false}; Ben, 2026-12-20, of Chronos and Expanded Quiver: <i>"On second thought,
     * remove them from being rolable entirely for now."</i>): false keeps a loaded enchant out of EVERY roll pool, for
     * every gear, while its effect, its name and an item that already carries it keep working.
     * And every enchant before 2026-12-20 names one class or {@code universal}, no class list (Looting's, L1).
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             List<String> weapons, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour,
                             boolean guaranteed, io.github.butterflysmp.rpg.core.weapon.ArmorSlot armorSlot,
                             List<String> abilityDescription) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, weapons, behaviour,
                guaranteed, armorSlot, abilityDescription, true, List.of());
    }

    /**
     * The shape with {@code rollable} and no class list (one class or {@code universal}): the armour line's 15 components,
     * kept for its callers when Looting's class list joined it (2026-12-20).
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             List<String> weapons, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour,
                             boolean guaranteed, io.github.butterflysmp.rpg.core.weapon.ArmorSlot armorSlot,
                             List<String> abilityDescription, boolean rollable) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, weapons, behaviour,
                guaranteed, armorSlot, abilityDescription, rollable, List.of());
    }

    /**
     * May this enchant sit on gear of {@code held}? The class list when the file names one ({@link #gearClasses}), else
     * {@link #gearClass} (null is universal: yes to everything).
     */
    public boolean allows(GearClass held) {
        if (!gearClasses.isEmpty()) return gearClasses.contains(held);
        return gearClass == null || gearClass == held;
    }

    /**
     * THE WEAPONS A WEAPON-SLOT ENCHANT BELONGS TO, AS ONE ID (the seat's B6, 2026-12-12, widened {@code weapon:} from one
     * id to a list): null when it names none, the id when it names one. EVERY SHIPPED ENCHANT BUT HEAVY SHOTS NAMES AT
     * MOST ONE, and every behaviour enchant may name only one (the record refuses more), so the rules and readers written
     * for one weapon read this unchanged. An enchant naming several throws here: a reader that needs all of them reads
     * {@link #weapons()}, and one that asks for "the" weapon of such an enchant has a question with no answer.
     */
    public String weapon() {
        if (weapons.isEmpty()) return null;
        if (weapons.size() == 1) return weapons.get(0);
        throw new IllegalStateException("enchant '" + id + "' names " + weapons.size() + " weapons " + weapons
                + "; read weapons(), not weapon()");
    }

    /** One weapon id, or none (null), as the list the record holds: every caller that names at most one. */
    private static List<String> oneOrNone(String weapon) {
        return weapon == null ? List.of() : java.util.Collections.singletonList(weapon);
    }

    /** {@code weapon:} as an error message writes it: the one id, or the list. Byte-identical to before for one id. */
    private static String named(List<String> weapons) {
        return weapons.size() == 1 ? weapons.get(0) : weapons.toString();
    }

    /** With one weapon or none, and authored ability prose: the loader's shape before B6 (2026-12-12). */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             String weapon, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour,
                             boolean guaranteed, io.github.butterflysmp.rpg.core.weapon.ArmorSlot armorSlot,
                             List<String> abilityDescription) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, oneOrNone(weapon),
                behaviour, guaranteed, armorSlot, abilityDescription);
    }

    /**
     * No authored ability prose: every enchant before 2026-11-26. {@code abilityDescription} (true tooltips, the seat's T7,
     * YAML {@code ability_description:}): the description a BEHAVIOUR enchant shows in place of the ability it changes, on
     * the weapon's own tooltip, while active. Empty keeps the ability's own words. It may carry the D1 tokens.
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             String weapon, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour,
                             boolean guaranteed, io.github.butterflysmp.rpg.core.weapon.ArmorSlot armorSlot) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, weapon, behaviour,
                guaranteed, armorSlot, List.of());
    }

    /**
     * Not piece-specific: every enchant before 2026-11-25. {@code armorSlot} (the seat's E1, YAML {@code armor_slot:
     * head|chest|legs|feet}): it is offered in slot 0 of EVERY armor piece of that slot (Ben: "Helmet boots chestplate and
     * leggings all different"), and nowhere else.
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             String weapon, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour,
                             boolean guaranteed) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, weapon, behaviour,
                guaranteed, null);
    }

    /**
     * Not guaranteed: every enchant before 2026-11-24. {@code guaranteed} (the seat's G1, YAML {@code guaranteed: true}):
     * slot 0 of its weapon always offers it, listed first ({@code EnchantRoll.roll}); only a weapon-specific enchant may
     * be.
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             String weapon, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, weapon, behaviour, false);
    }

    /**
     * A UNIQUE (an {@code element}) or NORMAL enchant, never weapon-specific: every enchant shipped before the columns
     * were re-cut (the seat's W1, 2026-11-23), which added {@code weapon}: non-null makes the enchant WEAPON-SPECIFIC to
     * the one weapon of that id.
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, null, null);
    }

    /** With a {@code weapon} (W1), and no behaviour: every stat enchant. */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires, String element,
                             String weapon) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, element, weapon, null);
    }

    /**
     * A NORMAL enchant (no {@code element:}) with a quantity requirement: every enchant shipped before 2026-11-23. The
     * seat's ruling U1 added {@code element}: non-null makes the enchant UNIQUE to gear of that element.
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon,
                             io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires requires) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon, requires, null);
    }

    /**
     * An enchant with no quantity requirement (YAML {@code requires:} absent). The seat's ruling H, 2026-11-22, added
     * {@code requires}; every enchant but deft_hands needs none (expanded_quiver declared quiver until 2026-12-07).
     */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect, GearClass gearClass,
                             List<Integer> valueByLevel, String icon) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, icon,
                io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.NONE);
    }

    /**
     * The item an enchant renders as in the enchant table when its file names none.
     *
     * <p>COSMETIC, so it defaults -- unlike {@code effect} and {@code class}, which are mechanical
     * gates and are refused when absent. A wrong default on a gate is a silent-correctness bug; a
     * wrong default on an icon is a picture someone can see is wrong. The same split WeaponLoader
     * makes between a weapon material and its class.
     */
    public static final String DEFAULT_ICON = "enchanted_book";

    public EnchantDefinition {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("enchant id required");
        }
        abilityDescription = abilityDescription == null ? List.of() : List.copyOf(abilityDescription);
        // T7: prose for the ability a behaviour changes. A stat enchant changes no ability, so it may not carry any.
        if (!abilityDescription.isEmpty() && behaviour == null) {
            throw new IllegalArgumentException("enchant '" + id + "' has an ability_description: but no behaviour; only a"
                    + " behaviour enchant rewrites an ability's lines");
        }
        if (requires == null) requires = io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.NONE;
        // U1: absent is NORMAL. A blank one is a typo, refused rather than read as normal (the loader has already
        // refused, by name, an element that names no loaded element).
        if (element != null && element.isBlank()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares a blank element; leave it out for a normal enchant");
        }
        // B6 (2026-12-12): weapon: names ONE OR SEVERAL weapons. Absent is none (an empty list). Each must be a real id, and
        // none twice: a duplicate would put the enchant in one weapon's pool twice over.
        if (weapons == null) weapons = List.of();
        for (String w : weapons) {
            if (w == null || w.isBlank()) {
                throw new IllegalArgumentException("enchant '" + id + "' declares a blank weapon; leave it out unless it belongs to one weapon");
            }
        }
        weapons = List.copyOf(weapons);
        if (new java.util.HashSet<>(weapons).size() != weapons.size()) {
            throw new IllegalArgumentException("enchant '" + id + "' names a weapon twice in weapon: " + weapons);
        }
        if (element != null && !weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares both element: " + element + " and weapon: "
                    + named(weapons) + "; a weapon-specific enchant belongs to one weapon and is never also unique");
        }
        // B6: a BEHAVIOUR acts on ONE weapon's own ability (a tune, a chain, a granted trigger and the rest each name it),
        // so a behaviour enchant names one weapon at most. Only a stat enchant may name several.
        if (behaviour != null && weapons.size() > 1) {
            throw new IllegalArgumentException("enchant '" + id + "' has a behaviour and names " + weapons.size()
                    + " weapons " + weapons + "; a behaviour changes one weapon's ability, so it names one");
        }
        // B6: base_damage adds to the base of the weapons it NAMES (BaseDamageEnchants.bonus reads the held weapon's id
        // against them), so one that names none could never add anything.
        if (effect == EnchantEffect.BASE_DAMAGE && weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: base_damage and names no weapon:; it adds"
                    + " to the base of the weapons it names, so it must name them");
        }
        // P1 (2026-12-12): pierce counts for the weapons it NAMES (DamageEnchantItems.piercesOn, by the same rule), so one
        // that names none could never let a bolt pierce.
        if (effect == EnchantEffect.PIERCE && weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: pierce and names no weapon:; it lets the"
                    + " bolts of the weapons it names pierce, so it must name them");
        }
        // MARK (the seat's M5, 2026-12-21): its mark IS the left click's order, so it must roll only where the summon can be
        // ordered. Refused by name without requires: direct_summon, so the gate cannot be dropped from the file by accident.
        if (effect == EnchantEffect.SUMMON_MARK
                && requires != io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.DIRECT_SUMMON) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: summon_mark and requires: "
                    + requires.name().toLowerCase(java.util.Locale.ROOT) + "; its mark is the summon's order, so it must"
                    + " declare requires: direct_summon");
        }
        // FIREBALL (the seat's W9, 2026-12-22): the ridden fireball of ONE summoner weapon's summon, so it names exactly one
        // weapon (the loader then refuses one whose summon's ride authors no fireball: EnchantLoader.summonFireballWeapon).
        if ((effect == EnchantEffect.SUMMON_FIREBALL || effect == EnchantEffect.SUMMON_TRAIN || effect == EnchantEffect.SUMMON_SWARM || effect == EnchantEffect.SUMMON_TERRITORIAL) && weapons.size() != 1) {   // + train, X12; + swarm, u7/bf-swarm; + territorial, u7/bg-territorial
            throw new IllegalArgumentException("enchant '" + id + "' has effect: " + effect.name().toLowerCase(java.util.Locale.ROOT) + " and names "
                    + weapons.size() + " weapons " + weapons + "; it is one summoner weapon's ridden ability, so it names"
                    + " exactly one");
        }
        // LUNGE (N1, 2026-12-14): carried only by the weapons it names (CarriedVanillaLunge), so one naming none does nothing.
        if (effect == EnchantEffect.LUNGE && weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: lunge and names no weapon:; the weapons it"
                    + " names carry vanilla's lunge, so it must name them");
        }
        // SILK TOUCH (the seat's R2, 2026-12-17; Ben: "weapon specific enchants aka first column"): carried only by the tools
        // it names (CarriedVanillaToolEnchants), so one naming none would sit in no column and do nothing. FORTUNE LEFT THIS
        // RULE ON 2026-12-21 (Ben: "Also move fortune to common enchant pool"; the seat's ruling on F1): it names no tool, rolls
        // in the Common columns, and requires: mining_loot. SMELTING TOUCH (2026-12-21) joined it: the pickaxes it names.
        if ((effect == EnchantEffect.SILK_TOUCH || effect == EnchantEffect.SMELTING_TOUCH) && weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: " + token(effect) + " and names no"
                    + " weapon:; it is a first-column tool enchant, so it must name the tools that carry it");
        }
        // L1 (the seat's brief of 2026-12-20): class: AS A LIST. Absent is none (an empty list). A list names two or more
        // distinct classes with no single class beside it, and only on an effect whose mechanism never reads the class
        // (CLASS_LIST_EFFECTS): every other effect's reader gates on gearClass() alone, and would read a list's null as
        // universal. It names no weapon: and no armor_slot: (slot 0 is one weapon's or one piece's).
        gearClasses = gearClasses == null ? List.of() : List.copyOf(gearClasses);
        if (!gearClasses.isEmpty()) {
            if (gearClass != null) {
                throw new IllegalArgumentException("enchant '" + id + "' has both a class and a class list; a list names every class");
            }
            if (gearClasses.size() < 2) {
                throw new IllegalArgumentException("enchant '" + id + "' has a class list of " + gearClasses.size()
                        + "; one class is written class: <name>");
            }
            if (new java.util.HashSet<>(gearClasses).size() != gearClasses.size()) {
                throw new IllegalArgumentException("enchant '" + id + "' names a class twice in class: " + gearClasses);
            }
            if (!CLASS_LIST_EFFECTS.contains(effect)) {
                throw new IllegalArgumentException("enchant '" + id + "' has effect: " + (effect == null ? "none" : token(effect))
                        + " and a class list; only " + CLASS_LIST_EFFECTS + " may name several classes, because every other"
                        + " effect gates its value on one class");
            }
            if (!weapons.isEmpty() || armorSlot != null) {
                throw new IllegalArgumentException("enchant '" + id + "' has a class list and names a weapon: or an"
                        + " armor_slot:; slot 0 belongs to one weapon or one piece, so it names one class");
            }
        }
        String weapon = weapons.size() == 1 ? weapons.get(0) : null;   // the rules below are about one weapon
        // E1 (the seat, 2026-11-25): armor_slot: places an enchant in slot 0 of that slot's armor pieces. Refused with
        // weapon: (slot 0 has one owner) and on any class but armor (only armor has an armor slot). CC'S CALL: refused
        // with element: too, by the same rule weapon: follows (a piece-specific enchant is never also unique).
        if (armorSlot != null && !weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares both armor_slot: " + armorSlot.name()
                    .toLowerCase(java.util.Locale.ROOT) + " and weapon: " + named(weapons) + "; slot 0 belongs to one or the other");
        }
        if (armorSlot != null && element != null) {
            throw new IllegalArgumentException("enchant '" + id + "' declares both armor_slot: and element: " + element
                    + "; a piece-specific enchant is never also unique");
        }
        // rollable: false (2026-12-20) keeps an enchant out of every pool. Each key below names a pool or a place in one, so
        // with rollable: false it contradicts itself: refused by name rather than loaded as an enchant that says two things.
        if (!rollable && guaranteed) {
            throw new IllegalArgumentException("enchant '" + id + "' declares rollable: false and guaranteed: true; a"
                    + " guaranteed enchant is always offered, and one that is not rollable is never offered");
        }
        if (!rollable && !weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares rollable: false and weapon: " + named(weapons)
                    + "; weapon: places it in a pool it can never be rolled from");
        }
        if (!rollable && element != null) {
            throw new IllegalArgumentException("enchant '" + id + "' declares rollable: false and element: " + element
                    + "; element: places it in a pool it can never be rolled from");
        }
        if (!rollable && armorSlot != null) {
            throw new IllegalArgumentException("enchant '" + id + "' declares rollable: false and armor_slot: "
                    + armorSlot.name().toLowerCase(java.util.Locale.ROOT)
                    + "; armor_slot: places it in a pool it can never be rolled from");
        }
        if (armorSlot != null && gearClass != GearClass.ARMOR) {
            throw new IllegalArgumentException("enchant '" + id + "' declares armor_slot: but class: "
                    + (gearClass == null ? "universal" : gearClass.name().toLowerCase(java.util.Locale.ROOT))
                    + "; only class: armor has an armor slot");
        }
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("enchant '" + id + "' requires display_name");
        }
        // Content-authored, so it THROWS rather than clamping -- the loader names the file and
        // skips it, which is a mistake someone can fix. Only EnchantCodec repairs, because only
        // EnchantCodec is reading something a different build may have written.
        if (maxLevel < 1 || maxLevel > EnchantState.MAX_LEVEL) {
            throw new IllegalArgumentException("enchant '" + id + "' max_level must be 1.."
                    + EnchantState.MAX_LEVEL + ", was " + maxLevel);
        }
        if (effect == null) {
            throw new IllegalArgumentException("enchant '" + id + "' requires an effect");
        }
        valueByLevel = valueByLevel == null ? List.of() : List.copyOf(valueByLevel);
        // B4 (2026-12-23): only the reload enchant has a bow half, one value a level, each a real gain the refill can pay.
        bowRefillByLevel = bowRefillByLevel == null ? List.of() : List.copyOf(bowRefillByLevel);
        if (!bowRefillByLevel.isEmpty()) {
            if (effect != EnchantEffect.RELOAD_TIME) {
                throw new IllegalArgumentException("enchant '" + id + "' declares bow_refill_by_level: and effect: "
                        + token(effect) + "; only effect: reload_time speeds a bow's refill");
            }
            if (bowRefillByLevel.size() != maxLevel) {
                throw new IllegalArgumentException("enchant '" + id + "' declares bow_refill_by_level: " + bowRefillByLevel
                        + "; it needs one value for each of its " + maxLevel + " levels");
            }
            for (int perSecond : bowRefillByLevel) {
                if (perSecond < 1 || perSecond > MOST_BOW_REFILL) {
                    throw new IllegalArgumentException("enchant '" + id + "' declares bow_refill_by_level: " + bowRefillByLevel
                            + "; each value is whole arrows a second, 1 to " + MOST_BOW_REFILL);
                }
            }
        }
        // Blank as well as null: an empty material string resolves to no Material at all, and the
        // table would paint air where a candidate should be. Falling back beats rendering nothing.
        icon = (icon == null || icon.isBlank()) ? DEFAULT_ICON : icon;

        // SWITCH EXPRESSIONS, NOT A SWITCH STATEMENT, and that distinction is the whole guarantee.
        //
        // This was a switch STATEMENT until Slice 2b, carrying a comment claiming "no default, so a
        // new EnchantEffect constant is a compile error here". THAT CLAIM WAS FALSE. Java requires
        // exhaustiveness of switch EXPRESSIONS; a switch statement over an enum may silently cover
        // nothing. Adding REFLECT compiled clean and fell through to NO VALIDATION AT ALL -- no curve
        // rule, no gate rule -- which for a reflect enchant means a negative percent reaching
        // stats.damage and HEALING the attacking mob. The compiler proved it: only EnchantEffectLine,
        // whose switch really is an expression, failed to compile.
        //
        // Choosing the rules as VALUES restores the guarantee for real. A new constant now fails here
        // twice, by name, until someone states what a file carrying it may claim.
        Gate gate = switch (effect) {
            case DAMAGE     -> Gate.MAIN_HAND_ONLY;
            // HEAVY SHOTS (B6, 2026-12-12): read off the held weapon, as DAMAGE is, and narrowed further by the weapons it names.
            case BASE_DAMAGE -> Gate.MAIN_HAND_ONLY;
            // PIERCING (P1, 2026-12-12): read off the held weapon at the shot, as BASE_DAMAGE is, and narrowed to the weapons it names.
            case PIERCE -> Gate.MAIN_HAND_ONLY;
            // LUNGE (N1, 2026-12-14): carried as vanilla's own enchantment by the spear it names, read off the held weapon at its jab.
            case LUNGE -> Gate.MAIN_HAND_ONLY;
            // Both read off the BLOCKING STACK, which only a shield can be.
            case BLOCK_DR,
                 REFLECT    -> Gate.SHIELD_ONLY;
            // All four are read off the WORN PIECES by the armor scans, which only look at the four
            // armor slots. None is universal: a universal armor-stat enchant would enter every
            // weapon's roll pool and sell an XP unlock that does nothing. MANA_REGEN (Mana Battery,
            // 2026-11-27, the seat's B2) joined for exactly that reason, and HEALTH_REGEN (Recovery, 2026-11-28, R2) and COOLDOWN_REDUCTION (Chronos, T2) beside it.
            // MAX_SOULS (Soul Bank, 2026-11-28, the seat's S6) joins them for the same reason.
            case DEFENSE,
                 MAX_HEALTH,
                 MAX_MANA,
                 MANA_REGEN,
                 HEALTH_REGEN,
                 COOLDOWN_REDUCTION,
                 MAX_SOULS,
                 // E1 (the seat, 2026-12-07; Ben: "Instead we will place it onto leggings as a legging specific
                 // enchantment."): read off the WORN LEGGINGS since then, so armor-only for every reason above. It was
                 // RANGER_ONLY while a magazine was the held weapon's.
                 QUIVER_SIZE          -> Gate.ARMOR_ONLY;
            case DURABILITY -> Gate.UNIVERSAL_ONLY;
            // DEFT HANDS: a crossbow's RELOAD is the thing this effect modifies, or a bow's REFILL (bowRefillByLevel,
            // 2026-12-23), and only a ranger weapon has either. NOT universal: it would roll onto every sword, inert.
            case RELOAD_TIME -> Gate.RANGER_ONLY;
            // EXTENDED MAG (the seat's M1, 2026-12-07): a crossbow's MAGAZINE is what it moves, read off the crossbow's own item;
            // only a ranger weapon authors one. NOT universal, for the reason above. Its pool is narrowed further by requires: quiver.
            case MAGAZINE_SIZE -> Gate.RANGER_ONLY;
            // A BEHAVIOUR acts on the hits of the weapon in the MAIN HAND that made them (B2), so a fighting class or universal.
            case SHOCKWAVE, AIRBURST, SHATTER, CLUSTER_BOMBS, FOCUSED_BEAM, GRANT_TRIGGER, CAST_TUNE, HIT_CHAIN, DRUMMING_BEAT, VOID_PULL,
                 FRAGMENTATION -> Gate.MAIN_HAND_ONLY;
            // MANA BURN (the seat's brief of 2026-12-22, Y1, Y3): a Mage's main-hand hits, as above, AND a summon's hits, read off
            // the weapon in his hand at the cast (SummonEnchantItems.atCast). It was MAIN_HAND_ONLY, which refused summoner.
            case SCORCH_BOOST -> Gate.MAIN_HAND_OR_SUMMONER;   // FRAGMENTATION (2026-12-21): the crystal of the weapon in the main hand
            // K9 (2026-11-25): read off the MAIN HAND, as DAMAGE is, and every fighting class's hit rolls crit.
            case CRIT_CHANCE -> Gate.MAIN_HAND_ONLY;
            // G1 (the seat, 2026-11-30): an ACCESSORY BEHAVIOUR runs off the WORN accessory that declares it, so it must be
            // class: accessory, which no roll pool ever offers (EnchantRoll.normalPoolFor returns nothing for an accessory).
            // T1 (2026-12-01): Radiant Pulse and its three modifiers, for the same reason.
            case ONE_OF_US, RADIANT_PULSE, PULSAR, OVERFLOW, REFUND, BLINK, MIRAGE, BLINK_RANGE -> Gate.ACCESSORY_ONLY;
            // THE SUMMONER ENCHANTS (the seat's brief of 2026-12-08, C1): read off the weapon in his hand AT THE CAST of a summon, and
            // only a summoner weapon casts one. Universal would put them in every weapon's pool, inert.
            case SUMMON_DAMAGE, SUMMON_HEALTH, SOUL_BOND, SUMMON_MARK, SUMMON_BATTERY, SUMMON_FIREBALL, SUMMON_TRAIN, SUMMON_SWARM, SUMMON_TERRITORIAL -> Gate.SUMMONER_ONLY;   // SUMMON_MARK: Mark, SUMMON_BATTERY: Arcane Battery, 2026-12-21 (C2)   // SUMMON_FIREBALL: Fireball, 2026-12-22 (W1)
            // SOUL SIPHON (the seat's brief of 2026-12-20): read off the MAIN HAND, the weapon whose harvesting the kill reads,
            // so a fighting class or universal (it ships universal, narrowed to the undead weapons by its element).
            case SOUL_SIPHON -> Gate.MAIN_HAND_ONLY;
            // MANA SIPHON (the seat's brief of 2026-12-22): read off the MAIN HAND at the kill, so a fighting class (it ships mage).
            case MANA_SIPHON -> Gate.MAIN_HAND_ONLY;
            // HAZE (the seat's brief of 2026-12-23): read off the MAIN HAND at the kill and at the firing (it ships ranger).
            case HAZE -> Gate.MAIN_HAND_ONLY;
            // THE TOOL ENCHANTS (the seat's brief of 2026-12-17): carried as vanilla's own enchantment by a tool of ours,
            // written by the tool's render (ToolItems.applyLore) and by nothing else, so only class: tool can carry them.
            case SILK_TOUCH, FORTUNE, EFFICIENCY -> Gate.TOOL_ONLY;
            // SMELTING TOUCH (2026-12-21): read off the held TOOL at a block's drop, so only class: tool can carry it.
            case SMELTING_TOUCH -> Gate.TOOL_ONLY;
            // LOOTING (the seat's brief of 2026-12-20): carried as vanilla's own enchantment by a WEAPON of ours, written by
            // the weapon's render (WeaponItems.applyLore), which every weapon class reaches, the summoner's included.
            case LOOTING -> Gate.WEAPON_ONLY;
            // MENDING (the seat's brief of 2026-12-20, update 6): as Unbreaking, nothing gates it by class; it is read off the
            // held items and the worn elytra at an XP pickup, and requires: durability narrows its pool to the gear that has any.
            case MENDING -> Gate.UNIVERSAL_ONLY;
        };
        boolean curved = switch (effect) {
            // The tool enchants' curve is THE VANILLA LEVEL our level N writes (the seat's amendment 1, ruling 2), so they
            // share the curve rules below, and one more: requireVanillaLevels.
            case SILK_TOUCH, FORTUNE, EFFICIENCY, LOOTING -> true;
            // MENDING (2026-12-20): its value_by_level is the durability restored per XP point, [2, 3, 4].
            case MENDING -> true;
            case DAMAGE, BASE_DAMAGE, PIERCE, BLOCK_DR, REFLECT, DEFENSE, MAX_HEALTH, MAX_MANA, MANA_REGEN, HEALTH_REGEN, COOLDOWN_REDUCTION, MAX_SOULS, QUIVER_SIZE, RELOAD_TIME, MAGAZINE_SIZE, CRIT_CHANCE, RADIANT_PULSE, PULSAR, OVERFLOW, REFUND, BLINK, MIRAGE, BLINK_RANGE, SUMMON_DAMAGE, SUMMON_HEALTH, SOUL_BOND, SOUL_SIPHON, SUMMON_MARK, SUMMON_BATTERY, MANA_SIPHON, SUMMON_FIREBALL, SUMMON_TRAIN, SUMMON_SWARM, SUMMON_TERRITORIAL -> true;
            case DURABILITY, SHOCKWAVE, AIRBURST, SHATTER, CLUSTER_BOMBS, FOCUSED_BEAM, GRANT_TRIGGER, CAST_TUNE, HIT_CHAIN, SCORCH_BOOST, DRUMMING_BEAT, VOID_PULL, ONE_OF_US, LUNGE                                  -> false;
            case HAZE -> true;             // 2026-12-23: the ticks of invisibility; every entry above 0 (requireHazeTicks)
            case FRAGMENTATION -> false;   // 2026-12-21: its fragmentation: block owns its numbers
            case SMELTING_TOUCH -> false;  // 2026-12-21: one level, no number to curve (NAME THE QUANTITY: smelting_touch.yml)
        };

        // The two rules are shared rather than copied per arm: three effects now hold the same curve
        // rules, and three copies of "size must equal max_level" is how they drift.
        if (curved) {
            requireCurve(id, effect, maxLevel, valueByLevel);
            requireVanillaLevels(id, effect, valueByLevel);
            if (effect == EnchantEffect.HAZE) requireHazeTicks(id, valueByLevel);
        } else {
            requireNoCurve(id, effect, valueByLevel);
        }
        if (gearClasses.isEmpty()) {
            requireGate(id, effect, gearClass, gate);
        } else {
            for (GearClass c : gearClasses) requireGate(id, effect, c, gate);   // L1: every class the list names
        }
        requireBehaviour(id, effect, maxLevel, behaviour);
        // G1 (2026-11-24): only a weapon-specific enchant may be guaranteed; one that names no weapon has no slot 0 to be
        // guaranteed in, and would otherwise read as guaranteed while rolling as any other.
        if (guaranteed && weapons.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' declares guaranteed: true but no weapon:; only a"
                    + " weapon-specific enchant may be guaranteed");
        }
        // G4: a cast tune moves ONE weapon's cast, so the enchant must name it, and the tune must name the same one.
        if (behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune tune
                && !tune.weaponId().equals(weapon)) {
            throw new IllegalArgumentException("enchant '" + id + "' tunes '" + tune.weaponId()
                    + "' but declares weapon: " + weapon);
        }
        // Wildfire (2026-11-24): a chain is ONE weapon's hits, so the same rule.
        if (behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.HitChain chain
                && !chain.weaponId().equals(weapon)) {
            throw new IllegalArgumentException("enchant '" + id + "' chains '" + chain.weaponId()
                    + "' but declares weapon: " + weapon);
        }
        // Drumming Beat (2026-11-26): a streak is ONE weapon's hits, so the same rule.
        if (behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.DrummingBeat beat
                && !beat.weaponId().equals(weapon)) {
            throw new IllegalArgumentException("enchant '" + id + "' drums '" + beat.weaponId()
                    + "' but declares weapon: " + weapon);
        }
        // Voidpiercer (R1, 2026-12-18): a void pull is ONE weapon's arrows, so the same rule.
        if (behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.VoidPull pull
                && !pull.weaponId().equals(weapon)) {
            throw new IllegalArgumentException("enchant '" + id + "' pulls for '" + pull.weaponId()
                    + "' but declares weapon: " + weapon);
        }
        // D1 (2026-11-23): a trigger is granted to ONE weapon, so the enchant must name it (weapon:), and the grant must
        // name the same one.
        if (behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.GrantTrigger grant) {
            if (weapon == null) {
                throw new IllegalArgumentException("enchant '" + id + "' has effect: grant_trigger and so must be"
                        + " weapon-specific (weapon: <id>): a trigger is granted to one weapon");
            }
            if (!grant.weaponId().equals(weapon)) {
                throw new IllegalArgumentException("enchant '" + id + "' grants to '" + grant.weaponId()
                        + "' but declares weapon: " + weapon);
            }
        }
    }

    /** Which gates an effect's mechanism can actually be read through. See {@link #requireGate}. */
    private enum Gate { UNIVERSAL_ONLY, SHIELD_ONLY, ARMOR_ONLY, MAIN_HAND_ONLY, MAIN_HAND_OR_SUMMONER, RANGER_ONLY, ACCESSORY_ONLY, SUMMONER_ONLY, TOOL_ONLY, WEAPON_ONLY }

    /**
     * THE TOOL ENCHANTS' CURVE (the seat's amendment 1, ruling 2, 2026-12-17): each entry is the VANILLA level our level
     * N writes on the tool, so it must be a level vanilla's enchantment has: at least 1 (a 0 would carry nothing while the
     * tooltip sells the level) and at most vanilla's own {@code max_level}
     * ({@link io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants.Carried#vanillaMaxLevel}). Runs after
     * {@link #requireCurve}, which has already required the list, its size and no negative. Every other effect: nothing.
     */
    private static void requireVanillaLevels(String id, EnchantEffect effect, List<Integer> valueByLevel) {
        java.util.Optional<io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants.Carried> carried =
                io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants.Carried.of(effect);
        // LOOTING (2026-12-20): the same rule, against vanilla's looting maximum (CarriedVanillaLooting).
        if (carried.isEmpty() && effect != EnchantEffect.LOOTING) return;
        int max = carried.isPresent() ? carried.get().vanillaMaxLevel()
                : io.github.butterflysmp.rpg.core.enchant.CarriedVanillaLooting.VANILLA_MAX_LEVEL;
        for (int i = 0; i < valueByLevel.size(); i++) {
            int value = valueByLevel.get(i);
            if (value < 1 || value > max) {
                throw new IllegalArgumentException("enchant '" + id + "' has effect: " + token(effect)
                        + " and value_by_level " + value + " at level " + (i + 1) + "; each entry is the vanilla "
                        + token(effect) + " level it carries, 1.." + max);
            }
        }
    }

    /**
     * A file may not claim a control it does not have -- the rule the durability arm has enforced
     * since Pass 2, generalised now that there are three mechanisms with three different readers.
     *
     * <p>Each rule says the same thing: THIS effect's mechanism only ever runs against gear of a
     * certain kind, so gating it anywhere else is a promise nothing keeps. They are not taxonomy
     * claims about what gear could theoretically exist -- if an off-hand parry dagger ever blocks,
     * {@code SHIELD_ONLY} becomes a two-value check and nothing else moves.
     */
    private static void requireGate(String id, EnchantEffect effect, GearClass gearClass, Gate gate) {
        // A SWITCH EXPRESSION, not a statement, for the reason the block above already paid for
        // once: a switch STATEMENT over an enum may silently cover nothing, so adding ARMOR_ONLY
        // would have fallen straight through to no validation at all -- the exact shape of the
        // REFLECT bug. Yielding the message (or null for "no complaint") makes a new Gate constant
        // a compile error here, which is what this method was always supposed to guarantee.
        String complaint = switch (gate) {
            case UNIVERSAL_ONLY -> {
                // Nothing gates wear by class: WeaponDurability and ShieldDurability both read the
                // level off the stack in hand without consulting a class at all.
                yield gearClass == null ? null
                        : "must be class: universal -- durability is not class-gated, so naming a"
                                + " class would be a promise nothing keeps";
            }
            case SHIELD_ONLY -> {
                // Read off the blocking stack in the mob->player rider. A universal one would enter
                // EVERY weapon's roll pool and sell a player an XP unlock that does nothing, which
                // is exactly the mistake `class:` is required and spelled out to prevent.
                yield gearClass == GearClass.SHIELD ? null
                        : "must be class: shield -- it is read off the blocking stack, so on"
                                + " anything else it would never fire"
                                + (gearClass == null
                                        ? " (universal would put it in every weapon's pool)"
                                        : ", was class: " + gearClass.name().toLowerCase());
            }
            case ARMOR_ONLY -> {
                // Read off the WORN PIECES by the armor scan, which only looks at the four armor
                // slots. Universal is the dangerous typo here exactly as it is for a shield enchant:
                // it would put a Defense or Max Health enchant in every weapon's pool, inert.
                yield gearClass == GearClass.ARMOR ? null
                        : "must be class: armor -- it is read off the pieces you are WEARING, so on"
                                + " anything else it would never fire"
                                + (gearClass == null
                                        ? " (universal would put it in every weapon's pool)"
                                        : ", was class: " + gearClass.name().toLowerCase());
            }
            case MAIN_HAND_ONLY -> {
                // DamageEnchantItems reads the MAIN HAND's weapon and maps it through GearClass.of,
                // which can yield only MELEE, RANGER or MAGE. So a damage enchant gated on ANY other
                // constant is structurally unreachable rather than merely useless.
                //
                // WAS `ANY_BUT_SHIELD`, WHICH BECAME A LATENT BUG THE MOMENT ARMOR EXISTED: it named
                // SHIELD alone, so `effect: damage` + `class: armor` loaded clean and could never
                // fire -- precisely the defect the shield arm was written to prevent, arriving
                // through the door the check did not name. Stated as what the gate CAN be rather
                // than what it cannot, so the next gear kind is refused by default instead of
                // silently admitted.
                //
                // THAT PROMISE WAS TESTED BY GearClass.TOOL AND IT HELD. `class: tool` is refused
                // here, deliberately, by this same allowlist rather than by a new clause -- no code
                // changed when tools landed. The newest refused constant is named because an
                // explanation written against three fighting classes, SHIELD and ARMOR stops
                // describing the axis it guards the moment the axis grows.
                //
                // AND ADMITTING TOOL WOULD TAKE MORE THAN ADDING IT TO THIS LIST, which is the part
                // worth writing down rather than rediscovering. DamageEnchantItems reads the main
                // hand through GearClass.of(WeaponClass), and `of` can only yield MELEE, RANGER or
                // MAGE -- it has no TOOL arm and must not grow one, exactly as it has none for
                // SHIELD or ARMOR (GearClassTest pins all three). So a tool-gated damage enchant
                // would stay structurally unreachable even with this arm opened. Whoever fleshes out
                // a tool enchant pool needs a reader that can SEE a tool first; the gate is the
                // second step, not the first.
                //
                // Note a tool IS held in the main hand, so the constant's NAME reads as though it
                // should pass. It does not, and that is not an oversight: the name describes where
                // the mechanism looks, the allowlist describes what it can find there.
                yield gearClass == null
                        || gearClass == GearClass.MELEE
                        || gearClass == GearClass.RANGER
                        || gearClass == GearClass.MAGE
                        ? null
                        : "must name a fighting class or universal -- the damage gate reads the"
                                + " weapon in your main hand, so class: "
                                + gearClass.name().toLowerCase() + " could never fire";
            }
            case RANGER_ONLY -> {
                // Narrower than MAIN_HAND_ONLY by exactly one value: `universal` is REFUSED. The
                // reload scan reads the main hand (quiver size did too until 2026-12-07), but what it moves is a RELOAD, or a
                // bow's REFILL (2026-12-23), and a weapon with neither resolves nothing -- so a universal
                // one would roll onto every sword in the game and grant nothing there.
                //
                // Stated as what the gate CAN be rather than what it cannot, which is the lesson
                // MAIN_HAND_ONLY records above: `ANY_BUT_SHIELD` became a latent bug the moment
                // ARMOR existed, through the door the check did not name.
                //
                // NOT A TAXONOMY CLAIM. If a MAGE weapon ever authors a quiver_size this becomes a
                // two-value check and nothing else moves -- the same note SHIELD_ONLY carries about
                // an off-hand parry dagger. What it is not is an invitation to open it without a
                // weapon that needs it.
                yield gearClass == GearClass.RANGER ? null
                        : "must be class: ranger -- it resolves a MAGAZINE or its RELOAD, and only ranger"
                                + " weapons author quiver_size and reload_ticks"
                                + (gearClass == null
                                        ? " (universal would put it in every weapon's pool, inert)"
                                        : ", was class: " + gearClass.name().toLowerCase());
            }
            // G1 (the seat, 2026-11-30): an accessory behaviour runs off the worn accessory declaring it and nothing else.
            // class: accessory is what keeps it out of every pool: the roll offers an accessory nothing (ruling A4).
            case ACCESSORY_ONLY -> gearClass == GearClass.ACCESSORY ? null
                    : "must be class: accessory -- it runs while the accessory declaring it is worn, and nothing else"
                            + " reads it" + (gearClass == null
                                    ? " (universal would put it in every weapon's pool, inert)"
                                    : ", was class: " + gearClass.name().toLowerCase());
            // THE SUMMONER ENCHANTS (C1, 2026-12-08): read at a summon's CAST off the weapon that casts it, which only a
            // summoner weapon does. Stated as what the gate CAN be, MAIN_HAND_ONLY's lesson.
            // Y1 (2026-12-22): MAIN_HAND_ONLY's allowlist plus summoner, whose summon reads it at the cast. Stated as what the
            // gate CAN be, MAIN_HAND_ONLY's lesson. Only Mana Burn (SCORCH_BOOST) has it.
            case MAIN_HAND_OR_SUMMONER -> gearClass == null
                    || gearClass == GearClass.MELEE
                    || gearClass == GearClass.RANGER
                    || gearClass == GearClass.MAGE
                    || gearClass == GearClass.SUMMONER
                    ? null
                    : "must name a fighting class, summoner or universal -- it reads the weapon in your main hand, or a"
                            + " summon's cast, so class: " + gearClass.name().toLowerCase() + " could never fire";
            case SUMMONER_ONLY -> gearClass == GearClass.SUMMONER ? null
                    : "must be class: summoner -- it is read when a summon is cast, and only a summoner weapon casts one"
                            + (gearClass == null
                                    ? " (universal would put it in every weapon's pool, inert)"
                                    : ", was class: " + gearClass.name().toLowerCase());
            // THE TOOL ENCHANTS (2026-12-17): written onto a tool by the tool's own render, which nothing else reaches. Stated
            // as what the gate CAN be, MAIN_HAND_ONLY's lesson.
            case TOOL_ONLY -> gearClass == GearClass.TOOL ? null
                    : "must be class: tool -- it is carried as vanilla's own enchantment by a tool of ours, and nothing"
                            + " else carries it" + (gearClass == null
                                    ? " (universal would put it in every weapon's pool, inert)"
                                    : ", was class: " + gearClass.name().toLowerCase());
            // LOOTING (2026-12-20): written onto a weapon by the weapon's own render, which only a weapon reaches. Universal
            // is refused: it would put the enchant in the pool of armour, shields and tools, where nothing carries it.
            case WEAPON_ONLY -> gearClass == GearClass.MELEE || gearClass == GearClass.RANGER
                    || gearClass == GearClass.MAGE || gearClass == GearClass.SUMMONER ? null
                    : "must name weapon classes (melee, ranger, mage, summoner) -- it is carried as vanilla's own"
                            + " enchantment by a weapon of ours, and nothing else carries it" + (gearClass == null
                                    ? " (universal would put it in every pool, inert off a weapon)"
                                    : ", was class: " + gearClass.name().toLowerCase());
        };

        if (complaint != null) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: "
                    + token(effect) + " and " + complaint);
        }
    }

    /**
     * The curve rules, shared by every effect that HAS a curve.
     *
     * <p>A verbatim lift of what the DAMAGE arm did alone, so
     * {@code aCurveWhoseLengthDisagreesWithMaxLevelIsRefusedBothWays} and
     * {@code aNegativePercentIsRefusedRatherThanShippedAsACurse} stay green unedited -- which is the
     * proof the lift was faithful rather than a rewrite wearing its name.
     *
     * <p><b>The negative rule matters MORE for the newer effects than for damage.</b> A negative
     * block percent silently weakens the shield the file claims to strengthen; a negative reflect
     * goes straight through {@code applyDamage} to {@code stats.damage} and HEALS the
     * attacking mob. Sharing one validator is what stops that being three separate decisions.
     */
    private static void requireCurve(String id, EnchantEffect effect, int maxLevel,
                                     List<Integer> valueByLevel) {
        if (valueByLevel.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: " + token(effect)
                    + " and so requires value_by_level (one value per level, e.g. [5, 10, 15])");
        }
        // Size EQUALS max_level, not "at least". This is what makes level -> value total: a short
        // list leaves a legal level with no value, and a long one hides levels the enchant can
        // never reach, which reads on the tooltip as a promise it cannot keep.
        if (valueByLevel.size() != maxLevel) {
            throw new IllegalArgumentException("enchant '" + id + "' declares max_level "
                    + maxLevel + " but value_by_level has " + valueByLevel.size()
                    + " entr" + (valueByLevel.size() == 1 ? "y" : "ies")
                    + "; they must match, one value per level");
        }
        for (int i = 0; i < valueByLevel.size(); i++) {
            Integer value = valueByLevel.get(i);
            if (value == null) {
                throw new IllegalArgumentException("enchant '" + id + "' has a non-numeric"
                        + " value_by_level entry at level " + (i + 1));
            }
            // Negative is refused rather than supported. Stat permits negative modifiers and a
            // "curse" enchant is a legitimate future idea, but a negative PERCENT is far more likely
            // a typo, and one below -100 would flip a hit into a heal-shaped negative. A curse wants
            // its own naming and its own decision, not a sign slip.
            if (value < 0) {
                throw new IllegalArgumentException("enchant '" + id + "' has a negative"
                        + " value (" + value + ") at level " + (i + 1)
                        + "; these enchants scale their effect UP, and a curse is its own"
                        + " content decision rather than a negative here");
            }
        }
    }

    /**
     * B1 (2026-11-23): a BEHAVIOURAL effect carries exactly its own behaviour, with one entry per level in every per-level
     * list; a stat effect carries none. Refused by name either way, so a file cannot declare a block nothing reads, nor a
     * behaviour whose levels disagree with {@code max_level}.
     */
    private static void requireBehaviour(String id, EnchantEffect effect,
                                         int maxLevel, io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour behaviour) {
        // Which behaviour record each behavioural effect must carry, and its level count. A stat effect answers null.
        Integer levels = switch (effect) {
            case SHOCKWAVE -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Shockwave s
                    ? s.levels() : -1;
            case AIRBURST -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst a
                    ? a.levels() : -1;
            case SHATTER -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Shatter s
                    ? s.levels() : -1;
            case CLUSTER_BOMBS -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ClusterBombs c
                    ? c.levels() : -1;
            case FOCUSED_BEAM -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.FocusedBeam f
                    ? f.levels() : -1;
            // A granted trigger has no per-level list of its own: any max_level fits it. It must be WEAPON-SPECIFIC (it is granted
            // to ONE weapon), refused by name below.
            case SCORCH_BOOST -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ScorchBoost b
                    ? b.levels() : -1;
            case HIT_CHAIN -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.HitChain h
                    ? h.levels() : -1;
            case DRUMMING_BEAT -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.DrummingBeat d
                    ? d.levels() : -1;
            case VOID_PULL -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.VoidPull v
                    ? v.levels() : -1;
            case FRAGMENTATION -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Fragmentation f
                    ? f.levels() : -1;
            case CAST_TUNE -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune t
                    ? t.levels() : -1;
            case GRANT_TRIGGER -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.GrantTrigger g
                    ? (g.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Orb o && o.shot() != null
                            ? o.shot().percentByLevel().size() : maxLevel)   // D3: an orb's shot has one percent per level
                    : -1;
            // T1: Radiant Pulse carries its radiant_pulse: block (radius, interval, look); it has no per-level list, so any
            // max_level fits it. Its three modifiers are curves alone and declare no block.
            // B1 (2026-12-01): Blink carries its blink: block, likewise with no per-level list; Mirage and Displacement none.
            case BLINK -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Blink ? maxLevel : -1;
            case RADIANT_PULSE -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.RadiantPulse
                    ? maxLevel : -1;
            // SOUL SIPHON (2026-12-20): its soul_siphon: block carries the chance, one for every level, so any max_level fits it.
            case SOUL_SIPHON -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.SoulSiphon
                    ? maxLevel : -1;
            // MANA SIPHON (2026-12-22): its mana_siphon: block carries the chance, one for every level, as Soul Siphon's does.
            case MANA_SIPHON -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ManaSiphon
                    ? maxLevel : -1;
            // HAZE (2026-12-23): its haze: block carries the bonus, one for every level.
            case HAZE -> behaviour instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Haze ? maxLevel : -1;
            case SILK_TOUCH, FORTUNE, EFFICIENCY, LOOTING, MENDING -> null;
            case SMELTING_TOUCH -> null;   // 2026-12-21: no behaviour block
            case DURABILITY, DAMAGE, BASE_DAMAGE, PIERCE, LUNGE, BLOCK_DR, REFLECT, DEFENSE, MAX_HEALTH, MAX_MANA, MANA_REGEN, HEALTH_REGEN, COOLDOWN_REDUCTION, MAX_SOULS, QUIVER_SIZE, RELOAD_TIME, MAGAZINE_SIZE, CRIT_CHANCE, ONE_OF_US, PULSAR, OVERFLOW, REFUND, MIRAGE, BLINK_RANGE, SUMMON_DAMAGE, SUMMON_HEALTH, SOUL_BOND, SUMMON_MARK, SUMMON_BATTERY, SUMMON_FIREBALL, SUMMON_TRAIN, SUMMON_SWARM, SUMMON_TERRITORIAL -> null;
        };
        if (levels == null) {
            if (behaviour != null) {
                throw new IllegalArgumentException("enchant '" + id + "' has effect: " + token(effect)
                        + ", which is a stat, and must not declare a behaviour block");
            }
            return;
        }
        if (levels < 0) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: " + token(effect)
                    + " and so requires its " + token(effect) + ": block");
        }
        if (levels != maxLevel) {
            throw new IllegalArgumentException("enchant '" + id + "' declares max_level " + maxLevel + " but its "
                    + token(effect) + ": block has " + levels + " levels; they must match");
        }
    }

    /** True when this enchant DOES something on a hit or cast (B1) rather than adding to a stat. */
    public boolean isBehavioural() {
        return behaviour != null;
    }

    /** HAZE (H1, 2026-12-23): ticks of invisibility; the shared curve rules admit a 0, which would be a level that does nothing. */
    private static void requireHazeTicks(String id, List<Integer> valueByLevel) {
        for (int i = 0; i < valueByLevel.size(); i++) {
            if (valueByLevel.get(i) <= 0) {
                throw new IllegalArgumentException("enchant '" + id + "' has effect: haze, so every value_by_level entry (ticks)"
                        + " must be above 0, was " + valueByLevel.get(i) + " at level " + (i + 1));
            }
        }
    }

    /** The other half of the same rule: an effect with no curve may not author one. */
    private static void requireNoCurve(String id, EnchantEffect effect, List<Integer> valueByLevel) {
        if (!valueByLevel.isEmpty()) {
            throw new IllegalArgumentException("enchant '" + id + "' has effect: " + token(effect)
                    + " and must not declare value_by_level -- nothing reads it, so the"
                    + " file would be claiming a control it does not have");
        }
    }

    /** The effect as an author spells it in a file, so a refusal quotes their own token back. */
    private static String token(EnchantEffect effect) {
        return effect.name().toLowerCase();
    }

    /** Without an icon: the shape every caller predating the enchant table uses. */
    public EnchantDefinition(String id, String displayName, int maxLevel, EnchantEffect effect,
                             GearClass gearClass, List<Integer> valueByLevel) {
        this(id, displayName, maxLevel, effect, gearClass, valueByLevel, DEFAULT_ICON);
    }

    /** True when this enchant is gated on no class at all and applies to whatever it sits on. */
    public boolean isUniversal() {
        return gearClass == null && gearClasses.isEmpty();   // a class list is not universal (L1, 2026-12-20)
    }

    /** True when this enchant is UNIQUE (U1): it rolls only in slot 0, only on gear of its {@code element}. */
    public boolean isUnique() {
        return element != null;
    }

    /** True when this enchant is WEAPON-SPECIFIC (W1): it rolls only in slot 0, only on the weapons {@code weapon:} names. */
    public boolean isWeaponSpecific() {
        return !weapons.isEmpty();
    }
}
