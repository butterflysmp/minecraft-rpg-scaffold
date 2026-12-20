package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.mob.MobHostility;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * PURIFY, AS PURE RULES (Update 6, 2026-12-20). Ben: <i>"Removes any negative status effects and heals for 10/s for 10
 * seconds to you and every ally in range 8 blocks"</i>; his choices: allies are <i>"Party members and summons"</i>, and it
 * removes <i>"Ours and the normal game's"</i> harmful effects and puts out fire. The effect is {@link EffectSpec.Purify};
 * the cleanse itself is the body's own ({@code CombatantHandle.cleanse}), because every status it ends lives paper-side.
 *
 * <h2>Who is an ally: {@link #isAlly}</h2>
 * The caster himself; and any PLAYER or SUMMON within {@code radius} blocks of his feet (feet to feet, inclusive), alive,
 * that the one allegiance port calls allied with him: his party's members, and the summons of any of them. A player
 * outside his party, a stranger's summon, and every mob are not. With no party: he and his own summons. (The same rule
 * as {@code RadiantPulse.isAlly}, which Ben ruled for the Healing Tome on 2026-12-02.)
 *
 * <h2>The heal: {@link Regimens}</h2>
 * Ten heals of 10, one a second, the first a second after the cast (as an area's first pulse is one interval after it
 * lands: CC'S CALL). It stays on the body wherever it goes, and ends early only if the body dies or leaves. A second
 * Purify on a body already being healed RESTARTS its ten heals and never stacks (the seat's call): {@link Regimens#start}
 * makes the earlier chain stale, and a stale chain stops at its next tick.
 */
public final class Purification {

    private Purification() {}

    /** How a body Purify reaches is named in its log lines. */
    public enum AllyKind {
        SELF, PLAYER, SUMMON;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Is {@code body} one Purify reaches from a caster standing at {@code casterFeet}?
     *
     * @param allied the allegiance port's answer for (the caster, this body)
     */
    public static boolean isAlly(UUID casterId, Vec3 casterFeet, double radius, Combatant body, boolean allied) {
        if (!body.state().alive()) return false;
        if (body.id().equals(casterId)) return true;
        MobHostility.Side side = body.state().side();
        boolean allowedKind = side == MobHostility.Side.PLAYER || side == MobHostility.Side.SUMMON;
        return allowedKind && allied && body.state().position().distanceSquared(casterFeet) <= radius * radius;
    }

    /** The kind a reached body is traced as. */
    public static AllyKind kindOf(UUID casterId, Combatant body) {
        if (body.id().equals(casterId)) return AllyKind.SELF;
        return body.state().side() == MobHostility.Side.SUMMON ? AllyKind.SUMMON : AllyKind.PLAYER;
    }

    /**
     * WHICH HEAL CHAIN IS CURRENT ON EACH BODY. One per server (the world port holds it). {@code synchronized}: chains on
     * different bodies run on different threads (each on its own body's), and a cast starts them from the caster's.
     */
    public static final class Regimens {
        /** A body's live chain, and whether the body has died since it began (P-A1, 2026-12-20). */
        private record Entry(long chain, boolean died) {}

        private final Map<UUID, Entry> current = new HashMap<>();
        private long next = 1;

        /** A new chain on {@code body}; every earlier chain on it is now stale. Returns the new chain's number. */
        public synchronized long start(UUID body) {
            long chain = next++;
            current.put(body, new Entry(chain, false));
            return chain;
        }

        /** Is {@code chain} still the one healing {@code body}? */
        public synchronized boolean current(UUID body, long chain) {
            Entry now = current.get(body);
            return now != null && now.chain() == chain;
        }

        /** {@code chain} is over (its last heal, or its body gone): forget it, unless a newer chain has replaced it. */
        public synchronized void end(UUID body, long chain) {
            Entry now = current.get(body);
            if (now != null && now.chain() == chain) current.remove(body);
        }

        /**
         * {@code body} DIED (the seat's P-A1, 2026-12-20: a player who dies and respawns inside the ten seconds does NOT
         * get the chain back). Its live chain is marked, so its next link ends it as a death even when the body it finds
         * is alive again: a respawn inside one interval would otherwise carry on healing. Paper calls this from the
         * player's death; a mob's death removes it, which ends its chain as gone. A later Purify starts a fresh chain.
         */
        public synchronized void died(UUID body) {
            Entry now = current.get(body);
            if (now != null) current.put(body, new Entry(now.chain(), true));
        }

        /** Has {@code body} died since {@code chain} began on it? */
        public synchronized boolean diedDuring(UUID body, long chain) {
            Entry now = current.get(body);
            return now != null && now.chain() == chain && now.died();
        }

        /** Bodies with a live chain. The bound for tests. */
        public synchronized int tracked() {
            return current.size();
        }
    }

    /** {@code PURIFY cast player=<caster> allies=<n> [self, player, summon] tick=<n>}, one per cast. */
    public static String castLine(String caster, java.util.List<AllyKind> kinds, long tick) {
        StringBuilder names = new StringBuilder();
        for (AllyKind k : kinds) {
            if (!names.isEmpty()) names.append(',');
            names.append(k.token());
        }
        return "PURIFY cast player=" + caster + " allies=" + kinds.size() + " kinds=" + names + " tick=" + tick;
    }

    /**
     * {@code PURIFY heal-ended player=<caster> target=<body> n=<landed>/<heals> reason=<dead|gone> tick=<n>} (the seat's
     * P-A3, 2026-12-20): one per chain that ends before its last heal. A chain a later Purify replaced writes none.
     */
    public static String endedLine(String caster, String target, int landed, int heals, String reason, long tick) {
        return "PURIFY heal-ended player=" + caster + " target=" + target + " n=" + landed + "/" + heals + " reason="
                + reason + " tick=" + tick;
    }

    /** {@code PURIFY heal player=<caster> target=<body> n=<k>/<heals> amount=<a> tick=<n>}, one per heal tick. */
    public static String healLine(String caster, String target, int n, int heals, double amount, long tick) {
        return String.format(Locale.ROOT, "PURIFY heal player=%s target=%s n=%d/%d amount=%.3f tick=%d", caster, target, n,
                heals, amount, tick);
    }
}
