package io.github.butterflysmp.rpg.paper.menu;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;

import java.util.Set;
import java.util.function.Supplier;

/**
 * A custom chest menu, and the project's one place where clicking a container is decided.
 *
 * <p><b>Identity is THIS OBJECT</b>, reached through {@code inventory.getHolder()} -- never the
 * title. A title is a string a resource pack can change, a second menu can duplicate, and a player
 * can be tricked by; a holder is the menu. That also means there is no registry to keep in step:
 * the router asks the inventory who owns it and the answer cannot be stale.
 *
 * <p><b>Cancellation is not a subclass's decision.</b> {@link #handleClick} is final and cancels
 * FIRST, unconditionally, before it looks at anything at all. A subclass never sees the event -- it
 * declares which slots hold player items via {@link #inputSlots()}, vets arrivals in
 * {@link #acceptsInput}, and answers {@link #onClick} for everything else. So "forgot to cancel" is
 * not a mistake this class permits, which is the only way a rule survives its fifth consumer.
 *
 * <p>The whole reason the base exists: the anvil UI, the class-select screen and the stat screen
 * are all coming, and each one re-solving shift-click, drag and hotbar-swap is how the same
 * duplication bug gets written three times.
 */
public abstract class Menu implements InventoryHolder {

    private final Inventory inventory;
    protected final Player viewer;

    /** Set by {@link #navigateTo}; from then on the menu takes no click and permits no drag. */
    private final Departure departure = new Departure();

