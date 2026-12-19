package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SEVERAL GUARANTEED ENCHANTS ON ONE ACCESSORY, the core half (the seat's brief of 2026-11-30, M1 M2 M3 M5 M6 M7; Ben: "Lift
 * the cap generally", "First Column Mana Bank, second Mana Battery", "only the first column enchant starts"). The paper half
 * (the loader, the one value function, the table, the tooltip) is {@code AccessoryMultiEnchantPaperTest}.
 */
class AccessoryMultiEnchantTest {

    private static final AccessoryEnchant BANK_1 = new AccessoryEnchant("mana_bank", 1);
    private static final AccessoryEnchant BATTERY_0 = new AccessoryEnchant("mana_battery", 0);
    private static final List<AccessoryEnchant> NECKLACE = List.of(BANK_1, BATTERY_0);

    private static AccessoryDefinition declaring(List<AccessoryEnchant> enchants) {
        return new AccessoryDefinition("mana_necklace", "Mana Necklace", Rarity.COMMON, "lapis_lazuli",
                AccessorySlotKind.UNIVERSAL, null, null, Map.of(), List.of(), enchants);
    }

    private static String refusal(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    private static EnchantSlot active(String id, int level) {
        return new EnchantSlot(List.of(new EnchantCandidate(id, level)), 0);
    }

    private static EnchantSlot locked(String id) {
        return new EnchantSlot(List.of(new EnchantCandidate(id, 0)), EnchantSlot.NONE);
    }

    private static EnchantState state(EnchantSlot... slots) {
        return new EnchantState(List.of(slots));
    }

    /** Mana Bank and Mana Battery both cap at III as shipped. */
    private static int capThree(AccessoryEnchant e) {
        return 3;
    }

    // ---- M1: several enchants, in order, up to the table's column count ----

    @Test
    void m1_twoEntriesLoadInTheirDeclaredOrder() {
        assertEquals(NECKLACE, declaring(NECKLACE).enchants(), "entry 1 is column 1, entry 2 column 2");
    }

    @Test
    void m1_asManyEntriesAsTheTableHasColumnsLoad_andOneMoreIsRefusedByName() {
        List<AccessoryEnchant> full = new ArrayList<>(List.of(BANK_1));
        for (int i = 1; i < EnchantRoll.SLOTS; i++) full.add(new AccessoryEnchant("probe_" + i, 0));
        assertEquals(EnchantRoll.SLOTS, declaring(full).enchants().size(), "the cap is the column count, READ");

        List<AccessoryEnchant> over = new ArrayList<>(full);
        over.add(new AccessoryEnchant("probe_over", 0));
        String m = refusal(() -> declaring(over));
        assertTrue(m.contains("mana_necklace") && m.contains("declares " + (EnchantRoll.SLOTS + 1) + " enchants")
                && m.contains("has " + EnchantRoll.SLOTS + " enchant columns"), m);
        // Control: the cap read is 4 today (EnchantMenuLayoutTest holds EnchantMenuLayout.SLOTS equal to it).
        assertEquals(4, EnchantRoll.SLOTS, "control: the fixture above is 4 then 5 entries");
        // Mutation: the check compares against EnchantRoll.SLOTS + 1 -> the refusal row reddens.
    }

    @Test
    void m1_theSameEnchantTwiceIsRefusedByName() {
        String m = refusal(() -> declaring(List.of(BANK_1, new AccessoryEnchant("mana_bank", 0))));
        assertTrue(m.contains("mana_necklace") && m.contains("declares enchant 'mana_bank' twice"), m);
        // Mutation: the duplicate check removed -> reddens (the definition loads).
    }

    @Test
    void m1_anEnchantBesideModifiersOrABehaviourIsStillRefused_withSeveral() {
        String m = refusal(() -> new AccessoryDefinition("mana_necklace", "Mana Necklace", Rarity.COMMON, "lapis_lazuli",
                AccessorySlotKind.UNIVERSAL, null, null, Map.of(AccessoryStat.MAX_MANA, 5.0), List.of(), NECKLACE));
        assertTrue(m.contains("The enchants are the only thing right now"), m);
    }

    // ---- M2: which start ----

    @Test
    void m2_startsAtZeroIsNowAModelValue_meaningLocked() {
        assertEquals(0, new AccessoryEnchant("mana_battery", 0).startsAt());
        assertTrue(refusal(() -> new AccessoryEnchant("mana_battery", -1)).contains("starts_at -1"));
        assertTrue(refusal(() -> new AccessoryEnchant("mana_battery", 4)).contains("starts_at 4"));
    }

    @Test
    void m2_entryOneMustStart_quotingBen() {
        String m = refusal(() -> declaring(List.of(new AccessoryEnchant("mana_bank", 0))));
        assertTrue(m.contains("its first enchant 'mana_bank' at starts_at 0") && m.contains("only the first column enchant starts"),
                m);
        // Mutation: the entry-1 arm removed -> reddens.
    }

    @Test
    void m2_everyLaterEntryMustStartLocked_quotingBen() {
        String m = refusal(() -> declaring(List.of(BANK_1, new AccessoryEnchant("mana_battery", 1))));
        assertTrue(m.contains("enchant 2 'mana_battery' at starts_at 1") && m.contains("only the first column enchant starts"),
                m);
        // Mutation: the later-entry arm removed -> reddens.
    }

    @Test
    void m2_theMintedStateIsBankActiveAtI_andBatteryTheOneLockedCandidateOfColumnTwo() {
        EnchantState minted = GuaranteedEnchant.minted(NECKLACE);
        assertEquals(state(active("mana_bank", 1), locked("mana_battery")), minted);
        assertEquals(1, minted.activeLevel("mana_bank"));
        assertEquals(0, minted.activeLevel("mana_battery"), "locked: not active, level 0");
        for (int i = 0; i < 50; i++) assertEquals(minted, GuaranteedEnchant.minted(NECKLACE), "nothing drawn");
        // Mutation: minted() makes every entry active at max(1, starts_at) -> reddens.
    }

    // ---- M3: every unlocked slot is active at once ----

    @Test
    void m3_bothUnlocked_bothTakeEffect_inColumnOrder() {
        EnchantState both = state(active("mana_bank", 2), active("mana_battery", 1));
        assertEquals(List.of("mana_bank", "mana_battery"), both.effective().stream().map(a -> a.enchantId()).toList());
        assertEquals(2, both.activeLevel("mana_bank"));
        assertEquals(1, both.activeLevel("mana_battery"));
    }

    @Test
    void m3_oneWornSlotContributesEachOfItsStatsUnderItsOwnKey() {
        AccessoryDefinition n = declaring(NECKLACE);
        List<Map<AccessoryStat, Double>> stats = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, Map.of()));
        stats.set(2, Map.of(AccessoryStat.MAX_MANA, 30.0, AccessoryStat.MANA_REGEN, 0.6));
        AccessoryContributions c = AccessoryContributions.of(Arrays.asList(null, null, n, null), "mage", stats);
        assertEquals(Map.of("accessory:2", 30.0), c.sources(AccessoryStat.MAX_MANA));
        assertEquals(Map.of("accessory:2", 0.6), c.sources(AccessoryStat.MANA_REGEN));
    }

    // ---- M5: the stored state is honoured slot by slot ----

    @Test
    void m5_aLegalTwoSlotStateIsKept_asTheSameObject() {
        EnchantState bought = state(active("mana_bank", 3), active("mana_battery", 2));
        assertSame(bought, GuaranteedEnchant.read(NECKLACE, bought, AccessoryMultiEnchantTest::capThree));
        EnchantState fresh = GuaranteedEnchant.minted(NECKLACE);
        assertSame(fresh, GuaranteedEnchant.read(NECKLACE, fresh, AccessoryMultiEnchantTest::capThree), "locked is legal");
    }

    /** The seat's table: each row a stored state, and what is honoured. Slot by slot: a bad slot never spoils its neighbour. */
    @Test
    void m5_theSeatsTable() {
        EnchantState minted = GuaranteedEnchant.minted(NECKLACE);
        // An old one-slot necklace at III (minted before this change): keeps III, gains Mana Battery locked.
        assertEquals(state(active("mana_bank", 3), locked("mana_battery")),
                GuaranteedEnchant.read(NECKLACE, EnchantCodec.decode("v1;mana_bank=3:0"), AccessoryMultiEnchantTest::capThree),
                "old necklace at III");
        // A wrong id in slot 2: slot 2 reads as minted (locked), slot 1 is kept.
        assertEquals(state(active("mana_bank", 2), locked("mana_battery")),
                GuaranteedEnchant.read(NECKLACE, EnchantCodec.decode("v1;mana_bank=2:0;growth=3:0"),
                        AccessoryMultiEnchantTest::capThree), "wrong id in slot 2");
        // Level 9: READ, the codec clamps a stored level to 0..EnchantState.MAX_LEVEL before this rule sees it, so a 9
        // arrives as III and III is the cap: honoured at the cap, never above it.
        assertEquals(state(active("mana_bank", 1), active("mana_battery", 3)),
                GuaranteedEnchant.read(NECKLACE, EnchantCodec.decode("v1;mana_bank=1:0;mana_battery=9:0"),
                        AccessoryMultiEnchantTest::capThree), "level 9 -> the codec's clamp -> III, the cap");
        // Above THIS enchant's cap (a content cap below the model's 3): that slot reads as minted.
        assertEquals(state(active("mana_bank", 1), locked("mana_battery")),
                GuaranteedEnchant.read(NECKLACE, state(active("mana_bank", 1), active("mana_battery", 3)),
                        e -> e.enchantId().equals("mana_battery") ? 2 : 3), "above the enchant's own cap");
        // Active at level 0: the codec repairs it to nothing active (READ), which is the locked shape, so slot 2 is kept
        // locked; and Mana Bank at level 0 is below its starts_at 1, so slot 1 reads as minted (I, active).
        assertEquals(minted, GuaranteedEnchant.read(NECKLACE, EnchantCodec.decode("v1;mana_bank=0:0;mana_battery=0:0"),
                AccessoryMultiEnchantTest::capThree), "active at level 0, both slots");
        assertThrows(IllegalArgumentException.class, () -> active("mana_battery", 0),
                "the model cannot even hold a locked candidate active");
        // Unlocked but NOT active (a level >= 1 with no active index). Until 2026-12-19 this read as minted (locked here);
        // since U5 (Ben: "Make it work on accessories") it is an UN-EQUIPPED enchant, kept as stored, its level kept.
        EnchantState inactive = state(active("mana_bank", 2),
                new EnchantSlot(List.of(new EnchantCandidate("mana_battery", 2)), EnchantSlot.NONE));
        assertSame(inactive,
                GuaranteedEnchant.read(NECKLACE, inactive, AccessoryMultiEnchantTest::capThree), "unlocked but inactive");
        // Two candidates in a slot (a rolled gear blob): that slot reads as minted.
        EnchantState rolled = state(active("mana_bank", 3),
                new EnchantSlot(List.of(new EnchantCandidate("mana_battery", 1), new EnchantCandidate("growth", 1)), 0));
        assertEquals(state(active("mana_bank", 3), locked("mana_battery")),
                GuaranteedEnchant.read(NECKLACE, rolled, AccessoryMultiEnchantTest::capThree), "a pool in a slot");
        // Extra stored slots are dropped.
        EnchantState extra = state(active("mana_bank", 2), active("mana_battery", 1), active("growth", 3));
        assertEquals(state(active("mana_bank", 2), active("mana_battery", 1)),
                GuaranteedEnchant.read(NECKLACE, extra, AccessoryMultiEnchantTest::capThree), "a third slot is dropped");
        // Missing or unreadable: the mint.
        assertEquals(minted, GuaranteedEnchant.read(NECKLACE, EnchantState.empty(), AccessoryMultiEnchantTest::capThree));
        assertEquals(minted, GuaranteedEnchant.read(NECKLACE, null, AccessoryMultiEnchantTest::capThree));
        // Mutation (the whole-state rule back): any bad slot -> minted(declared) for every slot -> the "wrong id in slot 2"
        // row reddens (Mana Bank II would be lost).
    }

    @Test
    void m5_neverALevelAboveTheCap_andNeverAnUnlockConjured_overEveryStoredLevel() {
        // Every stored level 0..3 in each slot, against caps 1..3: the honoured level never exceeds the cap, and a locked
        // stored slot 2 never reads back unlocked.
        for (int cap = 1; cap <= 3; cap++) {
            for (int bank = 0; bank <= 3; bank++) {
                for (int battery = 0; battery <= 3; battery++) {
                    EnchantSlot one = bank == 0 ? locked("mana_bank") : active("mana_bank", bank);
                    EnchantSlot two = battery == 0 ? locked("mana_battery") : active("mana_battery", battery);
                    int c = cap;
                    EnchantState read = GuaranteedEnchant.read(NECKLACE, state(one, two), e -> c);
                    int readBank = read.activeLevel("mana_bank");
                    int readBattery = read.activeLevel("mana_battery");
                    String at = "cap " + cap + " stored " + bank + "/" + battery;
                    assertTrue(readBank >= 1 && readBank <= cap, at);
                    assertTrue(readBattery <= cap, at);
                    if (battery == 0) assertEquals(0, readBattery, at + ": a locked slot stays locked");
                    if (battery > cap) assertEquals(0, readBattery, at + ": above the cap reads as minted (locked)");
                    if (battery >= 1 && battery <= cap) assertEquals(battery, readBattery, at + ": a legal level is kept");
                }
            }
        }
    }

    // ---- M6: Mana Battery is a wearer stat ----

    @Test
    void m6_maxManaAndManaRegenDeclareAWearerStat_andNothingElse() {
        EnumSet<EnchantEffect> declaring = EnumSet.noneOf(EnchantEffect.class);
        for (EnchantEffect e : EnchantEffect.values()) if (e.wearerStat() != null) declaring.add(e);
        assertEquals(EnumSet.of(EnchantEffect.MAX_MANA, EnchantEffect.MANA_REGEN, EnchantEffect.MAX_HEALTH, EnchantEffect.HEALTH_REGEN), declaring); // + G3
        assertSame(AccessoryStat.MANA_REGEN, EnchantEffect.MANA_REGEN.wearerStat());
        assertTrue(EnchantEffect.values().length > 20, "control: the sweep covered the effects");
        // Mutation: MANA_REGEN declared with no argument -> reddens.
    }

    // ---- M7: the stats sheet, one source line per active enchant ----

    @Test
    void m7_theSheetHasOneLinePerActiveEnchant_underTheAccessorysName() {
        AccessoryDefinition n = declaring(NECKLACE);
        List<String> block = AccessoryLoreLines.sheetBlock(Arrays.asList(null, n, null, null),
                List.of(false, true, false, false), "mage", a -> "Mana Necklace", a -> "",
                List.of(List.of(), List.of(List.of("Mana Bank III", "+30 Max Mana"),
                        List.of("Mana Battery III", "+3/5s Mana Regen")), List.of(), List.of()));
        assertEquals(List.of("Accessories", "Mana Necklace: Mana Bank III, +30 Max Mana",
                "Mana Necklace: Mana Battery III, +3/5s Mana Regen"), block);
        // One active enchant: one line, exactly the line E5 printed.
        List<String> one = AccessoryLoreLines.sheetBlock(Arrays.asList(null, n, null, null),
                List.of(false, true, false, false), "mage", a -> "Mana Necklace", a -> "",
                List.of(List.of(), List.of(List.of("Mana Bank I", "+10 Max Mana")), List.of(), List.of()));
        assertEquals(List.of("Accessories", "Mana Necklace: Mana Bank I, +10 Max Mana"), one);
        // Mutation: only the first enchant's line is emitted -> the first row reddens.
    }
}
