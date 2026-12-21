package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE GATE ASKED WITHOUT A HIT (update 7, 2026-12-21; Ben: "Homing weapons should not target the mage while it is
 * immortal"). {@link DamageGate#refusesNow} is the one decision {@link DamageGate#refuses} makes, asked by the homing
 * pick: it must agree with a hit's answer in every state, and report and spend nothing.
 */
class GateAskedWithoutAHitTest {

    private static final UUID MAGE = UUID.fromString("00000000-0000-0000-0000-0000000000ee");
    private static final UUID DRAGON = UUID.fromString("00000000-0000-0000-0000-0000000000dd");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-0000000000ff");

    @Test
    void itAgreesWithAHitInEveryState_andReportsNothing() {
        DamageGate gate = new DamageGate();
        AtomicBoolean damageable = new AtomicBoolean(false);
        List<String> refused = new ArrayList<>();
        gate.guard(MAGE, new DamageGate.Rule() {
            @Override public boolean damageable() { return damageable.get(); }
            @Override public void refused(double amount, String source) { refused.add(source); }
        });
        assertTrue(gate.refusesNow(MAGE), "immortal: refused");
        assertTrue(gate.refusesNow(MAGE), "asked twice: still refused, nothing spent");
        assertEquals(List.of(), refused, "asking reports nothing");
        assertTrue(gate.refuses(MAGE, 1.0, "hit"), "and a hit agrees");
        damageable.set(true);
        assertFalse(gate.refusesNow(MAGE), "damageable: not refused");
        assertFalse(gate.refuses(MAGE, 1.0, "hit"), "and a hit agrees");
        assertFalse(gate.refusesNow(OTHER), "a body no fight guards is never refused");
        gate.release(MAGE);
        damageable.set(false);
        assertFalse(gate.refusesNow(MAGE), "released: no longer guarded");
        assertEquals(List.of("hit"), refused, "only the hit reported");
    }

    @Test
    void anAllowedHitIsNotRefused_andAskingDoesNotSpendTheAllowance() {
        DamageGate gate = new DamageGate();
        gate.guard(MAGE, new DamageGate.Rule() {
            @Override public boolean damageable() { return false; }
            @Override public void refused(double amount, String source) {}
        });
        gate.allowNext(MAGE);
        assertFalse(gate.refusesNow(MAGE), "the next hit passes, so the body is not refused now");
        assertFalse(gate.refusesNow(MAGE), "asking again spends nothing");
        assertFalse(gate.refuses(MAGE, 1e9, "fixture"), "the hit still passes: the allowance was not spent by asking");
        assertTrue(gate.refusesNow(MAGE), "spent by the hit: refused again");
        assertTrue(gate.refuses(MAGE, 1.0, "melee"));
    }

    /** The dragon's rule as the fight writes it: refused while a Mage is alive or owed (DragonCrossings.refusal). */
    @Test
    void theDragonIsRefusedWhileItsMageIsAliveOrOwed() {
        DamageGate gate = new DamageGate();
        DragonCrossings queue = new DragonCrossings(List.of(0.8, 0.6));
        AtomicBoolean mageAlive = new AtomicBoolean(false);
        gate.guard(DRAGON, new DamageGate.Rule() {
            @Override public boolean damageable() { return queue.refusal(mageAlive.get()) == DragonCrossings.Refusal.NONE; }
            @Override public void refused(double amount, String source) {}
        });
        assertFalse(gate.refusesNow(DRAGON), "nothing owed, no Mage: hurtable");
        queue.observe(0.79);
        assertTrue(gate.refusesNow(DRAGON), "a Mage owed and not landed: refused");
        queue.landed();
        mageAlive.set(true);
        assertTrue(gate.refusesNow(DRAGON), "its Mage alive: refused");
        mageAlive.set(false);
        assertFalse(gate.refusesNow(DRAGON), "its Mage dead: hurtable");
    }
}
