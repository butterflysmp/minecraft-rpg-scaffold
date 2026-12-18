package io.github.butterflysmp.rpg.core.fight;

import io.github.butterflysmp.rpg.core.loot.CascadeLoot;
import io.github.butterflysmp.rpg.core.loot.CascadeTable;
import io.github.butterflysmp.rpg.core.loot.PoolPick;
import io.github.butterflysmp.rpg.core.weapon.Rarity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/**
 * F11, THE DRAGON FIGHT'S REWARD (the seat's brief, 2026-12-18; Ben, 2026-11-18: "we will keep one guaranteed item per
 * player but I want to build a cascading loot table system for all drops"). The pure half: who is paid, one roll each,
 * and the log lines. The paper side gathers the candidates, mints, and delivers.
 * <ul>
 *   <li><b>Who is paid</b> (SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN): every ENTRANT still in the fight at the moment the
 *       dragon dies, DOWNED INCLUDED, each once. A player who left or quit is no longer an entrant; an onlooker in the
 *       world never was one; neither is paid. An entrant who is offline is not paid (he cannot be handed an item).</li>
 *   <li><b>One roll each</b>, his own, by the random the caller passes in: {@link CascadeLoot#roll}, in the payees'
 *       order.</li>
 * </ul>
 * Each record below is a Java {@code record}: an immutable value whose fields, constructor, {@code equals} and accessors
 * the compiler writes.
 */
public final class FightRewards {

    private FightRewards() {}

    /**
     * One player the paper side found at the dragon's death: an entrant (with whether he is down and online), or a
     * player in the fight's world who is not an entrant.
     */
    public record Candidate(UUID id, String name, boolean entrant, boolean down, boolean online) {}

    /** One player to be paid; {@code down} is carried for the log and the gate, never to refuse him. */
    public record Payee(UUID id, String name, boolean down) {}

    /** One payee's roll. */
    public record Paid(Payee payee, CascadeLoot.Result result) {}

    /**
     * Where a reward went: into his inventory, HELD by the fight until his return (it did not fit and he stood in the
     * fight's world, which is deleted at its end), at his feet (it did not fit and he stood outside the fight's world),
     * or nowhere (the roll gave nothing, or there was no item or player to give it to).
     */
    public enum Delivery {
        INVENTORY, HELD, FEET, NONE;

        public String fileName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** RULE 3: each online entrant, downed included, once, in the order given. Nobody else. */
    public static List<Payee> payees(List<Candidate> candidates) {
        List<Payee> out = new ArrayList<>();
        Set<UUID> seen = new LinkedHashSet<>();
        for (Candidate c : candidates) {
            if (!c.entrant() || !c.online()) continue;
            if (!seen.add(c.id())) continue;
            out.add(new Payee(c.id(), c.name(), c.down()));
        }
        return Collections.unmodifiableList(out);
    }

    /** ONE roll per payee, in order, each by {@link CascadeLoot#roll} on the same table, pools and random. */
    public static List<Paid> roll(List<Payee> payees, CascadeTable table, Map<Rarity, List<String>> pools,
                                  DoubleSupplier random, PoolPick pick) {
        List<Paid> out = new ArrayList<>();
        for (Payee p : payees) {
            out.add(new Paid(p, CascadeLoot.roll(table, pools, random, pick)));
        }
        return Collections.unmodifiableList(out);
    }

    /**
     * Whether a roll of this source ALWAYS gives an item: its last tier is guaranteed (chance 1.0) and that tier's pool
     * is not empty. A landed tier with an empty pool falls through, so a guaranteed tier with no pool would fall through
     * to nothing. A fight's reward source must pass this, or the fight file is refused at load.
     */
    public static boolean alwaysGives(CascadeTable table, Map<Rarity, List<String>> pools) {
        if (!table.guaranteed()) return false;
        Rarity last = table.tiers().get(table.tiers().size() - 1).rarity();
        List<String> pool = pools.get(last);
        return pool != null && !pool.isEmpty();
    }

    /**
     * WHAT IS GIVEN, per rarity: unlike {@link CascadeTable#trueOdds}, a tier with an empty pool gives nothing and its
     * landing goes on to the next tier, so its share moves down. Only rarities that can give appear.
     */
    public static Map<Rarity, Double> givenOdds(CascadeTable table, Map<Rarity, List<String>> pools) {
        Map<Rarity, Double> out = new EnumMap<>(Rarity.class);
        double reach = 1.0;
        for (CascadeTable.Tier t : table.tiers()) {
            List<String> pool = pools.get(t.rarity());
            if (pool == null || pool.isEmpty()) continue; // lands or misses, the next tier is rolled either way
            out.put(t.rarity(), reach * t.chance());
            reach *= 1.0 - t.chance();
        }
        return Collections.unmodifiableMap(out);
    }

