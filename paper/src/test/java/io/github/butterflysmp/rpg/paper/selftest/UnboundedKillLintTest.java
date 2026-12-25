package io.github.butterflysmp.rpg.paper.selftest;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE SEAT'S D3 (2026-11-28, GATE-souls's review): after a pad step, a {@code kill @e[...]} that names an entity type with
 * no tag and no volume is a finding (UNBOUNDED_KILL). The gates it found when written are KNOWN by name, frozen, OWED.
 */
class UnboundedKillLintTest {

    /** KNOWN: the shipped gates the rule found when it was written (2026-11-28). Edited by NOBODY but a ruling. */
    static final List<String> KNOWN = List.of("summoner");   // SM8C: kill @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest]

    private static List<ScenarioLint.Rule> rules(String yaml) throws InvalidConfigurationException {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString(yaml);
        List<String> refusals = new ArrayList<>();
        List<Scenario> scenarios = ScenarioLoader.parse("g", file, refusals);
        assertEquals(List.of(), refusals);
        return ScenarioLint.lint("g", scenarios).stream().map(ScenarioLint.Finding::rule)
                .filter(r -> r == ScenarioLint.Rule.UNBOUNDED_KILL).toList();
    }

    private static final String SETUP = """
            setup:
              - pad: ""
              - preflight: "-2 -2 4 2"
            """;

    /** The D1 shape (GATE-souls at 811d5fef): an untagged item or orb kill within a sphere, in a row of a pad gate. */
    @Test
    void anUntaggedSphereKillOfAType_isAFinding() throws InvalidConfigurationException {
        assertEquals(List.of(ScenarioLint.Rule.UNBOUNDED_KILL, ScenarioLint.Rule.UNBOUNDED_KILL), rules(SETUP + """
                R1:
                  - cmd: "kill @e[type=minecraft:item,distance=..8]"
                  - cmd: "kill @e[type=minecraft:experience_orb,distance=..8]"
                """));
    }

    /** Not findings: a volume inside the pad's box, any tag (the setups' tag=!selftest, a row's tag=selftest), no type. */
    @Test
    void aVolume_aTag_orNoType_isNotAFinding() throws InvalidConfigurationException {
        assertEquals(List.of(), rules(SETUP + """
                  - cmd: "kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]"
                R1:
                  - cmd: "kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"
                  - cmd: "kill @e[tag=selftest,distance=..64]"
                  - cmd: "kill @e[tag=t]"
                """));
    }

    /** Only AFTER a pad step: a gate with no pad (they predate it, PadFirstLintTest's KNOWN) is not this rule's. */
    @Test
    void withNoPad_isNotThisRules() throws InvalidConfigurationException {
        assertEquals(List.of(), rules("""
                setup:
                  - cmd: "time set 18000"
                R1:
                  - cmd: "kill @e[type=minecraft:item,distance=..8]"
                """));
    }

    /** Every shipped gate, the rule run whole (ignoring the predating list): exactly the known gates, and no new one. */
    @Test
    void everyShippedGate_butTheKnownOnes() {
        ScenarioLoader.Loaded loaded = ScenarioLoader.load(path -> UnboundedKillLintTest.class.getClassLoader().getResourceAsStream(path));
        assertEquals(List.of(), loaded.refusals());
        TreeSet<String> flagged = new TreeSet<>();
        List<String> lines = new ArrayList<>();
        for (var gate : loaded.gates().entrySet()) {
            List<ScenarioLint.Finding> out = new ArrayList<>();
            ScenarioLint.unboundedKillsIgnoringPredates(gate.getKey(), gate.getValue(), out);
            for (ScenarioLint.Finding f : out) {
                flagged.add(f.gate());
                lines.add(f.gate() + "#" + f.row() + " " + f.detail());
            }
        }
        lines.forEach(l -> System.out.println("UNBOUNDED_KILL " + l));
        assertEquals(new TreeSet<>(KNOWN), flagged, "exactly the known gates");
        assertEquals(new TreeSet<>(KNOWN), new TreeSet<>(ScenarioLint.KILL_RULE_PREDATES), "the lint's own list is the same");
        assertEquals(105, loaded.gates().size(), "control: every shipped gate was asked (105 with eighth-update-r, 2026-12-24; 104 with eighth-update, 2026-12-24; 103 with seventh-update, 2026-12-22; 102 with sixth-update, 2026-12-20; 101 with fifth-update, 2026-12-20; 100 with fourth-update, 2026-12-19; 99 with third-update, 2026-12-18; 98 with solar-divergence, 2026-12-17; 97 with second-update, 2026-12-15; 96 with first-update, 2026-12-12; 95 with playtest, 2026-12-11; 94 with wolf-enchants, 2026-12-10; 93 with strength, 2026-12-08; 92 with summon-enchants, 2026-12-08; 91 with rideable-wolf-r, 2026-12-08; 90 with rideable-wolf, 2026-12-08; 89 with player-quiver-r, 2026-12-07; 88 with player-quiver, 2026-12-07; 87 with ammo-tooltip-r, 2026-12-07; 86 with ammo-tooltip, 2026-12-07; 85 with slingshot-r2, 2026-12-06; 84 with slingshot-r, 2026-12-06; 83 with slingshot, 2026-12-06; 82 with ranger-rework, 2026-12-05; 81 with paper-26.3, 2026-12-04; 80 with wither-rot, 2026-12-03; 79 with pylons, 2026-12-03; 78 with catalogue, 2026-12-03; 77 with parties, 2026-12-02; 76 with tools, 2026-12-02; 75 with mini-golem, 2026-12-01; 74 with blaze-lantern, 2026-12-01; 73 with tomes-2, 2026-12-01; 72 with tomes, 2026-12-01; 71 with accessory-stack, 2026-11-30; 70 with mana-necklace, 2026-11-30; 69 with homing-aim, 2026-11-29; 68 with revenant-repeater, 2026-11-29; 67 with undead-melee)");
    }
}
