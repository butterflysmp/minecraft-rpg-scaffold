package io.github.butterflysmp.rpg.core.party;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * PARTY MEMBERS GLOW FOR THEIR TEAMMATES, GREEN, ORANGE OR RED BY HEALTH (update 7, 2026-12-21). Ben: <i>"The old repo
 * party system party members had glowing for teammates and the color of the glow changed based on how much health they
 * had. I want that"</i>. Every decision is here, pure; the paper side only sends what {@link #plan} says.
 *
 * <p><b>THE QUANTITY</b> (CLAUDE.md, NAME THE QUANTITY): a player's CURRENT custom health over his MAXIMUM custom health,
 * from the house's stats store ({@code CombatantStats.current} and {@code max}), the same two numbers the party sidebar
 * shows. It is continuous (a double, moved by every hit and every heal), and every player has it: a player is registered
 * in the store at join and at respawn. A maximum of 0 or less (no maximum known) reads GREEN.
 */
public final class PartyGlow {

    private PartyGlow() {}

    /** The three colours, named as the client's team colours are. Ben calls GOLD orange. */
    public enum Colour { GREEN, GOLD, RED }

    /** Ben's "I want that" (2026-12-21), the old game's band: at 60% or more of his maximum health, GREEN. */
    public static final double GREEN_AT = 0.60;

    /** Ben's "I want that" (2026-12-21), the old game's band: at 30% or more (and under 60%), GOLD; below, RED. */
    public static final double GOLD_AT = 0.30;

    /** The entity-data index of the shared flags byte (on fire, sneaking, ..., glowing), and the glowing bit in it. */
    public static final int FLAGS_INDEX = 0;
    public static final int ON_FIRE = 0x01, SNEAKING = 0x02, SPRINTING = 0x08, SWIMMING = 0x10, INVISIBLE = 0x20,
            GLOWING = 0x40, GLIDING = 0x80;

    /** Current over max; 1 when there is no maximum (so it reads GREEN). */
    public static double fraction(double current, double max) {
        return max <= 0 ? 1.0 : current / max;
    }

    /** G1 (a): the colour of his health. */
    public static Colour colour(double current, double max) {
        double f = fraction(current, max);
        if (f >= GREEN_AT) return Colour.GREEN;
        if (f >= GOLD_AT) return Colour.GOLD;
        return Colour.RED;
    }

    /**
     * G1 (b): does {@code viewer} see {@code target} glow? Not himself, both online, in the same party, and (the seat's
     * R4, 2026-12-21) the target is on NO team the viewer's client already knows ({@code onATeam}): our client-only team
     * would move him off it, and the server's later removal from its own team could make that client throw. No glow is
     * the safe failure.
     */
    public static boolean sees(UUID viewer, UUID target, Predicate<UUID> online, BiPredicate<UUID, UUID> sameParty,
                               BiPredicate<UUID, UUID> onATeam) {
        return qualifies(viewer, target, online, sameParty) && !onATeam.test(viewer, target);
    }

    /** R4's trace reason: the pair would qualify, and only the team stops it ({@code why=on-a-team}). */
    public static boolean blockedByTeam(UUID viewer, UUID target, Predicate<UUID> online,
                                        BiPredicate<UUID, UUID> sameParty, BiPredicate<UUID, UUID> onATeam) {
        return qualifies(viewer, target, online, sameParty) && onATeam.test(viewer, target);
    }

    private static boolean qualifies(UUID viewer, UUID target, Predicate<UUID> online, BiPredicate<UUID, UUID> sameParty) {
        return !viewer.equals(target) && online.test(viewer) && online.test(target) && sameParty.test(viewer, target);
    }

    /**
     * R2: should a health change heard at {@code now} (after {@code was}) reconcile? Only for a member whose bucket
     * moved. The caller records {@code now} for EVERY player first, so the record never goes stale while he is in no
     * party.
     */
    public static boolean bucketMoved(Colour was, Colour now, boolean inParty) {
        return inParty && was != now;
    }

    /**
     * Every viewer who sees anyone, mapped to each target he sees and that target's colour. A viewer who sees nobody has
     * no entry. {@code colour} is asked only for a target someone sees.
     */
    public static Map<UUID, Map<UUID, Colour>> view(Collection<UUID> players, Predicate<UUID> online,
                                                    BiPredicate<UUID, UUID> sameParty, BiPredicate<UUID, UUID> onATeam,
                                                    Function<UUID, Colour> colour) {
        Map<UUID, Map<UUID, Colour>> out = new HashMap<>();
        for (UUID v : players) {
            Map<UUID, Colour> his = new HashMap<>();
            for (UUID t : players) if (sees(v, t, online, sameParty, onATeam)) his.put(t, colour.apply(t));
            if (!his.isEmpty()) out.put(v, Map.copyOf(his));
        }
        return Map.copyOf(out);
    }

    /** One viewer and one target, with the colour sent (for a stop: the colour he was last sent). */
    public record Pair(UUID viewer, UUID target, Colour colour) {}

    /** What to send to go from one view to the next: pairs that begin, pairs that end, and pairs whose colour moved. */
    public record Plan(List<Pair> start, List<Pair> stop, List<Pair> recolour) {
        public Plan {
            start = List.copyOf(start);
            stop = List.copyOf(stop);
            recolour = List.copyOf(recolour);
        }
    }

    /** G5: the difference between what each viewer was last sent and what he should see now. Unchanged pairs send nothing. */
    public static Plan plan(Map<UUID, Map<UUID, Colour>> before, Map<UUID, Map<UUID, Colour>> after) {
        List<Pair> start = new ArrayList<>(), stop = new ArrayList<>(), recolour = new ArrayList<>();
        after.forEach((v, targets) -> targets.forEach((t, c) -> {
            Colour was = before.getOrDefault(v, Map.of()).get(t);
            if (was == null) start.add(new Pair(v, t, c));
            else if (was != c) recolour.add(new Pair(v, t, c));
        }));
        before.forEach((v, targets) -> targets.forEach((t, c) -> {
            if (!after.getOrDefault(v, Map.of()).containsKey(t)) stop.add(new Pair(v, t, c));
        }));
        return new Plan(start, stop, recolour);
    }

    /** G3: the flags byte with the glowing bit ADDED; every other bit, and a real glow, left as they are. */
    public static byte withGlow(byte flags) {
        return (byte) (flags | GLOWING);
    }
}
