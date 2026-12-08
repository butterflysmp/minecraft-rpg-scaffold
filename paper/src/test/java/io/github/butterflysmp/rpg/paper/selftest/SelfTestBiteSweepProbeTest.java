package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BITE SWEEP'S PROBE (ride/l-probes, for GATE-rideable-wolf-R's RW4R and RW5R; the seat's fix-round brief, RW4R: "his
 * item cooldown for the whistle's group reads the clock's remainder (a server probe; name it)"). {@code probe_bite_sweep
 * <weapon> <cadence>} logs one {@code BITESWEEP} line: his item cooldown on the weapon's bite group
 * ({@code HumanEntity#getCooldown(Key)}), beside the body's bite clock ({@code SummonStore#biteRemaining}). It never judges.
 * Held as the ride drivers are: the line pinned whole, the grammar refused at load by its words, the wiring read off the
 * source, and what the lint knows of it.
 */
class SelfTestBiteSweepProbeTest {

    private static final UUID BODY = new UUID(1, 2), WOLF = new UUID(1, 3);

    @Test
    void theLine_pinnedWhole() {
        assertEquals("BITESWEEP weapon=bone_whistle group=rpg:summon_bite_bone_whistle item=37 clock=37 cadence=40"
                        + " body=00000000-0000-0001-0000-000000000002 vehicle=00000000-0000-0001-0000-000000000002 tick=910",
                SelfTestRide.sweepLine("bone_whistle", "rpg:summon_bite_bone_whistle", 37, 37L, 40, BODY, BODY, 910));
        assertEquals("BITESWEEP weapon=bone_whistle group=rpg:summon_bite_bone_whistle item=0 clock=12 cadence=40"
                        + " body=00000000-0000-0001-0000-000000000003 vehicle=none tick=911",
                SelfTestRide.sweepLine("bone_whistle", "rpg:summon_bite_bone_whistle", 0, 12L, 40, WOLF, null, 911),
                "off the saddle, the clock still running: the two figures read apart");
        assertEquals("BITESWEEP weapon=bone_whistle group=rpg:summon_bite_bone_whistle item=5 clock=none cadence=40"
                        + " body=none vehicle=none tick=912",
                SelfTestRide.sweepLine("bone_whistle", "rpg:summon_bite_bone_whistle", 5, null, 40, null, null, 912),
                "no summon of his: no clock, and the item figure still read");
    }

    @Test
    void theVerbParsesFromItsYamlName() {
        assertEquals("probe_bite_sweep", Scenario.Verb.valueOf("PROBE_BITE_SWEEP").name().toLowerCase(Locale.ROOT));
    }

    @Test
    void theGrammar_aWeaponIdAndAPositiveCadence_isRefusedAtLoadByItsWords() {
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.PROBE_BITE_SWEEP, "bone_whistle 40"));
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.PROBE_BITE_SWEEP, " bone_whistle  40 "));
        String words = "probe_bite_sweep takes '<weapon id> <cadence ticks, 1 or more>', got '";
        for (String bad : List.of("bone_whistle", "bone_whistle 0", "bone_whistle -40", "bone_whistle 4.0", "Bone 40",
                "bone_whistle 40 1", "")) {
            assertEquals(Optional.of(words + bad + "'"), SelfTestStaging.refusal(Scenario.Verb.PROBE_BITE_SWEEP, bad), bad);
        }
        assertEquals(Optional.of(new SelfTestRide.SweepArg("bone_whistle", 40)), SelfTestRide.parseSweep("bone_whistle 40"));
        assertEquals(Optional.of(new SelfTestRide.SweepArg("whistle_two", 7)), SelfTestRide.parseSweep("whistle_two 7"),
                "control: another weapon and another cadence, neither equal to the first");
    }

    @Test
    void theWiring_theItemFigureIsTheGroupsCooldown_theClockIsTheStoresOwn() throws IOException {
        List<String> d = Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "selftest", "SelfTestDrivers.java"), StandardCharsets.UTF_8).stream().map(String::trim).toList();
        at(d, "case PROBE_BITE_SWEEP -> probeBiteSweep(p, a);   // GATE-rideable-wolf-R (ride/l-probes)");
        at(d, "org.bukkit.NamespacedKey group = run.adapters().keys().summonBiteGroup(arg.weapon());");
        at(d, "int item = p.getCooldown(group);   // HumanEntity#getCooldown(Key): the group's remaining ticks, READ");
        at(d, "Long clock = body == null ? null");
        at(d, ": run.adapters().summons().biteRemaining(body, now, arg.cadence());");
    }

    @Test
    void theLintKnowsIt_itReadsHisSummon() {
        assertTrue(ScenarioLint.usesSummon(Scenario.Verb.PROBE_BITE_SWEEP, "bone_whistle 40"));
        assertFalse(ScenarioLint.usesSummon(Scenario.Verb.SNEAK, "on"), "control");
    }

    private static int at(List<String> l, String exact) {
        int found = -1;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).equals(exact)) {
                assertEquals(-1, found, "once: " + exact);
                found = i;
            }
        }
        assertTrue(found >= 0, "present: " + exact);
        return found;
    }
}
