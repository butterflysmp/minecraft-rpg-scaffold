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
}
