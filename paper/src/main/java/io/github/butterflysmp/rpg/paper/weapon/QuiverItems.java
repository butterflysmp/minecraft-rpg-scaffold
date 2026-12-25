package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;
import io.github.butterflysmp.rpg.core.weapon.Quiver;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.OptionalInt;
import java.util.UUID;

/**
 * The Bukkit half of the quiver: reading a stack's magazine and writing it back.
 *
 * <p>Every DECISION is {@link Quiver}, in core, where it is unit-tested; this class only moves values
 * in and out of item meta. Same split as {@link WeaponDurability} and for the same reason --
 * {@code new ItemStack(...)} throws without a running server and there is no MockBukkit, so nothing
 * here can be unit-tested and it is boot-witnessed instead. That is the argument for keeping it this
 * thin: <b>every line of arithmetic that lives here is a line no test can reach.</b>
 *
 * <h2>ABSENCE IS NOT A NEUTRAL VALUE</h2>
 *
 * <p>This is the whole reason {@link #loadedIn} returns an {@link OptionalInt} rather than an
 * {@code int} defaulting to 0. <b>An unstamped quiver and an empty one must never resolve alike.</b>
 * A default of 0 would make a forgotten stamp indistinguishable from a spent magazine -- a weapon
 * that silently never fires, on an item that looks completely ordinary.
 *
 * <p>The argument is not new, and it was already won once in this repository for a different field.
 * {@code volley_stone.yml} (deleted 2026-11) authors {@code attack_damage: 0} explicitly rather than omitting it,
 * because <i>"the absence would resolve to exactly the value the omission meant -- which is the trap:
 * it works, it is invisible, and it hides a decision."</i> A quiver count has that shape with a
 * player-visible consequence attached.
 *
 * <p>So: {@link #stampAtMint} is called at mint, {@link #carry} moves the value across every re-mint,
 * and a weapon whose definition declares a quiver but whose item carries no count is a DEFECT the
 * caller reports -- never a zero it accepts.
 */
public final class QuiverItems {

    /** T3 OF THE RANGER REWORK (the seat, 2026-12-05): what a newly minted store holds. SEAT PLACEHOLDER, OPEN FOR BEN. */
    public static final int MINT_ROUNDS = 0;

    private QuiverItems() {}

    /**
     * The rounds this stack currently holds, or empty when it carries no quiver stamp at all.
     *
     * <p>Empty means "this item was never stamped", which for a weapon whose definition declares a
     * quiver is a defect and for every other weapon is simply the ordinary answer. It does NOT mean
     * "empty magazine" -- that is {@code OptionalInt.of(0)}, and the two must stay distinguishable
     * all the way to the call site.
     */
    public static OptionalInt loadedIn(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return OptionalInt.empty();
        return loadedInMeta(item.getItemMeta(), keys);
    }

    /**
     * The same read against a meta already in hand.
     *
     * <p>Exists for one caller: {@code WeaponItems.applyLore}, which is building a tooltip INSIDE an
     * {@code editMeta} block and therefore holds the meta but no finished stack. Going through
     * {@link #loadedIn} there would read the ORIGINAL item and miss the stamp that was written a few
     * lines earlier in the same block -- rendering the previous count on every mint.
     */
    public static OptionalInt loadedInMeta(ItemMeta meta, Keys keys) {
        if (meta == null) return OptionalInt.empty();
        Integer stored = meta.getPersistentDataContainer()
                .get(keys.quiverLoaded, PersistentDataType.INTEGER);
        return stored == null ? OptionalInt.empty() : OptionalInt.of(stored);
    }