    /** One per roll: {@code FIGHT reward player= source= rarity= item= fell_through=[..] delivered= t=}. */
    public static String rewardLine(String player, String source, CascadeLoot.Result result, Delivery delivered, long t) {
        List<String> fell = new ArrayList<>();
        for (Rarity r : result.fellThrough()) fell.add(name(r));
        return "FIGHT reward player=" + player + " source=" + source + " rarity="
                + (result.rarity() == null ? "none" : name(result.rarity())) + " item="
                + (result.item() == null ? "none" : result.item()) + " fell_through=" + fell + " delivered="
                + delivered.fileName() + " t=" + t;
    }

    /** One per held reward handed over on his return: where he was, and whether it went in or fell at his feet. */
    public static String handedLine(String player, String item, String why, String world, Delivery delivered) {
        return "FIGHT reward-handed player=" + player + " item=" + item + " why=" + why + " world=" + world
                + " delivered=" + delivered.fileName();
    }

    /** A held reward NOT handed over at a return (he was still in a fight world, or offline): it stays held. */
    public static String keptLine(String player, String item, String why, String world, String reason) {
        return "FIGHT reward-kept player=" + player + " item=" + item + " why=" + why + " world=" + world
                + " reason=" + reason;
    }

    /** One per win with a reward: how many entrants, how many were paid an item, and how many of those are held. */
    public static String summaryLine(long t, int entrants, int paid, int held) {
        return "FIGHT rewards t=" + t + " entrants=" + entrants + " paid=" + paid + " held=" + held;
    }

    /** D4 (amendment 1, 2026-12-18): a fight that names a reward and pays nobody says so, and why. */
    public static String noneLine(long t, String reason) {
        return "FIGHT rewards none t=" + t + " reason=" + reason;
    }

    /**
     * D1 (amendment 1, the seat, 2026-12-18): what to do with a player's held rewards NOW. The rule: they are handed over
     * at the first moment he is online and not in a fight world, whatever brought him there. Otherwise they stay held,
     * and the reason is the {@code reason=} of the {@code reward-kept} line.
     */
    public enum HandOver {
        HAND(null), KEEP_OFFLINE("offline"), KEEP_IN_FIGHT_WORLD("still-in-fight-world");

        private final String reason;

        HandOver(String reason) {
            this.reason = reason;
        }

        /** Whether they stay held. */
        public boolean keeps() {
            return this != HAND;
        }

        /** The kept line's reason; null for {@link #HAND}. */
        public String reason() {
            return reason;
        }
    }

    /** D1: hand over, or keep and why. Offline is checked first: an offline player is never handed anything. */
    public static HandOver handOver(boolean online, boolean inFightWorld) {
        if (!online) return HandOver.KEEP_OFFLINE;
        if (inFightWorld) return HandOver.KEEP_IN_FIGHT_WORLD;
        return HandOver.HAND;
    }

    /**
     * D1: the {@code why=} of a hand-over a teleport's completion triggered: the return's reason, then the teleport's
     * outcome ({@code ok}, {@code failed} when it completed with false, {@code error} when it completed exceptionally),
     * so a gate can see a failed teleport.
     */
    public static String afterTeleport(String why, boolean moved, boolean threw) {
        return why + " teleport=" + (threw ? "error" : moved ? "ok" : "failed");
    }

    /**
     * D3 (amendment 1, 2026-12-18): HAND OVER ITEM BY ITEM. Each item is given ({@code give}), THEN removed from
     * {@code held}, THEN reported ({@code after}). A throw from {@code give} leaves that item and every later one held; a
     * throw from {@code after} leaves every later one held. The throw propagates; the caller logs it. Returns how many
     * were given.
     */
    public static <T> int handOverEach(List<T> held, java.util.function.Consumer<T> give,
                                       java.util.function.Consumer<T> after) {
        int n = 0;
        while (!held.isEmpty()) {
            T item = held.get(0);
            give.accept(item);
            held.remove(0);
            n++;
            after.accept(item);
        }
        return n;
    }

    private static String name(Rarity r) {
        return r.name().toLowerCase(Locale.ROOT);
    }
}
