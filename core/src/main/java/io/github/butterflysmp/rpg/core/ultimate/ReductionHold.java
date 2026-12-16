package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.combat.DamageReductions;

import java.util.UUID;

/**
 * W3: #560's reduction, held open by the window. Opened through its one door ({@link DamageReductions#openUltimate}),
 * whose fraction is melee.yml's, and closed through it on every end.
 */
public final class ReductionHold implements WindowHold {

    private final DamageReductions reductions;

    public ReductionHold(DamageReductions reductions) {
        this.reductions = reductions;
    }

    @Override
    public void open(UUID who, WindowContext ctx) {
        reductions.openUltimate(who);
    }

    @Override
    public void close(UUID who, UltimateWindow.End why) {
        reductions.close(who);
    }
}
