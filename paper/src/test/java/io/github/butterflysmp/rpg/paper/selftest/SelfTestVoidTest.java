package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PREFLIGHT_VOID's pure half (the tomes' gate, 2026-12-01): the box it parses, which columns it reads (only those outside
 * the pad's footprint), and its verdict and line. The driver hands it each column's loaded state and each block's
 * solidity; this counts and words it.
 */
class SelfTestVoidTest {

    @Test
    void parse() {
        assertEquals(Optional.of(new SelfTestVoid.Box(-8, -28, 48, 28, -3, 1)), SelfTestVoid.parse("-8 -28 48 28 -3 1"));
        assertTrue(SelfTestVoid.parse("-8 -28 48 28 -3").isEmpty(), "six numbers");
        assertTrue(SelfTestVoid.parse("8 -28 -8 28 -3 1").isEmpty(), "from <= to");
        assertTrue(SelfTestVoid.parse("-8 -28 48 28 1 -3").isEmpty(), "dy from <= to");
        assertTrue(SelfTestVoid.parse("-8 -28 65 28 -3 1").isEmpty(), "within 64");
        assertTrue(SelfTestVoid.parse("-8 -28 48 28 -9 1").isEmpty(), "dy within 8");
    }

    @Test
    void onlyColumnsOutsideTheFootprintAreRead() {
        assertFalse(SelfTestVoid.outsideFootprint(-2, -13), "an interior corner");
        assertFalse(SelfTestVoid.outsideFootprint(-3, -14), "the rim's corner");
        assertFalse(SelfTestVoid.outsideFootprint(46, 14), "the rim's far corner");
        assertTrue(SelfTestVoid.outsideFootprint(-4, 0), "west of the rim");
        assertTrue(SelfTestVoid.outsideFootprint(20, 15), "south of the rim");
        assertTrue(SelfTestVoid.outsideFootprint(47, 0), "east of the rim");
    }

    @Test
    void theVerdictAndTheLine() {
        SelfTestVoid.Box box = SelfTestVoid.parse("-8 -28 48 28 -3 1").orElseThrow();
        SelfTestVoid.Tally clean = new SelfTestVoid.Tally(box);
        clean.column(true);
        clean.column(false);
        clean.block(-4, 0, -2, false, "air");
        assertTrue(clean.ok());
        assertEquals("PREFLIGHT void ok box=-8..48 east -28..28 south dy=-3..1 outside=2 unloaded=1 read=1 solid=0",
                clean.logLine());
        SelfTestVoid.Tally bad = new SelfTestVoid.Tally(box);
        bad.column(true);
        bad.block(-4, 0, -2, true, "stone");
        bad.block(-4, 0, -1, true, "dirt");
        assertFalse(bad.ok());
        assertEquals("PREFLIGHT void fail box=-8..48 east -28..28 south dy=-3..1 outside=1 unloaded=0 read=2 solid=2"
                + " first=stone at -4 -2 0", bad.logLine());
        assertEquals(2, bad.tell().size());
        assertTrue(bad.tell().get(0).contains("2 solid blocks"), bad.tell().get(0));
    }
}
