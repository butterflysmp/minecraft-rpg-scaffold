package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.CombatWorld;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.weapon.GearScore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * THE RIDDEN FIREBALL, DECIDED (the seat's brief for the Blaze Lantern's polish, B5, 2026-12-19). Ben, verbatim:
 * <i>"Replacing it on the left click is a new attack, shoots a big fire ball that bursts on impact dealing damage with a 3
 * block radius"</i>; his answers: <i>"60 (Recommended)"</i> and <i>"5 seconds, no mana (Recommended)"</i>. Pure: whether
 * a click throws it ({@link #click}), what each body in the burst takes ({@link #damage}), and who is in the burst
 * ({@link #victims}). The paper side ({@code SummonRides.fireball}, {@code SummonBolt.fireball}) reads the world and acts.
 */
public final class SummonFireball {

    private SummonFireball() {}

    /** What one left click with the summon weapon does about the fireball. */
    public enum Click {
        /** Not his ride of this body, or its summon authors no fireball: the click is what it is unridden (the Mark). */
        PASS,
        /** Thrown: the click is consumed (no Mark ray, no order, no charge) and the clock starts. */
        THROW,
        /** On its clock: the click is consumed, one {@code SUMMON fireball-refused} line, and nothing else. */
        REFUSED,
        /**
         * W5 (the seat's brief of 2026-12-22; Ben: "Locked, like other guaranteed enchants", whose option read "Until then,
         * left click while riding the blaze does nothing"): he rides THIS body, its ride authors a fireball, and the cast
         * carried no Fireball enchant. The click is consumed (no fireball, and not the order either), one
         * {@code SUMMON ride-click-none} line, and nothing shown to him.
         */
        NOT_CARRIED
    }

    /**
     * B5 AND W5, THE CLICK: {@link Click#PASS} unless he rides THIS body and its summon's ride authors a fireball; then
     * {@link Click#NOT_CARRIED} when the cast carried no Fireball enchant ({@code carried} false:
     * {@link SummonEnchants.AtCast#carriesFireball}); else {@link Click#THROW} when its own clock has run out
     * ({@code remaining} 0), else {@link Click#REFUSED}. The clock is the store's fireball clock
     * ({@link SummonStore#fireballRemaining}), never the burst clock. It costs nothing.
     */
    public static Click click(boolean ridesThisBody, Optional<SummonDefinition.Fireball> fireball, boolean carried,
                              long remaining) {
        if (!ridesThisBody || fireball.isEmpty()) return Click.PASS;
        if (!carried) return Click.NOT_CARRIED;
        return remaining > 0 ? Click.REFUSED : Click.THROW;
    }

    /**
     * B5 AND W4, HOW MUCH: since 2026-12-22 the figure is the FIREBALL ENCHANT's value at its level (40 / 60 / 80), read at
     * the cast ({@link SummonEnchants.AtCast#fireball}); the summon file authors none (W2). It is scaled EXACTLY as the
     * summon's own authored damage is at its cast ({@link SummonStore.Summon#cast}): x the score the summon was cast at /
     * 100 ({@link GearScore#scaledDamage}; the stored score is already the clamped one), then x the Empower percent the
     * weapon carried at that cast ({@link SummonEnchants#damage}). So level II (60) at score 100 is 60, today's figure
     * before the enchant, and at 120 it is 72 where the bolt's 30 is 36. A cast that carried none prices 0.
     */
    public static double damage(SummonStore.Summon summon) {
        return SummonEnchants.damage(GearScore.scaledDamage(summon.enchants().fireball(), summon.score()),
                summon.enchants().empower());
    }

    /**
     * B5, WHO: every body the burst hits, each ONCE, the struck body first when there is one. A body is hit when it is one a
     * summon's hit may harm ({@link MobHostility#summonHarms}: never a player, never a summon), it is not the summon's own
     * body, and a saddle's bolt would not spare it ({@link SummonBite#boltSpares} with the saddle flag: never a passive
     * body). The struck body passes the same tests. No line of sight is asked from the burst point.
     *
     * @param near   the nearby query's answer about the burst point (the engine's burst query, {@code combatantsNear})
     * @param struck the body the flight ended on, or null when it ended on a block or at its range
     * @param bodyId the summon's own body, never hit
     */
    public static List<Combatant> victims(Collection<Combatant> near, Combatant struck, UUID bodyId) {
        List<Combatant> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        if (struck != null) consider(struck, bodyId, seen, out);
        for (Combatant c : near) consider(c, bodyId, seen, out);
        return out;
    }

    /** Where a fireball burst: the point, the body it ended on (null for a block or its range), and who it hits. */
    @FunctionalInterface
    public interface Burst {
        void at(Vec3 point, Combatant struck, List<Combatant> victims);
    }

    /**
     * B5, THE FLIGHT AND THE BURST: {@code castVisual} once at {@code from}; one {@link ProjectileFlight} flown as SUMMON
     * (through players and summons, Q3) from {@code from} toward {@code aim} at {@code speed}, for
     * {@link SummonDefinition.Fireball#lifetimeTicks}, its body the item display ({@code item} at {@code bodyScale}) and
     * its trail; {@code live} is asked each step, and false ends it with no burst (its body removed: the summon gone). Where
     * it ENDS FOR ANY OTHER REASON, a mob struck, a block struck, a body it may not harm met, or its range reached, it
     * BURSTS: {@code burstVisual} there, then the bodies of {@link #victims} about that point, handed to {@code onBurst}.
     * Returns false, and flies nothing, when the aim is the origin.
     *
     * @param caster the summon's body, frozen (its id is the one body never hit, and the one the trace ignores)
     */
    public static boolean fly(CombatWorld world, Caster caster, Vec3 from, Vec3 aim, SummonDefinition.Fireball fireball,
                              BooleanSupplier live, Burst onBurst) {
        Vec3 along = aim.subtract(from);
        if (along.lengthSquared() < 1e-12) return false;
        world.present(from, fireball.castVisual());
        ProjectileFlight.launch(world, caster, MobHostility.Side.SUMMON, from, along.normalize().scale(fireball.speed()),
                0.0, fireball.lifetimeTicks(),
                new ProjectileFlight.Look(fireball.trail(), fireball.item(), null, fireball.bodyScale()), null, live,
                (struck, point) -> {   // every ending but live's: a mob, a block, a spared body, or the range (expired)
                    world.present(point, fireball.burstVisual());
                    onBurst.at(point, struck, victims(world.combatantsNear(point, fireball.radius()), struck, caster.id()));
                });
        return true;
    }

    private static void consider(Combatant c, UUID bodyId, Set<UUID> seen, List<Combatant> out) {
        if (c.id().equals(bodyId) || !seen.add(c.id())) return;
        if (!mayHit(c, bodyId)) return;
        out.add(c);
    }

    /**
     * May this summon's ridden hit land on {@code c}? Not its own body; a body a summon's hit may harm
     * ({@link MobHostility#summonHarms}: never a player, never a summon); and one a saddle's bolt would not spare
     * ({@link SummonBite#boltSpares}: never a passive body). The burst's rule since B5, and Blaze Train's touch's (X7,
     * 2026-12-22), one rule for both.
     */
    public static boolean mayHit(Combatant c, UUID bodyId) {
        if (c.id().equals(bodyId)) return false;
        if (!MobHostility.summonHarms(c.state().side(), c.state().passive())) return false;
        return !SummonBite.boltSpares(true, c.state().passive(), c.id());
    }
}
