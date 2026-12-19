package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * The enchant state an enchantable accessory carries, and the one rule for reading it back (the seat's E3 and E6,
 * 2026-11-30; generalised to SEVERAL enchants by M2 and M5 the same day).
 *
 * <h2>E3 and M2: no pool, no roll; one slot per declared enchant</h2>
 *
 * Each declared enchant is ONE slot holding ONE candidate, in declared order (entry 1 is column 1). An entry with
 * {@code starts_at} 1 or more is minted ACTIVE at that level (Ben: "It comes with Mana Bank 1"); an entry with
 * {@code starts_at 0} is minted LOCKED: the candidate at level 0, nothing active (Ben: "only the first column enchant
 * starts"). Both are shapes {@link EnchantState} already expresses (a candidate at level 1 or more is unlocked and
 * {@code activeIndex 0} makes it active; a level-0 candidate with {@code EnchantSlot.NONE} is gear's locked candidate),
 * so no new state was needed. This BUILDS the state; it never calls {@code withLevel} or {@code withActive}, and nothing
 * here draws a number.
 *
 * <h2>E6 and M5: the stored state is honoured SLOT BY SLOT</h2>
 *
 * For each declared entry, the stored slot at the same index is kept only if it is exactly the shape {@link #minted}
 * writes and the table keeps: one candidate, the DECLARED id, a level from {@code starts_at} to the enchant's cap, and
 * active exactly when that level is 1 or more. Otherwise THAT slot reads as freshly minted, and its neighbours are
 * untouched. A stored state with fewer slots than declared (a necklace minted before a second enchant was declared) keeps
 * the slots it has and gains the missing ones as minted; extra stored slots are dropped. So a level is never above the
 * cap, and an unlock is never conjured from a bad read. CC'S CALL (E6): a level BELOW {@code starts_at} also reads as
 * minted (the table cannot produce one).
 *
 * <p><b>U5, 2026-12-19 (Ben: "Make it work on accessories", for his right click that un-equips an enchant): ONE MORE SHAPE
 * IS HONOURED.</b> The declared enchant at a level of 1 or more within its bounds with NOTHING active is kept as it
 * stands: UN-EQUIPPED, its level kept, and OFF (every reader takes an accessory enchant's level through
 * {@link EnchantState#effective()}, which counts only the active candidate). Until this date that shape read back as
 * freshly minted, so a right click would have reset a bought level to {@code starts_at}. Every other shape reads as it
 * did; a level-0 slot is still "locked, nothing active".
 *
 * <p>READ (2026-11-30): the codec ({@code EnchantCodec.decode}) has already clamped every stored level to
 * 0..{@code EnchantState.MAX_LEVEL} and repaired an active index on a locked candidate to nothing-active before this rule
 * sees the state, so a blob's "level 9" arrives here as 3.
 */
public final class GuaranteedEnchant {

    private GuaranteedEnchant() {}

    /** The state a fresh mint carries: one slot per declared enchant, in order, each active at or locked at its start. */
    public static EnchantState minted(List<AccessoryEnchant> declared) {
        List<EnchantSlot> slots = new ArrayList<>(declared.size());
        for (AccessoryEnchant e : declared) slots.add(mintedSlot(e));
        return new EnchantState(slots);
    }

    /** {@link #minted(List)} for one declared enchant. */
    public static EnchantState minted(AccessoryEnchant declared) {
        return minted(List.of(declared));
    }

    /**
     * The state to honour for an item that carries {@code stored}, under the current declaration. {@code maxLevelOf} gives
     * each declared enchant's {@code max_level} (a {@code ToIntFunction} is a function from a value to an int). Returns
     * {@code stored} itself when every slot is kept and nothing is added or dropped.
     */
    public static EnchantState read(List<AccessoryEnchant> declared, EnchantState stored,
                                    ToIntFunction<AccessoryEnchant> maxLevelOf) {
        List<EnchantSlot> have = stored == null ? List.of() : stored.slots();
        List<EnchantSlot> out = new ArrayList<>(declared.size());
        for (int i = 0; i < declared.size(); i++) {
            AccessoryEnchant e = declared.get(i);
            EnchantSlot slot = i < have.size() ? have.get(i) : null;
            out.add(honours(e, slot, maxLevelOf.applyAsInt(e)) ? slot : mintedSlot(e));
        }
        EnchantState read = new EnchantState(out);
        return read.equals(stored) ? stored : read;
    }

    /** {@link #read(List, EnchantState, ToIntFunction)} for one declared enchant whose cap is {@code maxLevel}. */
    public static EnchantState read(AccessoryEnchant declared, EnchantState stored, int maxLevel) {
        return read(List.of(declared), stored, e -> maxLevel);
    }

    /** The level {@link #read} honours for the one declared enchant. */
    public static int level(AccessoryEnchant declared, EnchantState stored, int maxLevel) {
        return read(declared, stored, maxLevel).activeLevel(declared.enchantId());
    }

    private static EnchantSlot mintedSlot(AccessoryEnchant e) {
        int level = e.startsAt();
        return new EnchantSlot(List.of(new EnchantCandidate(e.enchantId(), level)), level >= 1 ? 0 : EnchantSlot.NONE);
    }

    /**
     * One stored slot against one declared entry: the minted shape at a legal level, active when unlocked -- or, since
     * 2026-12-19 (U5), unlocked and UN-EQUIPPED (nothing active), its level kept.
     */
    private static boolean honours(AccessoryEnchant declared, EnchantSlot slot, int maxLevel) {
        if (slot == null || slot.candidates().size() != 1) return false;
        EnchantCandidate only = slot.candidates().get(0);
        if (!only.enchantId().equals(declared.enchantId())) return false;
        int cap = Math.min(maxLevel, EnchantState.MAX_LEVEL);
        if (only.level() < declared.startsAt() || only.level() > cap) return false;
        // U5: an unlocked enchant taken off by a right click. Kept, off, at its level.
        if (only.level() >= 1 && slot.activeIndex() == EnchantSlot.NONE) return true;
        return slot.activeIndex() == (only.level() >= 1 ? 0 : EnchantSlot.NONE);
    }
}
