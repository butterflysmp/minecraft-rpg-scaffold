package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B1 (the seat's brief, 2026-12-08): the guard's optional {@code bite:} block. Each refusal is CAUSED on a copy of a real
 * file (the test-only wolf, the shipped Blaze and golem) and read by its words; the controls load clean.
 */
class SummonLoaderBiteTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private static final Path FIXTURE = Path.of("src", "test", "resources", "fixtures", "summons", "test_wolf.yml");
    private static final Path SUMMONS = Path.of("src", "main", "resources", "content", "summons");
    private static final String BITE = "bite:\n  reach: 3.0\n  arc_degrees: 120\n  vertical: 1.0\n  visual: bone_whistle_bite\n";

    private SummonLoader loader() {
        Logger log = Logger.getLogger("SummonLoaderBiteTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    private SummonRegistry load(String yaml) throws IOException {
        warnings.clear();
        try (var old = Files.list(dir)) { for (Path p : old.toList()) Files.delete(p); }
        Files.writeString(dir.resolve("bad.yml"), yaml);
        return loader().loadAll(dir.toFile());
    }

    private void refuses(String yaml, String why) throws IOException {
        SummonRegistry r = load(yaml);
        assertEquals(0, r.size(), why);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("bad.yml") && w.contains(why)), why + ": " + warnings);
    }

    private static String wolf() throws IOException {
        return Files.readString(FIXTURE).replace("\r\n", "\n");
    }

    @Test
    void aGuardWithABiteLoadsIt_andOneWithoutHasNone() throws IOException {
        SummonDefinition d = load(wolf() + BITE).find("bad").orElseThrow();
        assertEquals(List.of(), warnings);
        assertEquals(Optional.of(new SummonDefinition.Bite(3.0, 120, 1.0, "bone_whistle_bite")), d.bite());
        assertEquals(new SummonDefinition.Guard(8, 30, 32, 48, 20, 100,
                Optional.of(new SummonDefinition.Bite(3.0, 120, 1.0, "bone_whistle_bite"))), d.kind());
        SummonDefinition plain = load(wolf()).find("bad").orElseThrow();
        assertEquals(Optional.empty(), plain.bite(), "a guard with none behaves exactly as today");
        assertEquals(new SummonDefinition("bad", "wolf", "{owner}'s Wolf", 100, 20, 8, 30, 32, 48, 20, 100), plain);
    }

    @Test
    void eachMissingKeyIsRefusedByName() throws IOException {
        refuses(wolf() + "bite:\n  arc_degrees: 120\n  vertical: 1.0\n  visual: v\n", "'bite.reach' is missing or not a number");
        refuses(wolf() + "bite:\n  reach: 3.0\n  vertical: 1.0\n  visual: v\n", "'bite.arc_degrees' is missing or not a number");
        refuses(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 120\n  vertical: 1.0\n", "'bite.visual' is missing; it names a visual");
        refuses(wolf() + "bite:\n  reach: three\n  arc_degrees: 120\n  vertical: 1.0\n  visual: v\n",
                "'bite.reach' is missing or not a number");
        refuses(wolf() + "bite: 3\n", "'bite' must be a section of [reach, arc_degrees, vertical, visual]");
    }

    /** W2 (the seat's amendment 2, 2026-12-08): {@code vertical} is required, a number of 0 or more, with no default. */
    @Test
    void w2_theBlockWithoutVerticalIsRefused_andANegativeOne() throws IOException {
        refuses(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 120\n  visual: v\n", "'bite.vertical' is missing or not a number");
        refuses(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 120\n  vertical: up\n  visual: v\n",
                "'bite.vertical' is missing or not a number");
        refuses(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 120\n  vertical: -0.5\n  visual: v\n",
                "bite.vertical must be 0 or more, was -0.5");
        assertEquals(0.0, load(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 120\n  vertical: 0\n  visual: v\n").find("bad")
                .orElseThrow().bite().orElseThrow().vertical(), "control: 0 loads");
    }

    /** The shipped wolf, through the real loader, carries exactly SummonBiteTest's BITE (core's W3 figures stand on it). */
    @Test
    void theShippedWolfLoadsExactlyThisTestsBite() {
        SummonDefinition wolf = loader().loadAll(SUMMONS.toFile()).find("bone_whistle_wolf").orElseThrow();
        assertEquals(Optional.of(new SummonDefinition.Bite(3.0, 120, 1.0, "bone_whistle_bite")), wolf.bite(),
                "SummonBiteTest.BITE");
    }

    @Test
    void theArcMustLieInsideZeroToOneEighty_andTheReachAboveZero() throws IOException {
        refuses(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 180\n  vertical: 1.0\n  visual: v\n",
                "bite.arc_degrees must be in (0, 180), was 180.0");
        refuses(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 0\n  vertical: 1.0\n  visual: v\n",
                "bite.arc_degrees must be in (0, 180), was 0.0");
        refuses(wolf() + "bite:\n  reach: 0\n  arc_degrees: 120\n  vertical: 1.0\n  visual: v\n",
                "bite.reach must be more than 0, was 0.0");
        assertEquals(179.5, load(wolf() + "bite:\n  reach: 3.0\n  arc_degrees: 179.5\n  vertical: 1.0\n  visual: v\n")
                .find("bad").orElseThrow().bite().orElseThrow().arcDegrees(), "control: inside the interval loads");
    }

    @Test
    void aDamageOrCooldownKeyInTheBlockIsRefused_itHasNeither() throws IOException {
        refuses(wolf() + BITE + "  damage: 30\n", "'bite.damage' is not a bite key");
        refuses(wolf() + BITE + "  cooldown_ticks: 20\n", "'bite.cooldown_ticks' is not a bite key");
    }

    @Test
    void aSentryOrAVanguardWithABiteIsRefusedByTheForeignKeyRule() throws IOException {
        String blaze = Files.readString(SUMMONS.resolve("blaze_lantern_blaze.yml")).replace("\r\n", "\n");
        String golem = Files.readString(SUMMONS.resolve("mini_golem.yml")).replace("\r\n", "\n");
        assertEquals(1, load(blaze).size(), "control: the shipped Blaze loads");
        assertEquals(1, load(golem).size(), "control: the shipped golem loads");
        refuses(blaze + BITE, "declares 'bite', which only a guard has; this summon is a sentry");
        refuses(golem + BITE, "declares 'bite', which only a guard has; this summon is a vanguard");
    }
}
