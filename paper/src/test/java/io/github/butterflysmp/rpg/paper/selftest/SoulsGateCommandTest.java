package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-souls (the seat's brief of 2026-11-28): one command reads the -3 gates, recovery-chronos and this one, parsed
 * against the shipped scenarios. ONE ask (SO3's, 3600 ticks); NO wound; every mob a NoAI zombie it summons itself.
 */
class SoulsGateCommandTest {

    static final String TYPED = "smolder-3+solar-flare-3+recovery-chronos+souls";
    static final String GATE = "souls";

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> SoulsGateCommandTest.class.getClassLoader().getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    private static List<Scenario> rows() {
        return loaded().gates().get(GATE);
    }

    @Test
    void theOneCommandQueuesTheFourGatesInOrder_thisOneLast() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(TYPED, l.gates());
        assertNull(parsed.refusal());
        List<Scenario> q = SelfTestGateList.queue(parsed, l.gates());
        List<String> expected = new ArrayList<>(List.of("smolder-3#setup", "smolder-3#SM8", "solar-flare-3#setup",
                "solar-flare-3#SF12", "recovery-chronos#setup"));
        for (String r : List.of("RC1", "RC2", "RC3", "RC4", "RC5", "RC6", "CH1", "CH2", "CH3", "CH4", "CH5", "CH6", "CH7", "CH8")) {
            expected.add("recovery-chronos#" + r);
        }
        expected.add("souls#setup");
        for (String r : List.of("SO1", "SO2", "SO3", "SO4", "SO5", "SO6", "SO7", "SO8")) expected.add("souls#" + r);
        assertEquals(expected, q.stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(q), "every setup begins with pad:");
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(SelfTestGateList.parse(GATE, l.gates()), l.gates())),
                "and it may be typed alone");
    }

    /** Lint clean, VIEW_UNSET included (a new gate); its setup is GATE-recovery-chronos's, step for step. */
    @Test
    void lintClean_andTheSetupIsRecoveryChronos() {
        assertFalse(ScenarioLint.VIEW_RULE_PREDATES.contains(GATE));
        assertEquals(List.of(), ScenarioLint.lint(GATE, rows()).stream().map(f -> f.line()).toList());
        assertEquals(loaded().gates().get("recovery-chronos").stream().filter(s -> s.row().equals(Scenario.SETUP))
                .findFirst().orElseThrow().steps(),
                rows().stream().filter(s -> s.row().equals(Scenario.SETUP)).findFirst().orElseThrow().steps());
    }

    /**
     * SAFETY's shape: no wound of any kind (no rpg damage, no damage, no kill @s, no spawn); every summon a NoAI zombie;
     * ONE ask, SO3's, with the long window, placed after SO3's kill and before the piece comes off.
     */
    @Test
    void oneAsk_noWound_everyMobFrozen() {
        List<Scenario.Step> all = rows().stream().flatMap(s -> s.steps().stream()).toList();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN).count());
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().contains("rpg damage")
                || st.arg().trim().startsWith("damage ") || st.arg().contains("kill @s"))).count());
        List<String> summons = all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && st.arg().trim().startsWith("summon "))
                .map(Scenario.Step::arg).toList();
        assertEquals(6, summons.size(), "SO1, SO3, SO4, SO5 x 2, SO7");
        for (String s : summons) {
            assertTrue(s.startsWith("summon zombie ~2 ~ ~0 {NoAI:1b,"), s);
            assertTrue(s.contains("\"selftest\""), s);
        }
        List<String> asks = new ArrayList<>();
        for (Scenario s : rows()) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.ASK) asks.add(s.row() + ":" + st.arg());
        }
        assertEquals(1, asks.size(), asks.toString());
        assertTrue(asks.get(0).startsWith("SO3:1 3600 "), asks.get(0));
        List<Scenario.Step> so3 = rows().stream().filter(s -> s.row().equals("SO3")).findFirst().orElseThrow().steps();
        int kill = -1, ask = -1, off = -1;
        for (int i = 0; i < so3.size(); i++) {
            if (so3.get(i).verb() == Scenario.Verb.ATTACK) kill = i;
            if (so3.get(i).verb() == Scenario.Verb.ASK) ask = i;
            if (so3.get(i).arg().equals("item replace entity @s armor.chest with minecraft:air")) off = i;
        }
        assertTrue(kill > 0 && ask > kill && off > ask, "kill, then the ask while the piece is worn, then the piece off");
    }

    /**
     * SO7 stages the crit away with `rpg critchance -1`, so the command must accept -1 (CC'S CALL: its floor lowered from
     * 0). Read off the source, comments filtered: the argument right under the `critchance` literal.
     */
    @Test
    void theCritChanceFixtureAcceptsMinusOne() throws java.io.IOException {
        List<String> c = java.nio.file.Files.readAllLines(java.nio.file.Path.of("src", "main", "java", "io", "github",
                "butterflysmp", "rpg", "paper", "command", "RpgCommand.java"), java.nio.charset.StandardCharsets.UTF_8)
                .stream().filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .toList();
        int lit = -1;
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(".then(Commands.literal(\"critchance\")")) lit = i;
        assertTrue(lit > 0, "the literal");
        assertTrue(c.get(lit + 3).contains("Commands.argument(\"bonus\", DoubleArgumentType.doubleArg(-1.0, 1.0))"),
                c.get(lit + 3));
        assertTrue(rows().stream().flatMap(s -> s.steps().stream()).anyMatch(st -> st.arg().equals("rpg critchance -1")),
                "and SO7 uses it");
    }

    /** Every row stages itself: its own level, cleared inventory and state, first. */
    @Test
    void everyRowStagesItself() {
        for (Scenario s : rows()) {
            if (s.row().equals(Scenario.SETUP)) continue;
            List<Scenario.Step> st = s.steps();
            assertTrue(st.get(0).arg().startsWith("rpg playerxp set @s "), s.row());
            assertEquals(Scenario.Verb.CLEAR_INVENTORY, st.get(1).verb(), s.row());
            assertEquals(Scenario.Verb.CLEAR_STATE, st.get(2).verb(), s.row());
        }
    }
}
