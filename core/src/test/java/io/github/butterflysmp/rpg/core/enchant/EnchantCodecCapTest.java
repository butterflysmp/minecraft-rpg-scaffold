package io.github.butterflysmp.rpg.core.enchant;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE CODEC CAPS WHAT IT READS, AND SAYS WHAT A RE-MINT SHOULD WRITE (Ben, 2026-12-19: "Bottom one, no refund"). In its
 * own file because {@code EnchantCodecTest} carries a deliberate NUL byte and is binary to git ({@code .gitattributes}).
 */
class EnchantCodecCapTest {

    /**
     * BEN'S CASE, AS A STORED STRING: slot 0 offers four, the FOURTH active at level 3; slot 1 is ordinary. It decodes to
     * the first three with NOTHING active, their levels intact; slot 1 is untouched.
     */
    private static final String FOUR = "v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0";

    @Test
    void bensCase_decodesToThreeWithNoneActiveAndTheFirstThreeLevelsIntact() {
        EnchantState s = EnchantCodec.decode(FOUR);
        assertEquals(2, s.slots().size());
        assertEquals(List.of(new EnchantCandidate("sharpness", 1), new EnchantCandidate("unbreaking", 2),
                new EnchantCandidate("power", 0)), s.slots().get(0).candidates());
        assertEquals(EnchantSlot.NONE, s.slots().get(0).activeIndex());
        assertEquals(0, s.activeLevel("attunement"), "the dropped enchant takes no effect, at level 3 or any");
        assertEquals(2, s.activeLevel("thorns"), "the other slot is untouched");
    }

    @Test
    void aStringWithinTheCapRoundTripsByteForByte() {
        for (String raw : List.of("v1", "v1;:-1", "v1;sharpness=1,unbreaking=2,power=3:2;thorns=2:0;:-1",
                "v1;sharpness=0,unbreaking=0,power=0:-1;a=1:0;b=1,c=2:1;d=3,e=1,f=2:0")) {
            assertEquals(raw, EnchantCodec.encode(EnchantCodec.decode(raw)), raw);
            assertEquals(Optional.empty(), EnchantCodec.recapped(raw), "the carry moves it raw: " + raw);
        }
    }

    /** The carry's rewrite: present only when the cap changes the decoded state, and then the capped encoding. */
    @Test
    void recappedRewritesOnlyWhatTheCapChanges() {
        assertEquals(Optional.of("v1;sharpness=1,unbreaking=2,power=0:-1;thorns=2:0"), EnchantCodec.recapped(FOUR));
        // An active candidate that survives the cut stays active in the rewrite.
        assertEquals(Optional.of("v1;a=1,b=2,c=3:1"), EnchantCodec.recapped("v1;a=1,b=2,c=3,d=1,e=2:1"));
    }

    /**
     * A string of ANY OTHER VERSION is never rewritten, however many candidates it seems to hold: a future grammar must
     * arrive intact ({@code GearItems.carryEnchants}' property). And a string whose only repairs are NOT the cap (a level
     * over the maximum, an active index on a locked candidate) is not rewritten either: those are made at every read.
     */
    @Test
    void anUnknownVersionOrARepairThatIsNotTheCapIsNeverRewritten() {
        assertEquals(Optional.empty(), EnchantCodec.recapped("v2;a=1,b=1,c=1,d=1:3"));
        assertEquals(Optional.empty(), EnchantCodec.recapped("v2"));
        assertEquals(Optional.empty(), EnchantCodec.recapped(null));
        assertEquals(Optional.empty(), EnchantCodec.recapped(""));
        assertEquals(Optional.empty(), EnchantCodec.recapped("v1;a=9:0"), "a clamped level only");
        assertEquals(Optional.empty(), EnchantCodec.recapped("v1;a=0,b=1:0"), "a repaired active index only");
        // The control: the same shape under v1 with a fourth candidate IS rewritten, so the rows above can fail.
        assertEquals(Optional.of("v1;a=1,b=1,c=1:-1"), EnchantCodec.recapped("v1;a=1,b=1,c=1,d=1:3"));
    }

    /**
     * U6 (2026-12-19, #606's first-pass review): OVER THE CAP AND ODD IN ANOTHER WAY MOVES RAW. Each row is a four-candidate
     * string carrying one of the review's shapes; beside it, its CANONICAL TWIN (the same four, written as encode writes
     * them), which IS rewritten to the cut alone. The twin is the control: it proves the odd row is over the cap, so its
     * empty answer comes from the canonical check and from nothing else.
     */
    @Test
    void aStringOverTheCapThatIsNotCanonicalMovesRawAndItsCanonicalTwinIsCut() {
        String[][] rows = {
                // the odd string,                    its canonical twin,              the twin's rewrite
                {"v1;a=9,b=1,c=1,d=1:0",              "v1;a=3,b=1,c=1,d=1:0",          "v1;a=3,b=1,c=1:0"},    // a level 9
                {"v1;a=x,b=1,c=1,d=1:1",              "v1;a=0,b=1,c=1,d=1:1",          "v1;a=0,b=1,c=1:1"},    // a level x
                {"v1;a,b=1,c=1,d=1:1",                "v1;a=0,b=1,c=1,d=1:1",          "v1;a=0,b=1,c=1:1"},    // no '='
                {"v1;a=1,a=2,b=1,c=1,d=1:0",          "v1;a=1,b=1,c=1,d=1:0",          "v1;a=1,b=1,c=1:0"},    // a duplicate id
                {"v1;=1,a=1,b=1,c=1,d=1:0",           "v1;a=1,b=1,c=1,d=1:0",          "v1;a=1,b=1,c=1:0"},    // a blank id
                {"v1;a=1,b=1,c=1,d=1:0;x=1",          "v1;a=1,b=1,c=1,d=1:0;:-1",      "v1;a=1,b=1,c=1:0;:-1"}, // a slot with no ':'
                {"v1;a=1,b=1,c=1,d=1:7",              "v1;a=1,b=1,c=1,d=1:-1",         "v1;a=1,b=1,c=1:-1"},   // an active index 7
                {"v1;a=+3,b=1,c=1,d=1:0",             "v1;a=3,b=1,c=1,d=1:0",          "v1;a=3,b=1,c=1:0"},    // a +3
        };
        List<org.junit.jupiter.api.function.Executable> checks = new java.util.ArrayList<>();
        for (String[] row : rows) {
            checks.add(() -> assertEquals(Optional.empty(), EnchantCodec.recapped(row[0]), "moves raw: " + row[0]));
            checks.add(() -> assertEquals(EnchantCodec.decode(row[1]), EnchantCodec.decode(row[0]),
                    "the twin is the same state: " + row[0]));
            checks.add(() -> assertEquals(Optional.of(row[2]), EnchantCodec.recapped(row[1]), "the twin is cut: " + row[1]));
            checks.add(() -> assertEquals(3, EnchantCodec.decode(row[0]).slots().get(0).candidates().size(),
                    "every read still caps it: " + row[0]));
        }
        org.junit.jupiter.api.Assertions.assertAll(checks);
        // Ben's worked example, canonical: still rewritten to the cut alone.
        assertEquals(Optional.of("v1;sharpness=1,unbreaking=2,power=0:-1;thorns=2:0"), EnchantCodec.recapped(FOUR));
    }
}
