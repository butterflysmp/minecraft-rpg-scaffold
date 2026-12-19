package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetContributions;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.ArmorSummon;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static io.github.butterflysmp.rpg.core.summon.SetSummon.Action.KEEP;
import static io.github.butterflysmp.rpg.core.summon.SetSummon.Action.REMOVE;
import static io.github.butterflysmp.rpg.core.summon.SetSummon.Action.REPLACE;
import static io.github.butterflysmp.rpg.core.summon.SetSummon.Action.SPAWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VOIDREN SET'S KEPT SUMMON, DECIDED (the seat's brief V4 and V5, 2026-12-19). Every input of each pure decision named:
 * (a) the pass's spawn / keep / replace / remove; (b) the mean of the worn pieces' scores; (c) the cap ignoring a set-kept
 * key in every verdict; (d) the cannot-be-hurt rule.
 */
class SetSummonTest {

    private static final SummonDefinition WOLF = new SummonDefinition("test_wolf", "wolf", "{owner}'s Wolf", 100, 20,
            8, 30, 32, 48, 20, 100);

    private static final OptionalInt NONE = OptionalInt.empty();

    // ------------------------------------------------------------------------------------------------ (a) the pass

    /** live x able x body present x (live score vs computed): every cell. */
    @Test
    void thePassTable_everyInput() {
        // live, able
        assertEquals(SPAWN, SetSummon.decide(true, true, NONE, 150), "live, able, no body: one is made");
        assertEquals(KEEP, SetSummon.decide(true, true, OptionalInt.of(150), 150), "live, able, body at the score: kept");
        assertEquals(REPLACE, SetSummon.decide(true, true, OptionalInt.of(150), 160), "live, able, body at another score");
        assertEquals(REPLACE, SetSummon.decide(true, true, OptionalInt.of(160), 150), "lower as well as higher");
        // live, not able (dead or a spectator)
        assertEquals(KEEP, SetSummon.decide(true, false, NONE, 150), "dead or a spectator: none is made");
        assertEquals(KEEP, SetSummon.decide(true, false, OptionalInt.of(150), 160), "not able, body lives: left, never replaced");
        // not live
        assertEquals(REMOVE, SetSummon.decide(false, true, OptionalInt.of(150), 150), "a piece came off: it goes");
        assertEquals(REMOVE, SetSummon.decide(false, false, OptionalInt.of(150), 150), "not live and not able: it goes");
        assertEquals(KEEP, SetSummon.decide(false, true, NONE, 150), "not live, none lives: nothing");
        assertEquals(KEEP, SetSummon.decide(false, false, NONE, 150), "not live, not able, none: nothing");
    }

    /** The body's score is the CLAMPED one Summon.cast kept, so the compare is clamped: no replace every pass. */
    @Test
    void aScoreOutsideTheClampIsComparedClamped_soTheBodyIsNotReplacedEveryPass() {
        assertEquals(KEEP, SetSummon.decide(true, true, OptionalInt.of(100), 40), "below MIN reads as 100");
        assertEquals(KEEP, SetSummon.decide(true, true, OptionalInt.of(500), 900), "above HARD_CAP reads as 500");
        assertEquals(REPLACE, SetSummon.decide(true, true, OptionalInt.of(100), 101), "one above the floor is a change");
    }

    // ------------------------------------------------------------------------------------------------ (b) the score

    @Test
    void theMeanOfTheWornPieces_roundsDown() {
        assertEquals(100, SetSummon.meanDown(List.of(100, 100, 100, 100)));
        assertEquals(102, SetSummon.meanDown(List.of(100, 101, 103, 104)), "408 / 4 = 102 exactly");
        assertEquals(102, SetSummon.meanDown(List.of(100, 101, 103, 107)), "411 / 4 = 102.75, down to 102, never 103");
        assertEquals(100, SetSummon.meanDown(List.of(100, 100, 100, 103)), "403 / 4 = 100.75, down to 100");
        assertEquals(250, SetSummon.meanDown(List.of(100, 400, 100, 400)), "not the lowest (100), not the highest (400)");
        assertEquals(133, SetSummon.meanDown(List.of(100, 100, 200)), "three pieces: 400 / 3 = 133.33, down");
        assertThrows(IllegalArgumentException.class, () -> SetSummon.meanDown(List.of()));
    }

