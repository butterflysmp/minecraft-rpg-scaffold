package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Candidate;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Decision;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Kind;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Modifier;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Term;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Terms;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HEALING TOME REWORKED INTO ENCHANTS (the seat's T2, T3 and T4, 2026-12-01). The curves here are Ben's numbers, which
 * the shipped files declare ({@code HealingTomeEnchantsTest} in paper reads them back from the files and runs this same
 * function over them): Radiant Pulse 10 / 20 / 30 HP every 240 ticks, Pulsar 20 / 40 / 60 ticks off, Overflow and Refund
 * 5 / 10 / 15 HP.
 */
class RadiantPulseTest {

    private static final int BASE = 240;
    private static final List<Integer> RADIANT = List.of(10, 20, 30);
    private static final List<Integer> PULSAR = List.of(20, 40, 60);
    private static final List<Integer> OVERFLOW = List.of(5, 10, 15);
    private static final List<Integer> REFUND = List.of(5, 10, 15);

    private static Optional<Terms> at(int radiant, int pulsar, int overflow, int refund) {
        return RadiantPulse.terms(BASE, RADIANT, radiant, List.of(
                new Modifier(Term.INTERVAL, PULSAR, pulsar),
                new Modifier(Term.ALLY_HEAL, OVERFLOW, overflow),
                new Modifier(Term.SELF_HEAL, REFUND, refund)));
    }

    // ---- T3: the terms, as a table ----

    /** The rows the gate reads, every number written out (no formula on this side). */
    @Test
    void t3_theNamedRows() {
        record Row(String why, int r, int p, int o, int f, int interval, int ally, int self) {}
        for (Row row : List.of(
                new Row("level I as minted", 1, 0, 0, 0, 240, 10, 10),
                new Row("Radiant II", 2, 0, 0, 0, 240, 20, 20),
                new Row("Radiant III", 3, 0, 0, 0, 240, 30, 30),
                new Row("Pulsar I alone moves only the interval", 1, 1, 0, 0, 220, 10, 10),
                new Row("Pulsar II", 1, 2, 0, 0, 200, 10, 10),
                new Row("Pulsar III", 1, 3, 0, 0, 180, 10, 10),
                new Row("Overflow I alone moves both heals", 1, 0, 1, 0, 240, 15, 15),
                new Row("Overflow III", 1, 0, 3, 0, 240, 25, 25),
                new Row("Refund I alone moves only his", 1, 0, 0, 1, 240, 10, 15),
                new Row("Refund III", 1, 0, 0, 3, 240, 10, 25),
                new Row("all at I (no two terms equal)", 1, 1, 1, 1, 220, 15, 20),
                new Row("all at III", 3, 3, 3, 3, 180, 45, 60),
                new Row("II, I, III, II", 2, 1, 3, 2, 220, 35, 45))) {
            Terms t = at(row.r(), row.p(), row.o(), row.f()).orElseThrow();
            assertEquals(new Terms(row.interval(), row.ally(), row.self()), t, row.why());
        }
    }

    /** Every one of the 256 combinations: the three terms each move by their own column only, and level 0 is no pulse. */
    @Test
    void t3_everyCombination() {
        int[] p = {0, 20, 40, 60};
        int[] r = {0, 10, 20, 30};
        int[] o = {0, 5, 10, 15};
        int[] f = {0, 5, 10, 15};
        int pulses = 0;
        for (int a = 0; a <= 3; a++) for (int b = 0; b <= 3; b++) for (int c = 0; c <= 3; c++) for (int d = 0; d <= 3; d++) {
            Optional<Terms> t = at(a, b, c, d);
            if (a == 0) {
                assertTrue(t.isEmpty(), "Radiant Pulse locked: no pulse at " + b + c + d);
                continue;
            }
            pulses++;
            assertEquals(new Terms(240 - p[b], r[a] + o[c], r[a] + o[c] + f[d]), t.orElseThrow(), "" + a + b + c + d);
        }
        assertEquals(192, pulses, "3 x 4 x 4 x 4 combinations pulse");
    }

    @Test
    void t3_theRangeOfEachTerm() {
        List<Integer> intervals = new ArrayList<>();
        int minAlly = Integer.MAX_VALUE, maxAlly = 0, minSelf = Integer.MAX_VALUE, maxSelf = 0;
        for (int a = 1; a <= 3; a++) for (int b = 0; b <= 3; b++) for (int c = 0; c <= 3; c++) for (int d = 0; d <= 3; d++) {
            Terms t = at(a, b, c, d).orElseThrow();
            if (!intervals.contains(t.intervalTicks())) intervals.add(t.intervalTicks());
            minAlly = Math.min(minAlly, t.allyHeal());
            maxAlly = Math.max(maxAlly, t.allyHeal());
            minSelf = Math.min(minSelf, t.selfHeal());
            maxSelf = Math.max(maxSelf, t.selfHeal());
        }
        intervals.sort(null);
        assertEquals(List.of(180, 200, 220, 240), intervals);
        assertEquals(List.of(10, 45, 10, 60), List.of(minAlly, maxAlly, minSelf, maxSelf));
    }

    @Test
    void t3_anIntervalBelowOneTickIsRefused_notFloored() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> RadiantPulse.terms(40, RADIANT, 1,
                List.of(new Modifier(Term.INTERVAL, PULSAR, 2))));
        assertTrue(ex.getMessage().contains("interval"), ex.getMessage());
        assertEquals(1, RadiantPulse.terms(21, RADIANT, 1, List.of(new Modifier(Term.INTERVAL, PULSAR, 1)))
                .orElseThrow().intervalTicks(), "control: 1 tick is legal");
    }

    // ---- T2: the modifier relation is a declared property of the EFFECT ----

    @Test
    void t2_theThreeModifiersAreDeclaredOnTheirEffects() {
        assertNull(EnchantEffect.RADIANT_PULSE.modifies(), "the behaviour modifies nothing");
        assertTrue(EnchantEffect.RADIANT_PULSE.accessoryBehaviour());
        assertEquals(EnchantEffect.RADIANT_PULSE, EnchantEffect.PULSAR.modifies());
        assertEquals(Term.INTERVAL, EnchantEffect.PULSAR.modifierTerm());
        assertEquals(EnchantEffect.RADIANT_PULSE, EnchantEffect.OVERFLOW.modifies());
        assertEquals(Term.ALLY_HEAL, EnchantEffect.OVERFLOW.modifierTerm());
        assertEquals(EnchantEffect.RADIANT_PULSE, EnchantEffect.REFUND.modifies());
        assertEquals(Term.SELF_HEAL, EnchantEffect.REFUND.modifierTerm());
        List<EnchantEffect> modifiers = new ArrayList<>();
        for (EnchantEffect e : EnchantEffect.values()) if (e.modifies() == EnchantEffect.RADIANT_PULSE) modifiers.add(e);
        assertEquals(List.of(EnchantEffect.PULSAR, EnchantEffect.OVERFLOW, EnchantEffect.REFUND), modifiers,
                "exactly three modifiers, all of Radiant Pulse");
        for (EnchantEffect e : modifiers) {
            assertTrue(e.accessoryBehaviour(), e + " is accessory-only");
            assertNull(e.wearerStat(), e + " grants no stat of its own");
        }
    }

    // ---- T4: who is an ally, and who is healed how much ----

    private static final UUID HIM = UUID.nameUUIDFromBytes("ben".getBytes());
    private static final Vec3 HERE = new Vec3(0, 64, 0);
    private static final Terms ALL_ONE = new Terms(220, 15, 20);

    /**
     * The rows below test radius, world, kind, life and the amounts, so every body in them is HIS or his party's (A5's
     * allegiance answers yes for all). Who is NOT his is {@link #a5_anOutsiderAndHisSummonAreNotHealed}'s.
     */
    private static final io.github.butterflysmp.rpg.core.party.Allegiance ALL_HIS = (a, b) -> true;

    private static Candidate c(String name, Kind kind, double dx, double health, double max) {
        UUID id = name.equals("ben") ? HIM : UUID.nameUUIDFromBytes(name.getBytes());
        return new Candidate(id, name, kind, "world", new Vec3(dx, 64, 0), true, false, health, max);
    }

    @Test
    void t4_theTable() {
        record Row(String why, Candidate c, boolean ally, double healed) {}
        for (Row row : List.of(
                new Row("the wearer, missing 40: the SELF amount", c("ben", Kind.PLAYER, 0, 60, 100), true, 20),
                new Row("another player, missing 40: the ALLY amount", c("amy", Kind.PLAYER, 3, 60, 100), true, 15),
                new Row("a player's summon, missing 40: the ALLY amount", c("wolf", Kind.SUMMON, 3, 60, 100), true, 15),
                new Row("a summon missing 4: healed to its max", c("pup", Kind.SUMMON, 3, 96, 100), true, 4),
                new Row("the wearer missing 4: healed to his max", c("ben", Kind.PLAYER, 0, 96, 100), true, 4),
                new Row("a summon exactly 8 away (inclusive)", c("edge", Kind.SUMMON, 8.0, 60, 100), true, 15),
                new Row("a summon 8.001 away", c("far", Kind.SUMMON, 8.001, 60, 100), false, 0),
                new Row("a hurt mob (a frozen zombie)", c("zombie", Kind.MOB, 3, 10, 100), false, 0),
                new Row("a hurt animal (a cow)", c("cow", Kind.MOB, 3, 3, 10), false, 0),
                new Row("an armour stand", c("stand", Kind.ARMOR_STAND, 3, 1, 10), false, 0),
                new Row("anything else (a villager)", c("villager", Kind.OTHER, 3, 1, 20), false, 0))) {
            assertEquals(row.ally(), RadiantPulse.isAlly(8, "world", HERE, row.c(), true), row.why());
            Decision d = RadiantPulse.decide(ALL_ONE, 8, HIM, "world", HERE, ALL_HIS, List.of(row.c()));
            assertEquals(row.ally(), d.fires(), row.why() + ": fires only with a hurt ally");
            if (row.ally()) {
                assertEquals(1, d.heals().size(), row.why());
                assertEquals(row.healed(), d.heals().get(0).amount(), row.why());
            } else {
                assertTrue(d.heals().isEmpty(), row.why());
            }
        }
    }

    @Test
    void t4_theKindOfEachHeal() {
        Decision d = RadiantPulse.decide(ALL_ONE, 8, HIM, "world", HERE, ALL_HIS, List.of(
                c("ben", Kind.PLAYER, 0, 50, 100), c("amy", Kind.PLAYER, 2, 50, 100), c("wolf", Kind.SUMMON, 2, 50, 100)));
        assertEquals(List.of("self", "player", "summon"), d.heals().stream().map(h -> h.kind().token()).toList());
        assertEquals(List.of(20.0, 15.0, 15.0), d.heals().stream().map(RadiantPulse.Heal::amount).toList());
    }

    /**
     * A5 (the seat, 2026-12-02; Ben: "4. Yes, only party members"): the wearer, his party's members and the summons of any
     * of them are healed; a player outside his party and that player's summon are not, however hurt and however near.
     */
    @Test
    void a5_anOutsiderAndHisSummonAreNotHealed() {
        var book = new io.github.butterflysmp.rpg.core.party.PartyBook(() -> 0, n -> 0, ch -> { });
        Candidate amy = c("amy", Kind.PLAYER, 2, 50, 100), amysWolf = c("amysWolf", Kind.SUMMON, 2, 50, 100),
                cy = c("cy", Kind.PLAYER, 2, 50, 100), cysWolf = c("cysWolf", Kind.SUMMON, 2, 50, 100),
                bensWolf = c("bensWolf", Kind.SUMMON, 2, 50, 100);
        java.util.Map<UUID, UUID> owners = java.util.Map.of(amysWolf.id(), amy.id(), cysWolf.id(), cy.id(),
                bensWolf.id(), HIM);
        var allegiance = io.github.butterflysmp.rpg.core.party.Allegiance.of(book,
                id -> java.util.Optional.ofNullable(owners.get(id)));
        List<Candidate> near = List.of(c("ben", Kind.PLAYER, 0, 50, 100), amy, amysWolf, cy, cysWolf, bensWolf);

        // NO PARTY: him and his own wolf only.
        assertEquals(List.of("ben", "bensWolf"),
                RadiantPulse.decide(ALL_ONE, 8, HIM, "world", HERE, allegiance, near).heals().stream().map(h -> h.name()).toList());
        // IN A PARTY WITH AMY: Amy and her wolf too; Cy and his wolf never.
        book.create(HIM);
        book.invite(HIM, amy.id());
        book.join(amy.id(), HIM);
        Decision d = RadiantPulse.decide(ALL_ONE, 8, HIM, "world", HERE, allegiance, near);
        assertEquals(List.of("ben", "amy", "amysWolf", "bensWolf"), d.heals().stream().map(h -> h.name()).toList());
        assertEquals(4, d.allies());
    }

    // ---- T5: it fires only when an ally is hurt ----

    @Test
    void t5_nobodyHurt_noFire_andAHurtMobDoesNotMakeItFire() {
        Decision full = RadiantPulse.decide(ALL_ONE, 8, HIM, "world", HERE, ALL_HIS, List.of(
                c("ben", Kind.PLAYER, 0, 100, 100), c("wolf", Kind.SUMMON, 2, 40, 40), c("zombie", Kind.MOB, 2, 1, 100)));
        assertFalse(full.fires());
        assertEquals(2, full.allies(), "two allies counted, neither hurt");
        Decision summonHurt = RadiantPulse.decide(ALL_ONE, 8, HIM, "world", HERE, ALL_HIS, List.of(
                c("ben", Kind.PLAYER, 0, 100, 100), c("wolf", Kind.SUMMON, 2, 30, 40)));
        assertTrue(summonHurt.fires(), "a hurt SUMMON alone makes it fire");
        assertEquals(1, summonHurt.heals().size(), "he, unhurt, gains nothing");
        assertEquals("summon", summonHurt.heals().get(0).kind().token());
    }

    @Test
    void t4_deadSpectatorsOtherWorldsAndDuplicatesAreNotAllies() {
        Candidate dead = new Candidate(UUID.randomUUID(), "dead", Kind.PLAYER, "world", HERE, false, false, 0, 100);
        Candidate zero = new Candidate(UUID.randomUUID(), "zero", Kind.SUMMON, "world", HERE, true, false, 0, 100);
        Candidate spec = new Candidate(UUID.randomUUID(), "spec", Kind.PLAYER, "world", HERE, true, true, 50, 100);
        Candidate nether = new Candidate(UUID.randomUUID(), "nether", Kind.PLAYER, "world_nether", HERE, true, false, 50, 100);
        for (Candidate x : List.of(dead, zero, spec, nether)) assertFalse(RadiantPulse.isAlly(8, "world", HERE, x, true), x.name());
        Candidate amy = c("amy", Kind.PLAYER, 2, 50, 100);
        assertEquals(1, RadiantPulse.decide(ALL_ONE, 8, HIM, "world", HERE, ALL_HIS, List.of(amy, amy)).heals().size(), "once each");
    }

    // ---- T8: the wording (SEAT PLACEHOLDER 2026-12-01, OPEN FOR BEN) ----

    @Test
    void t8_theLines() {
        assertEquals("Heals allies within 8 blocks for 10 every 12s", RadiantPulse.pulseLine(8, new Terms(240, 10, 10)));
        assertEquals("Heals allies within 8 blocks for 45 every 9s", RadiantPulse.pulseLine(8, new Terms(180, 45, 60)));
        assertEquals("Heals allies within 8 blocks for 10 every 11s", RadiantPulse.pulseLine(8, new Terms(220, 10, 10)));
        assertEquals(Optional.empty(), RadiantPulse.selfLine(new Terms(240, 10, 10)), "no Refund: no second line");
        assertEquals(Optional.of("and heals you for 60"), RadiantPulse.selfLine(new Terms(180, 45, 60)));
        assertEquals("-1s Radiant Pulse cooldown", RadiantPulse.modifierLine(Term.INTERVAL, 20));
        assertEquals("+10 Radiant Pulse healing", RadiantPulse.modifierLine(Term.ALLY_HEAL, 10));
        assertEquals("+15 Radiant Pulse self-heal", RadiantPulse.modifierLine(Term.SELF_HEAL, 15));
        assertEquals("every 12.5s", "every " + RadiantPulse.seconds(250) + "s", "a non-whole second is not rounded away");
    }
}
