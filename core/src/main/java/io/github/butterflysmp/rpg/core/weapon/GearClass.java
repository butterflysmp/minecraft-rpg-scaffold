package io.github.butterflysmp.rpg.core.weapon;

/**
 * The axis an ENCHANT is gated on: what kind of gear it may sit on. A fixed, closed set, so an enum
 * -- exactly like {@link WeaponClass} and {@link Rarity}.
 *
 * <p><b>This is not a rename of {@link WeaponClass} with a fourth constant, and the difference is
 * the whole reason it exists.</b> {@code WeaponClass} answers "what does this weapon fight as", and
 * three things read it: the tooltip label, the weapon-type footer, and {@link ClassDamageModifiers}
 * (a ring's {@code +N <Class> Damage} gates on the weapon in your hand). None of those has any
 * answer for a shield. This enum answers a different question -- "what may this enchant sit on" --
 * and {@link #SHIELD} is the only value with a live enchant reader that is not on the weapon axis.
 * Merging the two would put a SHIELD arm inside the weapon tooltip's switch, where it is meaningless.
 *
 * <p><b>Why a second enum rather than SHIELD on {@code WeaponClass}.</b> {@code EnchantDefinition}'s
 * javadoc used to argue the opposite -- that reusing one enum was worth it because "a parallel enum
 * would need SUMMONER adding in two places the day that class lands, and the exhaustive-switch
 * discipline only works with one enum". The first half is true and accepted. The second half is not:
 * {@link #of} is itself an exhaustive switch with no default arm, so adding SUMMONER to
 * {@code WeaponClass} is a COMPILE ERROR here until it is given a gear class. Two places, one of
 * which the compiler names. The alternative -- SHIELD on {@code WeaponClass} -- would force a
 * shield-shaped hole through every exhaustive weapon switch, starting with
 * {@code WeaponClassLabel.of}, which has no default arm and no words for it.
 *
 * <p>{@code null} is not a constant here: it is the {@code universal} gate, meaning no gate at all.
 * Same null-means-no-gate convention {@code EnchantDefinition.isUniversal},
 * {@code EnchantRoll.normalPoolFor} / {@code uniquePoolFor} and {@code DamageEnchants.matching} already share.
 */
public enum GearClass {
    MELEE,
    RANGER,
    MAGE,
    SUMMONER,

    /**
     * A shield. Has no {@link WeaponClass} and never will -- it does not fight, it blocks -- which
     * is why {@link #of} can never produce this value and only a shield presents it directly.
     */
    SHIELD,

    /**
     * A piece of armor -- any of the four slots.
     *
     * <p><b>ONE constant, not four.</b> Every armor enchant is armor-wide: Protection, Growth and
     * Mana Bank all sum across the whole set, so nothing gates on WHICH piece. Four constants would
     * multiply every exhaustive switch, split the roll pool per slot for no gain, and stand up a
     * second four-value body-slot axis beside {@link ArmorSlot} -- which that enum's javadoc
     * already refuses, because two of the four names would disagree (HEAD/HELMET, FEET/BOOTS).
     *
     * <p>The two axes stay separate on purpose. This one answers "what may this enchant sit on";
     * {@link ArmorSlot} answers "which limb does this cover", and it has to distinguish four because
     * the Defense scan keys its reconciler map by slot. If a slot-specific enchant ever lands, gating
     * it is a job for {@code ArmorSlot}, not for a widening of this enum.
     *
     * <p>Like {@link #SHIELD}, {@link #of} can never produce this value -- armor has no
     * {@link WeaponClass} -- and only a piece of armor presents it directly.
     */
    ARMOR,

