package io.github.butterflysmp.rpg.core.fight;

import java.util.Optional;

/**
 * THE END WORLD'S START, AND WHO IT REFUSES (the seat's Eye brief, amendment 3, Q1 and Q8, 2026-12-21). Asked by
 * {@code FightFixtures.finishEndStart} on the tick it would start the arena. The three terms that refusal already had keep
 * their order: the entrant offline, an arena already running, the entrant in a fight world. Two are new: the entrant
 * DEAD (Q8: a dead player cannot be moved into the arena, and would hold it open with nobody in it), read right after
 * offline; and the Rift's HOLDER no longer online, alive and holding the Eye (Q1), read last. A refusal leaves behind
 * what the offline refusal always did.
 */
public final class EntrantCheck {

    private EntrantCheck() {}

    /** Why the start is refused, as the log's {@code why=}, or empty when the arena starts. */
    public static Optional<String> refusedAtStart(boolean online, boolean dead, boolean arenaRunning,
                                                  boolean inFightWorld, boolean holderReady) {
        if (!online) return Optional.of("offline");
        if (dead) return Optional.of("dead");
        if (arenaRunning) return Optional.of("arena-running");
        if (inFightWorld) return Optional.of("in-fight-world");
        if (!holderReady) return Optional.of("holder-lost");
        return Optional.empty();
    }
}