    /** An unscored piece counts as the five seats count it (orAbsent: 100); a stamp is clamped as they clamp it. */
    @Test
    void anUnscoredPieceCountsAsTheSeatsCountIt() {
        assertEquals(100, SetSummon.pieceScore(NONE), "no stamp: ABSENT, 100");
        assertEquals(237, SetSummon.pieceScore(OptionalInt.of(237)));
        assertEquals(100, SetSummon.pieceScore(OptionalInt.of(7)), "a stamp below MIN reads MIN");
        assertEquals(500, SetSummon.pieceScore(OptionalInt.of(9000)), "a stamp above HARD_CAP reads HARD_CAP");
        int mean = SetSummon.meanDown(List.of(SetSummon.pieceScore(OptionalInt.of(200)), SetSummon.pieceScore(NONE),
                SetSummon.pieceScore(OptionalInt.of(200)), SetSummon.pieceScore(OptionalInt.of(203))));
        assertEquals(175, mean, "200 + 100 + 200 + 203 = 703, / 4 = 175.75, down to 175");
    }

    // ------------------------------------------------------------------------------------------------ the key

    @Test
    void theKeyIsTheSetsSourceKey_andNoWeaponIdShapeIsOne() {
        assertEquals("armorset:voidren", SetSummon.key("voidren"));
        assertEquals(ArmorSetContributions.sourceKey("voidren"), SetSummon.key("voidren"), "the one source key");
        assertTrue(SetSummon.isSetKey("armorset:voidren"));
        assertFalse(SetSummon.isSetKey("voidren_eye"), "the weapon's id");
        assertFalse(SetSummon.isSetKey("bone_whistle"));
        assertFalse(SetSummon.isSetKey(null));
    }

    // ------------------------------------------------------------------------------------------------ (c) the cap