    /**
     * Stamp a freshly minted weapon's magazine FULL, or leave a non-quiver weapon untouched.
     *
     * <p><b>MUST be called before {@code applyLore}.</b> That builder now reads this count back off
     * the meta to render the "Quiver: 9/9" line, so a stamp written after it renders the PREVIOUS
     * count -- or "--/9" on a first mint. The ordering was free when this was written and is
     * load-bearing since the lore line landed.
     *
     * <p>The enchant block's ordering note in {@code WeaponItems.remint} is the MIRROR of this case,
     * not the same trap, and the difference is what makes this call's placement load-bearing rather
     * than conventional. Enchants were safe at mint because an empty container rendered NOTHING --
     * that note's own words, <i>"which was a no-op"</i> -- and because {@code applyLore} runs TWICE
     * per re-mint, so the second pass sees the carried state and corrects the first. <b>A quiver
     * inverts both halves: absence renders a NUMBER, and a fresh mint has no second pass.</b>
     *
     * <p><b>IT STAMPS THE AUTHORED CAPACITY, NOT A RESOLVED ONE, AND THAT IS THE RULE RATHER THAN A
     * COMPROMISE.</b> Mint takes no {@code Player} -- several mint paths are recipe-browser icons and
     * craft previews that describe a WEAPON rather than a held item, and the authored number is the
     * true answer for every one of them.
     *
     * <p>It is also correct for a wielder whose gear resolves MORE. {@code DESIGN-stat-engine.md}'s
     * ruled semantics make a capacity increase HEADROOM, so a fresh quiver full to its authored size
     * is exactly a count sitting below capacity with room to reload into -- which is the intended
     * state, reached without a player and without a second rule. The resolved capacity arrives at the
     * wielder's first WRITE, through {@link #setLoaded}. See the body for the same argument beside
     * the line that does it.
     *
     * <h2>A NEW WEAPON STARTS EMPTY (the Ranger rework, T3, 2026-12-05): SEAT PLACEHOLDER, OPEN FOR BEN</h2>
     *
     * <p>Until 2026-12-05 this stamped the store FULL (it was {@code stampFull}), on the ruling recorded in the body: the
     * first magazine is the one the weapon was built with. The seat's T3 placeholder replaces it: a newly minted Ranger
     * weapon starts with {@link #MINT_ROUNDS} rounds, and its first store is a reload like every later one (it cost arrows
     * until 2026-12-23, and nothing since). A RE-mint is untouched: {@link #carry} writes the old count back over this one. The consequence the body's old note named is
     * now true: a recipe-browser icon or craft preview of a store weapon reads "Quiver: 0/N" or "Magazine: 0/N".
     */
    public static void stampAtMint(ItemMeta meta, WeaponDefinition weapon, Keys keys) {
        if (!weapon.hasQuiver()) return;
        meta.getPersistentDataContainer().set(
                // A FULL reload is not a special case: it is `rounds == capacity` from empty, which
                // is why Slice E's signature change left no second method for "full". Mint is the one
                // caller that genuinely wants the whole magazine -- and it is RIGHT that it does, per
                // the settled ruling: the first magazine is the one the weapon was built with, every
                // later one costs arrows (until 2026-12-23: a reload costs nothing now). Minting empty would also make every menu icon and recipe
                // preview read "Quiver: 0/N", since mint serves those too.
                keys.quiverLoaded, PersistentDataType.INTEGER,
                // T3 (2026-12-05), SEAT PLACEHOLDER: the store is minted EMPTY (MINT_ROUNDS), not full. The note above is
                // the record of the ruling this replaced; its last sentence is now the consequence (the javadoc).
                Quiver.clamp(MINT_ROUNDS, weapon.quiverSize()));
        // THE CAPACITY IS STAMPED BESIDE THE COUNT, AND AT MINT IT IS THE AUTHORED ONE. Mint has no
        // player -- several mint paths are previews and icons that describe a WEAPON rather than a
        // held item -- and authored is the right answer for all of them. It is also correct for a
        // wielder whose gear resolves more: DESIGN-stat-engine's ruled semantics make a capacity
        // increase HEADROOM, so a fresh quiver full to its authored size is exactly a count sitting
        // below capacity with room to reload into. No player needed, and no compromise.
        meta.getPersistentDataContainer().set(
                keys.quiverCapacity, PersistentDataType.INTEGER, weapon.quiverSize());
    }

