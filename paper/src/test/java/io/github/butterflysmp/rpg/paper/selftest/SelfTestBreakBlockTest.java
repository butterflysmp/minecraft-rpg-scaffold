package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BREAK_BLOCK (GATE-fourth-update, the seat's amendment 1, driver D1, 2026-12-19): its grammar, its load-time refusal, its
 * line whole, and that the driver breaks through {@code Player#breakBlock} and nothing else. It runs only inside
 * {@code /rpg selftest}, which {@code SelfTestGuard} refuses off the dev server ({@code SelfTestGuardTest} holds that).
 */
class SelfTestBreakBlockTest {

    @Test
    void theArgument_threeWholeOffsetsWithin5_andNothingElse() {
        assertEquals(Optional.of(new SelfTestBreakBlock.Offset(0, -1, 2)), SelfTestBreakBlock.parse("0 -1 2"));
        assertEquals(Optional.of(new SelfTestBreakBlock.Offset(5, -5, 0)), SelfTestBreakBlock.parse(" 5  -5 0 "));
        for (String bad : List.of("", "0 0", "0 0 0 0", "6 0 0", "0 -6 0", "1.5 0 0", "x 0 0", "0 0 +1", "100 0 0")) {
            assertEquals(Optional.empty(), SelfTestBreakBlock.parse(bad), bad);
        }
        assertEquals(Optional.empty(), SelfTestBreakBlock.parse(null));
    }

    @Test
    void theLoaderRefusesABadArgumentByName() {
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.BREAK_BLOCK, "2 0 0"));
        assertEquals(Optional.of("break_block takes '<dx> <dy> <dz>', whole blocks within 5, got '6 0 0'"),
                SelfTestStaging.refusal(Scenario.Verb.BREAK_BLOCK, "6 0 0"));
    }

    @Test
    void theLine_whole() {
        assertEquals("DRIVE break_block Player#breakBlock block=10,-60,3 was=STONE item=iron_sword damage=0->2 broke=true"
                        + " now=AIR tick=1200",
                SelfTestBreakBlock.line(10, -60, 3, "STONE", "iron_sword", 0, 2, true, "AIR", 1200));
        assertEquals("DRIVE break_block Player#breakBlock block=0,64,0 was=STONE item=iron_pickaxe damage=595->595 broke=false"
                        + " now=STONE tick=7",
                SelfTestBreakBlock.line(0, 64, 0, "STONE", "iron_pickaxe", 595, 595, false, "STONE", 7));
    }

    /** The driver's body breaks the block through Player#breakBlock, reads the damage before and after, and logs the line. */
    @Test
    void theDriverBreaksThroughPlayerBreakBlock() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "selftest",
                "SelfTestDrivers.java"), StandardCharsets.UTF_8).replace("\r", "");
        int from = src.indexOf("    private Optional<String> breakBlock(Player p, String arg) {");
        assertTrue(from > 0, "the driver is where this test reads it");
        String body = src.substring(from, src.indexOf("\n    }\n", from));
        assertTrue(body.contains("run.log(SelfTestBreakBlock.line("), "control: the body read is the driver's");
        assertTrue(body.contains("p.breakBlock(b)"), "the break is Player#breakBlock");
        for (String other : List.of("setType", "breakNaturally", "callEvent", "setItem", "setDamage")) {
            assertFalse(body.contains(other), "the driver reaches the block another way: " + other);
        }
        assertTrue(src.contains("case BREAK_BLOCK -> breakBlock(p, a);"), "the verb reaches this driver");
    }
}
