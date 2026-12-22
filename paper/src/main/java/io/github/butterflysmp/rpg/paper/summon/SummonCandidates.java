package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.SummonFeeds;
import io.github.butterflysmp.rpg.core.summon.SummonGuard;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * THE ONE PLACE A GUARDING SUMMON'S CANDIDATES ARE BUILT (the seat's A6, 2026-12-02), for the wolf's {@link SummonGoal}
 * and the golem's {@link SummonVanguardGoal}, which built them twice, identically, before. READ: the sentry
 * ({@link SummonSentryGoal}) builds its own and reads neither fact below (it takes any hostile in ITS range), so it is
 * untouched.
 *
 * <p><b>A6, Ben: "summons belong to the party just the same as their caster".</b> The guard's two facts about a mob widen
 * from HIM to {@link #defended}: him OR an online party member in the summon's world.
 * <ul>
 *   <li>"damaged him inside the window": the LATEST record across the defended ({@link SummonFeeds#damagedAnyAt}). READ:
 *       {@code SummonFeeds} already keeps one record per PLAYER, in memory, fed by every damage to a player; a member's is
 *       read exactly as his is. No new state, no persistence.</li>
 *   <li>"targets him": the mob's target is any of the defended.</li>
 * </ul>
 * <b>Every radius stays measured from the OWNER:</b> the search is still {@code owner.getNearbyEntities(range)}, and the
 * decisions ({@code SummonGuard.decide}, the vanguard's) are NOT edited: only these two inputs widened.
 */
final class SummonCandidates {

    private SummonCandidates() {}

    /**
     * The players this summon defends: its owner, and every online player IN THE SUMMON'S WORLD the allegiance port calls
     * allied with him (a party member). Him alone when he is in no party.
     */
    static Set<UUID> defended(AdapterContext ctx, Player owner, Mob body) {
        Set<UUID> out = new HashSet<>();
        out.add(owner.getUniqueId());
        for (Player p : body.getWorld().getPlayers()) {
            if (ctx.allegiance().allied(owner.getUniqueId(), p.getUniqueId())) out.add(p.getUniqueId());
        }
        return out;
    }

    /**
     * The bodies near HIM within {@code range}, read on this thread; the directed and held ones by id too (one beyond the
     * range is found by id and dropped for range). A body in another world is left out, so the guard reads it as gone (G1).
     */
    static List<SummonGuard.Candidate> guard(AdapterContext ctx, SummonFeeds feeds, Mob body, Player owner, double range,
                                             Optional<UUID> directed, Optional<UUID> held) {
        return around(ctx, feeds, body, owner, null, owner.getNearbyEntities(range, range, range), directed, held, l -> false);
    }

    /**
     * A7 (the Beehive's amendment 1, 2026-12-22): THE SAME RULE, over bodies already found ({@code scanned}) around a
     * centre that need not be him. {@link #guard} is this with his own surroundings, no guarded body and no extra reason,
     * so the wolf's and the golem's candidates are exactly what they were. A hive's bee passes the hive's surroundings,
     * the HIVE as {@code guarded} (never a candidate; a mob whose target it is has a reason), and the bee's own extra
     * reason ({@code alsoReason}: a hostile kind, B5); his party and the "damaged him" feed are read as for the wolf.
     */
    static List<SummonGuard.Candidate> around(AdapterContext ctx, SummonFeeds feeds, Mob body, Player owner, Entity guarded,
                                              List<Entity> scanned, Optional<UUID> directed, Optional<UUID> held,
                                              java.util.function.Predicate<LivingEntity> alsoReason) {
        Set<UUID> defended = defended(ctx, owner, body);
        List<SummonGuard.Candidate> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        List<Entity> near = new ArrayList<>(scanned);
        directed.map(Bukkit::getEntity).ifPresent(near::add);
        held.map(Bukkit::getEntity).ifPresent(near::add);
        for (Entity e : near) {
            if (!(e instanceof LivingEntity l) || l.equals(body) || l.equals(owner) || !seen.add(l.getUniqueId())) continue;
            if (guarded != null && l.equals(guarded)) continue;   // A7: the guarded hive is never a candidate
            if (!l.getWorld().equals(owner.getWorld())) continue;   // G1: another world is gone
            LivingEntity target = l instanceof Mob m ? m.getTarget() : null;
            boolean targets = target != null && (defended.contains(target.getUniqueId())
                    || (guarded != null && target.equals(guarded)));
            out.add(new SummonGuard.Candidate(l.getUniqueId(), CombatSides.of(l, ctx.keys()), vec(l), LiveTargets.isLive(l),
                    feeds.damagedAnyAt(defended, l.getUniqueId()), targets || alsoReason.test(l)));
        }
        return out;
    }

    /**
     * A7 (b): ONE SCAN OF A HIVE'S SURROUNDINGS PER PASS, shared by all its bees. A bee's goal runs every other server tick
     * (as the wolf's, READ: {@code SummonGoal}), on its own tick's parity, so a scan younger than {@link #SCAN_EVERY}
     * ticks is reused: the hive's surroundings are searched once per two ticks, whatever the number of bees. The radius is
     * the caller's (the bee's give-up range, the wolf's 72). One per hive, made at its cast; read on the bees' thread.
     */
    static final class HiveScan {
        static final int SCAN_EVERY = 2;
        private long tick = Long.MIN_VALUE / 2;
        private List<Entity> near = List.of();
        private int scans;

        List<Entity> near(Entity hive, double range, long now) {
            if (now - tick >= SCAN_EVERY || now < tick) {
                near = List.copyOf(hive.getNearbyEntities(range, range, range));
                tick = now;
                scans++;
            }
            return near;
        }

        /** How many searches it made: the test's read. */
        int scans() {
            return scans;
        }
    }

    private static Vec3 vec(Entity e) {
        return new Vec3(e.getLocation().getX(), e.getLocation().getY(), e.getLocation().getZ());
    }
}
