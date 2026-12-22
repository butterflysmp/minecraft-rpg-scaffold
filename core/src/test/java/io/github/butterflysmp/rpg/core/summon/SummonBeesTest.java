package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.weapon.SummonLoreLines;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BEEHIVE'S BEES (u7/be-bees, the seat's brief of 2026-12-22, B1 to B9, L1, H9's bee lines), executed over whole grids.
 * Ben: "Summons a bee every 6 seconds", "The bees have 60 health and deal 8 damage", "Every 2 seconds", "Hive takes the
 * slot, bees are free", "They guard the hive", "Bees stay until killed or the hive is destroyed then a 30s timer starts
 * and they disappear", "Sends every bee at a mob".
 */
class SummonBeesTest {

    /** The bee as the shipped file authors it: 60 health, 8 damage, a sting every 40 ticks; the wolf's guard radii. */
    static SummonDefinition beeDef() {
        return new SummonDefinition("beehive_bee", "bee", "{owner}'s Bee", 60, 8, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100), true);
    }

    static final SummonDefinition.Bees BEES = new SummonDefinition.Bees(beeDef(), 120, 12, 4, 600);
    static final SummonDefinition.Hive HIVE = new SummonDefinition.Hive(600, 24, 10, 8, "bee_nest", Optional.of(BEES));

    static SummonDefinition hiveDef() {
        return new SummonDefinition("beehive_hive", "pig", "{owner}'s Hive", 250, 0, OptionalDouble.empty(), HIVE, true);
    }

    static final UUID HIM = new UUID(1, 1);

    /** B1: the due ticks over the whole of a 30 s hive and past it: 0, 120, 240, 360, 480; five; none at 600 or after. */
    @Test
    void beesAreDueAtTheCastAndEverySixSeconds_noneAtTheEnd() {
        List<Long> due = new ArrayList<>();
        for (long t = -200; t <= 1200; t++) if (SummonHive.beeDue(t, BEES.everyTicks(), HIVE.lifeTicks())) due.add(t);
        assertEquals(List.of(0L, 120L, 240L, 360L, 480L), due);
        assertEquals(5, SummonHive.beesInAll(120, 600));
        // the Swarm lives (36, 42, 48 s), and the edges: a life exactly on the grid makes none at its end
        assertEquals(6, SummonHive.beesInAll(120, 720));
        assertEquals(7, SummonHive.beesInAll(120, 840));
        assertEquals(8, SummonHive.beesInAll(120, 960));
        assertEquals(1, SummonHive.beesInAll(120, 120));
        assertEquals(2, SummonHive.beesInAll(120, 121));
        for (int life : new int[] {1, 119, 120, 121, 600, 601, 720, 960}) {
            int n = 0;
            for (long t = 0; t < 2000; t++) if (SummonHive.beeDue(t, 120, life)) n++;
            assertEquals(SummonHive.beesInAll(120, life), n, "life " + life);
        }
    }

    /** B6, B7: the fate of the bees for EVERY cause a summon can leave by. */
    @Test
    void theBeesLingerOnlyWhenTheHiveTimedOutWasDestroyedOrWasReplaced() {
        Map<SummonRemoval, SummonHive.BeeFate> got = new EnumMap<>(SummonRemoval.class);
        for (SummonRemoval c : SummonRemoval.values()) got.put(c, SummonHive.fate(c));
        Map<SummonRemoval, SummonHive.BeeFate> want = new EnumMap<>(SummonRemoval.class);
        for (SummonRemoval c : SummonRemoval.values()) want.put(c, SummonHive.BeeFate.LEAVE);
        want.put(SummonRemoval.EXPIRED, SummonHive.BeeFate.LINGER);
        want.put(SummonRemoval.DEATH, SummonHive.BeeFate.LINGER);
        want.put(SummonRemoval.REPLACE, SummonHive.BeeFate.LINGER);
        assertEquals(want, got);
        assertEquals(14, got.size(), "every cause there is");
    }

    /** B6: the timer ends at exactly its tick. */
    @Test
    void theLingerEndsAtExactlyItsTick() {
        for (long now = 900; now <= 1100; now++) assertEquals(now >= 1000, SummonHive.lingerEnded(1000, now), "now " + now);
    }

    private static SummonStore.Summon hive(UUID body, String item) {
        return SummonStore.Summon.cast(HIM, "beehive", body, hiveDef(), 100, "nature").withItem(item);
    }

    private static SummonStore.Summon bee(UUID body, String item) {
        return SummonStore.Summon.cast(HIM, "beehive", body, beeDef(), 100, "nature").withItem(item);
    }

    /**
     * B4: THE HIVE TAKES THE SLOT, THE BEES ARE FREE. Five bees under one hive: his live list is the hive alone, so the cap
     * refuses another weapon's summon at one and replaces only the hive at a recast; no bee is ever counted or replaced.
     */
    @Test
    void beesNeverTakeASlot_theCapCountsTheHiveAlone() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h, "item-a"));
        assertTrue(store.markHive(h, 600));
        List<UUID> made = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            UUID b = UUID.randomUUID();
            assertTrue(store.placeFree(bee(b, "item-a"), h));
            made.add(b);
        }
        assertEquals(List.of(new SummonCap.Live("beehive", "item-a", h)), store.live(HIM));
        assertEquals(java.util.Set.of("beehive"), store.liveWeapons(HIM));
        assertEquals(made, store.bees(HIM, "beehive", "item-a"));
        assertEquals(5, store.beesOf(h).size());
        for (UUID b : made) {
            assertTrue(store.owns(b), "a bee is owned: its hit clock, order and death hook work");
            assertEquals(Optional.of(h), store.hiveOf(b));
        }
        assertEquals(SummonCap.Verdict.REFUSED_FULL,
                SummonCap.decide("bone_whistle", "item-w", store.live(HIM), OptionalInt.of(1)).verdict());
        SummonCap.Decision recast = SummonCap.decide("beehive", "item-a", store.live(HIM), OptionalInt.of(1));
        assertEquals(SummonCap.Verdict.REPLACE, recast.verdict());
        assertEquals(Optional.of(h), store.slotBody(HIM, "beehive", "item-a"));
    }

    /** B1: a bee is placed only under a STANDING hive, never twice, never under a body that is no hive. */
    @Test
    void aBeeIsPlacedOnlyUnderAStandingHive() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        assertFalse(store.markHive(h, 600), "not owned");
        store.place(hive(h, "i"));
        UUID b = UUID.randomUUID();
        assertFalse(store.placeFree(bee(b, "i"), h), "not marked");
        store.markHive(h, 600);
        assertTrue(store.placeFree(bee(b, "i"), h));
        assertFalse(store.placeFree(bee(b, "i"), h), "already owned");
        store.remove(h);
        store.hiveEnded(h, true, 0);
        assertFalse(store.placeFree(bee(UUID.randomUUID(), "i"), h), "its hive has ended");
    }

    /** B6: at a lingering end every bee stops guarding the hive and starts its 600 tick timer, from the end's tick. */
    @Test
    void aLingeringEndStartsEveryBeesTimer() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h, "i"));
        store.markHive(h, 600);
        UUID b1 = UUID.randomUUID();
        UUID b2 = UUID.randomUUID();
        store.placeFree(bee(b1, "i"), h);
        store.placeFree(bee(b2, "i"), h);
        for (UUID b : List.of(b1, b2)) assertEquals(OptionalLong.empty(), store.lingerUntil(b), "no timer while it stands");
        store.remove(h);
        assertEquals(List.of(), store.hiveEnded(h, true, 1000), "nobody leaves at a lingering end");
        for (UUID b : List.of(b1, b2)) {
            assertEquals(OptionalLong.of(1600), store.lingerUntil(b));
            assertEquals(Optional.empty(), store.hiveOf(b), "it guards him now");
            assertTrue(store.owns(b));
        }
        assertEquals(0, store.hivesStanding());
        assertEquals(2, store.beesLingering());
        assertEquals(List.of(b1, b2), store.bees(HIM, "beehive", "i"), "the left click still reaches them");
        store.remove(b1);
        assertEquals(1, store.beesLingering());
        assertEquals(1, store.beesOwned());
    }

    /** B7: at any other end the bees are handed back to leave, and none starts a timer. */
    @Test
    void aLeavingEndHandsBackEveryBee() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h, "i"));
        store.markHive(h, 600);
        UUID b1 = UUID.randomUUID();
        store.placeFree(bee(b1, "i"), h);
        store.remove(h);
        assertEquals(List.of(b1), store.hiveEnded(h, false, 1000));
        assertEquals(OptionalLong.empty(), store.lingerUntil(b1));
        assertEquals(List.of(), store.hiveEnded(h, false, 1000), "once");
        assertEquals(List.of(), store.hiveEnded(UUID.randomUUID(), true, 0), "no hive");
    }

    /** B7: his death, quit or world change takes his hive and every bee, and leaves nothing behind in any map. */
    @Test
    void removeAllOfTakesHisBeesToo_andEveryMapEmpties() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h, "i"));
        store.markHive(h, 600);
        UUID b1 = UUID.randomUUID();
        UUID b2 = UUID.randomUUID();
        store.placeFree(bee(b1, "i"), h);
        store.placeFree(bee(b2, "i"), h);
        store.direct(b1, UUID.randomUUID());
        List<UUID> gone = store.removeAllOf(HIM).stream().map(SummonStore.Summon::body).toList();
        assertEquals(List.of(h, b1, b2), gone);
        assertEquals(List.of(), store.hiveEnded(h, true, 0), "its bees are gone already");
        assertEquals(0, store.beesOwned());
        assertEquals(0, store.beesLingering());
        assertEquals(0, store.hivesStanding());
        assertEquals(List.of(), store.all());
        assertEquals(Optional.empty(), store.directed(b1));

        store.place(hive(h, "i"));
        store.markHive(h, 600);
        store.placeFree(bee(b1, "i"), h);
        assertEquals(2, store.removeAll().size());
        assertEquals(0, store.beesOwned());
        assertEquals(0, store.hivesStanding());
    }

    /** L1: a bee made while the hive holds an order takes it; one made before takes the order the click gave it. */
    @Test
    void aBeeMadeLaterInheritsTheHivesOrder() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h, "i"));
        store.markHive(h, 600);
        UUID early = UUID.randomUUID();
        store.placeFree(bee(early, "i"), h);
        UUID mob = UUID.randomUUID();
        assertEquals(1, store.directBees(HIM, "beehive", "i", h, mob));
        assertEquals(Optional.of(mob), store.directed(early));
        assertEquals(Optional.of(mob), store.directed(h));
        UUID late = UUID.randomUUID();
        store.placeFree(bee(late, "i"), h);
        assertEquals(Optional.of(mob), store.directed(late));
        // no bee of THIS copy: nothing ordered (the click charges nothing)
        assertEquals(0, store.directBees(HIM, "beehive", "other", h, mob));
    }

    /** L1: with no living bee the order is given to nobody, the hive included: 0, so nothing is charged. */
    @Test
    void noLivingBee_noOrder() {
        SummonStore store = new SummonStore();
        UUID h = UUID.randomUUID();
        store.place(hive(h, "i"));
        store.markHive(h, 600);
        assertEquals(0, store.directBees(HIM, "beehive", "i", h, UUID.randomUUID()));
        assertEquals(Optional.empty(), store.directed(h));
    }

    private static SummonGuard.Candidate mob(UUID id, MobHostility.Side side, Vec3 at, boolean reason) {
        return new SummonGuard.Candidate(id, side, at, true, OptionalLong.empty(), reason);
    }

    /**
     * B5: WHILE THE HIVE STANDS, a bee attacks a reason ({@link SummonHive#beeReason}) within 12 of the HIVE, never one
     * beyond, never a summon or a player, and the hive (not him) is the centre: him 50 blocks away changes nothing.
     */
    @Test
    void whileTheHiveStands_aBeeGuardsTheHiveNotHim() {
        Vec3 hive = new Vec3(0, 64, 0);
        Vec3 beeAt = new Vec3(1, 66, 0);
        int acquired = 0;
        int cells = 0;
        for (MobHostility.Side side : MobHostility.Side.values()) {
            for (boolean hostileKind : new boolean[] {false, true}) {
                for (boolean targets : new boolean[] {false, true}) {
                    for (double d = 0; d <= 20; d += 0.5) {
                        cells++;
                        UUID m = UUID.randomUUID();
                        SummonGuard.Decision dec = SummonHive.beeDecide(BEES, hive, beeAt, Optional.empty(), Optional.empty(),
                                List.of(mob(m, side, new Vec3(d, 64, 0), SummonHive.beeReason(hostileKind, targets))), 0);
                        boolean want = side == MobHostility.Side.MOB && (hostileKind || targets) && d <= 12;
                        assertEquals(want, dec.held().isPresent(),
                                side + " hostile=" + hostileKind + " targets=" + targets + " d=" + d);
                        if (want) {
                            acquired++;
                            assertEquals(m, dec.held().get().id());
                        }
                    }
                }
            }
        }
        assertEquals(3 * 2 * 2 * 41, cells);
        assertEquals(3 * 25, acquired, "the MOB side, three reasons of four, 0 to 12 by halves");
    }

    /** B5: idle, a bee beyond the hover radius of the hive flies back; beyond its teleport-back it is put back. */
    @Test
    void anIdleBeeReturnsToTheHive() {
        Vec3 hive = new Vec3(0, 64, 0);
        SummonDefinition guard = BEES.hiveGuard();
        assertEquals(4.0, guard.guardRadius());
        assertEquals(12.0, guard.triggerRadius());
        for (double d = 0; d <= 60; d += 1) {
            Vec3 at = new Vec3(d, 64, 0);
            assertEquals(d > 4, SummonGuard.needsReturn(guard, hive, at), "d " + d);
            SummonGuard.Decision dec = SummonHive.beeDecide(BEES, hive, at, Optional.empty(), Optional.empty(), List.of(), 0);
            assertEquals(d > 48, dec.teleport(), "d " + d);
        }
    }

    /** L1: an order holds over any reason, and a mob ordered 30 blocks from the hive is still chased. */
    @Test
    void anOrderedMobIsChasedBeyondTheGuardRadius() {
        Vec3 hive = new Vec3(0, 64, 0);
        UUID ordered = UUID.randomUUID();
        UUID near = UUID.randomUUID();
        SummonGuard.Decision dec = SummonHive.beeDecide(BEES, hive, hive, Optional.of(ordered), Optional.empty(),
                List.of(mob(ordered, MobHostility.Side.MOB, new Vec3(30, 64, 0), false),
                        mob(near, MobHostility.Side.MOB, new Vec3(2, 64, 0), true)), 0);
        assertEquals(ordered, dec.held().orElseThrow().id());
        assertEquals(SummonGuard.Why.DIRECTED, dec.held().get().tier());
    }

    /** B9 and the file's shape: a bee is a guard with no ride, bite or leap; a hive's bees are present or empty. */
    @Test
    void aBeeIsAPlainGuard() {
        SummonDefinition wolfLike = new SummonDefinition("b", "bee", "b", 60, 8, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100,
                        Optional.of(new SummonDefinition.Bite(3, 120, 1, "v"))), false);
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bees(wolfLike, 120, 12, 4, 600));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bees(hiveDef(), 120, 12, 4, 600));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bees(beeDef(), 0, 12, 4, 600));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bees(beeDef(), 120, 0, 4, 600));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Bees(beeDef(), 120, 12, 4, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.Hive(600, 24, 10, 8, "bee_nest", null));
    }

    /**
     * B2, B8, H9: the bee's numbers, as the cast makes them: 60 health and 8 damage at gear score 100, both x score / 100,
     * Thick Skin on its health, Empower on its damage; and the tooltip's rows in order.
     */
    @Test
    void theBeesNumbersAndTheTooltipRows() {
        SummonStore.Summon at100 = SummonStore.Summon.cast(HIM, "beehive", HIM, beeDef(), 100, "nature");
        assertEquals(60.0, at100.health());
        assertEquals(8.0, at100.damage());
        assertEquals("nature", at100.element());
        SummonStore.Summon at350 = SummonStore.Summon.cast(HIM, "beehive", HIM, beeDef(), 350, "nature");
        assertEquals(210.0, at350.health());
        assertEquals(28.0, at350.damage());
        List<String> rows = SummonLoreLines.stats(hiveDef(), 100, SummonEnchants.AtCast.NONE).stream()
                .map(r -> r.label() + r.value()).toList();
        assertEquals(List.of("Hive Health: 250", "Hive Duration: 30s", "Bee Health: 60", "Bee Damage: 8",
                "Attack Speed: 2.0s"), rows);
        // Thick Skin III and Empower III, as the cast reads them: both the hive's and the bee's health move, the damage too
        SummonEnchants.AtCast both = new SummonEnchants.AtCast(20, 20);
        SummonStore.Summon skinned = SummonStore.Summon.cast(HIM, "beehive", HIM, beeDef(), 100, "nature", both);
        List<String> rows2 = SummonLoreLines.stats(hiveDef(), 100, both).stream().map(r -> r.label() + r.value()).toList();
        assertEquals("Bee Health: " + io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines.damageNumber(skinned.health()),
                rows2.get(2));
        assertEquals("Bee Damage: " + io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines.damageNumber(skinned.damage()),
                rows2.get(3));
        assertTrue(skinned.health() > 60.0 && skinned.damage() > 8.0, "both enchants moved it");
    }
}
