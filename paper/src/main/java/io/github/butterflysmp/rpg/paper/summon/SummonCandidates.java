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
        Set<UUID> defended = defended(ctx, owner, body);
        List<SummonGuard.Candidate> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        List<Entity> near = new ArrayList<>(owner.getNearbyEntities(range, range, range));
        directed.map(Bukkit::getEntity).ifPresent(near::add);
        held.map(Bukkit::getEntity).ifPresent(near::add);
        for (Entity e : near) {
            if (!(e instanceof LivingEntity l) || l.equals(body) || l.equals(owner) || !seen.add(l.getUniqueId())) continue;
            if (!l.getWorld().equals(owner.getWorld())) continue;   // G1: another world is gone
            out.add(new SummonGuard.Candidate(l.getUniqueId(), CombatSides.of(l, ctx.keys()), vec(l), LiveTargets.isLive(l),
                    feeds.damagedAnyAt(defended, l.getUniqueId()),
                    l instanceof Mob m && m.getTarget() != null && defended.contains(m.getTarget().getUniqueId())));
        }
        return out;
    }

    private static Vec3 vec(Entity e) {
        return new Vec3(e.getLocation().getX(), e.getLocation().getY(), e.getLocation().getZ());
    }
}