    /**
     * Set the magazine to {@code count} <b>and re-render the tooltip</b> -- the only way to change a
     * count on an item that is already in play.
     *
     * <h2>WHY THE WRITE AND THE RENDER ARE ONE CALL</h2>
     *
     * <p><b>They were two, and the display silently stopped tracking.</b> The boot gate's V1 found it:
     * a bolt fired, the stored count went 9 → 8, and <i>"the number doesn't change in the lore of the
     * item"</i>. {@code spendRounds} (then {@code spendRound}) wrote the key and called
     * {@code updateInventory}, and nothing
     * anywhere re-ran {@code applyLore} — which executes only from {@code mint} and {@code remint}. So
     * the tooltip carried whatever was rendered AT MINT TIME and never moved again.
     *
     * <p><b>THE SYMPTOM WAS "THE COUNTER ONLY UPDATES WHEN YOU RELOG", AND THAT IS WHY THREE GREEN
     * ROWS WERE NOT EVIDENCE AGAINST IT.</b> Q4, Q5 and Q6 — relog, {@code /rpg refresh}, the enchant
     * table — all route through {@code remint}, which DOES call {@code applyLore}. They passed because
     * the tooltip snaps to the correct value at exactly those three moments. Three greens entirely
     * consistent with the defect.
     *
     * <p><b>So the rule is structural rather than remembered:</b> a per-item value that is RENDERED
     * must be re-rendered wherever it is WRITTEN, or the display is only ever correct at mint. Making
     * it one call means a fourth write site cannot forget — there is no way to express the write
     * without the render. {@link #stampAtMint} is the single exception and is <b>MINT-ONLY</b>, where
     * {@code applyLore} runs immediately afterwards by construction; {@code QuiversSignatureTest}
     * pins that {@code Quivers} calls neither it nor the raw key write.
     *
     * <h2>refreshLore, NOT remint -- and the reason is correctness before cost</h2>
     *
     * <p>{@code remint} was the call already to hand and it is the wrong one. It builds a <b>NEW
     * ItemStack</b>, so every shot would replace the stack in the player's hand -- churning item
     * identity mid-combat, at up to the input repeat rate, with whatever that does to cursors, menus
     * and {@code isSimilar} comparisons. It also re-resolves the material, re-applies the attribute
     * block, stamps the magazine FULL and then carries the old count back over it, and runs
     * {@code applyLore} TWICE. {@link WeaponItems#refreshLore} rebuilds one list of components on the
     * meta already in hand. The cost argument is real but secondary; the identity argument is the one
     * that decides it.
     *
     * <p><b>AND NOTE HOW {@code remint} WOULD HAVE BEHAVED: it stamps the magazine full and then
     * carries the old count back over it, so the tooltip would have come out CORRECT.</b> It would
     * have worked by accident — the right number arrived through two writes that happen to cancel,
     * not through anything that says a count must be rendered. A fix that works for a reason nobody
     * wrote down is the kind that a later change to either write silently breaks.
     */
    public static void setLoaded(ItemMeta meta, WeaponDefinition weapon, AdapterContext adapters,
                                 UUID wielder, int count) {
        int capacity = resolveCapacity(meta, weapon, adapters);

        // AND THE CLAMP IS HERE, WHICH IS WHY NO RECONCILE-LOOP CLAMP IS NEEDED. Capacity cannot
        // change except at a write, and at that write this method holds both numbers -- so
        // DESIGN-stat-engine's ruled decrease-clamps semantics are one call, on the value that just
        // resolved. A clamp in the stat-reconcile loop would be an in-play write with no render,
        // which is boot row V1's defect in a new location.
        int stored = Quiver.clamp(count, capacity);

        meta.getPersistentDataContainer().set(
                adapters.keys().quiverLoaded, PersistentDataType.INTEGER, stored);
        meta.getPersistentDataContainer().set(
                adapters.keys().quiverCapacity, PersistentDataType.INTEGER, capacity);
        WeaponItems.refreshLore(meta, weapon, adapters);
    }

    /**
     * Refill this item to a full magazine at the wielder's CURRENT capacity, and re-render.
     *
     * <p>The reload's completion and the unstamped repair both want "as many rounds as this wielder
     * can hold", and neither should have to know how that number is reached. Before this existed
     * both computed {@code Quiver.reload(weapon.quiverSize())} at the call site — <b>two more
     * authored reads that commit 3 would have had to find and convert</b>, which is exactly the
     * shape that made "two call sites" false the first time it was claimed.
     */
    public static void setFull(ItemMeta meta, WeaponDefinition weapon, AdapterContext adapters,
                                UUID wielder) {
        setLoaded(meta, weapon, adapters, wielder, resolveCapacity(meta, weapon, adapters));
    }

    /**
     * A matured reload: add the rounds STAMPED AT ITS START to what the magazine already held.
     *
     * <p>Slice E's replacement for {@link #setFull} on the maturity path — reloads became PARTIAL
     * then, paid for in arrows. Since 2026-12-23 a new reload always asks for the whole gap (F1), but an item stamped
     * before that may carry a partial count, so "full" is still not the right answer here.
     *
     * <p><b>It lives here rather than at the caller because this is where the capacity already is.</b>
     * {@link #resolveCapacity} is private and stays private: its javadoc calls it <i>the one place the
     * wielder's capacity is resolved for a write</i>, and handing the resolved number out to
     * {@code Quivers} so it could do the arithmetic would make that sentence false. The decision
     * ({@link Quiver#reload}) is core's, the resolution is this file's, and neither moves.
     *
     * @param loaded what the magazine held when the reload began
     * @param rounds what was stamped at the start — see {@code Keys.quiverReloadPending}
     */
    public static void addRounds(ItemMeta meta, WeaponDefinition weapon, AdapterContext adapters,
                                 UUID wielder, int loaded, int rounds) {
        setLoaded(meta, weapon, adapters, wielder,
                Quiver.reload(loaded, rounds, resolveCapacity(meta, weapon, adapters)));
    }

