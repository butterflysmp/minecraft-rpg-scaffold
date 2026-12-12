package io.github.butterflysmp.rpg.core.combat;

import java.util.OptionalDouble;

/**
 * A PUNCH: a player's melee hit on a mob while his main hand holds NO WEAPON OF OURS. Ben, 2026-12-12: <i>"Yes punching
 * should do 5."</i> Until that day an empty hand dealt nothing of ours (weapon-only melee, decided 2026-07-29).
 *
 * <p><b>What counts</b> (the seat's P1, 2026-12-12): the hand holds nothing, a tool of ours, or anything untagged (dirt,
 * a stick, an unconverted vanilla axe). An item carrying a weapon id is NEVER a punch, whatever it is: a melee weapon
 * swings as itself; a staff, a bow, any weapon with no melee trigger deals nothing, as before; a broken one is cancelled
 * before this is asked. That includes an item whose weapon id names no loaded weapon (a deleted dev weapon still in an
 * inventory): it has a weapon id, so it is not a punch, and it deals nothing, as before.
 *
 * <p><b>The amount is FLAT</b> (P3): the authored number, and this function adds or multiplies nothing. It takes no
 * level, class, accessory, crit, Strength, enchant, gear score or charge because no such input reaches it; the listener
 * hands the result straight to the damage seam ({@code PunchWiringSignatureTest} holds that line).
 *
 * <p>A sealed interface ({@code permits} lists every kind there may be) and records (a class whose fields are fixed at
 * construction), so a {@code switch} over {@link Held} must name every kind and the compiler says when one is missing.
 */
public final class Punch {

    private Punch() {}

    /** What the attacker's main hand holds, as far as a punch is concerned. */
    public sealed interface Held permits Held.Nothing, Held.Tool, Held.Untagged, Held.Weapon {

        /** An empty hand. */
        record Nothing() implements Held {}

        /** A tool of ours (it carries a tool id, never a weapon id). */
        record Tool(String toolId) implements Held {}

        /** Anything that is not ours: dirt, a stick, an unconverted vanilla item. */
        record Untagged() implements Held {}

        /**
         * An item carrying one of our weapon ids. {@code meleeTrigger}: its definition was found and it has a vanilla
         * melee trigger. {@code broken}: its durability is spent.
         */
        record Weapon(String weaponId, boolean broken, boolean meleeTrigger) implements Held {}
    }

    /** What a landed, claimed swing does, by what the hand holds. */
    public enum Outcome {
        /** The flat punch. */
        PUNCH,
        /** A melee weapon of ours: its own basic attack, as before. */
        WEAPON_SWING,
        /** A weapon of ours with no melee trigger, or a broken one: nothing of ours, as before. */
        NOTHING
    }

    /** The decision. Pure: the hand alone decides it. */
    public static Outcome decide(Held held) {
        return switch (held) {
            case Held.Nothing nothing -> Outcome.PUNCH;
            case Held.Tool tool -> Outcome.PUNCH;
            case Held.Untagged untagged -> Outcome.PUNCH;
            case Held.Weapon weapon -> weapon.broken() || !weapon.meleeTrigger() ? Outcome.NOTHING : Outcome.WEAPON_SWING;
        };
    }

    /**
     * The punch's damage for this hand: the authored {@code punchDamage} when {@link #decide} says {@link Outcome#PUNCH},
     * otherwise empty. Empty too when no punch damage was loaded ({@code punchDamage} empty), so a refused content value
     * leaves a punch dealing nothing, as before 2026-12-12.
     */
    public static OptionalDouble damage(Held held, OptionalDouble punchDamage) {
        return decide(held) == Outcome.PUNCH ? punchDamage : OptionalDouble.empty();
    }

    /** The {@code PLAYERHIT} line's source for a punch. */
    public static final String SOURCE = "punch";

    /**
     * A punch as a {@link TracedHit}, for the same {@code PLAYERHIT} line {@code /rpg mobtrace} prints for every weapon
     * hit: source {@code punch}, element {@code null}, never a crit, and the BASELINE score (which scales nothing; a
     * punch reads no score). CC'S CALL 2026-12-12, so the stack's gate has a witness for a punch.
     */
    public static TracedHit traced(java.util.UUID attacker, java.util.UUID victim, double sent) {
        return new TracedHit(attacker, SOURCE, victim, null, sent, false,
                io.github.butterflysmp.rpg.core.weapon.GearScore.BASELINE);
    }
}
