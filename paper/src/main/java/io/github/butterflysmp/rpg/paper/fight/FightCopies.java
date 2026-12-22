package io.github.butterflysmp.rpg.paper.fight;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;

/**
 * A DOWN PLAYER'S COPY (step F9e a): an {@link Mannequin} with his look and name, lying on the floor. It is a
 * {@code LivingEntity} (READ, javap on the pinned paper-api: {@code Mannequin extends LivingEntity}), so every system
 * that treats living things as combatants or mobs must leave it out. They all ask THIS predicate. The list of places is
 * in {@code GATE-fight-revive.md}, each with its test.
 *
 * <p><b>THIS ANSWERS TRUE FOR EVERY MANNEQUIN</b>, and the fight's copies are no longer the only ones: CORRECTED
 * 2026-12-22 (AMENDMENT 2's C6), Levitate's hit box is a Mannequin too ({@code DecoyService.hitBox}). Every consumer was
 * READ for what it does with that hit box, and each one's answer is right for it: {@code LiveTargets.isLive} (not a live
 * body; it also refuses {@code DecoyService.isBody}), {@code FightInstance.onDeath} (not a kill; the hit box never dies,
 * its damage is cancelled), {@code MobNameplateManager.seed} (never seeded), {@code RpgListeners.onCopyAttacked} (no player
 * attack on it), and the selftest's aim ({@code SelfTestDrivers.strikeAlong}) and leftover sweep
 * ({@code SelfTestRun.leftovers}). None treats it as a downed player: the revive, its prompt and the count of the downed
 * read the fight's own record of its copies, never this predicate. So a test that needs THE FIGHT'S copies asks
 * {@link #TAG}, which only {@code FightInstance} sets.
 */
public final class FightCopies {

    private FightCopies() {}

    /** The scoreboard tag on every copy the fight lays. */
    public static final String TAG = "rpg_fight_copy";

    /** Whether this entity is a fight's copy, which no combat system may see. */
    public static boolean isCopy(Entity entity) {
        return entity instanceof Mannequin;
    }
}
