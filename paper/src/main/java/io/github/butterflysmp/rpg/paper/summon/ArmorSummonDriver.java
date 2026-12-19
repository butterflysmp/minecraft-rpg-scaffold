package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SetSummon;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonRemoval;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision;
import io.github.butterflysmp.rpg.core.weapon.ArmorSummon;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.health.ArmorSetItems;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * AN ARMOUR SET'S KEPT SUMMON, WIRED (the seat's brief for the Voidren armour set, V4, 2026-12-19), in the manner of
 * {@code ArmorStrikeDriver}: the decisions are core's ({@link SetSummon}); this reads what it needs and acts.
 *
 * <h2>When it runs: on the reconcile pass, on his own thread</h2>
 *
 * {@code PlayerHealthSystem}'s reconcile pass (every 5 ticks, an entity task on HIM, so never while he is dead or offline)
 * reads his four slots ONCE and hands this the active sets ({@link #pass}). So the summon appears, or goes, on a pass tick:
 * within 5 ticks of the piece going on or coming off (UNVERIFIED in game; the period is the loop's). The spawn is at his own
 * position, on his thread; nothing here schedules, listens to packets or runs async.
 *
 * <h2>What a pass does, per set with a live {@code type: summon} entry, and per set-kept body of his</h2>
 *
 * <ul>
 *   <li>SPAWN: live, he is able (alive, not a spectator), no body under {@code armorset:<tier>}: one is made through
 *       {@link SummonService#spawn}, the ONE spawn path a cast uses (one body, the kind's own goal, the owner tag, the
 *       {@code SUMMON spawn} line), at the mean of the set's worn pieces' scores, with {@link SummonEnchants.AtCast#NONE}
 *       and the entry's {@code can_be_hurt}. No cost, no cooldown, no cast, no notice: none is reachable from here.</li>
 *   <li>REPLACE: live, and his body's score is not the mean now (a piece swapped for another of the same set): the same
 *       spawn, whose store place hands the old body back to be removed with {@code REPLACE}.</li>
 *   <li>REMOVE: a body of his under a set key whose entry is not live now (a piece came off, or was swapped for another
 *       set's): {@link SummonRemovals#remove} with {@link SummonRemoval#UNEQUIP}.</li>
 * </ul>
 *
 * His death, quit and world change remove it as they remove every summon (unchanged). After a respawn or a world change the
 * next pass finds the entry live and no body, and makes a new one. Nothing else re-creates a summon.
 */
public final class ArmorSummonDriver {

    private final AdapterContext ctx;
    private final SummonService summons;
    private final Supplier<SummonRegistry> registry;
    private final ArmorRegistry armor;

    public ArmorSummonDriver(AdapterContext ctx, SummonService summons, Supplier<SummonRegistry> registry,
                             ArmorRegistry armor) {
        this.ctx = ctx;
        this.summons = summons;
        this.registry = registry;
        this.armor = armor;
    }

    /**
     * Each active set's FIRST live summon entry, by set id, in the decision's order. CC'S CALL: one entry per set (a set
     * declaring two live summon entries keeps the first); no shipped set declares two.
     */
    static Map<String, ArmorSummon> liveOf(List<ArmorSetDecision.ActiveSet> active) {
        Map<String, ArmorSummon> live = new LinkedHashMap<>();
        for (ArmorSetDecision.ActiveSet set : active) {
            for (ArmorSetBonus b : set.bonuses()) {
                if (b.summon().isPresent()) {
                    live.putIfAbsent(set.id(), b.summon().get());
                    break;
                }
            }
        }
        return live;
    }

    /** One reconcile pass, on his thread, with the sets that pass read. */
    public void pass(Player player, List<ArmorSetDecision.ActiveSet> active) {
        UUID him = player.getUniqueId();
        SummonStore store = ctx.summons();
        boolean able = !player.isDead() && player.getGameMode() != GameMode.SPECTATOR;
        Map<String, ArmorSummon> live = liveOf(active);

        // The bodies his sets keep that are no longer live: removed, cause UNEQUIP.
        for (String key : store.liveWeapons(him)) {
            if (!SetSummon.isSetKey(key) || live.containsKey(key.substring(SetSummon.KEY_PREFIX.length()))) continue;
            Optional<UUID> body = store.bodyOf(him, key);
            if (body.isEmpty()) continue;
            if (SetSummon.decide(false, able, scoreOf(store, body), 0) == SetSummon.Action.REMOVE) {
                SummonRemovals.remove(ctx, body.get(), SummonRemoval.UNEQUIP);
            }
        }

        // Every live entry: made, kept or replaced.
        for (Map.Entry<String, ArmorSummon> e : live.entrySet()) {
            String key = SetSummon.key(e.getKey());
            ArmorSummon terms = e.getValue();
            Optional<UUID> body = store.bodyOf(him, key);
            List<Integer> pieces = ArmorSetItems.pieceScores(player, ctx.keys(), armor, e.getKey());
            if (pieces.isEmpty()) continue;   // unreachable while the entry is live: a live entry has a worn piece
            int score = SetSummon.meanDown(pieces);
            switch (SetSummon.decide(true, able, scoreOf(store, body), score)) {
                case SPAWN, REPLACE -> {
                    Optional<SummonDefinition> def = registry.get().find(terms.summonId());
                    if (def.isEmpty()) {
                        // The loader refuses a summon id not loaded, so only a summon registry swapped after the armour
                        // loaded could reach here; there is no content reload today.
                        ctx.warnOnce("Armor set '" + e.getKey() + "' keeps summon '" + terms.summonId() + "', which is not loaded");
                        continue;
                    }
                    summons.spawn(player, key, def.get(), score, terms.element(), SummonEnchants.AtCast.NONE,
                            terms.canBeHurt());
                }
                case KEEP, REMOVE -> { }
            }
        }
    }

    /** The score of his live body, or empty when none lives. */
    private static OptionalInt scoreOf(SummonStore store, Optional<UUID> body) {
        Optional<SummonStore.Summon> s = body.flatMap(store::of);
        return s.isPresent() ? OptionalInt.of(s.get().score()) : OptionalInt.empty();
    }
}
