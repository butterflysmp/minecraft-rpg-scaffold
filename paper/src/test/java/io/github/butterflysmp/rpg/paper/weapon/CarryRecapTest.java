package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RE-MINT REWRITES ONLY WHAT THE CAP CHANGES (Ben, 2026-12-19: "Bottom one, no refund"). The pure half is executed;
 * the wiring is pinned in {@code GearItems.carryEnchants}' own body, because an {@code ItemMeta} cannot be built here.
 */
class CarryRecapTest {

    @Test
    void theCarryWritesTheCappedStringOnlyWhenTheCapCutsIt() {
        assertEquals("v1;a=1,b=2,c=0:-1;t=2:0", GearItems.carriedEnchantData("v1;a=1,b=2,c=0,d=3:3;t=2:0"),
                "Ben's case: the fourth, active at III, is gone and nothing is active");
        String within = "v1;a=1,b=2,c=3:2;t=2:0";
        assertSame(within, GearItems.carriedEnchantData(within), "within the cap: the SAME string, raw");
        String future = "v2;a=1,b=2,c=3,d=1:3";
        assertSame(future, GearItems.carriedEnchantData(future), "an unknown version: raw, never re-encoded");
        String repairOnly = "v1;a=9:0";
        assertSame(repairOnly, GearItems.carriedEnchantData(repairOnly), "a repair that is not the cap: raw");
    }

    /**
     * U6 (2026-12-19, #606's first-pass review): a string over the cap that is ALSO odd in another way moves raw, the
     * same instance, so none of its other repairs is written back. The canonical four is still cut (the row above).
     */
    @Test
    void aStringOverTheCapThatIsNotCanonicalMovesAsTheSameInstance() {
        for (String odd : java.util.List.of("v1;a=9,b=1,c=1,d=1:0", "v1;a=x,b=1,c=1,d=1:1", "v1;a,b=1,c=1,d=1:1",
                "v1;a=1,a=2,b=1,c=1,d=1:0", "v1;=1,a=1,b=1,c=1,d=1:0", "v1;a=1,b=1,c=1,d=1:0;x=1",
                "v1;a=1,b=1,c=1,d=1:7", "v1;a=+3,b=1,c=1,d=1:0")) {
            assertSame(odd, GearItems.carriedEnchantData(odd), odd);
        }
    }

    /** The one write in {@code carryEnchants} goes through {@code carriedEnchantData}, and nothing else encodes there. */
    @Test
    void carryEnchantsWritesThroughTheRecapAndNothingElse() throws Exception {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon",
                "GearItems.java"));
        int start = src.indexOf("public static void carryEnchants(");
        int end = src.indexOf("\n    }", start);
        assertTrue(start > 0 && end > start, "the method is there");
        String body = src.substring(start, end);
        assertTrue(body.contains("PersistentDataType.STRING, carriedEnchantData(data));"), body);
        assertEquals(1, body.split("keys\\.enchantData, PersistentDataType\\.STRING, ", -1).length - 1,
                "exactly one write of the enchant string: " + body);
        assertTrue(!body.contains("EnchantCodec"), "no second encode path in the carry: " + body);
    }
}
