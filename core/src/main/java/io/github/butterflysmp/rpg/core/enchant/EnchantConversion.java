package io.github.butterflysmp.rpg.core.enchant;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * THE CONVERSION LADDER: what happens, once, to the enchants of gear a player ALREADY HOLDS when an update changes the
 * rules they were rolled under (the seat's mechanism ruling, 2026-12-20, for update 6).
 *
 * <p>Each change is a numbered STEP. An item records the last step applied to it in one integer key (paper's
 * {@code Keys.enchantStep}; absent means 0). A newly rolled item is stamped with {@link #CURRENT_STEP} and so is never
 * converted; an item below it has each missing step applied IN ORDER, then is stamped. Stamping is what makes a
 * conversion, and its refund, happen exactly once. Step 2 joined on 2026-12-20 (unbreakable gear) as one more
 * case in {@link #applyStep}, and {@link #CURRENT_STEP} moved to 2.
 *
 * <h2>STEP 1 (Ben, 2026-12-20)</h2>
 *
 * <i>"Armor's First and Second column become common enchants as well. Affected columns should reroll"</i>, and, asked what
 * happens to XP spent on a removed enchant, <i>"Give the XP back (Recommended)"</i>. On an ARMOUR piece (the elytra
 * included) columns 0 and 1 are replaced by a fresh roll's columns 0 and 1 (the ordinary roll: locked candidates,
 * nothing active), and every level the player had unlocked in them is refunded. Columns 2 and 3 are not touched. Any
 * other gear passes through step 1 unchanged (and is stamped by the caller).
 *
 * <h2>STEP 2 (Ben, 2026-12-20)</h2>
 *
 * <i>"Make every weapon and armor item that uses durability unbreakable. This does not include tools and the elytra"</i>;
 * <i>"Remove unbreaking from the pool of common enchants for non tools"</i>; the XP, <i>"Give the XP back
 * (Recommended)"</i>; and asked whether held Revenant Repeaters and Soul Knives gain Soul Siphon, <i>"Yes, add it
 * (Recommended)"</i>. On UNBREAKABLE gear ({@link Gear#unbreakable}, core's {@code UnbreakableGear}: a weapon, a shield, an
 * armour piece worn by hits):
 * <ul>
 *   <li>every Unbreaking candidate in any column is removed, and every level unlocked in it refunded (the same refund as
 *       step 1). SEAT PLACEHOLDER 2026-12-20: each is replaced IN ITS PLACE by ONE fresh draw from that column's pool
 *       ({@link Gear#poolOf}, the rules as they are now), never an enchant the column already offers and never Unbreaking,
 *       locked at no level; when nothing is left to draw, the place is left out. Everything else in the column is kept with
 *       its level, and the active one stays active (an active Unbreaking leaves none active);</li>
 *   <li>an Elemental column ({@link EnchantRoll#UNIQUE_SLOT}) that offers nothing gains {@link #SOUL_SIPHON}, locked,
 *       when its pool offers it: the Revenant Repeater and the Soul Knife, the two undead weapons. One that offers anything
 *       is unchanged.</li>
 * </ul>
 * A tool, the elytra and an accessory pass step 2 unchanged. The item's damage is cleared by paper
 * ({@code EnchantConversionItems.convertIfDue}), since an enchant state carries none.
 *
 * <h2>STEP 3 (Ben, 2026-12-21, update 7)</h2>
 *
 * Asked whether Crystal Shard Staffs players already hold gain Fragmentation, <i>"Yes, add it (Recommended)"</i>: "At the
 * player's next login every Crystal Shard Staff they hold gets Fragmentation, locked, to unlock with XP like any other
 * enchant." A piece whose Unique column ({@link EnchantRoll#WEAPON_SLOT}) may offer {@link #FRAGMENTATION} under the rules
 * as they are now, and does not, gains it there, locked at no level, after what it offers ({@code stepThree}). Nothing is
 * removed or refunded; every other piece passes step 3 unchanged. {@link #CURRENT_STEP} moved to 3.
 *
 * <h2>STEP 4 (Ben, 2026-12-21, update 7)</h2>
 *
 * <i>"Also move fortune to common enchant pool"</i>; of Fortune on tools already held, <i>"Move it, keep its level
 * (Recommended)"</i> ("Fortune moves to the tool's first Common column that has room and keeps its level. If both Common
 * columns are full, it is removed and the XP spent on it is given back."); of pickaxes already held, <i>"Yes, add it
 * (Recommended)"</i> ("At the player's next login every pickaxe they hold gets Smelting Touch, locked, to unlock with
 * XP."). Fortune leaves the Unique column FIRST, then Smelting Touch is appended there ({@code stepFour}). Every other piece
 * passes step 4 unchanged. {@link #CURRENT_STEP} moved to 4.
 *
 * <h2>STEP 5 (Ben, 2026-12-22, update 7)</h2>
 *
 * <i>"The left click while riding Fireball attack becomes this enchant ... This enchant is the guarenteed one"</i>; and of a
 * Lantern's start, <i>"Locked, like other guaranteed enchants"</i>, whose option read "Already-owned Lanterns lose their
 * fireball until their owner unlocks it." A piece whose Unique column may offer {@link #FIREBALL} under the rules as they
 * are now, and does not, gains it there FIRST, locked at no level ({@code stepFive}). Nothing is removed or refunded; every
 * other piece passes step 5 unchanged. {@link #CURRENT_STEP} moved to 5. A later step is one more case in
 * {@link #applyStep} and one more move of {@link #CURRENT_STEP}.
 *
 * <h2>STEP 6 (Ben, 2026-12-22, update 7)</h2>
 *
 * <i>"Replace Fast and Fungal enchant with Rapid Growth - +1/2/3 Spores"</i>; of a Blast Fungus that already has Fast and
 * Fungal bought, <i>"Keep the level (Recommended)"</i> ("A Blast Fungus with Fast and Fungal at level II becomes Rapid Growth
 * at level II, still active if it was active. Nothing is refunded and nothing has to be bought again."). On a piece whose
 * Unique column may offer {@link #RAPID_GROWTH} under the rules as they are now, a {@link #FAST_AND_FUNGAL} candidate there
 * becomes Rapid Growth at the SAME level in the SAME place, active if it was active ({@code stepSix}). Nothing is refunded;
 * every other piece passes step 6 unchanged. {@link #CURRENT_STEP} moved to 6.
 *
 * <h2>THE REFUND: LIST PRICE, IN FULL</h2>
 *
 * Nothing records what a player actually paid ({@link GrindstoneRefund}'s class note: the table charges and writes no
 * ledger). So, SEAT PLACEHOLDER 2026-12-20: every level unlocked refunds its full undiscounted price,
 * {@code EnchantCost.xpPoints(rung, 0)} for each rung {@code 1..level} INCLUSIVE (352, then 910, then 2920 points: 4182 for
 * a level III). It is NOT the grindstone's 35%: this is giving back what a removal took, not a strip.
 *
 * <p>Pure, so every rule above is unit-tested; the item read, the write, the XP grant and the chat line are paper's
 * ({@code EnchantConversionItems}).
 */
public final class EnchantConversion {

    private EnchantConversion() {}

    /** The step a newly rolled item is stamped with, and the one every held item is brought up to. */
    public static final int CURRENT_STEP = 6;   // 5 until 2026-12-22 (step 6, Fast and Fungal becomes Rapid Growth); 4 until 2026-12-22 (step 5, the Blaze Lantern's Fireball); 1 until 2026-12-20 (step 2, unbreakable gear); 2 until 2026-12-21 (step 3, Fragmentation); 3 until 2026-12-21 (step 4, Fortune and Smelting Touch)

    /** Step 1 rerolls this many leading columns of an armour piece: columns 0 and 1 (Ben's "First and Second column"). */
    public static final int STEP_ONE_COLUMNS = 2;

    /** The enchant step 2 adds to an undead weapon's empty Elemental column: its content file's name. */
    public static final String SOUL_SIPHON = "soul_siphon";

    /** The enchant step 3 adds to a Crystal Shard Staff's Unique column: its content file's name. */
    public static final String FRAGMENTATION = "fragmentation";

    /** The enchant step 4 moves out of a tool's Unique column into a Common one: its content file's name. */
    public static final String FORTUNE = "fortune";

    /** The enchant step 4 adds to a pickaxe's Unique column: its content file's name ({@link SmeltingTouch#ID}). */
    public static final String SMELTING_TOUCH = SmeltingTouch.ID;

    /** The enchant step 5 adds to a Blaze Lantern's Unique column, FIRST: its content file's name (fireball.yml). */
    public static final String FIREBALL = "fireball";

    /** The enchant step 6 takes off a Blast Fungus's Unique column (its content file, deleted 2026-12-22). */
    public static final String FAST_AND_FUNGAL = "fast_and_fungal";

    /** The enchant step 6 puts in its place, at its level: its content file's name (rapid_growth.yml). */
    public static final String RAPID_GROWTH = "rapid_growth";

    /**
     * WHAT THE STEPS NEED TO KNOW ABOUT THE PIECE (a record is a small immutable value class with these fields).
     *
     * @param armour      the gear's class is ARMOR (the elytra included): step 1 rerolls it
     * @param unbreakable the gear is unbreakable ({@code UnbreakableGear.of}): step 2 converts it
     * @param poolOf      the enchant ids column {@code c} may offer under the rules as they are now (step 2's replacements)
     * @param draws       uniform draws in [0, 1), one per replacement
     */
    public record Gear(boolean armour, boolean unbreakable, IntFunction<List<String>> poolOf, DoubleSupplier draws) {
        public Gear {
            if (poolOf == null) throw new IllegalArgumentException("a column pool is required");
            if (draws == null) throw new IllegalArgumentException("draws are required");
        }

        /** Gear step 2 leaves alone (a tool, the elytra, an accessory): only {@code armour} matters. */
        public static Gear untouchedByStepTwo(boolean armour) {
            return new Gear(armour, false, column -> List.of(), () -> 0.0);
        }
    }

    /** One candidate a step took off the item: its column, its id and the level it had (0 for a locked one). */
    public record Removed(int column, String enchantId, int level) {}

    /**
     * What converting did: the step the item was at and the step it is at now, its new state, every candidate removed,
     * the XP points owed back for them, and whether the state the player sees CHANGED (amendment 1, A3: a stamp-only
     * conversion, {@code changed} false, voids no click and logs nothing).
     */
    public record Result(int fromStep, int toStep, EnchantState state, List<Removed> removed, int refundPoints,
                         boolean changed) {
        public Result {
            removed = List.copyOf(removed);
        }

        /**
         * IS IT LOGGED (amendment 1, A4): only when a step changed the state or refunded something. A stamp-only
         * conversion is every player's first login for every item he holds, and writes nothing.
         */
        public boolean logged() {
            return changed || refundPoints > 0;
        }
    }

    /**
     * IS THIS ITEM DUE A CONVERSION. All four must hold: a player holds it to be refunded ({@code holderKnown}: with no
     * player, the item is left unconverted AND unstamped until one does, B6); it has been rolled (an item that was never
     * rolled has no columns to convert); its enchant blob is one this build reads ({@code readable}: a blob of another
     * version is carried raw and never rewritten); and its stamp is below {@link #CURRENT_STEP}.
     */
    public static boolean due(int stamped, boolean rolled, boolean readable, boolean holderKnown) {
        return holderKnown && rolled && readable && stamped < CURRENT_STEP;
    }

    /**
     * Apply every step above {@code stamped}, in order, up to {@link #CURRENT_STEP}. An item already at (or above: a later
     * build's) the current step comes back unchanged with nothing removed, and {@code freshRoll} is never called.
     *
     * @param stamped   the item's recorded step; absent is 0, and a negative one reads as 0
     * @param state     the item's enchant state as read
     * @param armour    whether the gear's class is ARMOR (the elytra included)
     * @param freshRoll the ordinary roll of this piece, under the rules as they are NOW; called at most once per step
     *                  that rerolls
     *
     * <p>TESTS ONLY, SINCE STEP 4 (C4, the seat's review of #657, 2026-12-21). Its Gear has EMPTY pools, so step 4 would take
     * every Fortune out of the Unique column (its pool "no longer offers" it) and add no Smelting Touch. Step 4 needs the
     * {@link #convert(int, EnchantState, Gear, Supplier) Gear form}, which is what paper calls;
     * {@code EnchantConversionLegacyOverloadTest} pins that no main code calls this one.
     */
    public static Result convert(int stamped, EnchantState state, boolean armour, Supplier<EnchantState> freshRoll) {
        return convert(stamped, state, Gear.untouchedByStepTwo(armour), freshRoll);
    }

    /** {@link #convert(int, EnchantState, boolean, Supplier)} for gear step 2 may change: what paper calls. */
    public static Result convert(int stamped, EnchantState state, Gear gear, Supplier<EnchantState> freshRoll) {
        if (state == null) throw new IllegalArgumentException("state required");
        if (gear == null) throw new IllegalArgumentException("the gear is required");
        if (freshRoll == null) throw new IllegalArgumentException("a fresh roll is required");
        int from = Math.max(0, stamped);
        if (from >= CURRENT_STEP) return new Result(stamped, stamped, state, List.of(), 0, false);
        EnchantState now = state;
        List<Removed> removed = new ArrayList<>();
        for (int step = from + 1; step <= CURRENT_STEP; step++) {
            now = applyStep(step, now, gear, freshRoll, removed);
        }
        return new Result(from, CURRENT_STEP, now, removed, refundFor(removed), !now.equals(state));
    }

    /** ONE STEP. Each step is named here; a step with no case is a build that forgot to write it, and it throws. */
    private static EnchantState applyStep(int step, EnchantState state, Gear gear, Supplier<EnchantState> freshRoll,
                                          List<Removed> removed) {
        return switch (step) {
            case 1 -> stepOne(state, gear.armour(), freshRoll, removed);
            case 2 -> stepTwo(state, gear, removed);
            case 3 -> stepThree(state, gear);
            case 4 -> stepFour(state, gear, removed);
            case 5 -> stepFive(state, gear);
            case 6 -> stepSix(state, gear, removed);
            default -> throw new IllegalStateException("no conversion step " + step + " is written");
        };
    }

    /**
     * Step 4, IN THIS ORDER: (1) Fortune out of the Unique column ({@link EnchantRoll#WEAPON_SLOT}) when that column may no
     * longer offer it under the rules as they are now (its pool, never a tool id), into the first Common column (2, then 3)
     * with room, keeping its level, arriving ACTIVE only if it was active and that column has none active (SEAT PLACEHOLDER
     * 2026-12-21); with no room it is removed and refunded. (2) Then Smelting Touch appended to the Unique column, locked,
     * when its pool offers it and the column has room, exactly as step 3 adds Fragmentation. Fortune leaving FIRST is what
     * gives a pickaxe holding Silk Touch and Fortune there room; {@code EnchantConversionStepFourTest} pins the order.
     *
     * <p>A Common column that already offers Fortune is passed over (CC'S CALL 2026-12-21: unreachable with shipped content,
     * since no Common pool offered Fortune before this step; a column may not offer one enchant twice).
     */
    private static EnchantState stepFour(EnchantState state, Gear gear, List<Removed> removed) {
        List<EnchantSlot> slots = new ArrayList<>(state.slots());
        if (slots.size() <= EnchantRoll.WEAPON_SLOT) return state;
        EnchantSlot unique = slots.get(EnchantRoll.WEAPON_SLOT);
        int at = indexOf(unique, FORTUNE);
        if (at >= 0 && !gear.poolOf().apply(EnchantRoll.WEAPON_SLOT).contains(FORTUNE)) {
            EnchantCandidate fortune = unique.candidates().get(at);
            boolean wasActive = unique.activeIndex() == at;
            List<EnchantCandidate> kept = new ArrayList<>(unique.candidates());
            kept.remove(at);
            int active = unique.activeIndex();
            if (active == at) active = EnchantSlot.NONE;
            else if (active > at) active--;
            slots.set(EnchantRoll.WEAPON_SLOT, new EnchantSlot(kept, active));
            boolean placed = false;
            for (int column = 2; column < EnchantRoll.SLOTS && !placed; column++) {   // the left Common column first
                while (slots.size() <= column) slots.add(EnchantSlot.empty());
                EnchantSlot common = slots.get(column);
                if (common.candidates().size() >= EnchantRoll.MAX_CANDIDATES || indexOf(common, FORTUNE) >= 0) continue;
                List<EnchantCandidate> offered = new ArrayList<>(common.candidates());
                offered.add(fortune);
                int commonActive = common.activeIndex();
                if (wasActive && commonActive == EnchantSlot.NONE) commonActive = offered.size() - 1;
                slots.set(column, new EnchantSlot(offered, commonActive));
                placed = true;
            }
            if (!placed) removed.add(new Removed(EnchantRoll.WEAPON_SLOT, fortune.enchantId(), fortune.level()));
        }
        EnchantSlot column = slots.get(EnchantRoll.WEAPON_SLOT);
        if (gear.poolOf().apply(EnchantRoll.WEAPON_SLOT).contains(SMELTING_TOUCH) && indexOf(column, SMELTING_TOUCH) < 0
                && column.candidates().size() < EnchantRoll.MAX_CANDIDATES) {
            List<EnchantCandidate> offered = new ArrayList<>(column.candidates());
            offered.add(new EnchantCandidate(SMELTING_TOUCH, 0));
            slots.set(EnchantRoll.WEAPON_SLOT, new EnchantSlot(offered, column.activeIndex()));
        }
        EnchantState out = new EnchantState(slots);
        return out.equals(state) ? state : out;
    }

    /**
     * Step 5: Fireball into a Blaze Lantern's Unique column ({@link EnchantRoll#WEAPON_SLOT}), locked, FIRST (the place a
     * fresh roll gives a guaranteed enchant), modelled on {@link #stepThree}. Bound by the column's POOL, never by a weapon
     * id: only gear whose Unique column may offer Fireball under the rules as they are now (its {@code weapon:} names the
     * Lantern) is touched. A column that already offers it, and a FULL one ({@link EnchantRoll#MAX_CANDIDATES}: CC'S CALL
     * 2026-12-22, as step 3's; unreachable with shipped content, since the Lantern's Unique pool offered nothing before this
     * step, so every held Lantern's column is empty), is left as it is. Every other candidate keeps its level, and the
     * active one stays active at its index moved up by one. Nothing is removed or refunded.
     */
    private static EnchantState stepFive(EnchantState state, Gear gear) {
        if (!gear.poolOf().apply(EnchantRoll.WEAPON_SLOT).contains(FIREBALL)) return state;
        List<EnchantSlot> slots = new ArrayList<>(state.slots());
        while (slots.size() <= EnchantRoll.WEAPON_SLOT) slots.add(EnchantSlot.empty());
        EnchantSlot column = slots.get(EnchantRoll.WEAPON_SLOT);
        if (indexOf(column, FIREBALL) >= 0) return state;
        if (column.candidates().size() >= EnchantRoll.MAX_CANDIDATES) return state;
        List<EnchantCandidate> offered = new ArrayList<>();
        offered.add(new EnchantCandidate(FIREBALL, 0));
        offered.addAll(column.candidates());
        int active = column.activeIndex() == EnchantSlot.NONE ? EnchantSlot.NONE : column.activeIndex() + 1;
        slots.set(EnchantRoll.WEAPON_SLOT, new EnchantSlot(offered, active));
        return new EnchantState(slots);
    }

    /**
     * Step 6: Fast and Fungal becomes Rapid Growth on a Blast Fungus's Unique column ({@link EnchantRoll#WEAPON_SLOT}), at
     * the same level in the same place, so the column's active index (if any) is untouched: active stays active, locked
     * stays locked. Bound by the column's POOL, never by a weapon id, as steps 3 and 5 are. Nothing is refunded.
     *
     * <p>A column that ALREADY offers Rapid Growth beside its Fast and Fungal (CC'S CALL 2026-12-22: unreachable, since no
     * item could hold Rapid Growth before this step, and a column may not offer one enchant twice) loses the Fast and
     * Fungal, refunded at list price as step 4's "no room" Fortune is, and keeps its Rapid Growth; an active Fast and Fungal
     * there leaves none active. So after this step no item at step 6 holds the id.
     */
    private static EnchantState stepSix(EnchantState state, Gear gear, List<Removed> removed) {
        if (!gear.poolOf().apply(EnchantRoll.WEAPON_SLOT).contains(RAPID_GROWTH)) return state;
        if (state.slots().size() <= EnchantRoll.WEAPON_SLOT) return state;
        EnchantSlot column = state.slots().get(EnchantRoll.WEAPON_SLOT);
        int at = indexOf(column, FAST_AND_FUNGAL);
        if (at < 0) return state;
        EnchantCandidate old = column.candidates().get(at);
        List<EnchantCandidate> offered = new ArrayList<>(column.candidates());
        int active = column.activeIndex();
        if (indexOf(column, RAPID_GROWTH) < 0) {
            offered.set(at, new EnchantCandidate(RAPID_GROWTH, old.level()));
        } else {
            removed.add(new Removed(EnchantRoll.WEAPON_SLOT, old.enchantId(), old.level()));
            offered.remove(at);
            if (active == at) active = EnchantSlot.NONE;
            else if (active > at) active--;
        }
        List<EnchantSlot> slots = new ArrayList<>(state.slots());
        slots.set(EnchantRoll.WEAPON_SLOT, new EnchantSlot(offered, active));
        return new EnchantState(slots);
    }

    /**
     * Step 3: Fragmentation into a Crystal Shard Staff's Unique column ({@link EnchantRoll#WEAPON_SLOT}), locked, after what
     * it offers. Bound by the column's POOL, never by a weapon id: only gear whose Unique column may offer Fragmentation
     * under the rules as they are now (its {@code weapon:} names the staff) is touched. A column that already offers it,
     * and a FULL one ({@link EnchantRoll#MAX_CANDIDATES}: CC'S CALL 2026-12-21, unreachable with shipped content, whose staff
     * pool holds two), is left as it is. Every other candidate keeps its level, and the active one stays active.
     */
    private static EnchantState stepThree(EnchantState state, Gear gear) {
        if (!gear.poolOf().apply(EnchantRoll.WEAPON_SLOT).contains(FRAGMENTATION)) return state;
        List<EnchantSlot> slots = new ArrayList<>(state.slots());
        while (slots.size() <= EnchantRoll.WEAPON_SLOT) slots.add(EnchantSlot.empty());
        EnchantSlot column = slots.get(EnchantRoll.WEAPON_SLOT);
        if (indexOf(column, FRAGMENTATION) >= 0) return state;
        if (column.candidates().size() >= EnchantRoll.MAX_CANDIDATES) return state;
        List<EnchantCandidate> offered = new ArrayList<>(column.candidates());
        offered.add(new EnchantCandidate(FRAGMENTATION, 0));
        slots.set(EnchantRoll.WEAPON_SLOT, new EnchantSlot(offered, column.activeIndex()));
        return new EnchantState(slots);
    }

    /** Step 2: on unbreakable gear, Unbreaking out (each replaced by one fresh draw), and Soul Siphon into an empty Elemental. */
    private static EnchantState stepTwo(EnchantState state, Gear gear, List<Removed> removed) {
        if (!gear.unbreakable()) return state;
        List<EnchantSlot> slots = new ArrayList<>(state.slots());
        for (int column = 0; column < slots.size(); column++) {
            EnchantSlot slot = slots.get(column);
            int at = indexOf(slot, Unbreaking.ID);
            if (at < 0) continue;
            EnchantCandidate gone = slot.candidates().get(at);
            removed.add(new Removed(column, gone.enchantId(), gone.level()));
            List<EnchantCandidate> kept = new ArrayList<>(slot.candidates());
            // The draw is from the column's pool less every enchant the column offers now (Unbreaking among them).
            List<String> pool = new ArrayList<>(gear.poolOf().apply(column));
            for (EnchantCandidate offered : kept) pool.remove(offered.enchantId());
            pool.remove(Unbreaking.ID);
            int active = slot.activeIndex();
            if (active == at) active = EnchantSlot.NONE;
            if (pool.isEmpty()) {
                kept.remove(at);
                if (active > at) active--;
            } else {
                int index = (int) (gear.draws().getAsDouble() * pool.size());
                kept.set(at, new EnchantCandidate(pool.get(Math.max(0, Math.min(index, pool.size() - 1))), 0));
            }
            slots.set(column, new EnchantSlot(kept, active));
        }
        if (gear.poolOf().apply(EnchantRoll.UNIQUE_SLOT).contains(SOUL_SIPHON)) {
            while (slots.size() <= EnchantRoll.UNIQUE_SLOT) slots.add(EnchantSlot.empty());
            if (slots.get(EnchantRoll.UNIQUE_SLOT).candidates().isEmpty()) {
                slots.set(EnchantRoll.UNIQUE_SLOT,
                        new EnchantSlot(List.of(new EnchantCandidate(SOUL_SIPHON, 0)), EnchantSlot.NONE));
            }
        }
        return new EnchantState(slots);
    }

    /** The index of {@code enchantId} among the slot's candidates, or -1. */
    private static int indexOf(EnchantSlot slot, String enchantId) {
        for (int i = 0; i < slot.candidates().size(); i++) {
            if (slot.candidates().get(i).enchantId().equals(enchantId)) return i;
        }
        return -1;
    }

    /** Step 1: an armour piece's columns 0 and 1 rolled afresh; anything else unchanged. */
    private static EnchantState stepOne(EnchantState state, boolean armour, Supplier<EnchantState> freshRoll,
                                        List<Removed> removed) {
        if (!armour) return state;
        EnchantState fresh = freshRoll.get();
        List<EnchantSlot> slots = new ArrayList<>(state.slots());
        // An item rolled with fewer columns than two (none ships) gains the empty ones it lacks, so column 1 has a place.
        while (slots.size() < STEP_ONE_COLUMNS) slots.add(EnchantSlot.empty());
        for (int column = 0; column < STEP_ONE_COLUMNS; column++) {
            for (EnchantCandidate c : slots.get(column).candidates()) {
                removed.add(new Removed(column, c.enchantId(), c.level()));
            }
            slots.set(column, column < fresh.slots().size() ? fresh.slots().get(column) : EnchantSlot.empty());
        }
        return new EnchantState(slots);
    }

    /**
     * THE REFUND for {@code removed}: every level each had unlocked, at full list price, summed. A locked candidate (level
     * 0) adds nothing. INCLUSIVE rungs, for the reason {@link GrindstoneRefund} gives at length.
     */
    public static int refundFor(List<Removed> removed) {
        int total = 0;
        for (Removed r : removed) {
            for (int rung = 1; rung <= r.level(); rung++) total += EnchantCost.xpPoints(rung, 0);
        }
        return total;
    }

    /**
     * THE CHAT LINE to the player, for a conversion that paid a refund (SEAT PLACEHOLDER 2026-12-20, the seat's words).
     */
    public static String chatLine(String itemName, int refundPoints) {
        return "Enchants changed on your " + itemName + ". Refunded " + refundPoints + " XP.";
    }

    /**
     * THE SERVER LOG LINE, one per converted item whose result is {@link Result#logged()} (amendment 1, A4): the player, the item id, the steps, each removed
     * candidate with its column and level, and the points refunded. The shape a gate reads.
     */
    public static String logLine(String player, String itemId, Result result) {
        StringBuilder removed = new StringBuilder("[");
        for (int i = 0; i < result.removed().size(); i++) {
            Removed r = result.removed().get(i);
            if (i > 0) removed.append(", ");
            removed.append(r.enchantId()).append('=').append(r.level()).append("@col").append(r.column());
        }
        removed.append(']');
        return "ENCHANT-CONVERT player=" + player + " item=" + itemId + " step=" + result.fromStep() + "->"
                + result.toStep() + " removed=" + removed + " refunded=" + result.refundPoints();
    }
}
