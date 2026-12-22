package io.github.butterflysmp.rpg.core.waypoint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * THE PARTY READY CHECK (the seat's Eye brief, R1, 2026-12-21), pure, on an injected tick clock as {@link WaypointBook}
 * is. Ben: "Holder opens, members can accept or opt out. There will be a 30 second timer to allow all players to have
 * time to accept or opt out. IF all party memebrs choose before the timer runs out, all party members that accept are
 * pulled into the arena at the same time."
 *
 * <ul>
 *   <li>ONE CHECK AT A TIME (there is one Rift at a time): {@link #start} is refused while one runs.</li>
 *   <li>WHO WAS ASKED is fixed at the start, in the party's order, the holder left out: he counts as accepted. A member
 *       who joins the party later is not asked (SEAT PLACEHOLDER 2026-12-21).</li>
 *   <li>A CHOICE IS FINAL: ACCEPT or OPT_OUT, once.</li>
 *   <li>IT ENDS ({@link #poll}) when every asked member has chosen, or at the deadline, {@link #DEADLINE_TICKS} after the
 *       start; no choice by then is an opt out (SEAT PLACEHOLDER 2026-12-21). The end gives who is pulled: the holder
 *       first, then each accepter in the order asked.</li>
 *   <li>{@link #abandon} ends it with nobody pulled (the holder was lost: R4).</li>
 * </ul>
 *
 * <p>Nothing is stored against a party: the check holds the people asked, and nothing outlives it. In memory only.
 *
 * <p><b>Threads.</b> Every method is {@code synchronized}; the paper side calls it from the main thread.
 */
public final class ReadyCheck {

    /** Ben: "There will be a 30 second timer". 30 seconds of 20 ticks. */
    public static final long DEADLINE_TICKS = 600;

    public enum Choice { ACCEPT, OPT_OUT }

    /** How a check ended. */
    public enum End { ALL_CHOSEN, TIMED_OUT }

    /**
     * A check's end.
     *
     * @param pulled    the holder, then every accepter in the order asked
     * @param optedOut  everyone else asked: an opt out, or no choice by the deadline
     */
    public record Ended(End end, UUID holder, List<UUID> pulled, List<UUID> optedOut) {}

    /** What a choice did. */
    public enum Answer { RECORDED, ALREADY_CHOSEN, NOT_ASKED, NO_CHECK }

    private final LongSupplier now;
    private UUID holder;
    private List<UUID> asked = List.of();
    private long deadline;
    private final Map<UUID, Choice> choices = new LinkedHashMap<>();

    public ReadyCheck(LongSupplier now) {
        this.now = now;
    }

    /**
     * A check for {@code holder}, asking {@code party} (in its order; the holder and any repeat are left out). False,
     * changing nothing, while one runs.
     */
    public synchronized boolean start(UUID holder, List<UUID> party) {
        if (this.holder != null) return false;
        List<UUID> out = new ArrayList<>();
        for (UUID id : party) if (!id.equals(holder) && !out.contains(id)) out.add(id);
        this.holder = holder;
        this.asked = List.copyOf(out);
        this.deadline = now.getAsLong() + DEADLINE_TICKS;
        this.choices.clear();
        return true;
    }

    /** The running check's holder, if one runs. */
    public synchronized Optional<UUID> holder() {
        return Optional.ofNullable(holder);
    }

    /** Who was asked, in order; empty when none runs. */
    public synchronized List<UUID> asked() {
        return holder == null ? List.of() : asked;
    }

    public synchronized Optional<Choice> choiceOf(UUID who) {
        return Optional.ofNullable(choices.get(who));
    }

    /** {@code who} chooses, once. */
    public synchronized Answer choose(UUID who, Choice choice) {
        if (holder == null) return Answer.NO_CHECK;
        if (!asked.contains(who)) return Answer.NOT_ASKED;
        if (choices.containsKey(who)) return Answer.ALREADY_CHOSEN;
        choices.put(who, choice);
        return Answer.RECORDED;
    }

    public synchronized long ticksLeft() {
        return holder == null ? 0 : Math.max(0, deadline - now.getAsLong());
    }

    /** The seconds shown: the ticks left rounded UP, so a screen never reads 0 while a choice can still be made. */
    public synchronized int secondsLeft() {
        return (int) ((ticksLeft() + 19) / 20);
    }

    /** Ends the check when everyone asked has chosen or the deadline is reached; empty otherwise, and when none runs. */
    public synchronized Optional<Ended> poll() {
        if (holder == null) return Optional.empty();
        boolean all = choices.size() == asked.size();
        boolean late = now.getAsLong() >= deadline;
        if (!all && !late) return Optional.empty();
        List<UUID> pulled = new ArrayList<>();
        List<UUID> out = new ArrayList<>();
        pulled.add(holder);
        for (UUID id : asked) {
            if (choices.get(id) == Choice.ACCEPT) pulled.add(id);
            else out.add(id);
        }
        Ended e = new Ended(all ? End.ALL_CHOSEN : End.TIMED_OUT, holder, List.copyOf(pulled), List.copyOf(out));
        clear();
        return Optional.of(e);
    }

    /** The check ends with nobody pulled. False when none runs. */
    public synchronized boolean abandon() {
        if (holder == null) return false;
        clear();
        return true;
    }

    private void clear() {
        holder = null;
        asked = List.of();
        choices.clear();
    }
}
