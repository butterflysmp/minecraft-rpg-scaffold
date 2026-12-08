package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B2 and B5 (the seat's brief, 2026-12-08): who the bite bites, and its one clock per body. The wolf stands at the origin,
 * its eye 1.088 up (0.68 x 1.6, S1's rule), facing +x (yaw -90). A zombie's eye is 1.74 above its feet.
 */
class SummonBiteTest {

    private static final SummonDefinition.Bite BITE = new SummonDefinition.Bite(3.0, 120, "bone_whistle_bite");
    private static final UUID WOLF = new UUID(9, 9);
    private static final Vec3 EYE = SummonBite.eye(Vec3.ZERO, 1.088);
    private static final Aim EAST = SummonBite.aim(EYE, -90);
    private static final BiPredicate<Vec3, Vec3> CLEAR = (a, b) -> true;

    private static Combatant body(long id, Side side, double x, double z) {
        return new Combatant(new CombatantSnapshot(new UUID(1, id), new Vec3(x, 0, z), 1.74, true, side, 4, 0, 0, 0, 1, 0,
                0, false), null);
    }

    private static List<UUID> ids(List<Combatant> cs) {
        return cs.stream().map(Combatant::id).toList();
    }

    @Test
    void everyMobInsideTheConeIsBitten_nearestFirst() {
        Combatant near = body(1, Side.MOB, 1.5, 0.4);
        Combatant far = body(2, Side.MOB, 2.0, -0.5);
        assertEquals(List.of(near.id(), far.id()), ids(SummonBite.bitten(BITE, EAST, List.of(far, near), WOLF, null, CLEAR)),
                "both, the nearer first: Ben's 'everything that is hit'");
    }

    @Test
    void behind_beyondTheReach_andOutsideTheArc_areNotBitten() {
        Combatant inside = body(1, Side.MOB, 2.0, 0.0);
        Combatant behind = body(2, Side.MOB, -2.0, 0.0);
        Combatant beyond = body(3, Side.MOB, 3.5, 0.0);   // its sight point is 3.56 from the eye
        Combatant aside = body(4, Side.MOB, 0.5, 2.5);    // 79 degrees off the facing; the arc reaches 60
        assertEquals(List.of(inside.id()),
                ids(SummonBite.bitten(BITE, EAST, List.of(inside, behind, beyond, aside), WOLF, null, CLEAR)));
    }

    @Test
    void neverAPlayer_aSummon_orItself_andNeverThroughABlock() {
        Combatant mob = body(1, Side.MOB, 2.0, 0.0);
        Combatant him = body(2, Side.PLAYER, 1.8, 0.3);
        Combatant other = body(3, Side.SUMMON, 1.8, -0.3);
        Combatant self = new Combatant(new CombatantSnapshot(WOLF, new Vec3(0.5, 0, 0), 1.088, true, Side.MOB, 4, 0, 0, 0, 1,
                0, 0, false), null);
        assertEquals(List.of(mob.id()), ids(SummonBite.bitten(BITE, EAST, List.of(mob, him, other, self), WOLF, null, CLEAR)),
                "the SUMMON row of the one table, and its own id");
        BiPredicate<Vec3, Vec3> walled = (from, to) -> !to.equals(mob.state().sightPoint());
        assertEquals(List.of(), ids(SummonBite.bitten(BITE, EAST, List.of(mob), WOLF, null, walled)), "a block in the way");
        assertEquals(List.of(mob.id()), ids(SummonBite.bitten(BITE, EAST, List.of(mob), WOLF, null, CLEAR)), "control");
    }

    /** A passive body: a cow or a villager (CombatSides.passive), the snapshot's {@code passive} flag set. */
    private static Combatant passive(long id, double x, double z) {
        return new Combatant(new CombatantSnapshot(new UUID(1, id), new Vec3(x, 0, z), 1.3, true, Side.MOB, 4, 0, 0, 0, 1, 0,
                0, true), null);
    }

    /**
     * A1 (the seat's amendment 1, 2026-12-08), the area arm (U1, Ben's "5. Yes"): a passive body in the cone is spared,
     * unless the bite was aimed at it; a non-passive body beside it is bitten either way.
     */
    @Test
    void aPassiveBodyInTheConeIsSpared_unlessTheBiteWasAimedAtIt() {
        Combatant cow = passive(1, 1.5, 0.4);
        Combatant zombie = body(2, Side.MOB, 2.0, -0.5);
        assertEquals(List.of(zombie.id()), ids(SummonBite.bitten(BITE, EAST, List.of(cow, zombie), WOLF, null, CLEAR)),
                "aimed at nothing (the saddle): the cow is spared, the zombie bitten");
        assertEquals(List.of(zombie.id()),
                ids(SummonBite.bitten(BITE, EAST, List.of(cow, zombie), WOLF, zombie.id(), CLEAR)),
                "aimed at the zombie: the cow is still spared");
        assertEquals(List.of(cow.id(), zombie.id()),
                ids(SummonBite.bitten(BITE, EAST, List.of(cow, zombie), WOLF, cow.id(), CLEAR)),
                "aimed at the cow (his Sic on it): the cow is bitten, and the zombie beside it too");
        Combatant notPassive = body(1, Side.MOB, 1.5, 0.4);
        assertEquals(List.of(notPassive.id(), zombie.id()),
                ids(SummonBite.bitten(BITE, EAST, List.of(notPassive, zombie), WOLF, null, CLEAR)),
                "control: the same place, not passive, is bitten");
    }

    @Test
    void theYawIsMinecrafts_andTheAimCarriesItsOwnRight() {
        assertEquals(-90.0, SummonBite.yawToward(Vec3.ZERO, new Vec3(5, 0, 0)), 1e-9, "+x");
        assertEquals(0.0, SummonBite.yawToward(Vec3.ZERO, new Vec3(0, 3, 5)), 1e-9, "+z, height ignored");
        assertEquals(90.0, SummonBite.yawToward(Vec3.ZERO, new Vec3(-5, 0, 0)), 1e-9, "-x");
        for (double yaw : new double[] {0, -90, 90, 37.5, -150}) {
            Aim a = SummonBite.aim(EYE, yaw);
            Aim derived = new Aim(EYE, a.direction());
            assertEquals(0.0, a.right().subtract(derived.right()).length(), 1e-12, "the right agrees with Aim's at " + yaw);
            assertEquals(0.0, a.direction().y(), 0.0, "level");
            assertEquals(yaw, SummonBite.yawToward(Vec3.ZERO, a.direction()), 1e-9, "round trip at " + yaw);
        }
        assertEquals(new Vec3(3.0, 1.088, 0.0).subtract(SummonBite.front(EAST, BITE)).length(), 0.0, 1e-12,
                "the front: 3 along the facing, from the eye");
    }

    @Test
    void theBlockRefusesAnArcOutsideTheOpenInterval_aNonPositiveReach_andNoVisual() {
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bite(3, 0, "v"));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bite(3, 180, "v"));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bite(0, 120, "v"));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bite(3, 120, " "));
        assertEquals(179.9, new SummonDefinition.Bite(3, 179.9, "v").arcDegrees(), "control: inside the interval");
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, null));
    }

    /** S2 (the seat's fix-round brief, 2026-12-08): a weapon carries the bite sweep's group only when its summon bites. */
    @Test
    void s2_aWeaponBitesOnlyWhenASummonCastNamesASummonWithABite() {
        SummonDefinition biter = new SummonDefinition("biter", "wolf", "n", 160, 23, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.of(BITE)));
        SummonDefinition plain = new SummonDefinition("plain", "wolf", "n", 100, 20, 8, 30, 72, 48, 20, 100);
        java.util.function.Function<String, Optional<SummonDefinition>> find = id -> switch (id) {
            case "biter" -> Optional.of(biter);
            case "plain" -> Optional.of(plain);
            default -> Optional.empty();
        };
        var direct = new io.github.butterflysmp.rpg.core.ability.CastSpec.DirectSummon(32);
        assertTrue(SummonBite.weaponBites(List.of(new io.github.butterflysmp.rpg.core.ability.CastSpec.Summon("biter"), direct), find),
                "the whistle's shape: a summon that bites, and an order");
        assertFalse(SummonBite.weaponBites(List.of(new io.github.butterflysmp.rpg.core.ability.CastSpec.Summon("plain"), direct), find),
                "a summon with no bite block");
        assertFalse(SummonBite.weaponBites(List.of(new io.github.butterflysmp.rpg.core.ability.CastSpec.Summon("gone")), find),
                "a summon that did not load");
        assertFalse(SummonBite.weaponBites(List.of(direct), find), "an order alone summons nothing");
        assertFalse(SummonBite.weaponBites(List.of(), find), "no casts");
    }

    @Test
    void onlyAGuardHasABite() {
        SummonDefinition guard = new SummonDefinition("w", "wolf", "n", 160, 23, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.of(BITE)));
        assertEquals(Optional.of(BITE), guard.bite());
        assertEquals(Optional.empty(), new SummonDefinition("w", "wolf", "n", 100, 20, 8, 30, 72, 48, 20, 100).bite(),
                "a guard with no moves");
    }

    // ---- B4: on its own, the bite replaces the single hit ----

    @Test
    void aGuardWithABiteBitesInsteadOfHitting_andOneWithoutHitsAsBefore() {
        SummonDefinition plain = new SummonDefinition("w", "wolf", "n", 100, 20, 8, 30, 72, 48, 20, 100);
        assertEquals(SummonBite.Act.BITE, SummonBite.goalAct(WOLF_DEF, 1.9, 2.0, 500, 499, 0), "ready: a bite, never a hit");
        assertEquals(SummonBite.Act.NONE, SummonBite.goalAct(WOLF_DEF, 1.9, 2.0, 500, Long.MIN_VALUE / 2, 3),
                "its bite clock not ready: nothing, even with the old hit clock ready");
        assertEquals(SummonBite.Act.NONE, SummonBite.goalAct(WOLF_DEF, 2.1, 2.0, 500, 0, 0), "out of reach");
        assertEquals(SummonBite.Act.BITE, SummonBite.goalAct(WOLF_DEF, 2.0, 2.0, 500, 0, 0), "reach inclusive");
        assertEquals(SummonBite.Act.HIT, SummonBite.goalAct(plain, 1.9, 2.0, 520, 500, 0), "no bite: the hit, at 20");
        assertEquals(SummonBite.Act.NONE, SummonBite.goalAct(plain, 1.9, 2.0, 519, 500, 0), "no bite: 19 is not ready");
        assertEquals(SummonBite.Act.NONE, SummonBite.goalAct(plain, 2.1, 2.0, 520, 500, 0), "no bite: out of reach");
    }

    // ---- B5: the clock ----

    private static final SummonDefinition WOLF_DEF = new SummonDefinition("bone_whistle_wolf", "wolf", "n", 160, 23,
            OptionalDouble.of(1.6), new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.of(BITE)));

    private static SummonStore.Summon summon(UUID owner, String weapon, UUID body) {
        return SummonStore.Summon.cast(owner, weapon, body, WOLF_DEF, 100, "kinetic");
    }

    @Test
    void oneClockPerBody_readyAtExactlyTheCadence() {
        SummonStore store = new SummonStore();
        UUID him = new UUID(2, 1), body = new UUID(2, 2);
        store.place(summon(him, "bone_whistle", body));
        assertEquals(0, store.biteRemaining(body, 100, 40), "never bit: ready");
        assertTrue(store.bit(body, 100));
        assertEquals(40, store.biteRemaining(body, 100, 40));
        assertEquals(1, store.biteRemaining(body, 139, 40));
        assertEquals(0, store.biteRemaining(body, 140, 40), "100 + 40");
        assertFalse(store.bit(new UUID(2, 3), 100), "an unowned body keeps no clock");
        assertEquals(1, store.biteClocks());
    }

    @Test
    void theClockGoesWithTheBody_onEveryRemovalPath_soTheMapIsBounded() {
        SummonStore store = new SummonStore();
        UUID him = new UUID(3, 1);
        UUID a = new UUID(3, 2), b = new UUID(3, 3), c = new UUID(3, 4), d = new UUID(3, 5);
        store.place(summon(him, "bone_whistle", a));
        store.bit(a, 10);
        store.place(summon(him, "bone_whistle", b));   // the recast: a is replaced
        assertEquals(0, store.biteClocks(), "replace");
        assertEquals(0, store.biteRemaining(a, 11, 40), "the replaced body's clock is gone");
        store.bit(b, 20);
        store.remove(b);
        assertEquals(0, store.biteClocks(), "remove");
        store.place(summon(him, "whistle_two", c));
        store.bit(c, 30);
        store.removeAllOf(him);
        assertEquals(0, store.biteClocks(), "removeAllOf");
        store.place(summon(him, "bone_whistle", d));
        store.bit(d, 40);
        assertEquals(1, store.biteClocks(), "control: a live body keeps its clock");
        store.removeAll();
        assertEquals(0, store.biteClocks(), "removeAll");
        for (int i = 0; i < 1000; i++) {
            UUID x = new UUID(4, i);
            store.place(summon(him, "bone_whistle", x));
            store.bit(x, i);
        }
        assertEquals(1, store.biteClocks(), "a thousand recasts leave one clock: bounded by the owned bodies");
        assertEquals(Set.of("bone_whistle"), store.liveWeapons(him));
    }

    @Test
    void theTraceLineReadsByNamedFields() {
        SummonStore.Summon s = summon(new UUID(5, 1), "bone_whistle", new UUID(5, 2));
        assertEquals("SUMMON bite owner=00000000-0000-0005-0000-000000000001 weapon=bone_whistle"
                        + " body=00000000-0000-0005-0000-000000000002 at=1.00 2.00 3.00 ridden=false yaw=-90.00 hits=0 tick=77",
                SummonTrace.bite(s, new Vec3(1, 2, 3), false, -90, 0, 77), "hits=0 is still written");
    }
}
