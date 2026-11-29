package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-undead-melee (the seat's brief of 2026-11-29, U1 to U6): typed ALONE, its setup then four rows, each
 * staging its own cell and slots (no chain); lint clean; the setup is GATE-souls-2's step for step; ONE ask (UM2's); no wound, no spawn, every mob a frozen
 * NoAI zombie or cow; every kill a bounded form; and every distinct command it sends is in the gate file's PARSE CHECK
 * table, in the VERBATIM console form the W3 rule names.
 */
class UndeadMeleeGateCommandTest {

    static final String GATE = "undead-melee";

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> UndeadMeleeGateCommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    private static Scenario row(String gate, String name) {
        return loaded().gates().get(gate).stream().filter(s -> s.row().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError(gate + "#" + name));
    }

    private static List<String> steps(Scenario s) {
        return s.steps().stream().map(st -> st.verb() + " " + st.arg()).toList();
    }

    private static List<Scenario.Step> all() {
        return loaded().gates().get(GATE).stream().flatMap(s -> s.steps().stream()).toList();
    }

    @Test
    void typedAlone_itsSetupThenFourRows_eachStagingItsOwnCell() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        assertEquals(List.of("undead-melee#setup", "undead-melee#UM1", "undead-melee#UM2", "undead-melee#UM3",
                        "undead-melee#UM4"),
                SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
        for (String r : List.of("UM1", "UM2", "UM3", "UM4")) {
            List<String> st = steps(row(GATE, r));
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r + " chains on no row (SELF_STAGED)");
            assertTrue(st.contains("EXPECT_CELL melee undead") && st.indexOf("CLICK Undead") < st.indexOf("EXPECT_CELL melee undead"),
                    r + " picks the Undead Melee cell itself, before it expects it");
        }
    }

    /** Lint clean (VIEW_UNSET and UNBOUNDED_KILL included); its setup is GATE-souls-2's, step for step. */
    @Test
    void lintClean_andTheSetupIsGateSoulsTwos() {
        assertFalse(ScenarioLint.VIEW_RULE_PREDATES.contains(GATE));
        assertFalse(ScenarioLint.KILL_RULE_PREDATES.contains(GATE));
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream()
                .map(ScenarioLint.Finding::line).toList());
        assertEquals(steps(row("souls-2", Scenario.SETUP)), steps(row(GATE, Scenario.SETUP)));
    }

    /** SAFETY's shape: no wound, no spawn; every summon a NoAI zombie or a NoAI cow, tagged selftest; ONE ask, 3600 ticks. */
    @Test
    void oneAsk_noWound_everyMobFrozen() {
        List<Scenario.Step> all = all();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN).count());
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().contains("rpg damage")
                || st.arg().trim().startsWith("damage ") || st.arg().contains("kill @s"))).count());
        List<String> summons = all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && st.arg().trim().startsWith("summon "))
                .map(Scenario.Step::arg).toList();
        assertEquals(10, summons.size(), summons.toString());
        summons.forEach(s -> assertTrue((s.startsWith("summon zombie ") || s.startsWith("summon cow ")) && s.contains("{NoAI:1b,")
                && s.contains("\"selftest\"]"), s));
        List<String> asks = all.stream().filter(st -> st.verb() == Scenario.Verb.ASK).map(Scenario.Step::arg).toList();
        assertEquals(1, asks.size());
        assertTrue(asks.getFirst().startsWith("1 3600 Did a dark-green burst"), asks.getFirst());
        assertEquals(1, row(GATE, "UM2").steps().stream().filter(st -> st.verb() == Scenario.Verb.ASK).count(), "UM2's");
    }

    /** Every kill is one of the known bounded forms; none is a selector with x=, y= or z=. */
    @Test
    void everyKillIsAKnownBoundedForm() {
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() != Scenario.Verb.CMD || !st.arg().contains("kill @e[")) continue;
                String a = st.arg().trim();
                boolean known = a.equals("kill @e[tag=selftest,distance=..64]")
                        || a.matches("kill @e\\[type=minecraft:[a-z]+,distance=\\.\\.64,tag=!selftest]")
                        || a.matches("execute positioned ~-1 ~-1 ~-2 run kill @e\\[type=minecraft:(item|experience_orb),dx=5,dy=3,dz=4]")
                        // G2 (the seat, 2026-11-29): UM3's last kill drops b's and the cow's loot at G + (0, +-3); this box
                        // is his feet + (-1, -1, -4) to + (5, 3, 5), the same form widened in z to cover both columns.
                        || a.matches("execute positioned ~-1 ~-1 ~-4 run kill @e\\[type=minecraft:(item|experience_orb),dx=5,dy=3,dz=8]");
                assertTrue(known, s.row() + ": " + a);
                assertFalse(a.matches(".*[\\[,][xyz]=.*"), s.row() + ": a selector position takes no ~ (READ: readDouble)");
            }
        }
    }

    /**
     * G1 (the seat, 2026-11-29): Harvester's sphere of 9 and Hunger's of 8 leave the pad from F, so UM2 and UM3 cast from
     * G = F + (10, 0), as GATE-smolder-3's SM8 stands him; UM1 and UM4 stay at F. G2: UM3's LAST kill (b's and the cow's
     * loot) is followed by a bounded drop kill over both columns, item and orb.
     */
    @Test
    void harvesterAndHungerCastFromG_andUM3sLastKillIsFollowedByItsDropKill() {
        String atF = "execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0";
        String atG = "execute align xz positioned ~10.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0";
        for (String r : List.of("UM1", "UM2", "UM3", "UM4")) {
            List<String> st = steps(row(GATE, r));
            boolean g = r.equals("UM2") || r.equals("UM3");
            assertTrue(g ? st.contains("CMD " + atG) && !st.contains("CMD " + atF) : !st.contains("CMD " + atG),
                    r + (g ? " stands at G" : " stays at F"));
        }
        List<String> um3 = steps(row(GATE, "UM3"));
        int last = um3.lastIndexOf("CMD kill @e[tag=selftest,distance=..64]");
        assertEquals(List.of("WAIT 2",
                        "CMD execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:item,dx=5,dy=3,dz=8]",
                        "CMD execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=8]"),
                um3.subList(last + 1, um3.size()), "UM3 ends: its last kill, then the drop kill over b's and c's columns");
    }

    /**
     * W3: THE CONSOLE PARSE CHECK'S LIST IS THE GATE'S OWN, AND VERBATIM. Every distinct command the gate sends appears in
     * GATE-undead-melee.md's PARSE CHECK table, and each vanilla one's console line is exactly
     * {@code execute if entity @s run <the command>}, the same string, {@code ~} and all.
     */
    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-undead-melee.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from, "the table's markers");
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        List<String> missing = sent.stream().filter(c -> !table.contains("`" + c + "`")).toList();
        assertEquals(List.of(), missing, "every distinct command, verbatim in backticks");
        List<String> notVerbatim = sent.stream().filter(c -> !c.startsWith("rpg ") && !c.equals("build"))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList();
        assertEquals(List.of(), notVerbatim, "each vanilla command's console line is the command itself, under the guard");
        assertTrue(sent.size() >= 30, "control: the gate's commands were collected, " + sent.size());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
