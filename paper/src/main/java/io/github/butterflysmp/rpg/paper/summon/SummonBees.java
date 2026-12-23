package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonFeeds;
import io.github.butterflysmp.rpg.core.summon.SummonHive;
import io.github.butterflysmp.rpg.core.summon.SummonRemoval;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Bee;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.UUID;

/**
 * THE HIVE'S BEES, WIRED (u7/be-bees, the seat's brief of 2026-12-22, B1 to B9). The decisions are core's
 * ({@link SummonHive#beeDue}, {@link SummonHive#fate}, {@link SummonHive#beeDecide}); the records are the store's (a bee is
 * owned and FREE, {@link SummonStore#placeFree}); this class makes a bee and ends a hive's bees.
 *
 * <p><b>THE BEE'S BODY (B2, B3).</b> A vanilla bee, spawned with the summon's own set-up (the spawn's consumer, mirrored
 * here): never saved, every vanilla goal gone, its attack attribute 0, our health ({@code bootstrapIfAbsent}) and our
 * hit ({@link SummonBeeGoal}). READ, javap on the pinned 26.3 server jar: a bee's sting, its poison, its stinger and the
 * death that follows it ({@code hasStung}) are ALL in {@code Bee.doHurtTarget}, which only a vanilla melee goal calls; with
 * every goal gone and our damage dealt through {@code applyDamageAs}, none of them can happen. Its anger is a goal
 * ({@code BeeHurtByOtherGoal}), gone; its pollination, its hive search and its breeding are goals, gone. It is set adult,
 * age-locked and unable to breed (no breeding item works on a bee with no goals anyway), and "cannot enter a hive" for
 * ever, so a vanilla hive's tick never takes it in. Its death drops nothing and gives no XP: it carries the summon tag
 * (Ruling D, {@code RpgListeners}). It cannot be ridden (B9): its summon id is the hive's {@code <id>_bee}, which the
 * registry does not hold, so {@code SummonRides.interact} finds no ride and does nothing (READ).
 */
final class SummonBees {

    private SummonBees() {}

    /**
     * B1: ONE BEE of {@code hive}'s, at the hive, its enchants and score the HIVE's (B8: read once at the hive's cast),
     * owned free of every slot. On the hive's thread. Nothing when the store no longer has the hive standing.
     */
    static void spawn(AdapterContext ctx, SummonFeeds feeds, ResourcePool mana, SummonStore.Summon hive,
                      SummonDefinition.Bees bees, Mob hiveBody, SummonCandidates.HiveScan scan) {
        if (!ctx.summons().isHive(hive.body())) return;
        hatch(ctx, feeds, mana, hive, bees, hiveBody.getLocation().clone().add(0, HATCH_UP, 0), scan,
                bee -> ctx.summons().placeFree(bee, hive.body()));   // THE STORE OWNS IT before it is added (B4: free)
    }

    /**
     * T2, T3 (u7/bg-territorial): THE HIVE ENDED and releases {@code count} bees ({@link SummonHive#releases}), at its
     * place, made as {@link #spawn} makes one (B2, B3, B8), but ALREADY LINGERING (B6): they guard no hive, follow him,
     * and leave when the hive's linger ends, counted from now. Called by the removal through the hive's own closure
     * ({@code SummonStore.releaseOf}), on the thread that removes the hive; its body is still in the world then.
     */
    static void release(AdapterContext ctx, SummonFeeds feeds, ResourcePool mana, SummonStore.Summon hive,
                        SummonDefinition.Bees bees, Mob hiveBody, int count) {
        long until = Bukkit.getCurrentTick() + bees.lingerTicks();
        Location at = hiveBody.getLocation().clone().add(0, HATCH_UP, 0);
        // A4 (the seat's Beehive amendment 1, 2026-12-22): the order that stood on the hive as it ended, while its mob is
        // still a live target; the released bees never guard the hive, so their scan is their own and unused.
        UUID order = ctx.summons().endedOrderOf(hive.body())
                .filter(o -> Bukkit.getEntity(o) instanceof LivingEntity l && LiveTargets.isLive(l)).orElse(null);
        SummonCandidates.HiveScan scan = new SummonCandidates.HiveScan();
        for (int i = 0; i < count; i++) hatch(ctx, feeds, mana, hive, bees, at, scan, bee -> ctx.summons().placeLingering(bee, until, order));
    }

