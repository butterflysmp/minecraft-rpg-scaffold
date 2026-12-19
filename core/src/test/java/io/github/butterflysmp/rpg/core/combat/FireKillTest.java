package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A FIRE-ELEMENT KILLING HIT LEAVES THE MOB ALIGHT, SO VANILLA COOKS ITS FOOD (Ben's bug, 2026-12-18: "Killing a mob
 * with a flint staff doesn't yield the cooked variant of food"). Two halves: {@link FireKill#cooks}, which hit is a
 * cooking one, and {@link FireKill#die}, what happens to the body's fire around the death. The real mob, the real
 * {@code setHealth(0)} and the drop list are a server's; this is the rule both run on.
 */
class FireKillTest {

    /** A DAMAGE change, landing 12 of 100, wearing {@code element}. */
    private static HealthChange hit(boolean reachedZero, boolean targetIsPlayer, String element) {
        return new HealthChange(UUID.randomUUID(), targetIsPlayer, HealthChange.Kind.DAMAGE, 12.0,
                UUID.randomUUID(), true, reachedZero ? 0 : 88, 100, reachedZero, false, element);
    }

    @Test
    void aFireHitThatKillsAMobCooks() {
        assertTrue(FireKill.cooks(hit(true, false, "fire")));
    }

    @Test
    void aKillingHitOfAnyOtherElementDoesNotCook() {
        // Every other element shipped content authors today, and no element at all (a burn tick, the vanilla boundary).
        for (String other : new String[] {"kinetic", "nature", "undead", "void", "water", "wither", null}) {
            assertFalse(FireKill.cooks(hit(true, false, other)), "element " + other);
        }
    }

    @Test
    void aFireHitThatDoesNotKillDoesNotCook() {
        assertFalse(FireKill.cooks(hit(false, false, "fire")));
    }

    @Test
    void aPlayerIsNeverSetAlightByThis() {
        assertFalse(FireKill.cooks(hit(true, true, "fire")));
    }

    @Test
    void aHealOrAMaxChangeNeverCooks() {
        // Neither carries reachedZero today; this holds the rule to DAMAGE whatever a later change carries.
        for (HealthChange.Kind kind : new HealthChange.Kind[] {HealthChange.Kind.HEAL, HealthChange.Kind.MAX_CHANGE}) {
            HealthChange c = new HealthChange(UUID.randomUUID(), false, kind, 12.0,
                    UUID.randomUUID(), true, 0, 100, true, false, "fire");
            assertFalse(FireKill.cooks(c), kind.name());
        }
    }

    /** A body whose death is the runnable handed to die(): it records the fire ticks the death saw. */
    private static final class FakeBody implements FireKill.Body {
        int ticks;
        boolean dies;
        boolean dead;
        int ticksAtDeath = Integer.MIN_VALUE;

        FakeBody(int ticks, boolean dies) {
            this.ticks = ticks;
            this.dies = dies;
        }

        @Override public int fireTicks() { return ticks; }
        @Override public void fireTicks(int ticks) { this.ticks = ticks; }
        @Override public boolean dead() { return dead; }

        Runnable death() {
            return () -> {
                ticksAtDeath = ticks;
                dead = dies;
            };
        }
    }

    @Test
    void anUnlitBodyKilledByFireIsAlightWhenItDies() {
        FakeBody body = new FakeBody(-1, true);
        FireKill.die(true, body, body.death());
        assertEquals(FireKill.DEATH_FIRE_TICKS, body.ticksAtDeath, "alight at the death, so the loot table sees it");
        assertTrue(body.dead);
        assertEquals(FireKill.DEATH_FIRE_TICKS, body.ticks, "a corpse keeps its flame");
    }

    @Test
    void aBodyThatIsNotCookedDiesWithItsFireUntouched() {
        FakeBody body = new FakeBody(-1, true);
        FireKill.die(false, body, body.death());
        assertEquals(-1, body.ticksAtDeath);
        assertEquals(-1, body.ticks);
    }

    @Test
    void aBodyAlreadyAlightIsLeftExactlyAsItWas() {
        // 7 and 300 sit either side of DEATH_FIRE_TICKS: neither is raised nor lowered.
        for (int lit : new int[] {7, 300}) {
            FakeBody body = new FakeBody(lit, true);
            FireKill.die(true, body, body.death());
            assertEquals(lit, body.ticksAtDeath, "lit " + lit);
            assertEquals(lit, body.ticks, "lit " + lit);
        }
    }

    @Test
    void aDeathThatDidNotHappenPutsTheFireBack() {
        // A cancelled EntityDeathEvent revives the body: it must not walk away burning, taking vanilla's fire damage.
        FakeBody body = new FakeBody(-1, false);
        FireKill.die(true, body, body.death());
        assertEquals(FireKill.DEATH_FIRE_TICKS, body.ticksAtDeath, "it was alight when the death was tried");
        assertFalse(body.dead);
        assertEquals(-1, body.ticks, "restored to exactly what it had");
    }

    @Test
    void aDeathThatThrowsStillPutsTheFireBack() {
        FakeBody body = new FakeBody(0, false);
        assertThrows(IllegalStateException.class, () -> FireKill.die(true, body, () -> {
            throw new IllegalStateException("refused");
        }));
        assertEquals(0, body.ticks);
    }

    @Test
    void theFireLastsLongEnoughToBeSeenAndIsPositive() {
        assertTrue(FireKill.DEATH_FIRE_TICKS > 0, "isOnFire needs remainingFireTicks > 0");
    }
}