    /**
     * @param size must be a multiple of nine, 9..54, as a chest inventory is.
     */
    protected Menu(Player viewer, int size, Component title) {
        this.viewer = viewer;
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    @Override
    public final Inventory getInventory() {
        return inventory;
    }

    /**
     * SELFTEST NAMES (the seat's amendment 1, ruling 2, 2026-12-21): a slot may answer {@code /rpg selftest}'s
     * {@code click:} by a name other than the one a player reads, so a frozen scenario written against an icon's old name
     * keeps clicking it after the name changes. It lives HERE, on the menu object, and never on the icon: nothing a player
     * can see, keep, or carry out of the screen. A menu that sets none behaves exactly as before.
     */
    private final java.util.Map<Integer, String> selftestNames = new java.util.HashMap<>();

    /** Give {@code slot} the selftest name {@code name} (its old visible name, as plain text). */
    protected final void selftestName(int slot, String name) {
        selftestNames.put(slot, name);
    }

    /** The selftest name of {@code slot}, or empty when the menu gave it none. Read by the selftest driver only. */
    public final java.util.Optional<String> selftestName(int slot) {
        return java.util.Optional.ofNullable(selftestNames.get(slot));
    }

    /**
     * Show this menu to its viewer.
     *
     * <h2>NAVIGATING FROM ANOTHER MENU: HOP A TICK ALWAYS; NEVER CLOSE EXPLICITLY; A MENU WITH
     * INPUT SLOTS DEPARTS THROUGH {@link #navigateTo}</h2>
     *
     * <b>THE RULE SINCE 2026-11-14 (feat/nexus-back, {@code GATE-nexus-back.md}).</b> Every
     * menu-to-menu button on a menu WITH input slots calls {@link #navigateTo}. A menu with none
     * may still hop and open directly, as the Level, Settings, Build and Equipment screens do: for
     * them {@code navigateTo} would add only a cursor give-back and the freeze, and they were not
     * migrated in the slice that wrote this (the seat's ruling 4). New code uses
     * {@code navigateTo} either way. It runs {@link #returnEverything} at once, in
     * the click, then hops a tick and opens the next menu. It never calls {@code closeInventory()}.
     * The close {@code openInventory} performs on the way in still reaches {@link #onClose}, so
     * everything a close settles (the vault's write, an arming task cancelled, anything put in an
     * input slot during the hop) still runs, exactly once more, and {@code returnEverything} is
     * idempotent. The departing menu drops every click and drag from the moment it departs.
     *
     * <p><b>WHAT THE OLD RULE WAS, AND WHY IT WAS CONSERVATIVE.</b> Until 2026-11-14 the rule below
     * (the table) had a menu WITH input slots close explicitly first, so its items came back
     * before the screen changed. That was correct and it was cautious: it did not rely on the
     * implicit close, which nobody had read from the jar. Its cost was the visible close and
     * reopen, and the mouse pointer re-centred on every Back, which Ben reported for exactly the
     * five menus with input slots. <b>What now carries the rule:</b> the jar facts F1-F4 in
     * {@code GATE-nexus-back.md} (Paper 26.1.2 build 74): F1, {@code openInventory} on a custom
     * inventory fires {@code InventoryCloseEvent} for the old one synchronously, reason
     * {@code OPEN_NEW}, before the open packet, through the same
     * {@code CraftEventFactory.handleInventoryCloseEvent} an explicit close uses; F2 and F4, both
     * paths then run the same {@code ServerPlayer.doCloseContainer}, so a cursor item is treated
     * identically (our {@code onClose} has already handed it back by then); F3, only the explicit
     * path sends a close-container packet. <b>One gap, stated:</b> the implicit close is skipped
     * while the player {@code isImmobile()} (dead, sleeping, removed, disconnected). Death and
     * disconnect close the screen themselves first, and the give-back already ran in the click.
     * The gate's AUTO rows NB1-NB6 read the server half; Ben's HAND rows read the screen and the
     * pointer.
     *
     * <p><b>Never call this directly from inside a click handler.</b> The click event has not finished
     * being processed and the client has not applied the cancellation, which is how a desynced
     * client ends up holding a ghost item. Go through the {@code Scheduler}.
     *
     * <p><b>BOTH entity methods already hop a tick, and that is MEASURED rather than assumed.</b>
     * The pinned {@code paper-api} javadoc for {@code EntityScheduler.run} -- which is what
     * {@code Scheduler.onEntity} calls -- reads <i>"Schedules a task to execute on the next
     * tick."</i> So {@code onEntity} and {@code onEntityLater(..., 1)} are equivalent for this
     * purpose; neither runs inline.
     *
     * <p><b>SUPERSEDED 2026-11-14 (the table and the next paragraph), kept as the record.</b> The
     * explicit {@code closeInventory()} is a SEPARATE question, and it is about
     * {@link #returnEverything}, not about ghosts. {@code openInventory} implicitly closes
     * whatever is open, which fires the close event and reaches {@link #onClose}. So:
     *
     * <pre>
     *   departing menu has INPUT SLOTS   close explicitly FIRST, then hop -- the player's items
     *                                    must come back before the screen changes
     *   departing menu has NONE          hop and open; the implicit close is sufficient
     * </pre>
     *
     * <p><b>(SUPERSEDED 2026-11-14 with the table above. The asymmetry it explains still exists, and
     * still falls exactly on the input-slot line: the crafting grid now departs through
     * {@link #navigateTo}, the browser still hops without one.)</b>
     * <b>THIS RESOLVES AN ASYMMETRY THAT WAS UNDOCUMENTED UNTIL 2026-09-16.</b>
     * {@code CraftingMenu} closes then hops; {@code RecipeBrowserMenu}'s back button hops without
     * closing, with no comment. It read as one of them being wrong. <b>Neither is</b> -- the
     * crafting grid is {@code inputSlots()} and the browser's is empty, so they differ exactly where
     * the rule above says they should. The forward path's comment cites ghost items, which is the
     * half both paths already handle; its real justification is the second half it also states,
     * that {@code returnEverything} runs on the close.
     */
    public final void open() {
        viewer.openInventory(inventory);
    }

    /**
     * Leave this menu for another: the one route for a menu-to-menu button (the rule is on
     * {@link #open}).
     *
     * <ol>
     *   <li><b>Now, in the click:</b> {@link #returnEverything}. The player's items are back in their
     *       inventory in the same tick as the click, as they were when Back closed the screen
     *       explicitly. For the vault while healthy that is the cursor alone; its page stays and is
     *       written by the close.</li>
     *   <li><b>Now:</b> this menu goes inert. {@link #handleClick} and {@link #handleDrag} drop
     *       everything from here on, so nothing new can be put in during the hop, nothing can flip a
     *       vault page under its closing write, and a second Back cannot open the next menu twice.
     *       Before this method the explicit close gave that for free; the screen is now visible for
     *       one more tick, so it is stated.</li>
     *   <li><b>Next tick:</b> {@code next.get().open()}. Its {@code openInventory} closes this menu
     *       (reason {@code OPEN_NEW}, F1), which reaches {@link #onClose}: the vault writes its page,
     *       the anvil and grindstone cancel their arming tasks, and {@code returnEverything} runs a
     *       second time and finds air, or returns anything that did reach a slot.</li>
     * </ol>
     *
     * <p><b>No {@code closeInventory()}, and adding one back is the bug Ben reported:</b> it sends
     * the client a close-container packet (F3), the screen visibly closes, and the pointer
     * re-centres when the next one opens. {@code MenuNavigationSignatureTest} pins its absence.
     *
     * @param next built inside the hop, so it reads the player's state as of the open
     */
    protected final void navigateTo(Scheduler scheduler, Supplier<? extends Menu> next) {
        departure.begin(
                this::returnEverything,
                hop -> scheduler.onEntity(viewer, hop),
                () -> next.get().open());
    }

    /**
     * The slots a player may put an item INTO or take one OUT OF. Empty by default, so a menu is
     * a display case until it says otherwise -- the safe direction to be wrong in.
     */
    protected Set<Integer> inputSlots() {
        return Set.of();
    }

    /**
     * The slots {@link #returnEverything} hands back on close. <b>Defaults to {@link #inputSlots()},
     * which is the answer for every menu shipped before the vault.</b>
     *
     * <h2>*** THE ONE OPT-OUT IN THIS CLASS, AND IT INVERTS THE INVARIANT THE BASE IS BUILT ON ***</h2>
     *
     * Every other input menu in this plugin is a workbench: the player's items are in it
     * temporarily and the close gives them back. <b>The vault is storage</b> -- its whole purpose is
     * that the items stay -- so it answers {@code Set.of()} and the close hands back nothing.
     *
     * <p><b>It is a SECOND method rather than a flag on {@link #inputSlots()} because the two
     * questions have different answers for the same slot.</b> A vault cell IS an input slot -- the
     * router must permit moves into and out of it, the drag handler must vet it, the shift-move must
     * find it -- and is NOT a returned slot. Collapsing them would either strand the vault's cells
     * outside the router's protection or hand the vault's contents back on every close.
     *
     * <h2>*** OVERRIDING THIS IS A PROMISE THAT THE ITEMS ARE SOMEWHERE ELSE ***</h2>
     *
     * A menu that returns nothing has taken responsibility for what it holds. <b>The vault's claim
     * is that every cell is already on disk</b>, which is what write-through buys -- and the moment
     * that claim fails, the override must go back to returning everything. That is not hypothetical
     * bookkeeping: {@code NexusVaultMenu} answers {@link #inputSlots()} again while DEGRADED, and
     * without that arm a failed disk write would end with the items in neither place.
     *
     * <p>So: <b>do not override this to return an empty set unless you can say where the items are,
     * and what happens when that stops being true.</b>
     */
    protected Set<Integer> returnedSlots() {
        return inputSlots();
    }

    /**
     * How one input slot accepts items. Asked only about slots in {@link #inputSlots()}.
     *
     * <p>Defaults to {@link SlotPolicy#EXCLUSIVE}, which is today's rule and the conservative one:
     * one whole stack, into an empty slot, LEFT-click only. A menu that wants a vanilla-feeling
     * stacking grid says so per slot, so a menu can have both kinds -- an enchant-style single slot
     * beside a grid -- without either rule leaking into the other.
     *
     * <p>{@link #inputSlots()} stays the UNION of every slot holding a player's items, whatever
     * their policies. That is what keeps {@link #returnEverything}, the shift-move, the hotbar move
     * and the offhand move covering all of them: a second parallel set would leave stacking slots
     * out of the return path, and every close would silently eat what rested in them.
     */
    protected SlotPolicy slotPolicy(int slot) {
        return SlotPolicy.EXCLUSIVE;
    }

    /**
     * May a shift-click on this NON-INPUT menu slot be dispatched to {@link #onClick} as a button
     * press?
     *
     * <p>Default false: a display slot swallows shift-clicks, exactly as it always has. This exists
     * for a slot the menu OWNS and hands over itself -- a crafting result -- where shift-click means
     * "do it repeatedly" rather than "move this item".
     *
     * <p><b>DISPATCH ONLY. This must PERFORM NO MOVE.</b> Returning true routes the gesture to
     * {@link #onClick} with {@code itemMoved=false} and nothing else happens. It must never fall
     * through to the router's clear-and-give for an input slot: that would hand the player the
     * DISPLAY item and then whatever {@code onClick} produces on top of it, which is one free item
     * per shift-click. The obvious implementation of this hook is the broken one.
     */
    protected boolean shiftClickDispatches(int slot) {
        return false;
    }

    /**
     * A shift-click from the PLAYER'S half that no input slot could take. Default: {@code false},
     * which leaves the router's answer exactly what it was before this hook existed -- nothing moves.
     *
     * <p>Consulted at ONE place: {@code MenuRouting.shiftMove}'s from-player branch, where both the
     * top-up search and the first-empty search found no input slot. It is never asked while an input
     * slot is a candidate, and never for a shift-click in the menu's own half (that is
     * {@link #shiftClickDispatches}). A menu with no input slots -- the Equipment screen -- therefore
     * reaches it on every shift-in, which is what it is for.
     *
     * <p><b>THE CONTRACT, and each half is a duplication guard:</b>
     * <ul>
     *   <li><b>Clear first.</b> Call {@code setSource} with what is left in the clicked slot -- or
     *       {@code null} -- BEFORE writing the destination. The house rule, for the reason
     *       {@code shiftMove}'s own clear-first comments give: a destination written first and a
     *       source clear that then fails leaves two copies.
     *   <li><b>Return true only if something moved.</b> A refusal returns false and must have called
     *       nothing. The router calls {@code updateInventory()} only on true.
     * </ul>
     *
     * <p>The event is already cancelled and stays so; the menu performs the move itself, as the
     * router does for its own routes. No {@link #onClick} is dispatched: the menu re-renders from
     * inside this method, or schedules it.
     *
     * @param moving    a clone of the clicked stack
     * @param setSource writes the clicked slot in the player's half
     */
    protected boolean shiftInElsewhere(ItemStack moving, java.util.function.Consumer<ItemStack> setSource) {
        return false;
    }

    /**
     * A drag was PERMITTED and will land after {@link #handleDrag} returns. Default: nothing.
     *
     * <p>Exists because a permitted drag changes the menu's contents and dispatches nothing else. A
     * menu that derives anything from its own slots -- a crafting preview, a cost readout -- would
     * otherwise show a stale answer until the next click, and the drag path is rare enough that
     * nobody would notice for a long time.
     *
     * <p><b>The contents have NOT changed yet when this is called.</b> That is the same situation
     * {@code InventoryClickEvent} creates for a permitted place, and it wants the same answer: a
     * one-tick hop, through the {@code Scheduler}, before reading the slots. A subclass that reads
     * the inventory synchronously here sees the grid as it was BEFORE the drag.
     *
     * <p>No slot is passed, deliberately. A drag has many destinations and no single one, which is
     * why it cannot be reported through {@link MenuClick} -- that record's javadoc pins it to one
     * raw slot with {@code itemMoved} meaning a permitted put-in or take-out.
     */
    protected void onDragPermitted() {}

    /**
     * May this item be placed in an input slot? Asked with the item still on the CURSOR, before the
     * place is permitted.
     *
     * <p>Returning false leaves the click cancelled, so the item never moves: "give it back
     * intact" is literally the place that never happened, and there is nothing to hand back.
     * Refusing here rather than accepting-then-ejecting is also why no scheduler hop is needed --
     * the alternative has a window in which the menu holds an item it has decided it does not want.
     *
     * <p>This is asked about the ITEM only. Whether the slot is already occupied is the router's
     * question, not the menu's.
     */
    protected boolean acceptsInput(ItemStack cursor) {
        return true;
    }

    /**
     * May this item be placed in THIS input slot? The router's click-place, cursor swap, shift-click, number key and F all
     * ask this form, with the slot they are about to fill.
     *
     * <p><b>DEFAULTS TO {@link #acceptsInput(ItemStack)}, so every screen that does not override it answers exactly as it
     * did before it existed.</b> Added 2026-12-19 for the anvil's repair (Ben: "The first slot for the item you want
     * repaired, and the middle slot for the repair material"): its middle slot takes a material its left slot refuses, and
     * the one-argument form cannot tell the two apart. A per-slot answer beside {@link #slotPolicy(int)}, which is already
     * per slot.
     *
     * <p><b>The drag path still asks the one-argument form</b> ({@link #handleDrag}), once for the whole drag: a drag reaches
     * acceptance only when every slot it touches is {@code STACKING}, and the one menu that overrides this form
     * ({@code AnvilMenu}) has none, so no drag of its reaches the question. A menu that overrides this AND declares a
     * stacking slot must teach the drag path first.
     */
    protected boolean acceptsInput(int slot, ItemStack cursor) {
        return acceptsInput(cursor);
    }

    /** A click the framework has already made safe. Never called for a click it fully handled. */
    protected abstract void onClick(MenuClick click);

    /**
     * The menu is closing, for ANY reason: Esc, a close button, death, a disconnect, or shutdown.
     * Return whatever the player owns.
     *
     * <p><b>Must be IDEMPOTENT.</b> That requirement is what lets the four abnormal exits be
     * handled independently -- none of them has to agree about which fires, in what order, or
     * whether the close event reaches us at all during a shutdown.
     */
    protected abstract void onClose(InventoryCloseEvent.Reason reason);

    public final void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);      // FIRST. Nothing below can make this not have happened.
        if (departure.underway()) return;   // departing: inert for the hop (navigateTo, step 2)
        MenuClick click = MenuRouting.route(event, this);
        if (click != null) onClick(click);
    }

    /**
     * A drag is refused unless EVERY slot it touches is a stacking input slot.
     *
     * <p><b>This is not the "performed, never permitted" rule being broken, and the difference is
     * worth reading before changing it.</b> The router refuses shift-click, the number key and F as
     * gestures and PERFORMS them instead, on the stated principle that the SERVER must never pick
     * the destination -- it would scan a whole inventory for a shift-click, and swap two ways for a
     * number key. A drag is different in the one way that matters: {@code getRawSlots()}
     * ENUMERATES its destinations, chosen by the player, and hands them over BEFORE we decide. So
     * un-cancelling a drag whose every raw slot we have verified is CONSISTENT with that principle
     * rather than an exception to it. Nothing here is a slot chosen by someone other than us; we
     * simply agree with a list the player already made.
     *
     * <p>Cancelled FIRST and un-cancelled only at the end, the same shape {@link #handleClick} uses,
     * so a {@code return} added later by someone who has not read this is safe. Every refusal
     * below is a bare {@code return} onto an already-cancelled event (the departing-menu refusal
     * was added 2026-11-14 by exactly that route).
     *
     * <p>A drag entirely inside the player's own inventory is left alone, because it is none of our
     * business -- that is the one path that never cancels.
     */
    public final void handleDrag(InventoryDragEvent event) {
        int topSize = event.getView().getTopInventory().getSize();

        boolean touchesMenu = false;
        for (int raw : event.getRawSlots()) {
            if (raw < topSize) {
                touchesMenu = true;
                break;
            }
        }
        if (!touchesMenu) return;

        event.setCancelled(true);      // FIRST. Every refusal below is now just a return.
        if (departure.underway()) return;   // departing: nothing lands during the hop

        for (int raw : event.getRawSlots()) {
            // Spanning both halves. A mixed drag has no safe partial reading, and un-cancelling it
            // would let vanilla spread the stack across whatever the bottom half holds.
            if (raw >= topSize) return;

            // Chrome, filler and the result slot are display items the menu owns.
            if (!inputSlots().contains(raw)) return;

            // Exhaustive switch EXPRESSION, no default arm: a third SlotPolicy constant is a
            // compile error here rather than silently joining the permitted arm.
            boolean stacking = switch (slotPolicy(raw)) {
                case STACKING -> true;
                case EXCLUSIVE -> false;
            };
            if (!stacking) return;
        }

        // Asked ONCE about the dragged item, before anything lands -- the same moment, and the same
        // question, that placeAllowed asks for a click-place.
        if (!acceptsInput(event.getOldCursor())) return;

        event.setCancelled(false);

        // The menu's contents are about to change with nothing else dispatched. Told here rather
        // than left to be noticed, because a stale derived value on the rare drag path is a defect
        // that survives every amount of clicking.
        //
        // REJECTED, so it is not re-proposed: InventoryDragEvent.getNewItems() would let a subclass
        // project the post-drag contents synchronously with no scheduler hop. Cleverer, and wrong --
        // it would be a SECOND way of answering "the contents changed, recompute" beside the
        // one-tick hop a permitted CLICK already uses for the identical reason. Two copies of that
        // rule will drift, and the drifting one will be this path, because it is the one nobody
        // exercises.
        onDragPermitted();
    }

    public final void handleClose(InventoryCloseEvent event) {
        onClose(event.getReason());
    }

    /**
     * Give back everything of the player's this menu is holding: the input slots, and the cursor.
     *
     * <p>IDEMPOTENT, by clearing each slot BEFORE handing its contents over. A second call finds
     * air. Clear-then-give rather than give-then-clear is the ordering that matters: the reverse
     * duplicates the item if the give throws or the close re-enters.
     *
     * <p>Public so shutdown can call it DIRECTLY rather than relying on a close event still being
     * routed while the plugin is disabling.
     *
     * <p><b>ITERATES {@link #returnedSlots()}, NOT {@link #inputSlots()}</b>, which for every menu
     * but the vault are the same set. The CURSOR branch below is deliberately outside that opt-out:
     * an item on the cursor is in flight and belongs to the player whatever the menu thinks about
     * its own cells, so a vault still hands a cursor item back.
     */
    public final void returnEverything() {
        for (int slot : returnedSlots()) {
            ItemStack held = inventory.getItem(slot);
            inventory.setItem(slot, null);
            MenuSafety.give(viewer, held);
        }

        ItemStack cursor = viewer.getItemOnCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            viewer.setItemOnCursor(null);
            MenuSafety.give(viewer, cursor);
        }
    }
}
