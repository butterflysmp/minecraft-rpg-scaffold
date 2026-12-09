package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code probe_strength} and {@code rpg strength set <n>} (str/c, 2026-12-08): GATE-strength's SG1 reads his Strength
 * from the pool the swing stamps and the jump attack spends, and stages it at a known value at a known tick. Both twin
 * {@code probe_mana} and {@code rpg mana set}, which this mirrors field for field.
 *
 * <p>Mutations, each run and reverted: the line's {@code "STRENGTH current="} changed reds {@link #theLineIsWordForWord};
 * the arm reading {@code DEFAULT_RESOURCE} reds {@link #theProbeReadsStrengthAndPassesTheServerTick}; the set writing
 * {@code DEFAULT_RESOURCE} reds {@link #theSetWritesStrengthThroughSetCurrent}.
 */
class SelfTestStrengthProbeTest {

    private static String source(String relative) throws IOException {
        return Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper").resolve(relative),
                StandardCharsets.UTF_8).replace("\r", "");
    }

    /** The line, word for word, every field distinct so a transposition cannot pass. */
    @Test
    void theLineIsWordForWord() {
        assertEquals("STRENGTH current=50.000 max=100.000 tick=4021", SelfTestDrivers.strengthLine(50.0, 100.0, 4021));
        assertEquals("STRENGTH current=12.500 max=130.000 tick=77", SelfTestDrivers.strengthLine(12.5, 130.0, 77));
    }

    /** The arm reads the STRENGTH pool, current and max, and the server tick, where it reads the pool. */
    @Test
    void theProbeReadsStrengthAndPassesTheServerTick() throws IOException {
        String d = source("selftest/SelfTestDrivers.java");
        int probe = d.indexOf("case PROBE_STRENGTH -> {");
        assertTrue(probe > 0, "control: the PROBE_STRENGTH arm was found");
        String arm = d.substring(probe, d.indexOf("yield Optional.empty();", probe));
        assertTrue(arm.contains("run.log(strengthLine(pool.current(p.getUniqueId(), ResourceCost.STRENGTH),"), arm);
        assertTrue(arm.contains("pool.max(p.getUniqueId(), ResourceCost.STRENGTH), Bukkit.getCurrentTick()));"), arm);
    }

    /** The grammar admits {@code probe_strength} with no argument, as it admits {@code probe_mana}. */
    @Test
    void theVerbLoads() {
        ScenarioLoader.Loaded loaded = ScenarioLoader.load(path -> switch (path) {
            case "selftest/index.yml" -> stream("gates:\n  - probe\n");
            case "selftest/GATE-probe.yml" -> stream("setup:\n  - close: \"\"\nX1:\n  - probe_strength: \"\"\n  - probe_mana: \"\"\n");
            default -> null;
        });
        assertEquals(List.of(), loaded.refusals(), "probe_strength is refused");
        List<Scenario.Step> steps = loaded.gates().get("probe").stream()
                .filter(s -> s.row().equals("X1")).findFirst().orElseThrow().steps();
        assertEquals(Scenario.Verb.PROBE_STRENGTH, steps.get(0).verb());
        assertEquals(Scenario.Verb.PROBE_MANA, steps.get(1).verb(), "CONTROL: the neighbouring verb loads too");
    }

    /** It is a resource read, so ScenarioLint's swing-tick rule (K1) asks it as it asks probe_mana. */
    @Test
    void itIsAResourceReadForTheSwingTickRule() {
        assertTrue(ScenarioLint.readsResource(new Scenario.Step(Scenario.Verb.PROBE_STRENGTH, "")));
        assertTrue(ScenarioLint.readsResource(new Scenario.Step(Scenario.Verb.PROBE_MANA, "")), "control");
    }

    /** {@code rpg strength set <n>}: the pool's setCurrent on STRENGTH (clamped to his ceiling, stamped this tick). */
    @Test
    void theSetWritesStrengthThroughSetCurrent() throws IOException {
        String c = source("command/RpgCommand.java");
        int m = c.indexOf("private static int strengthSet(");
        assertTrue(m > 0, "control: strengthSet was found");
        String body = c.substring(m, c.indexOf("return 1;", m));
        assertTrue(body.contains("resources.setCurrent(player.getUniqueId(), ResourceCost.STRENGTH, amount);"), body);
        assertTrue(c.contains(".then(Commands.literal(\"strength\")"), "the literal is registered");
        int lit = c.indexOf(".then(Commands.literal(\"strength\")");
        assertTrue(c.substring(lit, c.indexOf("strengthSet(ctx", lit)).contains("Permissions.DEV"), "dev only");
    }

    private static java.io.InputStream stream(String s) {
        return new java.io.ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}