    /** A set-kept key, in every verdict: it is never counted, never refuses, and is never the key a cast replaces. */
    @Test
    void theCapIgnoresASetKeptKey_inEveryVerdict() {
        String set = SetSummon.key("voidren");
        OptionalInt one = OptionalInt.of(1);
        assertEquals(SummonCap.Verdict.NEW, SummonCap.decide("voidren_eye", Set.of(set), one),
                "NEW: the set's Eye lives, max 1, the weapon's Eye is made (not REFUSED_FULL)");
        assertEquals(SummonCap.Verdict.REPLACE, SummonCap.decide("voidren_eye", Set.of(set, "voidren_eye"), one),
                "REPLACE: the weapon's own is replaced, the set's is not counted as another");
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("voidren_eye", Set.of(set, "bone_whistle"), one),
                "REFUSED_FULL still comes from another WEAPON's summon, exactly as before");
        assertEquals(SummonCap.Verdict.NEW, SummonCap.decide("voidren_eye", Set.of(set, "bone_whistle"), OptionalInt.of(2)),
                "room for a second weapon summon: the set's takes none of it");
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("voidren_eye", Set.of(set), OptionalInt.of(0)),
                "max 0 refuses as before; the set's Eye is not why");
        assertEquals(SummonCap.Verdict.REFUSED_UNKNOWN, SummonCap.decide("voidren_eye", Set.of(set), OptionalInt.empty()));
    }

    /** The store holds both keys for one owner, and a weapon cast's place never hands the set's body back. */
    @Test
    void theWeaponsEyeAndTheSetsEyeAreTwoKeys_andACastNeverReplacesTheSets() {
        SummonStore store = new SummonStore();
        UUID him = UUID.randomUUID();
        UUID setBody = UUID.randomUUID();
        UUID weaponBody = UUID.randomUUID();
        SummonDefinition def = WOLF;
        assertEquals(Optional.empty(), store.place(SummonStore.Summon.cast(him, SetSummon.key("voidren"), setBody, def, 150,
                "void", SummonEnchants.AtCast.NONE, false)));
        assertEquals(Optional.empty(), store.place(SummonStore.Summon.cast(him, "voidren_eye", weaponBody, def, 150, "void")),
                "the weapon's cast replaced nothing");
        assertEquals(Set.of("armorset:voidren", "voidren_eye"), store.liveWeapons(him));
        assertEquals(Optional.of(setBody), store.bodyOf(him, "armorset:voidren"));
        assertEquals(Optional.of(weaponBody), store.bodyOf(him, "voidren_eye"));
        // a recast of the weapon replaces only its own
        UUID weaponBody2 = UUID.randomUUID();
        assertEquals(weaponBody, store.place(SummonStore.Summon.cast(him, "voidren_eye", weaponBody2, def, 150, "void"))
                .orElseThrow().body());
        assertEquals(Optional.of(setBody), store.bodyOf(him, "armorset:voidren"), "the set's body still lives");
    }

    // ------------------------------------------------------------------------------------------------ (d) cannot be hurt

    @Test
    void theUnhurtableRule() {
        SummonDefinition def = WOLF;
        UUID him = UUID.randomUUID();
        SummonStore.Summon kept = SummonStore.Summon.cast(him, SetSummon.key("voidren"), UUID.randomUUID(), def, 100, "void",
                SummonEnchants.AtCast.NONE, false);
        SummonStore.Summon weapons = SummonStore.Summon.cast(him, "voidren_eye", UUID.randomUUID(), def, 100, "void");
        SummonStore.Summon keptButHurtable = SummonStore.Summon.cast(him, SetSummon.key("other"), UUID.randomUUID(), def,
                100, "void", SummonEnchants.AtCast.NONE, true);
        assertTrue(SetSummon.refusesHurt(Optional.of(kept)), "a set-kept body that cannot be hurt");
        assertFalse(SetSummon.refusesHurt(Optional.of(weapons)), "a weapon's summon keeps its health");
        assertFalse(SetSummon.refusesHurt(Optional.of(keptButHurtable)), "by the flag, never by the key");
        assertFalse(SetSummon.refusesHurt(Optional.empty()), "no summon of ours");
        assertTrue(weapons.canBeHurt(), "every weapon cast is hurtable");
    }

    /** The kept summon scales by its score exactly as a cast does, and no enchant reaches it. */
    @Test
    void aKeptSummonScalesAsACastDoes_withNoEnchant() {
        SummonDefinition def = WOLF;
        UUID him = UUID.randomUUID();
        SummonStore.Summon kept = SummonStore.Summon.cast(him, SetSummon.key("voidren"), UUID.randomUUID(), def, 175, "void",
                SummonEnchants.AtCast.NONE, false);
        SummonStore.Summon cast = SummonStore.Summon.cast(him, "w", UUID.randomUUID(), def, 175, "void");
        assertEquals(cast.health(), kept.health(), 0.0);
        assertEquals(cast.damage(), kept.damage(), 0.0);
        assertEquals(175, kept.score());
        assertEquals(SummonEnchants.AtCast.NONE, kept.enchants());
    }

    // ------------------------------------------------------------------------------------------------ live at 4 only

    /** The Voidren set's bonus is at 4: three pieces are not live, four are. */
    @Test
    void aFourPieceSummonEntryIsLiveAtFourAndNotAtThree() {
        ArmorSetBonus entry = ArmorSetBonus.summon(new ArmorSummon("eye", "void", "Eye", false), 4);
        Map<ArmorSlot, ArmorSetDecision.Worn> worn = new EnumMap<>(ArmorSlot.class);
        for (ArmorSlot slot : ArmorSlot.values()) {
            worn.put(slot, new ArmorSetDecision.Worn(Optional.of(new ArmorDefinition("v_" + slot, "V", Rarity.RARE,
                    "diamond_helmet", slot, 1, List.of(), Optional.empty(), Optional.of("v"), List.of(entry))), false));
        }
        assertEquals(1, ArmorSetDecision.active(worn).size(), "four: live");
        assertEquals(List.of(entry), ArmorSetDecision.active(worn).get(0).bonuses());
        worn.put(ArmorSlot.FEET, new ArmorSetDecision.Worn(Optional.empty(), false));
        assertEquals(List.of(), ArmorSetDecision.active(worn), "three: not live");
    }
}
