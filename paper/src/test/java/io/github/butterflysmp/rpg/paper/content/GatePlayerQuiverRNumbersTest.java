package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.ReloadTime;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.PlayerQuiver;
import io.github.butterflysmp.rpg.core.weapon.Quiver;
import io.github.butterflysmp.rpg.core.weapon.QuiverMirror;
import io.github.butterflysmp.rpg.core.weapon.QuiverRefill;
import io.github.butterflysmp.rpg.paper.selftest.Scenario;
import io.github.butterflysmp.rpg.paper.selftest.ScenarioLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EVERY NUMBER docs/gates/GATE-player-quiver-R.md BINDS, EXECUTED on the shipped content, the game's own functions and the
 * scenario file's own steps and waits (the pad rules). It also executes the seat's ruling on GATE-player-quiver's PQ7.1,
 * PQ1.3 and PQ1.4 (2026-12-07, "A WRONG PREDICTION; THE GAME WAS RIGHT") at the ticks that boot logged.
 *
 * <p><b>RESTATED 2026-12-23 (u8/e-bow-refill; Ben: "Bows no longer reload.").</b> The gate document and its scenario file are
 * frozen, and today both of its reload steps would refuse (a RELOAD on a bow skips its row, saying so). {@link
 * #theLiveRule_noReloadCanMatureIntoAnEleven} asserts today's rule first. PQ6R's staging and waits are still read off the
 * scenario file; every RELOAD figure is the gate's arithmetic read back as a record, on {@code Quiver} and {@code
 * ReloadTime}, at its own frozen 60; the mirror is live.
 */
class GatePlayerQuiverRNumbersTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    /**
     * THE GATE'S OWN NUMBER, FROZEN (2026-12-08). GATE-player-quiver.md and GATE-player-quiver-R.md were read on the
     * boots of 95c910f7 and 3be61db9, when every bow's reload_ticks was 60; their predictions are arithmetic at 60. Ben
     * moved the base to 160 on 2026-12-08 ("Increase the base quiver reload time to 8s"), so this test proves the
     * gate's arithmetic at the number the gate recorded and no longer reads today's bow.yml. Today's base is
     * QuiverReloadContentTest's.
     */
    private static final int GATE_BOW_RELOAD_TICKS = 60;

    private static List<Scenario.Step> steps(String gate, String row) {
        var loaded = ScenarioLoader.load(path -> GatePlayerQuiverRNumbersTest.class.getClassLoader().getResourceAsStream(path));
        return loaded.gates().get(gate).stream().filter(s -> s.row().equals(row)).findFirst().orElseThrow().steps();
    }

    /** The wait that follows the row's one {@code reload} step. */
    private static int waitAfterReload(List<Scenario.Step> steps) {
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).verb() == Scenario.Verb.RELOAD) {
                Scenario.Step next = steps.get(i + 1);
                assertEquals(Scenario.Verb.WAIT, next.verb(), "the reload's next step is its wait");
                return Integer.parseInt(next.arg().trim());
            }
        }
        throw new AssertionError("no reload step");
    }

    /**
     * Each {@code item replace entity @s armor.<slot> from entity @s weapon.mainhand} must follow, since the previous
     * one, a {@code hold: empty}, then the {@code rpg give} of that piece, then a {@code probe_held}, in that order.
     * Returns the pieces that do not, by their slot. THIS GATE'S OWN CHECK, scoped to the rows named in the tests below;
     * the general lint is OWED TOOLING (the gate's FOR THE SEAT, K5 (a)), not built here.
     */
    private static List<String> piecesNotHeldFirst(List<Scenario.Step> steps) {
        List<String> bad = new ArrayList<>();
        int phase = 0;   // 0 nothing yet, 1 hold: empty seen, 2 then a give, 3 then a probe_held
        for (Scenario.Step st : steps) {
            if (st.verb() == Scenario.Verb.HOLD && st.arg().equals("empty")) phase = 1;
            else if (st.verb() == Scenario.Verb.CMD && st.arg().startsWith("rpg give ") && phase == 1) phase = 2;
            else if (st.verb() == Scenario.Verb.PROBE_HELD && phase == 2) phase = 3;
            else if (st.verb() == Scenario.Verb.CMD && st.arg().startsWith("item replace entity @s armor.")
                    && st.arg().endsWith(" from entity @s weapon.mainhand")) {
                if (phase != 3) bad.add(st.arg().substring("item replace entity @s ".length(), st.arg().indexOf(" from ")));
                phase = 0;
            }
        }
        return bad;
    }

    /**
     * THE LIVE RULE, 2026-12-23, over PQ7's question (what an 11 becomes after a set): nothing is in flight, ever, so it is 11
     * until the refill's own next arrow, ten ticks later at 2 a second, and no jump to 24.
     */
    @Test
    void theLiveRule_noReloadCanMatureIntoAnEleven() {
        PlayerQuiver q = PlayerQuiver.of(0).set(11, OptionalInt.of(24));
        for (int t = 1; t <= 9; t++) q = q.tick(OptionalInt.of(24), false, QuiverRefill.rate(0));
        assertEquals(11, q.count());
        assertEquals(12, q.tick(OptionalInt.of(24), false, QuiverRefill.rate(0)).count());
    }

    /** PQ6R's staging: all four pieces held and probed before they are worn. The control: the old PQ6, none of them. */
    @Test
    void pq6r_eachPieceIsHeldBeforeItIsWorn() {
        assertEquals(List.of(), piecesNotHeldFirst(steps("player-quiver-r", "PQ6R")));
        assertEquals(List.of("armor.head", "armor.chest", "armor.legs", "armor.feet"),
                piecesNotHeldFirst(steps("player-quiver", "PQ6")), "control: the void row fails the same check");
    }

    /**
     * PQ6R's reload: authored 60, resolved 30 by the full set; 24 asked of 0 of 24; read by s+39. The row waits 70
     * after it, so an UNCUT reload (read by s+60+9) matures inside the row too, and nothing reaches PQ7R. The control: the
     * old PQ6 waited 40, which is not past 69.
     */
    @Test
    void pq6r_theCutAndTheWait() {
        int authored = GATE_BOW_RELOAD_TICKS;
        var armor = new ArmorLoader(quiet()).loadAll(CONTENT.resolve("armor").toFile());
        List<ArmorSetBonus> bonus = armor.find("chainmail_leggings").orElseThrow().setBonus();
        assertEquals(List.of(new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50)), bonus);
        int resolved = ReloadTime.resolve(authored, 0, bonus.get(0).engineValue());
        assertEquals(30, resolved);
        assertEquals(24, Quiver.reload(0, 24, 24), "24 asked for, into 0 of 24");
        int barPeriodLateness = 9;   // the gate's THE CLOCK: completesAt <= t <= completesAt + 9
        int wait = waitAfterReload(steps("player-quiver-r", "PQ6R"));
        assertEquals(70, wait);
        assertTrue(wait >= resolved + barPeriodLateness, "the cut reload is read inside the row");
        assertTrue(wait > authored + barPeriodLateness, "an uncut reload is read inside the row too");
        assertTrue(waitAfterReload(steps("player-quiver", "PQ6")) <= authored + barPeriodLateness,
                "control: the old PQ6's wait let an uncut reload reach the next row");
    }

    /**
     * THE SEAT'S RULING ON PQ7.1, PQ1.3 AND PQ1.4, EXECUTED at the boot of 95c910f7's own ticks: PQ6's uncut reload began
     * at 4408 for 60 ticks with 24 taken; PQ7's {@code rpg rounds 11} kept it; its maturity at 4468 settled 11 + 24, clamped to
     * 24; the stop saved 24. A RECORD: the class that kept a player's reload is gone, and this is its arithmetic.
     */
    @Test
    void pq7_theSeatsRuling_theRunningReloadWins() {
        assertEquals(4468, Quiver.reloadCompletesAt(4408, GATE_BOW_RELOAD_TICKS));
        assertEquals(24, Quiver.reload(11, 24, 24), "clamp(11 + 24, 24): matured, and what the stop saved");
    }

    /**
     * PQ7R: no reload in flight (PQ6R's had matured: the wait above), so his 11 stayed 11, and the Nexus mirror shows ARROWS of
     * 11, which is still the live rule. The control is PQ7's case above, 24.
     */
    @Test
    void pq7r_elevenWithNothingInFlight() {
        assertEquals(1030, Quiver.reloadCompletesAt(1000, 30));
        assertEquals(24, Quiver.reload(0, 24, 24), "PQ6R's own, matured before the row");
        PlayerQuiver q = PlayerQuiver.of(24).set(11, OptionalInt.of(24));
        assertEquals(11, q.count());
        assertEquals(new QuiverMirror.Shown.Arrows(11), QuiverMirror.decide(OptionalInt.of(q.count())));
    }
}
