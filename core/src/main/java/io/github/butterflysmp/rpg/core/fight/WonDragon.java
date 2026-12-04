package io.github.butterflysmp.rpg.core.fight;

import java.util.Locale;
import java.util.UUID;

/**
 * THE WON FIGHT'S DRAGON NEITHER DEALS, PUSHES NOR TAKES DAMAGE (P2 on 26.3; Ben, 2026-12-04, choosing (B): "B is good,
 * just keep in mind our current arena doesn't have a podium").
 *
 * <p>WHY: on 26.3 our kill ({@code setHealth(0)}, which {@code CraftLivingEntity} turns into {@code die()}) is followed
 * by vanilla's {@code EnderDragon.handleKillingBlow()}, which sets a dragon not sitting back to health 1 in phase DYING
 * (READ, javap, the 26.3 server jar). It then flies to its podium and dies there, and while it flies its wings and head
 * still push and hurt whatever they touch. Ben chose to let it fly (B, not a second kill), so from the tick the win is
 * recorded until the dragon is removed, every hit it deals, every push it gives and every hit it takes is refused.
 * Vanilla is otherwise left alone: nothing here kills it again, steers it or changes its phase.
 *
 * <p>Pure: the paper side asks it with the fight's own state ({@code won}, its dragon's id) and the id on the other side
 * of the event, and writes {@link #line} when it refuses.
 */
public final class WonDragon {

    private WonDragon() {}

    /** Which of the three a refusal was: a hit it dealt, a push it gave, a hit it took. */
    public enum Kind {
        DEAL("deal"), PUSH("push"), TAKE("take");

        private final String logName;

        Kind(String logName) {
            this.logName = logName;
        }

        public String logName() {
            return logName;
        }
    }

    /**
     * Is this refused? Only once the fight is won, and only when {@code party} (the dealer, the pusher, or the one hit)
     * is this fight's dragon.
     */
    public static boolean refuses(boolean won, UUID dragon, UUID party) {
        return won && dragon != null && dragon.equals(party);
    }

    /**
     * The trace line of one refusal: {@code FIGHT won-dragon refused kind=<deal|push|take> t=<fight tick>
     * dragon=<uuid> other=<who or what> amount=<%.3f>}.
     */
    public static String line(Kind kind, long tick, UUID dragon, String other, double amount) {
        return String.format(Locale.ROOT, "FIGHT won-dragon refused kind=%s t=%d dragon=%s other=%s amount=%.3f",
                kind.logName(), tick, dragon, other, amount);
    }
}
