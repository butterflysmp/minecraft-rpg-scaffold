package io.github.butterflysmp.rpg.paper.fight;

import io.github.butterflysmp.rpg.core.fight.ChannelAggro;
import io.github.butterflysmp.rpg.core.fight.MageCycle;
import io.github.butterflysmp.rpg.core.fight.Ring;
import io.github.butterflysmp.rpg.core.fight.RingFixture;
import io.github.butterflysmp.rpg.core.fight.WaveDirector;
import io.github.butterflysmp.rpg.core.fight.WaveGround;
import io.github.butterflysmp.rpg.core.fight.WaveGroup;
import io.github.butterflysmp.rpg.core.fight.WaveLines;
import io.github.butterflysmp.rpg.core.fight.WaveRoster;
import io.github.butterflysmp.rpg.core.fight.WaveSettings;
import io.github.butterflysmp.rpg.core.fight.WaveStartRule;
import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.adapter.MobTargets;
import io.github.butterflysmp.rpg.paper.content.FightContent;
import io.github.butterflysmp.rpg.paper.health.MobSpawner;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * F10 PART 3: ONE FIGHT'S WAVES (the seat's brief W3, 2026-12-18). Owned by its {@link FightInstance}, and BUILT ONLY
 * when that fight runs with waves ({@code withWaves}); a fight without waves holds {@code null} and so can reach no
 * director call. It owns the {@link WaveDirector}, spawns its orders through the one seam ({@link MobSpawner#spawn}),
 * tells it what became of each body, and removes every body it made when the fight ends or is won.
 *
 * <p>Ben, 2026-11-19: "Endermen should spawn frequently throughout the fight but only agro the players inside either via
 * normal vanilla agro or when the mage is channeling. For mob spawning I suggest a random wave roll system. We will
 * design several different groups of mobs with a mixture of endermen, knells, skreels, phages, and phalanx, and when the
 * previous group is basically defeated, say 25% of them left, the next group spawns in spread out throughout the
 * arena."
 *
 * <p><b>F10 PART 4 (the seat's brief W4 and its ruling, 2026-12-18): THE CHANNEL.</b> While the ring's phase is
 * SLOW_CLOSE (Ben, 2026-11-21: "Channelling is when the slow close starts"), every fodder body this fight owns that is
 * alive and has NO target is turned on the participant inside the ring nearest to it ({@link ChannelAggro}): when the
 * phase becomes SLOW_CLOSE, then every {@link ChannelAggro#REAPPLY_PERIOD_TICKS} while it lasts. The target goes through
 * the engine's one seam ({@link MobTargets#set}), so the target guard (a blinked player is hidden) is asked; a refusal
 * leaves that Enderman with no target this beat, uncounted. Outside the channel an Enderman behaves as vanilla.
 * <b>Nothing is ever calmed (SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN):</b> READ (javap, paper 26.3), an Enderman's
 * {@code aiStep} turns any target it holds into its vanilla persistent anger at that player, renewed every tick it holds
 * him, and {@code org.bukkit.entity.Enderman} offers no call that ends it; so an Enderman a channel angers stays angry
 * the game's own way after the channel ends.
 *
 * <p><b>THREADING (CLAUDE.md, THREADING).</b> Every call arrives on the thread that owns the fight's centre: the
 * fight's loop runs there ({@code FightInstance.RegionTarget}, {@code Scheduler.onRegionLater}), and so does the death
 * event of a body standing in that region, and the split that follows it in the same handler. On Paper that is the one
 * main thread, so the director (which is NOT thread-safe) is only ever touched by one thread, and nothing here is
 * published to another. <b>ON FOLIA THIS CHANGES:</b> a body that walks into another region dies on THAT region's
 * thread; its death and its split would then have to be QUEUED (an immutable record of the uuid, the killer's name and
 * the tick) and delivered by the fight's own loop, as {@code WaveDirector}'s javadoc says, and the end's removals would
 * have to be dispatched per entity through {@code Scheduler.onEntity}. Nothing here schedules, and nothing runs async.
 *
 * <p><b>SEAT PLACEHOLDERS (2026-12-18), OPEN FOR BEN:</b> nothing spawns closer than
 * {@link WaveGround#MIN_PLAYER_DISTANCE_BLOCKS} to a participant; a Skreel's mount is owned but counts toward nothing;
 * every owned body is removed the moment the dragon dies; an owned body's death drops no item, no vanilla XP and rolls
 * no world drop.
 */
final class FightWaves {

    /** Every this many fight ticks the owned bodies are swept for any that is gone without a death. */
    static final int SWEEP_PERIOD_TICKS = 20;

    /** A rolled group waiting on the wave cap this long is logged once as a STALL. */
    static final long STALL_TICKS = 200;

    /** The scoreboard tag on every owned body (as the Mage carries {@code fight_mage}). */
    static final String TAG = "fight_wave";

    /** What became of a split child offered to a fight. */
    enum Adoption {
        /** Its parent was not this fight's. */
        NOT_OURS,
        /** Adopted: tokened, marked, owned. */
        ADOPTED,
        /** Its parent was this fight's but the director gave no token (stopped, or the parent unknown): remove it. */
        REMOVE
    }

    private final AdapterContext adapters;
    private final FightContent.Waves content;
    private final MobRegistry mobs;
    private final FightSite site;
    private final Location centre;
    private final String fightId;
    private final WaveDirector director;
    private final WaveStartRule startRule;
    private final WaveRoster roster = new WaveRoster();
    /** The entities behind the roster's uuids, so the end and the sweep can reach them. */
    private final Map<UUID, LivingEntity> entities = new HashMap<>();

    /** The tick a CAP wait was first seen for the group rolled at {@link #capFor}; -1 when not waiting on the cap. */
    private long capSince = -1;
    private long capFor = -1;
    private long stallLoggedFor = -1;

    /** F10 part 4: the ring's phase as last told ({@link #phaseChanged}); the channel is SLOW_CLOSE. */
    private MageCycle.Phase phase = MageCycle.Phase.IDLE;
    /** The phase became SLOW_CLOSE since the last tick: the channel's first application is due. */
    private boolean channelStarted;
    /** The phase left SLOW_CLOSE since the last tick: the channel's end line is due. */
    private boolean channelEnded;

    FightWaves(AdapterContext adapters, FightContent.Waves content, MobRegistry mobs, FightSite site, UUID fightId,
               Random random) {
        this.adapters = adapters;
        this.content = content;
        this.mobs = mobs;
        this.site = site;
        this.centre = site.centre();
        this.fightId = fightId.toString();
        this.director = new WaveDirector(content.settings(), content.fodder(), random);
        this.startRule = new WaveStartRule(content.start() == FightContent.WavesStart.FIGHT_START);
    }

    // --- the start ----------------------------------------------------------------------------------------------------

    /** The fight started on {@code t} (the fight's own tick): the trickle's clock, and {@code fight_start}'s waves. */
    void fightStarted(long t) {
        director.fightStarted(t);
        if (startRule.fightStarted()) startWaves(t);
    }

    /**
     * The ring's phase changed to {@code now} on {@code t}: {@code first_slow_close}'s waves, once; and (F10 part 4) the
     * channel's start or end noted, for this same loop tick's {@link #tick} to apply and log.
     */
    void phaseChanged(MageCycle.Phase now, long t) {
        if (ChannelAggro.applies(now)) channelStarted = true;
        else if (ChannelAggro.applies(phase)) channelEnded = true;
        phase = now;
        if (startRule.phaseChanged(now)) startWaves(t);
    }

    private void startWaves(long t) {
        log(WaveLines.start(t, startRule.name()));
        WaveDirector.Snapshot before = director.snapshot();
        director.wavesStart(t);
        WaveDirector.Snapshot after = director.snapshot();
        if (after.waitingGroupId() != null && after.waitingSinceTick() != before.waitingSinceTick()) {
            log(WaveLines.roll(t, after.waitingGroupId(), countingSize(after.waitingGroupId())));
        }
    }

    // --- each loop tick -----------------------------------------------------------------------------------------------

    /**
     * One loop tick, after the ring's: the director's orders, each spawned or failed; a roll, a release and a stall
     * logged; the channel (F10 part 4); and every {@link #SWEEP_PERIOD_TICKS} the sweep.
     *
     * @param participants the fight's participants this tick (nothing spawns near one; the channel chooses among them)
     * @param ring         the ring this tick ({@code FightInstance.ringNow()}), whose {@link Ring#contains} says who is
     *                     inside
     */
    void tick(long t, List<RingFixture.Participant> participants, Ring ring) {
        List<double[]> players = offsets(participants);
        WaveDirector.Snapshot before = director.snapshot();
        List<WaveDirector.SpawnOrder> orders = director.tick(t);
        WaveDirector.Snapshot after = director.snapshot();
        String released = null;
        int groupOrders = 0;
        for (WaveDirector.SpawnOrder o : orders) {
            if (o.kind() != WaveDirector.Kind.GROUP) continue;
            released = o.groupId();
            groupOrders++;
        }
        if (released != null) {
            // Nothing was waiting before this tick, so the group released was also rolled on it.
            if (before.waitingGroupId() == null) log(WaveLines.roll(t, released, countingSize(released)));
            WaveGroup g = group(released);
            int counting = content.settings().countingSize(g);
            int fodderOrdered = groupOrders - counting;
            log(WaveLines.release(t, released, counting, groupOrders, (g.totalCount() - counting) - fodderOrdered));
        }
        if (after.waitingGroupId() != null && after.waitingSinceTick() != before.waitingSinceTick()) {
            log(WaveLines.roll(t, after.waitingGroupId(), countingSize(after.waitingGroupId())));
        }
        for (WaveDirector.SpawnOrder o : orders) spawn(o, t, players);
        noteStall(director.snapshot(), t);
        channel(t, participants, ring);
        if (t % SWEEP_PERIOD_TICKS == 0) sweep(t);
    }

    /** Each participant's feet as {dx, dz} from the centre: nothing of the waves spawns near one (F10 part 3). */
    private List<double[]> offsets(List<RingFixture.Participant> participants) {
        List<double[]> out = new java.util.ArrayList<>();
        for (RingFixture.Participant p : participants) {
            out.add(new double[] {p.feetXBlocks() - centre.getX(), p.feetZBlocks() - centre.getZ()});
        }
        return out;
    }

    /**
     * F10 PART 4: THE CHANNEL (the seat's brief W4 and its ruling, 2026-12-18). The end line when the phase has left
     * SLOW_CLOSE; then, only while it IS SLOW_CLOSE, on the tick it began and on each {@link ChannelAggro#beat}: every
     * fodder body alive with no target is given the participant inside the ring nearest to it, through the seam.
     * Nothing here clears a target or cancels an event.
     */
    private void channel(long t, List<RingFixture.Participant> participants, Ring ring) {
        String fodderMob = content.settings().fodderMobId();
        if (channelEnded) {
            channelEnded = false;
            java.util.Set<UUID> ids = new java.util.HashSet<>();
            for (RingFixture.Participant p : participants) ids.add(p.id());
            int alive = 0;
            int onParticipant = 0;
            for (WaveRoster.Entry e : roster.entries()) {
                if (!ChannelAggro.isFodder(e, fodderMob)) continue;
                LivingEntity ent = entities.get(e.body());
                if (!(ent instanceof Mob mob) || !mob.isValid()) continue;
                alive++;
                LivingEntity target = mob.getTarget();
                if (target != null && ids.contains(target.getUniqueId())) onParticipant++;
            }
            log(WaveLines.channelEnd(t, alive, onParticipant));
        }
        if (!ChannelAggro.applies(phase)) return;
        boolean start = channelStarted;
        channelStarted = false;
        if (!start && !ChannelAggro.beat(t)) return;
        int alive = 0;
        int targeted = 0;
        for (WaveRoster.Entry e : roster.entries()) {
            if (!ChannelAggro.isFodder(e, fodderMob)) continue;
            LivingEntity ent = entities.get(e.body());
            // "instanceof Mob mob" tests the type and, when it matches, names the value already cast.
            if (!(ent instanceof Mob mob) || !mob.isValid()) continue;
            alive++;
            if (!ChannelAggro.wants(e, fodderMob, mob.getTarget() != null)) continue;
            Location at = mob.getLocation();
            Optional<UUID> who = ChannelAggro.choose(at.getX(), at.getZ(), ring, participants);
            if (who.isEmpty()) continue;
            Player p = org.bukkit.Bukkit.getPlayer(who.get());
            if (p == null) continue;
            // The seam asks the target guard; a refused one (a blinked player) gets no target this beat, uncounted.
            if (MobTargets.set(mob, p, adapters.targetGuard()) && p.equals(mob.getTarget())) {
                roster.angered(e.body());
                targeted++;
            }
        }
        if (start) {
            log(WaveLines.channelStart(t, alive, targeted, ChannelAggro.insideCount(ring, participants)));
        } else if (targeted > 0) {
            log(WaveLines.channelAgain(t, targeted, alive, ChannelAggro.insideCount(ring, participants)));
        }
    }

    /** The STALL line: a rolled group waiting on the CAP for {@link #STALL_TICKS}, once per wait. */
    private void noteStall(WaveDirector.Snapshot s, long t) {
        if (s.waitReason() != WaveDirector.Wait.CAP) {
            capSince = -1;
            return;
        }
        if (capSince < 0 || capFor != s.waitingSinceTick()) {
            capSince = t;
            capFor = s.waitingSinceTick();
        }
        if (t - capSince >= STALL_TICKS && stallLoggedFor != capFor) {
            stallLoggedFor = capFor;
            log(WaveLines.stall(t, s.waitingGroupId(), capSince, s.waveAlive(), content.settings().maxAlive(),
                    countingSize(s.waitingGroupId())));
        }
    }

    /**
     * ONE ORDER. Its ground by the site's own finder ({@link WaveGround#find}, {@code FightSite.mageFloorAt}); then the
     * seam at the waves' gear score, with no stage (a Phage is stage 1), marked as this fight's before its add event.
     * A Skreel's mount is owned with no token.
     */
    private void spawn(WaveDirector.SpawnOrder o, long t, List<double[]> players) {
        WaveDirector.Token token = o.token();
        WaveGround.Pick pick = WaveGround.find(o.dxBlocks(), o.dzBlocks(), players,
                WaveGround.MIN_PLAYER_DISTANCE_BLOCKS,
                (dx, dz) -> site.mageFloorAt(centre.getX() + dx, centre.getZ() + dz));
        if (!pick.found()) {
            director.failed(token);
            log(WaveLines.noGround(t, o.kind(), o.groupId(), o.mobId(), token.value(), o.dxBlocks(), o.dzBlocks(), pick));
            return;
        }
        Location at = new Location(centre.getWorld(), centre.getX() + pick.dxBlocks(), pick.floorY() + 1,
                centre.getZ() + pick.dzBlocks());
        MobSpawner.Outcome out = MobSpawner.spawn(at, o.mobId(), mobs, keys(), content.gearScore(), null, this::mark);
        // "instanceof X name" tests the type and, when it matches, names the value already cast.
        if (out instanceof MobSpawner.Refused r) {
            director.failed(token);
            log(WaveLines.refused(t, o.kind(), o.groupId(), o.mobId(), token.value(), r.why().name()));
            return;
        }
        MobSpawner.Spawned s = (MobSpawner.Spawned) out;
        LivingEntity body = s.body().entity();
        // The token on the body only (never its mount, which the same pre-add marked): a split child reads it.
        body.getPersistentDataContainer().set(keys().fightWaveToken, PersistentDataType.LONG, token.value());
        if (!director.spawned(token)) {
            // Amendment A6: a body the director does not own is the caller's to remove. No path here reaches it.
            body.remove();
            s.mount().ifPresent(m -> m.entity().remove());
            adapters.log().warning("FIGHT wave-spawn t=" + t + " token=" + token.value() + " not owned by the director;"
                    + " removed");
            return;
        }
        roster.owned(body.getUniqueId(), token, o.mobId(), o.groupId());
        entities.put(body.getUniqueId(), body);
        String mount = "none";
        if (s.mount().isPresent()) {
            LivingEntity m = s.mount().get().entity();
            roster.mount(m.getUniqueId(), s.mount().get().def() == null ? m.getType().getKey().getKey()
                    : s.mount().get().def().id());
            entities.put(m.getUniqueId(), m);
            mount = m.getUniqueId().toString();
        }
        log(WaveLines.spawn(t, o.kind(), o.groupId(), o.mobId(), token.value(), pick.dxBlocks(),
                at.getY() - centre.getY(), pick.dzBlocks(), pick.fraction(), mount));
    }

    /**
     * THE PRE-ADD MARK, inside {@code World#spawn}'s consumer (so the body is never in the world without it): this
     * fight's id, the tag, NOT persisted (READ, the 26.3 server jar: {@code Entity.saveAsPassenger} returns false when
     * {@code persist} is false and the save is not forced, so a chunk unload writes nothing of it), never despawned for
     * distance. Run on the body and, by the seam, on its mount.
     */
    private void mark(LivingEntity e) {
        e.getPersistentDataContainer().set(keys().fightBody, PersistentDataType.STRING, fightId);
        e.addScoreboardTag(TAG);
        e.setPersistent(false);
        e.setRemoveWhenFarAway(false);
    }

    // --- deaths, the split, the sweep ---------------------------------------------------------------------------------

    /**
     * A MOB DIED. If it is one of this fight's: its vanilla drops and XP are cleared (SEAT PLACEHOLDER 2026-12-18, the
     * plan's Q11), it is forgotten, and a tokened body's death is told to the director. The caller then applies the
     * ring's kill rule exactly as before.
     *
     * @return whether it was this fight's
     */
    boolean onDeath(EntityDeathEvent event, long t) {
        LivingEntity dead = event.getEntity();
        Optional<WaveRoster.Entry> gone = roster.gone(dead.getUniqueId());
        if (gone.isEmpty()) return false;
        entities.remove(dead.getUniqueId());
        event.getDrops().clear();
        event.setDroppedExp(0);
        Player killer = dead.getKiller();
        String by = killer == null ? "-" : killer.getName();
        WaveRoster.Entry e = gone.get();
        if (e.mount()) {
            log(WaveLines.mountGone(t, "died", e.body().toString(), e.mobId(), by));
        } else {
            director.died(e.token());
            log(WaveLines.gone(t, "died", e.token().value(), e.mobId(), e.groupId(), director.snapshot(), by));
        }
        return true;
    }

    /**
     * A SPLIT CHILD, inside its pre-spawn consumer ({@code MobSplitter}'s {@code adopt} hook), with the parent whose
     * death made it. Only a parent marked as THIS fight's is ours. Its token comes from the parent's own PDC, because
     * the parent's death was already forgotten ({@code RpgListeners.onMobDeath} offers the death to the fights before
     * it splits). A token from the director: the child is marked and owned. None (the director is stopped, or never
     * issued the parent): the child is marked and the caller removes it once the split returns.
     */
    Adoption adopt(LivingEntity parent, LivingEntity child, long t) {
        var pdc = parent.getPersistentDataContainer(); // var: the type is the right-hand side's, PersistentDataContainer
        if (!fightId.equals(pdc.get(keys().fightBody, PersistentDataType.STRING))) return Adoption.NOT_OURS;
        mark(child);
        Long parentToken = pdc.get(keys().fightWaveToken, PersistentDataType.LONG);
        String mob = child.getPersistentDataContainer().get(keys().mobId, PersistentDataType.STRING);
        Optional<WaveDirector.Token> token = parentToken == null ? Optional.empty()
                : director.adopt(new WaveDirector.Token(parentToken));
        if (token.isEmpty()) {
            log(WaveLines.adoptRefused(t, parentToken == null ? -1 : parentToken, mob, child.getUniqueId().toString(),
                    director.snapshot().stopped() ? "stopped" : "unknown-parent"));
            return Adoption.REMOVE;
        }
        child.getPersistentDataContainer().set(keys().fightWaveToken, PersistentDataType.LONG, token.get().value());
        roster.owned(child.getUniqueId(), token.get(), mob, null);
        entities.put(child.getUniqueId(), child);
        log(WaveLines.adopted(t, parentToken, token.get().value(), mob, child.getUniqueId().toString()));
        return Adoption.ADOPTED;
    }

    /**
     * THE SWEEP: an owned body that is no longer valid (READ, the 26.3 server jar: {@code CraftEntity.isValid} is
     * {@code isAlive() && valid}, and {@code ServerLevel$EntityCallbacks.onTrackingEnd} clears {@code valid} when the
     * entity leaves the world for ANY reason: unloaded with its chunk, removed by a command, fallen out of the world)
     * and whose death was not seen is told to the director as removed, forgotten, and logged.
     */
    private void sweep(long t) {
        for (WaveRoster.Entry e : roster.entries()) {
            LivingEntity ent = entities.get(e.body());
            if (ent != null && ent.isValid()) continue;
            roster.gone(e.body());
            entities.remove(e.body());
            if (e.mount()) {
                log(WaveLines.mountGone(t, "removed", e.body().toString(), e.mobId(), "invalid"));
            } else {
                director.removed(e.token());
                log(WaveLines.gone(t, "removed", e.token().value(), e.mobId(), e.groupId(), director.snapshot(),
                        "invalid"));
            }
        }
    }

    // --- the end ------------------------------------------------------------------------------------------------------

    /**
     * THE END, and THE WIN (SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN: the moment the dragon dies). The director is
     * stopped, so no order is ever handed out again; every owned body (tokened, mounts, adopted children) is removed,
     * each tokened one told to the director as removed so its snapshot stays true; the roster is left empty. Safe to
     * call twice (the win, then the fight's end): the second removes nothing.
     *
     * @return how many entities were removed (those still valid)
     */
    int end(String why, long t) {
        director.stop();
        int tokened = roster.tokened();
        int mounts = roster.mounts();
        for (WaveRoster.Entry e : roster.entries()) {
            if (!e.mount()) director.removed(e.token());
        }
        int removed = 0;
        for (UUID id : roster.removeAll()) {
            LivingEntity ent = entities.remove(id);
            if (ent != null && ent.isValid()) {
                ent.remove();
                removed++;
            }
        }
        entities.clear();
        log(WaveLines.end(t, why, removed, tokened, mounts));
        return removed;
    }

    /** The probe's clause: the director's snapshot and what this fight owns. */
    String probeClause() {
        return WaveLines.probe(director.snapshot(), roster.size(), roster.mounts(), roster.angeredCount());
    }

    // --- helpers ------------------------------------------------------------------------------------------------------

    private Keys keys() {
        return adapters.keys();
    }

    private WaveGroup group(String id) {
        for (WaveGroup g : content.settings().groups()) if (g.id().equals(id)) return g;
        throw new IllegalStateException("no wave group '" + id + "'");
    }

    private int countingSize(String groupId) {
        WaveSettings s = content.settings();
        return s.countingSize(group(groupId));
    }

    private void log(String line) {
        adapters.log().info(line);
    }
}