    /** ONE BEE's body and records: {@code own} places it in the store (free, or lingering); refused, the body goes. */
    private static void hatch(AdapterContext ctx, SummonFeeds feeds, ResourcePool mana, SummonStore.Summon hive,
                              SummonDefinition.Bees bees, Location at, SummonCandidates.HiveScan scan,
                              java.util.function.Predicate<SummonStore.Summon> own) {
        Player owner = Bukkit.getPlayer(hive.owner());
        if (owner == null) return;
        SummonDefinition def = bees.bee();
        SummonStore.Summon[] placed = new SummonStore.Summon[1];
        boolean[] owned = new boolean[1];
        Mob body = at.getWorld().spawn(at, Bee.class, mob -> {
            mob.setPersistent(false);
            Bukkit.getMobGoals().removeAllGoals(mob);
            AttributeInstance attack = mob.getAttribute(Attribute.ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(0.0);
            mob.setAdult();
            mob.setAgeLock(true);
            mob.setBreed(false);
            mob.setCannotEnterHiveTicks(Integer.MAX_VALUE);
            mob.setHasStung(false);
            mob.setAnger(0);
            mob.setCanPickupItems(false);
            if (def.silent()) mob.setSilent(true);
            mob.customName(Component.text(def.name().replace("{owner}", owner.getName())));
            mob.setCustomNameVisible(true);
            placed[0] = SummonStore.Summon.cast(hive.owner(), hive.weaponId(), mob.getUniqueId(), def, hive.score(),
                    hive.element(), hive.enchants(), true).withItem(hive.itemId());
            owned[0] = own.test(placed[0]);   // THE STORE OWNS IT before it is added
            if (owned[0]) ctx.stats().bootstrapIfAbsent(mob.getUniqueId(), placed[0].health(), 0.0, false);
        });
        if (!owned[0]) {   // the hive ended between the check and the add: the bee is not ours, so it does not stay
            body.remove();
            return;
        }
        body.getPersistentDataContainer().set(ctx.keys().summonOwner, PersistentDataType.STRING, hive.owner().toString());
        ctx.log().info(SummonTrace.spawn(placed[0], SummonService.vec(body.getLocation())));
        Bukkit.getMobGoals().addGoal(body, 0, new SummonBeeGoal(ctx, feeds, placed[0], bees, body, scan));
        SummonBatteries.start(ctx, mana, placed[0], body);   // B8: Arcane Battery heals each bee, as it does the hive
    }

    /**
     * B1, A7 (b) (the Beehive's amendment 1, 2026-12-22): what makes THIS hive's bees, at its cast: every bee it makes
     * shares the one scan of its surroundings ({@link SummonCandidates.HiveScan}).
     */
    static Runnable maker(AdapterContext ctx, SummonFeeds feeds, ResourcePool mana, SummonStore.Summon hive,
                          SummonDefinition.Bees bees, Mob hiveBody) {
        SummonCandidates.HiveScan scan = new SummonCandidates.HiveScan();
        return () -> spawn(ctx, feeds, mana, hive, bees, hiveBody, scan);
    }

    /** CC'S CALL: a bee is born this many blocks above the hive's feet (on top of its block, not inside it). */
    static final double HATCH_UP = 1.2;

    /**
     * B6, B7: THE HIVE ENDED, for this cause ({@code SummonRemovals.discard}, every removal). A body that was no hive:
     * nothing. LINGER: every bee's timer starts now. LEAVE: every bee is removed, with the hive's own cause.
     */
    static void hiveEnded(AdapterContext ctx, SummonStore.Summon s, SummonRemoval cause) {
        boolean linger = SummonHive.fate(cause) == SummonHive.BeeFate.LINGER;
        java.util.function.IntConsumer release = ctx.summons().releaseOf(s.body()).orElse(null);   // T2: before it is forgotten
        List<UUID> leave = ctx.summons().hiveEnded(s.body(), linger, Bukkit.getCurrentTick());
        for (UUID bee : leave) SummonRemovals.remove(ctx, bee, cause);
        int released = SummonHive.releases(cause, s.enchants());   // T2: Territorial's bees, on a time-out or destruction only
        try {
            if (release != null && released > 0) release.accept(released);
        } finally {
            ctx.summons().forgetEndedOrder(s.body());   // A4: the release has taken the hive's order, or there was none to take
        }
    }
}
