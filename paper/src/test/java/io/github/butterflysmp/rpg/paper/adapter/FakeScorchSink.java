package io.github.butterflysmp.rpg.paper.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A {@link ScorchSink} that RECORDS every tick rather than dealing one, so a test can assert the
 * amount, the credit and -- critically -- the TIMING of each.
 *
 * Records the fake clock's tick at each burn, which is what makes the lifetime assertions possible.
 * This is the FakeWorld-discarded-delayTicks lesson applied forward: a sink that captured only
 * "how many" and "how much" would let an 8-second status that lives 9 seconds pass green, because the
 * tick COUNT is identical in both.
 */
final class FakeScorchSink implements ScorchSink {

    /** The victim's custom max. Mutable so a test can move it mid-burn. */
    double maxHealth;

    private final FakeTickTarget clock;

    /** One recorded burn: what it dealt, who it credited, WHEN, and the element it was MARKED with. */
    record Burn(double amount, UUID applierId, long atTick, String element) {}

    final List<Burn> burns = new ArrayList<>();

    FakeScorchSink(FakeTickTarget clock, double maxHealth) {
        this.clock = clock;
        this.maxHealth = maxHealth;
    }

    /**
     * Make {@link #deal} throw, so the scorch loop's body fails.
     *
     * <p>Added 2026-09-24 for the loop-isolation rows. Dealing damage is the ONLY thing the scorch
     * body does that touches anything outside itself, so it is both the realistic failure and the
     * only injectable one. Not one-shot: a scorch that kept ticking would burn again, and this row
     * wants that to be visible rather than silently absorbed.
     */
    boolean throwOnDeal = false;

    double victimMaxHealth() { return maxHealth; }   // no longer on the seam (2026-12-20); kept for old fixtures

    /** What DOTTICK reports as the victim's type. A zombie, as the gate rows' victims are. */
    String victimType = "zombie";

    @Override public String victimType() { return victimType; }

    @Override public void deal(double amount, UUID applierId, String element) {
        if (throwOnDeal) throw new IllegalStateException("staged failure inside deal");
        burns.add(new Burn(amount, applierId, clock.now(), element));
    }

    /** What the body reads as at the next ask: dry unless a row stages it wet. */
    java.util.Optional<io.github.butterflysmp.rpg.core.combat.Douse.Cause> wet = java.util.Optional.empty();

    /** How many times the flame was cleared. */
    int flameClears = 0;

    @Override public java.util.Optional<io.github.butterflysmp.rpg.core.combat.Douse.Cause> wet() { return wet; }

    @Override public void clearFlame() { flameClears++; }

    int count() { return burns.size(); }

    double totalDealt() { return burns.stream().mapToDouble(Burn::amount).sum(); }

    /** The tick the last burn landed on -- the lifetime assertions read this. */
    long lastBurnTick() { return burns.get(burns.size() - 1).atTick(); }
}