    /**
     * THE ONE PLACE THE WIELDER'S CAPACITY IS RESOLVED FOR A WRITE.
     *
     * <p><b>SINCE THE SEAT'S E3 AND M2 (2026-12-07) IT READS NO STAT AND NO WIELDER:</b> a crossbow's magazine is
     * {@code QuiverSize.magazine(quiver_size, Extended Mag's percent on this item)}. The paragraphs below, about the
     * wielder's stat and the UUID, are the RECORD of the shape it had until then.
     *
     * <p><b>The claim held.</b> Commit 1e's javadoc said commit 3 would swap this one expression for
     * the stat read and nothing else in the codebase would change. It swapped one expression --
     * {@code weapon.quiverSize()} became {@code QuiverSize.resolve(weapon.quiverSize(), ...)} -- and
     * what else changed was a PARAMETER, not another resolver: this method, {@link #setLoaded} and
     * {@link #setFull} now take the wielder, because a stat belongs to somebody. Everything that
     * READS a capacity still reads the stamp this produces, never the stat.
     *
     * <p><b>Why a {@code UUID} and not a {@code Player}:</b> it is all {@code CombatantStats} wants,
     * it cannot be dereferenced for anything else by accident, and it does not tempt a later edit
     * into reading equipment here -- which would be a second scanner competing with the reconcile
     * loop's. The arithmetic is {@code core}'s and is unit-tested there; this method is the READ.
     *
     * <p><b>An untracked wielder resolves to the authored capacity</b>, because
     * {@code CombatantStats.quiverSizeBonusValue} returns {@code 0.0} rather than throwing and
     * {@code QuiverSize.resolve(authored, 0.0)} is exactly {@code authored}. That is the right answer
     * and not a fallback: a weapon nobody is tracked for holds what it declares.
     */
    private static int resolveCapacity(ItemMeta meta, WeaponDefinition weapon, AdapterContext adapters) {
        // E3 (the seat, 2026-12-07): a crossbow's magazine reads NO player quiver stat (those size HIS quiver, a bow's).
        // M2: its own term is Extended Mag, read off THIS item, the crossbow being written.
        return QuiverSize.magazine(weapon.quiverSize(), magazinePercent(meta, adapters));
    }

    /**
     * EXTENDED MAG'S PERCENT ON THIS CROSSBOW (the seat's M2, 2026-12-07): its {@code magazine_size} enchant, read off
     * the crossbow's OWN item, the one place the term is read. The item is the main hand's at every write in play (a
     * shot, a reload); at a mint or a re-mint it is the item being minted, so another weapon in the hand never lends it.
     */
    public static double magazinePercent(ItemMeta meta, AdapterContext adapters) {
        return io.github.butterflysmp.rpg.paper.weapon.EnchantValues.totalFor(EnchantItems.read(meta, adapters.keys()),
                adapters.enchants(), io.github.butterflysmp.rpg.core.enchant.EnchantEffect.MAGAZINE_SIZE);
    }

    /** The same, off a stack (the held crossbow, for a readout). */
    public static double magazinePercent(ItemStack item, AdapterContext adapters) {
        return io.github.butterflysmp.rpg.paper.weapon.EnchantValues.totalFor(EnchantItems.read(item, adapters.keys()),
                adapters.enchants(), io.github.butterflysmp.rpg.core.enchant.EnchantEffect.MAGAZINE_SIZE);
    }

    /**
     * The capacity this stack was last packed at, or empty when it carries no stamp.
     *
     * <p>Empty is <b>not</b> a defect here, unlike an absent count -- see {@code Keys.quiverCapacity}.
     * Resolve it through {@code QuiverState.capacityOf}, which is the single place the
     * stamp-then-authored ordering lives; do not write {@code orElse(weapon.quiverSize())} inline.
     */
    public static OptionalInt capacityInMeta(ItemMeta meta, Keys keys) {
        if (meta == null) return OptionalInt.empty();
        Integer stored = meta.getPersistentDataContainer()
                .get(keys.quiverCapacity, PersistentDataType.INTEGER);
        return stored == null ? OptionalInt.empty() : OptionalInt.of(stored);
    }

