package io.github.butterflysmp.rpg.paper.build;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The stone's "not enough" reply NAMES THE COST'S RESOURCE (READ 2026-11-29, U3: it said "mana" for every cost). A mana
 * cost reads exactly as before; a souls cost and a cost of all read their own resource. Wording: SEAT PLACEHOLDER.
 */
class StoneNoticeTextTest {

    @Test
    void theReplyNamesTheResource() {
        assertEquals(" -- needs 30 mana, you have 12", StoneNotice.notEnoughText("mana", 30, 12), "as before");
        assertEquals(" -- needs 20 souls, you have 19", StoneNotice.notEnoughText("souls", 20, 19), "Thrash's Sunder");
        assertEquals(" -- needs 1 souls, you have 0", StoneNotice.notEnoughText("souls", 1, 0), "Harvester at N = 0");
    }
}
