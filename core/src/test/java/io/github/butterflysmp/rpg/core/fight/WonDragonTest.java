package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WON FIGHT'S DRAGON NEITHER DEALS, PUSHES NOR TAKES (P2 on 26.3, Ben's (B), 2026-12-04: "B is good"). The rule the
 * paper side asks for each of the three: refused once this fight is won, for this fight's dragon only, and never before.
 */
class WonDragonTest {

    private static final UUID DRAGON = UUID.fromString("00000000-0000-0000-0000-00000000d0a6");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-0000000000aa");

    /** a: the dragon's hit on anyone, after the win. */
    @Test
    void aTheWonDragonsHitIsRefused() {
        assertTrue(WonDragon.refuses(true, DRAGON, DRAGON));
        assertEquals("FIGHT won-dragon refused kind=deal t=812 dragon=" + DRAGON + " other=Ben amount=5.000",
                WonDragon.line(WonDragon.Kind.DEAL, 812, DRAGON, "Ben", 5.0));
    }

    /** b: the dragon's push on anyone, after the win. */
    @Test
    void bTheWonDragonsPushIsRefused() {
        assertTrue(WonDragon.refuses(true, DRAGON, DRAGON));
        assertEquals("FIGHT won-dragon refused kind=push t=812 dragon=" + DRAGON + " other=Ben amount=4.000",
                WonDragon.line(WonDragon.Kind.PUSH, 812, DRAGON, "Ben", 4.0));
    }

    /** c: a hit on the dragon, after the win, by vanilla or by our pipeline. */
    @Test
    void cAHitOnTheWonDragonIsRefused() {
        assertTrue(WonDragon.refuses(true, DRAGON, DRAGON));
        assertEquals("FIGHT won-dragon refused kind=take t=812 dragon=" + DRAGON + " other=vanilla/entity_attack amount=12.000",
                WonDragon.line(WonDragon.Kind.TAKE, 812, DRAGON, "vanilla/entity_attack", 12.0));
    }

    /** Nothing before the win: the fight's own rules (the Mage gate, the contact window) govern then. */
    @Test
    void nothingIsRefusedBeforeTheWin() {
        assertFalse(WonDragon.refuses(false, DRAGON, DRAGON));
    }

    /** Only this fight's dragon: any other entity, or no dragon at all, is never refused by this rule. */
    @Test
    void onlyThisFightsDragon() {
        assertFalse(WonDragon.refuses(true, DRAGON, OTHER));
        assertFalse(WonDragon.refuses(true, null, DRAGON));
        assertFalse(WonDragon.refuses(true, DRAGON, null));
    }
}