    /**
     * A tool -- a pickaxe, an axe, a shovel, a hoe, shears, and whatever joins {@link ToolKind}
     * next.
     *
     * <p><b>ONE constant, not one per {@link ToolKind}</b>, for the reason {@link #ARMOR} gives at
     * length: nothing gates an enchant on WHICH tool. The two axes stay separate -- this one answers
     * "what may this enchant sit on", {@code ToolKind} answers "what is this item called and which
     * vanilla item is it". A pickaxe-only enchant, if one ever lands, is a job for {@code ToolKind},
     * not for a widening of this enum.
     *
     * <p><b>Its pools since 2026-12-17</b> (the seat's brief; Ben: <i>"Silk touch, and Fortune will be "weapon specific
     * enchants" aka first column. Efficiency can be a roll for 3rd/4th column"</i>): the first column offers Silk Touch and
     * Fortune on the tools they name (every pickaxe, axe, shovel and hoe; not shears), and the normal columns offer
     * Unbreaking and Efficiency ({@code class: tool}). A pool of two caps a normal slot's count at two (the cascade's count
     * is capped at the pool's size). It WAS Unbreaking alone until then, which offered every normal slot the same single
     * book. (Said {@code candidateCount}'s {@code 1..min(poolSize, 3)} until 2026-11-23.)
     *
     * <p>Like {@link #SHIELD} and {@link #ARMOR}, {@link #of} can never produce this value -- a tool
     * has no {@link WeaponClass} -- and only a tool presents it directly. A tool held in the main
     * hand is still not a weapon: {@code EnchantDefinition}'s {@code MAIN_HAND_ONLY} gate names the
     * three fighting classes explicitly and therefore refuses this one, which is the allowlist doing
     * its job rather than an oversight.
     */
    TOOL,

    /**
     * An accessory -- worn in an accessory slot, never an equipment slot.
     *
     * <p><b>It exists so every exhaustive switch over this enum is a COMPILE ERROR until it says
     * what an accessory does there</b>, and ruling A4 answers each the same way: v1 accessories take
     * no part in enchanting, the anvil, the grindstone or gear score. So it scores nothing
     * ({@code GearScore.scoreable}), trades with nothing ({@code TransferKey.of} throws), and rolls
     * nothing ({@code EnchantRollItems.rollOnAcquire} refuses it).
     *
     * <p><b>It is also a token an enchant's {@code class:} could now name</b>, because
     * {@link #fromName} walks every constant. {@code EnchantLoader} refuses {@code class: accessory}
     * explicitly, A4 -- even though every effect's gate is an allowlist that would refuse it anyway,
     * because a refusal that only happens by coincidence is not a refusal anyone decided.
     *
     * <p>Like {@link #SHIELD}, {@link #ARMOR} and {@link #TOOL}, {@link #of} can never produce this
     * value -- an accessory has no {@link WeaponClass} of its own to fight with.
     */
    ACCESSORY;

    /**
     * Case-insensitive lookup for the content loader. Returns null on a miss so the CALLER decides
     * what a bad name means -- the enchant loader throws, turning a bad (or absent) class into a
     * named, skipped file, exactly as it does for a bad effect.
     *
     * <p>Note this cannot distinguish "unknown token" from "universal": {@code universal} is not a
     * constant here and is handled by the loader before it reaches this method. Both arrive as null,
     * which is why the loader tests the {@code universal} token FIRST and treats anything else that
     * misses as an error.
     */
    public static GearClass fromName(String name) {
        if (name == null) return null;
        for (GearClass c : values()) {
            if (c.name().equalsIgnoreCase(name)) return c;
        }
        return null;
    }

    /**
     * The gating class a weapon of this fighting class presents.
     *
     * <p><b>Exhaustive, with NO default arm, deliberately</b> -- the same discipline as
     * {@code WeaponClassLabel.of}. A new {@code WeaponClass} constant is a compile error here until
     * someone decides what it gates as, which is the mechanism that keeps the two enums from
     * drifting apart silently.
     *
     * <p>Null in, null out. An empty hand -- or a hand holding nothing of ours -- has no gating
     * class, and that null is the same one {@code universal} means, so it flows into
     * {@code DamageEnchants.matching}'s existing null arm unchanged rather than needing a new one.
     */
    public static GearClass of(WeaponClass weaponClass) {
        if (weaponClass == null) return null;
        return switch (weaponClass) {
            case MELEE  -> MELEE;
            case RANGER -> RANGER;
            case MAGE   -> MAGE;
            case SUMMONER -> SUMMONER;
        };
    }
}
