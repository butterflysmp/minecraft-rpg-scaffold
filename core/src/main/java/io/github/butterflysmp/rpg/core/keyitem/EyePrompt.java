package io.github.butterflysmp.rpg.core.keyitem;

import io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * THE EYE'S PROMPT AND CHECK, THEIR PURE DECISIONS (the seat's Eye brief, R2 to R4, 2026-12-21). The paper side reads the
 * world into booleans and asks here; nothing here touches a player.
 */
public final class EyePrompt {

    private EyePrompt() {}

    /**
     * R2: why the holder's prompt does not open, in the brief's order, or empty when it opens.
     *
     * @param loaded      the Dragon Fight is loaded
     * @param riftOrCheck a Rift is open, or a ready check runs (one Rift at a time, so one check)
     * @param arenaBusy   an arena fight is running or being prepared ({@code openRift}'s own test)
     * @param inFight     he is already taking part in a fight (he stands in a fight world)
     */
    public static Optional<Msg> refusal(boolean loaded, boolean riftOrCheck, boolean arenaBusy, boolean inFight) {
        if (!loaded) return Optional.of(EyeWords.NOT_LOADED);
        if (riftOrCheck || arenaBusy) return Optional.of(EyeWords.BUSY);
        if (inFight) return Optional.of(EyeWords.IN_A_FIGHT);
        return Optional.empty();
    }

    /** R4: why the holder is lost, and the check (or the pull) ends with nobody pulled. */
    public enum Lost { QUIT, DIED, NO_EYE }

    /**
     * R4: the holder is lost (he quit, died, or holds no Eye); empty while he may go on. Asked each second and at each
     * choice during the check, at its end, and before every door call that can become the Rift's first arrival (amendment
     * 2, P2-1 b to d). No Rift is open during the check, so nothing about a Rift is asked here.
     */
    public static Optional<Lost> lost(boolean online, boolean dead, boolean hasEye) {
        if (!online) return Optional.of(Lost.QUIT);
        if (dead) return Optional.of(Lost.DIED);
        if (!hasEye) return Optional.of(Lost.NO_EYE);
        return Optional.empty();
    }

    /**
     * Why the check's end opens no Rift: {@code why} is a {@link Lost} name, or {@code REFUSED} for one of R2's questions,
     * and {@code line} is what the holder and every asked member are told. (A record is a small immutable value class: its
     * fields, constructor, equals and toString are written by the compiler.)
     */
    public record Stop(String why, Msg line) {}

    /**
     * Amendment 2's P2-1 c, at the check's end, in this order: the holder is verified (online, alive, holds the Eye),
     * else R4's line; then R2's questions are asked once more (the fight loaded, no Rift open, the arena not busy, he is not
     * in a fight world), else that question's own line. Empty: the Rift opens with the dragon and the pull begins.
     */
    public static Optional<Stop> atCheckEnd(boolean online, boolean dead, boolean hasEye, boolean loaded, boolean riftOpen,
                                            boolean arenaBusy, boolean inFight) {
        Optional<Lost> lost = lost(online, dead, hasEye);
        if (lost.isPresent()) return Optional.of(new Stop(lost.get().name(), EyeWords.RIFT_NOT_OPENED));
        return refusal(loaded, riftOpen, arenaBusy, inFight).map(line -> new Stop("REFUSED", line));
    }

    /**
     * Amendment 2's P2-1 f: is this drop refused? Only a key item of ours, and only while HIS pull is pending (from the
     * pull's start until its first arrival or its end), so the Eye that pays for the fight cannot leave by a drop.
     */
    public static boolean refusesDrop(boolean hisPullPending, boolean keyItem) {
        return hisPullPending && keyItem;
    }

    /**
     * R2 with E5: does THIS hand's right click open the prompt? The main hand's Eye does. The off hand's does only when the
     * main hand is EMPTY (amendment 2, P2-2, SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): with anything in the main hand,
     * the off hand's Eye is still cancelled (by the listener) and nothing opens. So one click never opens two prompts.
     */
    public static boolean opensFrom(boolean mainHand, boolean mainHandEmpty, boolean thisHandHoldsKey) {
        return thisHandHoldsKey && (mainHand || mainHandEmpty);
    }

    /**
     * R3: who is asked: every OTHER member of his party who is online AND ALIVE now, in the party's order. A member dead
     * when the check starts is not asked (amendment 2, P2-3, SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN).
     */
    public static List<UUID> asked(List<UUID> members, UUID holder, Predicate<UUID> online, Predicate<UUID> dead) {
        List<UUID> out = new ArrayList<>();
        for (UUID m : members) {
            if (!m.equals(holder) && online.test(m) && !dead.test(m) && !out.contains(m)) out.add(m);
        }
        return out;
    }

    /**
     * Amendment 3's Q2 (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): why an ACCEPTER is not sent at the check's end, or
     * empty when he is: he must be online, alive and still in the holder's party on that tick.
     */
    public static Optional<String> notPulled(boolean online, boolean dead, boolean stillInHisParty) {
        if (!online) return Optional.of("quit");
        if (dead) return Optional.of("dead");
        if (!stillInHisParty) return Optional.of("left-party");
        return Optional.empty();
    }

    /** R4: why an asked member counts as an opt out now (SEAT PLACEHOLDER 2026-12-21), or empty while he may choose. */
    public static Optional<String> memberGone(boolean online, boolean stillInHisParty) {
        if (!online) return Optional.of("quit");
        if (!stillInHisParty) return Optional.of("left-party");
        return Optional.empty();
    }

    /** R3 (SEAT PLACEHOLDER look): the clock's amount is the seconds left, 1 to 64 (an amount of 0 would be air). */
    public static int clockAmount(int seconds) {
        return Math.max(1, Math.min(64, seconds));
    }
}
