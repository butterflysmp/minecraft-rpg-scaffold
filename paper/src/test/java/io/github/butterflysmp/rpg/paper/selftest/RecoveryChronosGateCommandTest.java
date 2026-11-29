package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-recovery-chronos (the seat's brief of 2026-11-28): one command reads the -3 gates and this one, parsed against the
 * shipped scenarios. ALL AUTO, no ask; ONE wound (RC3's), and no mob.
 */
class RecoveryChronosGateCommandTest {

    static final String TYPED = "smolder-3+solar-flare-3+recovery-chronos";
    static final String GATE = "recovery-chronos";

    private static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> RecoveryChronosGateCommandTest.class.getClassLoader().getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    private static List<Scenario> rows() {
        return loaded().gates().get(GATE);
    }

    private static Scenario row(String name) {
        return rows().stream().filter(s -> s.row().equals(name)).findFirst().orElseThrow(() -> new AssertionError(name));
    }

    @Test
    void theOneCommandQueuesTheThreeGatesInOrder() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(TYPED, l.gates());
        assertNull(parsed.refusal());
        List<Scenario> q = SelfTestGateList.queue(parsed, l.gates());
        List<String> expected = new ArrayList<>(List.of("smolder-3#setup", "smolder-3#SM8", "solar-flare-3#setup",
                "solar-flare-3#SF12", "recovery-chronos#setup"));
        for (String r : List.of("RC1", "RC2", "RC3", "RC4", "RC5", "RC6", "CH1", "CH2", "CH3", "CH4", "CH5", "CH6", "CH7", "CH8")) {
            expected.add("recovery-chronos#" + r);
        }
        assertEquals(expected, q.stream().map(s -> s.gate() + "#" + s.row()).toList());
        assertNull(SelfTestGateList.padRefusal(q), "every setup begins with pad:");
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(SelfTestGateList.parse(GATE, l.gates()), l.gates())),
                "and it may be typed alone");
    }

    /** Lint clean, VIEW_UNSET included (a new gate: not in the predating list); its setup is GATE-smolder-3's. */
    @Test
    void lintClean_andTheSetupIsSmolderThrees() {
        assertFalse(ScenarioLint.VIEW_RULE_PREDATES.contains(GATE));
        assertEquals(List.of(), ScenarioLint.lint(GATE, rows()).stream().map(f -> f.line()).toList());
        assertEquals(loaded().gates().get("smolder-3").stream().filter(s -> s.row().equals(Scenario.SETUP)).findFirst()
                .orElseThrow().steps(), row(Scenario.SETUP).steps());
    }

    /** SAFETY's shape: no ask; ONE `rpg damage`, RC3's, of 8; no other damage, no mob, no spawn. */
    @Test
    void noAsk_oneWoundOfEight_noMob() {
        List<Scenario.Step> all = rows().stream().flatMap(s -> s.steps().stream()).toList();
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.ASK).count(), "all AUTO");
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.SPAWN).count());
        assertEquals(0, all.stream().filter(st -> st.verb() == Scenario.Verb.CMD && (st.arg().trim().startsWith("damage ")
                || st.arg().contains("kill @s") || st.arg().trim().startsWith("summon "))).count());
        List<String> wounds = new ArrayList<>();
        for (Scenario s : rows()) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() == Scenario.Verb.CMD && st.arg().contains("rpg damage")) wounds.add(s.row() + ":" + st.arg().trim());
            }
        }
        assertEquals(List.of("RC3:rpg damage 8"), wounds);
        // RC3 ends with a full heal, after the wound.
        List<Scenario.Step> rc3 = row("RC3").steps();
        int wound = rc3.indexOf(rc3.stream().filter(st -> st.arg().contains("rpg damage")).findFirst().orElseThrow());
        assertTrue(rc3.subList(wound, rc3.size()).stream().anyMatch(st -> st.arg().equals("rpg heal 1000000")));
        // And nothing is worn at the wound: every armour slot emptied before it, the piece put on only after it.
        int wear = -1;
        for (int i = 0; i < rc3.size(); i++) if (rc3.get(i).arg().startsWith("item replace entity @s armor.chest from")) wear = i;
        assertTrue(wear > wound, "the piece goes on AFTER the wound: defence 0 at the hit");
    }

    /** Every row stages itself: its own level, cleared inventory and state (every cooldown), first. */
    @Test
    void everyRowStagesItself() {
        for (Scenario s : rows()) {
            if (s.row().equals(Scenario.SETUP)) continue;
            List<Scenario.Step> st = s.steps();
            assertTrue(st.get(0).arg().startsWith("rpg playerxp set @s "), s.row());
            assertEquals(Scenario.Verb.CLEAR_INVENTORY, st.get(1).verb(), s.row());
            assertEquals(Scenario.Verb.CLEAR_STATE, st.get(2).verb(), s.row() + ": a cleared cooldown first");
        }
    }
}
