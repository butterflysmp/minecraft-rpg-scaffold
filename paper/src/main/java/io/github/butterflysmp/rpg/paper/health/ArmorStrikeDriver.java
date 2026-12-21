package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.ArmorStrikes;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.PlayerHits;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision;
import io.github.butterflysmp.rpg.core.weapon.ArmorStrike;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * A SET'S STRIKE, WIRED (the seat's A4 to A6, 2026-12-03, the Wither Rot brief). The decisions are core's
 * ({@link ArmorStrikes}); this holds each wearer's ONE clock, reads the bodies near him, and applies what core returns.
 *
 * <h2>When it runs: on the reconcile pass, on his own thread</h2>
 *
 * {@code PlayerHealthSystem}'s reconcile pass (every 5 ticks, an {@code EntityTaskTarget}, so not while he is dead) reads
 * his set ONCE and hands this the active sets ({@link #pass}). So a strike lands on a pass tick: up to 4 ticks after the
 * moment it became ready. Since the clock is stamped at the pass that fires, and both shipped cooldowns (300, 200) are
 * multiples of 5, consecutive strikes against a standing target are exactly a cooldown apart.
 *
 * <ul>
 *   <li><b>No live strike</b> (no set, too few pieces, dead, spectator): the clock is EMPTY, and the next pass with one
 *       live arms it at that pass, ON COOLDOWN ({@link ArmorStrikes#arm}). His quit and his respawn forget it
 *       ({@link #forget}), so a respawn starts on cooldown too.</li>
 *   <li><b>Which strike is live:</b> the first STRIKE entry in the active sets, in slot order (CC'S CALL: one set ships
 *       one; two sets each with a live strike is not reachable in shipped content).</li>
 * </ul>
 *
 * <h2>The hit (A5): one existing route</h2>
 *
 * Each body struck, in order, through {@code CombatantHandle.applyDamage} on its own thread: the route Hunger's take uses,
 * here with Defense APPLIED and {@link HitAccrual#weapon()}, credited to him, wearing the strike's element. So the sides
 * guard, the store, the element's status (Withering, by {@code elements/wither.yml}'s {@code applies_status}, with no
 * second path), the aggro and the piglin provocation are exactly an ability hit's. FLAT: no score, no level, no enchant,
 * no crit ({@link CritState#NORMAL}); it never reaches the applier, so no behavioural enchant counts it.
 *
 * <p><b>NO ENTITY IS SPAWNED</b> (Ben's stated concern): particles and a sound through the visuals form, nothing else.
 * {@code ArmorStrikeNoEntitySourceTest} holds it.
 *
 * <p>FOLIA DEBT, as {@code SummonCandidates}' read: the bodies near him are read and snapshotted on HIS thread. Correct on
 * Paper today.
 */
public final class ArmorStrikeDriver {

    /** Where the bolt leaves him: chest height above his feet (SEAT PLACEHOLDER; Ben: "from the player, not the sky"). */
    static final double CHEST = 1.2;

    private final AdapterContext ctx;
    private final PlayerHits hits;
    private final LongSupplier now;
    private final Map<UUID, Long> clocks = new ConcurrentHashMap<>();
    /** The strike live at his last pass, beside his clock: what the dev command stages against. */
    private final Map<UUID, Live> lives = new ConcurrentHashMap<>();

    public ArmorStrikeDriver(AdapterContext ctx, PlayerHits hits, LongSupplier now) {
        this.ctx = ctx;
        this.hits = hits;
        this.now = now;
    }

    /** The live strike and the count its entry needs, if any: the first STRIKE entry among the active sets. */
    record Live(ArmorStrike strike, int tier) {}

    static Optional<Live> liveOf(List<ArmorSetDecision.ActiveSet> active) {
        for (ArmorSetDecision.ActiveSet set : active) {
            for (ArmorSetBonus b : set.bonuses()) {
                if (b.strike().isPresent()) return Optional.of(new Live(b.strike().get(), b.pieces()));
            }
        }
        return Optional.empty();
    }

    /** One reconcile pass, on his thread, with the sets that pass read. */
    public void pass(Player player, List<ArmorSetDecision.ActiveSet> active) {
        UUID id = player.getUniqueId();
        long tick = now.getAsLong();
        boolean able = !player.isDead() && player.getGameMode() != GameMode.SPECTATOR;
        Optional<Live> live = able ? liveOf(active) : Optional.empty();
        Long held = clocks.get(id);
        OptionalLong clock = ArmorStrikes.arm(held == null ? OptionalLong.empty() : OptionalLong.of(held),
                live.isPresent(), tick);
        if (clock.isEmpty()) {
            clocks.remove(id);
            lives.remove(id);
            return;
        }
        clocks.put(id, clock.getAsLong());
        lives.put(id, live.get());
        ArmorStrike s = live.get().strike();
        if (!ArmorStrikes.ready(clock.getAsLong(), s, tick)) return;

        Location feet = player.getLocation();
        Vec3 him = vec(feet);
        List<ArmorStrikes.Body> bodies = bodiesNear(player, s);
        Optional<ArmorStrikes.Struck> struck = ArmorStrikes.strike(him, id, s, bodies, tick);
        if (struck.isEmpty()) return;   // ready, nobody in reach: nothing fires, it stays ready

        clocks.put(id, tick);
        PaperCombatWorld world = new PaperCombatWorld(player.getWorld(), ctx);
        int tier = live.get().tier();
        world.traceNamed(id, (name, t) -> ArmorStrikes.line(name, tier, s, struck.get(), t));
        world.present(new Vec3(him.x(), him.y() + CHEST, him.z()), s.soundVisual(), s.radius());
        Vec3 from = new Vec3(him.x(), him.y() + CHEST, him.z());
        for (ArmorStrikes.Body b : struck.get().bodies()) {
            Entity e = player.getWorld().getEntity(b.id());
            if (!(e instanceof LivingEntity body)) continue;
            Vec3 to = new Vec3(b.position().x(), b.position().y() + body.getHeight() * 0.5, b.position().z());
            List<Vec3> bolt = ArmorStrikes.bolt(from, to, ThreadLocalBolt.random());
            for (int i = 0; i + 1 < bolt.size(); i++) world.presentAlong(bolt.get(i), bolt.get(i + 1), s.boltVisual());
            BukkitCombatant.of(body, ctx).handle().applyDamage(s.damage(), id, CritState.NORMAL, DefenseRule.APPLIES,
                    s.element(), HitAccrual.weapon());
            from = to;
        }
    }

    /** Every living body within the reach a chain could ever have from him, read here, on his thread. */
    List<ArmorStrikes.Body> bodiesNear(Player player, ArmorStrike s) {
        double reach = s.radius() + (s.maxTargets() - 1) * s.jumpRange();
        UUID him = player.getUniqueId();
        List<ArmorStrikes.Body> out = new ArrayList<>();
        for (Entity e : player.getNearbyEntities(reach, reach, reach)) {
            if (!(e instanceof LivingEntity l) || l.equals(player)) continue;
            boolean targetsHim = l instanceof Mob m && m.getTarget() != null && m.getTarget().getUniqueId().equals(him);
            out.add(new ArmorStrikes.Body(l.getUniqueId(), CombatSides.of(l, ctx.keys()), vec(l.getLocation()),
                    LiveTargets.isLive(l), CombatSides.passive(l, ctx.keys()), ctx.allegiance().allied(him, l.getUniqueId()),
                    ctx.friendship().friends(him, l.getUniqueId()),
                    targetsHim, hits.hitAt(him, l.getUniqueId())));
        }
        return out;
    }

    /** His quit or his respawn: the clock is gone, so the next live pass arms it on cooldown. */
    public void forget(UUID player) {
        clocks.remove(player);
        lives.remove(player);
    }

    /** His quit: his clock, and his record of the mobs he hit (nothing of his is kept, as SummonFeeds.forget). */
    public void onQuit(UUID player) {
        forget(player);
        hits.forget(player);
    }

    /**
     * {@code /rpg strike ready <ticks>} (dev, for staging a gate; the pylons' W7 precedent): set his clock so the strike
     * live at his last pass is ready {@code ticksLeft} ticks from now. Empty when he has no armed clock. It fires on the
     * first pass at or after that tick that finds a first target.
     */
    public OptionalLong stage(UUID player, int ticksLeft) {
        Live live = lives.get(player);
        if (live == null || !clocks.containsKey(player)) return OptionalLong.empty();
        long last = now.getAsLong() - live.strike().cooldownTicks() + ticksLeft;
        clocks.put(player, last);
        return OptionalLong.of(last);
    }

    /** The count the live strike's entry needs, at his last pass, if any (for the dev command's reply). */
    public Optional<Integer> tierOf(UUID player) {
        return Optional.ofNullable(lives.get(player)).map(Live::tier);
    }

    /** His clock's last strike, if it is armed (for the dev command's reply). */
    public OptionalLong clockOf(UUID player) {
        Long at = clocks.get(player);
        return at == null ? OptionalLong.empty() : OptionalLong.of(at);
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }

    /** The jitter source for the bolt's kinks: a look, never a decision. */
    static final class ThreadLocalBolt {
        static java.util.random.RandomGenerator random() {
            return java.util.concurrent.ThreadLocalRandom.current();
        }
    }
}
