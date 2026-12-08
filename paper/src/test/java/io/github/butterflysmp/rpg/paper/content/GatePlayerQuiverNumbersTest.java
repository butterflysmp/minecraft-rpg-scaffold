package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;
import io.github.butterflysmp.rpg.core.combat.ReloadTime;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.PlayerQuiver;
import io.github.butterflysmp.rpg.core.weapon.QuiverMirror;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.OptionalInt;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * EVERY NUMBER docs/gates/GATE-player-quiver.md BINDS, EXECUTED on the shipped content and the game's own functions
 * (the pad rules: "Every binding number is EXECUTED in a test on the shipped content and the file's own waits"). Each
 * test is named for its row. Nothing here is a new rule: each figure is a rule another test holds, re-read at the
 * gate's own inputs.
 */
class GatePlayerQuiverNumbersTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private static final WeaponRegistry WEAPONS = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());

    /**
     * THE GATE'S OWN NUMBER, FROZEN (2026-12-08). GATE-player-quiver.md and GATE-player-quiver-R.md were read on the
     * boots of 95c910f7 and 3be61db9, when every bow's reload_ticks was 60; their predictions are arithmetic at 60. Ben
     * moved the base to 160 on 2026-12-08 ("Increase the base quiver reload time to 8s"), so this test proves the
     * gate's arithmetic at the number the gate recorded and no longer reads today's bow.yml. Today's base is
     * QuiverReloadContentTest's.
     */
    private static final int GATE_BOW_RELOAD_TICKS = 60;

    private static WeaponDefinition weapon(String id) {
        return WEAPONS.find(id).orElseThrow();
    }

    private static double level(String enchant, int level) {
        return ManaNecklaceContentTest.shippedEnchants().find(enchant).orElseThrow()
                .valueByLevel().get(level - 1).doubleValue();
    }

    /** PQ1: his saved 30 seeds UNCLAMPED, against a capacity of 24 (no quiver stat worn). */
    @Test
    void pq1_theSeedIsUnclamped() {
        assertEquals(24, PlayerQuiver.capacity(0, 0));
        assertEquals(30, PlayerQuiver.of(30).count());
    }

    /** PQ2: the Bow, 0 of 24, 16 plain arrows: 16 asked for and taken at the start, 60 ticks, 16 at maturity. */
    @Test
    void pq2_theDrivenReload() {
        assertEquals(60, ReloadTime.resolve(GATE_BOW_RELOAD_TICKS, 0, 0));
        PlayerQuiver empty = PlayerQuiver.of(0).set(0, 24);
        assertEquals(24, empty.roundsNeeded(24));
        int taken = Math.min(16, empty.roundsNeeded(24));
        assertEquals(16, taken);
        long start = 1000;
        PlayerQuiver reloading = empty.beginReload(start, 60, taken);
        assertEquals(0, reloading.count());
        assertEquals(16, reloading.pending());
        assertEquals(0, reloading.read(start + 59, 24).count(), "one tick short: still reloading");
        assertEquals(16, reloading.read(start + 60, 24).count(), "at completesAt");
    }

    /** PQ3: one count for both bows: 10, a Short Bow shot (9), a Bow shot (8). */
    @Test
    void pq3_twoBowsSpendOneCount() {
        assertEquals(PlayerQuiver.capacity(0, 0), 24);
        assertEquals("bow", weapon("short_bow").ranger().orElseThrow().type().name().toLowerCase());
        PlayerQuiver q = PlayerQuiver.of(0).set(10, 24);
        q = q.spend(1, 24);
        assertEquals(9, q.count());
        q = q.spend(1, 24);
        assertEquals(8, q.count());
        assertEquals(12, weapon("short_bow").drawTicks(), "the Short Bow's full draw, released at");
        assertEquals(20, weapon("bow").drawTicks(), "the Bow's full draw, released at");
    }

    /** PQ4: Expanded Quiver I on the leggings: 24 + 6 = 30, a set of 99 clamps to it; the Boltor's 8 unmoved. */
    @Test
    void pq4_theLeggingsAndTheBoltor() {
        assertEquals(6.0, level("expanded_quiver", 1));
        int capacity = PlayerQuiver.capacity(level("expanded_quiver", 1), 0);
        assertEquals(30, capacity);
        assertEquals(30, PlayerQuiver.of(0).set(99, capacity).count());
        assertEquals(8, weapon("boltor").quiverSize());
        assertEquals(8, QuiverSize.magazine(weapon("boltor").quiverSize(), QuiverSize.NO_PERCENT));
    }

    /** PQ5: Extended Mag III on one Boltor: 8 -> 14; the Crossbow beside it, none: 5. */
    @Test
    void pq5_extendedMagOnOneCrossbow() {
        assertEquals(75.0, level("extended_mag", 3));
        assertEquals(14, QuiverSize.magazine(weapon("boltor").quiverSize(), level("extended_mag", 3)));
        assertEquals(5, weapon("crossbow").quiverSize());
        assertEquals(5, QuiverSize.magazine(weapon("crossbow").quiverSize(), QuiverSize.NO_PERCENT));
    }

    /** PQ6: the full Chainmail set on the Bow: authored 60, resolved 30; 24 arrows into 0 of 24. */
    @Test
    void pq6_chainmailOnTheBow() {
        var armor = new ArmorLoader(quiet()).loadAll(CONTENT.resolve("armor").toFile());
        List<ArmorSetBonus> bonus = armor.find("chainmail_leggings").orElseThrow().setBonus();
        assertEquals(List.of(new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50)), bonus);
        assertEquals(30, ReloadTime.resolve(GATE_BOW_RELOAD_TICKS, 0, bonus.get(0).engineValue()));
        assertEquals(24, Math.min(24, PlayerQuiver.of(0).roundsNeeded(24)));
    }

    /** PQ7 and the stop: 11 set against 24, saved 11 with nothing pending. */
    @Test
    void pq7_theCountHeSavesAtTheStop() {
        PlayerQuiver q = PlayerQuiver.of(0).set(11, 24);
        assertEquals(11, q.count());
        assertEquals(0, q.pending());
        assertEquals(11, q.settleInFull().count());
    }

    /**
     * PQ7's mirror (the seat's G1, 2026-12-07): his 11, set against 24, is what the Nexus slot shows, ARROWS of 11, so
     * the row's ITEMS line reads {@code count=11 nexus=11}. The control is the rule deleted: no rounds read for the held
     * Bow, and the slot shows the star ({@code count=0 nexus=0}).
     */
    @Test
    void pq7_theMirrorShowsHisEleven() {
        int count = PlayerQuiver.of(0).set(11, 24).count();
        assertEquals(new QuiverMirror.Shown.Arrows(11), QuiverMirror.decide(OptionalInt.of(count)));
        assertEquals(new QuiverMirror.Shown.Star(), QuiverMirror.decide(OptionalInt.empty()));
    }
}
