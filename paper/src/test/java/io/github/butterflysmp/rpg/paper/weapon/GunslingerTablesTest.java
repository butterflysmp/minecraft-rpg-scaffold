package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.RapidFire;
import io.github.butterflysmp.rpg.core.ability.RapidFires;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.DrawRelease;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoPick;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.SlingshotRelease;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GUNSLINGER ON EVERY SHIPPED WEAPON (update 8 piece l, C4 and C5, 2026-12-24): the shipped {@code gunslinger.yml} switched on, the
 * shipped weapons fired. Every row is READ off this run.
 */
class GunslingerTablesTest {

    private static final UUID HIM = new UUID(0, 7);
    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));
    private static final AmmoPick.Picked IRON = new AmmoPick.Picked(0, new AmmoDefinition("iron_nugget", List.of("iron_nugget"),
            Rarity.COMMON, 8, 1.00, 0, Optional.empty(), false));

    private long now = 100_000;
    private final RapidFires fires = new RapidFires(() -> now);
    private final CooldownTracker tracker = new CooldownTracker(() -> now);
    private final ResourcePool pool = new ResourcePool(() -> now, 1_000_000, 1_000.0);
    private final WeaponService weapons = new WeaponService(new AbilityService(new AbilityRegistry(), tracker, pool));

    private static CastSpec.RapidFire gunslinger() {
        return assertInstanceOf(CastSpec.RapidFire.class, new AbilityLoader(Logger.getLogger("GunslingerTablesTest"))
                .loadAll(new File("src/main/resources/content/abilities")).find("gunslinger").orElseThrow().cast());
    }

    private static CombatantSnapshot him(double percent) {
        return new CombatantSnapshot(HIM, Vec3.ZERO, 1.62, true, MobHostility.Side.PLAYER, 1.0, 0.0, 0.0, 0.0, 1.0, percent);
    }

    /** What the press STARTS, off the tracker, with him as he is now. */
    private long stamped(WeaponDefinition w, TriggerBinding t, double chronos) {
        now += 100_000;
        return stampedNow(w, t, chronos);
    }

    private long stampedNow(WeaponDefinition w, TriggerBinding t, double chronos) {
        pool.setCurrent(HIM, ResourceCost.SOULS, 100);   // the Revenant Repeater's shots cost souls, which do not come back alone
        assertInstanceOf(AbilityService.CastResult.Success.class, weapons.fire(him(chronos), t, FORWARD, List.of(),
                fires.shotRate(HIM, w, t.input())), w.id());
        return tracker.ticksRemaining(HIM, t.ability().id());
    }

    private long stampedUnderGunslinger(WeaponDefinition w, TriggerBinding t, double chronos) {
        now += 100_000;
        fires.start(HIM, gunslinger());
        return stampedNow(w, t, chronos);
    }

    private static long held(long stamped) {
        return (stamped + 3) / 4 * 4;
    }

    @Test
    void theCrossbows() {
        List<String> rows = new ArrayList<>();
        for (WeaponDefinition w : TrueTooltipsConsistencyTest.load().weapons()) {
            if (w.ranger().filter(s -> s.type() == RangerType.CROSSBOW).isEmpty()) continue;
            TriggerBinding t = w.trigger("right_click").orElseThrow();
            StringBuilder row = new StringBuilder(w.id() + " base=" + t.ability().cooldownTicks());
            for (int chronos : new int[] {0, 10, 20, 30}) {
                long plain = stamped(w, t, chronos);
                long on = stampedUnderGunslinger(w, t, chronos);
                row.append(" ").append(chronos).append("%:").append(plain).append("/").append(held(plain)).append("->")
                        .append(on).append("/").append(held(on));
            }
            rows.add(row.toString());
        }
        rows.forEach(r -> System.out.println("GUNSLINGER CROSSBOW " + r));
        // Ben's seven held results with no Chronos (he accepted those steps): 28 is 1.4 s, 24 1.2, 16 0.8, 12 0.6, 8 0.4.
        java.util.Map<String, String> bens = java.util.Map.of("locust", "8", "boltor", "12", "revenant_repeater", "12",
                "breacher", "16", "crossbow", "28", "gilded_crossbow", "28", "dragons_breath", "24");
        assertEquals(bens, rows.stream().collect(java.util.stream.Collectors.toMap(r -> r.substring(0, r.indexOf(' ')),
                r -> r.replaceAll("^.* 0%:\\d+/\\d+->\\d+/(\\d+) .*$", "$1"))));
        // <Chronos>:<stamped>/<held> without it -> with it.
        assertEquals(List.of(
                "boltor base=16 0%:16/16->11/12 10%:14/16->10/12 20%:13/16->9/12 30%:11/12->8/8",
                "breacher base=20 0%:20/20->13/16 10%:18/20->12/12 20%:16/16->10/12 30%:14/16->9/12",
                "crossbow base=40 0%:40/40->27/28 10%:36/36->24/24 20%:32/32->22/24 30%:28/28->19/20",
                "dragons_breath base=32 0%:32/32->21/24 10%:29/32->19/20 20%:26/28->17/20 30%:22/24->15/16",
                "gilded_crossbow base=40 0%:40/40->27/28 10%:36/36->24/24 20%:32/32->22/24 30%:28/28->19/20",
                "locust base=12 0%:12/12->8/8 10%:11/12->7/8 20%:10/12->6/8 30%:8/8->6/8",
                "revenant_repeater base=16 0%:16/16->11/12 10%:14/16->10/12 20%:13/16->9/12 30%:11/12->8/8"), rows);
    }

    @Test
    void theBowsAndSlingshots() {
        List<String> rows = new ArrayList<>();
        for (WeaponDefinition w : TrueTooltipsConsistencyTest.load().weapons()) {
            if (w.weaponClass() != WeaponClass.RANGER || w.trigger("draw").isEmpty()) continue;
            boolean sling = w.windTicks() > 0;
            int need = sling ? w.windTicks() : w.drawTicks();
            rows.add(w.id() + " " + (sling ? "wind=" : "draw=") + need + " " + firstFull(w, sling, RapidFire.NORMAL) + "->"
                    + firstFull(w, sling, 1 + gunslinger().bonus()));
            assertEquals(0, stamped(w, w.trigger("draw").orElseThrow(), 0), "no interval before");
            assertEquals(0, stampedUnderGunslinger(w, w.trigger("draw").orElseThrow(), 0), "nor under it");
        }
        rows.forEach(r -> System.out.println("GUNSLINGER DRAWN " + r));
        assertEquals(List.of(
                "bow draw=20 20->14",
                "dragons_plume draw=20 20->14",
                "gilded_bow draw=20 20->14",
                "gilded_slingshot wind=12 12->8",
                "short_bow draw=12 12->8",
                "slingshot wind=12 12->8",
                "tattered_bow draw=18 18->12",
                "whisper_of_the_void draw=20 20->14",
                "withered_shortbow draw=16 16->11"), rows, "the first held tick at full force, without it and with it");
    }

    /** The fan he heard step at 14, 24 and 35 held ticks, let go at 36: five arrows while it is on, three just after it ended. */
    @Test
    void theDragonsPlumeLetGoAsItEnds() {
        WeaponDefinition plume = TrueTooltipsConsistencyTest.load().weapons().stream().filter(w -> w.id().equals("dragons_plume"))
                .findFirst().orElseThrow();
        List<Integer> arrows = new ArrayList<>();
        for (double rate : new double[] {1 + gunslinger().bonus(), RapidFire.NORMAL}) {
            arrows.add(assertInstanceOf(DrawRelease.Shot.class,
                    DrawRelease.decide(RapidFire.counted(36, rate), plume.drawTicks(), 24, plume.chargeFan())).arrows());
        }
        assertEquals(List.of(5, 3), arrows);
    }

    /** The draw sites count at his rate without asking the weapon's class (A1.4): right only while every drawn weapon is a Ranger's. */
    @Test
    void everyDrawnWeaponIsARangers() {
        List<String> drawn = new ArrayList<>();
        for (WeaponDefinition w : TrueTooltipsConsistencyTest.load().weapons()) {
            if (w.trigger("draw").isEmpty() && w.drawTicks() == 0 && w.windTicks() == 0) continue;
            drawn.add(w.id());
            assertEquals(WeaponClass.RANGER, w.weaponClass(), w.id() + ": Gunslinger's draw rate would now reach a non-Ranger weapon");
        }
        assertEquals(List.of("bow", "dragons_plume", "gilded_bow", "gilded_slingshot", "short_bow", "slingshot", "tattered_bow",
                "whisper_of_the_void", "withered_shortbow"), drawn);
    }

    private static int firstFull(WeaponDefinition w, boolean sling, double rate) {
        for (int h = 0; h < 100; h++) {
            double counted = RapidFire.counted(h, rate);
            if (sling ? SlingshotRelease.decide(counted, w.windTicks(), Optional.of(IRON)) instanceof SlingshotRelease.Shot
                    : DrawRelease.decide(counted, w.drawTicks(), 24, w.chargeFan()) instanceof DrawRelease.Shot s && s.force() == 1.0f) {
                return h;
            }
        }
        throw new AssertionError(w.id());
    }

    /** Every trigger of every other class, and every trigger of his that is no shot, stamps exactly what it did. */
    @Test
    void noOtherWeaponsCooldownMoves() {
        int asked = 0;
        for (WeaponDefinition w : TrueTooltipsConsistencyTest.load().weapons()) {
            for (TriggerBinding t : w.triggers()) {
                if (w.isRangerShot(t.input())) continue;
                assertEquals(1.0, rateOn(w, t), w.id() + "/" + t.input());
                assertTrue(w.weaponClass() != WeaponClass.RANGER, w.id() + ": every trigger a shipped Ranger weapon binds is its shot");
                asked++;
            }
        }
        assertTrue(asked > 30, "CONTROL: " + asked);
        WeaponDefinition staff = TrueTooltipsConsistencyTest.load().weapons().stream().filter(w -> w.id().equals("lapis_staff"))
                .findFirst().orElseThrow();
        assertEquals(16, stampedUnderGunslinger(staff, staff.trigger("right_click").orElseThrow(), 0));
    }

    private double rateOn(WeaponDefinition w, TriggerBinding t) {
        fires.start(HIM, gunslinger());
        return fires.shotRate(HIM, w, t.input());
    }
}