    /** {@link #capacityInMeta} against a whole stack. */
    public static OptionalInt capacityIn(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return OptionalInt.empty();
        return capacityInMeta(item.getItemMeta(), keys);
    }

    /**
     * Carry a quiver's magazine and any reload in progress across a re-mint.
     *
     * <p>The fourth thing {@code GearItems.carryInstanceData} moves, beside the id tag, the wear and
     * the enchant blob. <b>Losing it would be a relog-to-refill exploit</b>, precisely as losing the
     * enchant blob would be a relog-to-unlock one -- and a re-mint happens on every join, every
     * {@code /rpg refresh} and every enchant-table click, so the exploit would be one F3+A away.
     *
     * <p>The keys move as a group but are not one value. The magazine count is meaningful alone --
     * most quivers are not mid-reload -- while a RUNNING RELOAD is three values that are one fact:
     * the start, the deadline and the rounds paid for. They are carried together or not at all,
     * which is the {@code classDamageBoost} discipline rather than the {@code enchantData} one. A
     * half-carried reload would be a weapon with a deadline and no start, and the restart guard's
     * bound is the start.
     *
     * <p><b>THE RELOAD USED TO BE CARRIED WITHOUT ITS PAYLOAD, AND THAT IS WHY THE GROUPING IS NOW
     * SPELLED OUT.</b> {@code quiverReloadPending} shipped in Slice E and was added to the WRITE site
     * and not to this one, so a re-mint produced a reload that matured into an empty magazine with the
     * arrows already spent. The rule that would have caught it: <b>a value stamped as part of a group
     * is carried as part of that group</b>, and {@code QuiverReloadCarrySignatureTest} now fails the
     * build if a fourth key joins the stamp and not this method.
     */
    public static void carry(ItemMeta from, ItemMeta to, Keys keys) {
        PersistentDataContainer source = from.getPersistentDataContainer();
        PersistentDataContainer target = to.getPersistentDataContainer();

        Integer loaded = source.get(keys.quiverLoaded, PersistentDataType.INTEGER);
        if (loaded != null) target.set(keys.quiverLoaded, PersistentDataType.INTEGER, loaded);

        // THE CAPACITY MOVES INDEPENDENTLY OF THE COUNT, and that is deliberate: an item minted
        // before this key existed carries a count and no capacity, and must keep doing so rather
        // than being handed a fabricated one. QuiverState.capacityOf resolves that absence to the
        // authored value on read, which is the migration path.
        Integer capacity = source.get(keys.quiverCapacity, PersistentDataType.INTEGER);
        if (capacity != null) target.set(keys.quiverCapacity, PersistentDataType.INTEGER, capacity);

        Long startedAt = source.get(keys.quiverReloadStartedAt, PersistentDataType.LONG);
        Long completesAt = source.get(keys.quiverReloadCompletesAt, PersistentDataType.LONG);
        // *** THE PENDING COUNT TRAVELS WITH THE DEADLINE. IT DID NOT UNTIL 2026-09-24, AND THE
        // *** RELOAD MATURED INTO NOTHING.
        //
        // Slice E made reloads PARTIAL and added quiverReloadPending -- the rounds paid for at the
        // start -- beside these two stamps in Quivers.beginReload. It was never added HERE, so a
        // re-mint carried the deadline and dropped the payload. The arrows are taken at the START
        // (RULING 3), so the sequence was: pay, re-mint, mature, receive NOTHING. pendingRounds()
        // answers 0 for an absent key and Quiver.reload(loaded, 0, cap) is the magazine unchanged.
        //
        // AND A RE-MINT HAPPENS ON EVERY JOIN, so the way to hit it was to reload and relog -- the
        // MIRROR of the relog-to-refill exploit this method's javadoc exists to prevent.
        //
        // All THREE move together, not two plus one: a deadline whose payload is gone is worse than
        // no reload at all, because the arrows have already been spent. (A reload costs nothing since 2026-12-23. The three
        // still move together: without its payload the player waits out a reload that loads nothing.)
        Integer pending = source.get(keys.quiverReloadPending, PersistentDataType.INTEGER);
        if (startedAt != null && completesAt != null) {
            target.set(keys.quiverReloadStartedAt, PersistentDataType.LONG, startedAt);
            target.set(keys.quiverReloadCompletesAt, PersistentDataType.LONG, completesAt);
            if (pending != null) {
                target.set(keys.quiverReloadPending, PersistentDataType.INTEGER, pending);
            }
        }
    }
}
