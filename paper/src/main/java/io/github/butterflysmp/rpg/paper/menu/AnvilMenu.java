package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.anvil.Affordability;
import io.github.butterflysmp.rpg.core.anvil.AnvilDecision;
import io.github.butterflysmp.rpg.core.anvil.AnvilReconcile;
import io.github.butterflysmp.rpg.core.anvil.AnvilRepair;
import io.github.butterflysmp.rpg.core.anvil.AnvilVerdict;
import io.github.butterflysmp.rpg.core.anvil.RepairSide;
import io.github.butterflysmp.rpg.core.anvil.RepairStack;
import io.github.butterflysmp.rpg.core.anvil.RepairVerdict;
import io.github.butterflysmp.rpg.core.anvil.Side;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.anvil.TransferKey;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.ShieldRegistry;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import io.github.butterflysmp.rpg.core.accessory.AccessoryRefusals;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.ArmorItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.GearScoreItems;
import io.github.butterflysmp.rpg.paper.weapon.ShieldItems;
import io.github.butterflysmp.rpg.paper.weapon.ToolItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponDurability;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;

import static io.github.butterflysmp.rpg.paper.menu.AnvilMenuLayout.BACK_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.AnvilMenuLayout.CLOSE_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.AnvilMenuLayout.CONFIRM_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.AnvilMenuLayout.DONOR_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.AnvilMenuLayout.INFO_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.AnvilMenuLayout.OUTPUT_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.AnvilMenuLayout.TARGET_SLOT;

/**
 * The anvil: sacrifice a higher-scored item of the same type to move its gear score onto a better
 * one.
 *
 * <h2>*** 13b PERFORMS. THE ONE IRREVERSIBLE OPERATION IN THIS FEATURE IS {@link #attemptTransfer}. ***</h2>
 *
 * <b>This javadoc said "IT PERFORMS NOTHING … no confirm button, no XP is spent, and nothing is
 * consumed" through 13a, and 13b falsified every clause.</b> The confirm cell is slot 31, it is
 * armed for three seconds, it spends XP and it destroys the donor.
 *
 * <p><b>The split was the point and it paid.</b> Every layout, refusal and preview row was read
 * while nothing could be lost; this slice adds only what cannot be undone, so its gate is
 * undivided.
 *
 * <h2>*** THE PREVIEW IS A READOUT THAT NEVER BECOMES CARGO -- AND THIS IS THE SLICE THAT COULD HAVE FALSIFIED IT ***</h2>
 *
 * {@link AnvilMenuLayout#OUTPUT_SLOT} holds a copy of what the target WOULD become. 13a promised
 * <i>"13b will not transfer by moving it"</i>, and it does not: {@link #attemptTransfer} mutates the
 * item resting in {@link AnvilMenuLayout#TARGET_SLOT} and clears the donor, and <b>nothing anywhere
 * in this class reads {@code OUTPUT_SLOT}.</b> It is written and never consulted.
 *
 * <p>Three separate things make the copy safe, and all three are needed:
 *
 * <ul>
 *   <li>the slot is <b>not in {@link #inputSlots()}</b>, so the router refuses every place, take,
 *       drag and double-click on it, and {@code Menu.returnEverything} never hands it over;
 *   <li>{@link #shiftClickDispatches} is <b>not overridden</b>, so the base's {@code false} stands
 *       and a shift-click on it is not even dispatched -- unlike {@code CraftingMenu}, which opts
 *       its result slot IN because taking a craft is a real gesture;
 *   <li>{@link #refreshPreview} is the <b>sole writer</b> of the cell.
 * </ul>
 *
 * <h2>*** THE SPEC ASKED FOR AN OUTPUT SLOT WITH A PREVIEW ITEM. THIS IS A PREVIEW PANE. ***</h2>
 *
 * <b>The difference is where the result appears.</b> This screen mutates the target IN PLACE, so a
 * player who confirms finds their upgraded item in slot 20 — <b>the cell they loaded</b> — and not
 * in slot 24, <b>the cell they were watching</b>. The lore names the destination for exactly that
 * reason; it is the half a player needs at the moment they press confirm.
 *
 * <p><b>MAKING 24 TAKEABLE IS A SLICE, NOT A PATCH, AND THE REASONS ARE STRUCTURAL.</b> Recorded
 * here because the spec says otherwise and the next reader will notice the same gap:
 *
 * <ul>
 *   <li><b>{@code returnedSlots()} defaults to {@code inputSlots()}.</b> A takeable result must be
 *       handed back on close, death, disconnect and shutdown <b>without being placeable</b> — so
 *       the two sets stop being equal <b>for the first time in this codebase</b>. Only
 *       {@code NexusVaultMenu} has ever separated them, and it did so in the other direction.
 *   <li><b>The cell becomes two-state: not-cargo before confirm, cargo after.</b> Duplication bugs
 *       live exactly there, and this repo has shipped one already.
 *   <li><b>The transfer stops being an in-place mutation</b> and becomes remove-from-20,
 *       write-to-24, consume, deduct — <b>FOUR writes</b>, where the three-write ordering argument
 *       in {@link #attemptTransfer} was already the first of its kind here, and with a window in
 *       which the result exists in <b>neither</b> slot.
 *   <li><b>Every row of {@code GATE-anvil.md}'s never-cargo section inverts</b> for the post-confirm
 *       state, and R17's six gestures each need a second reading.
 * </ul>
 *
 * <p><b>So it is 13c with its own gate if it is wanted, and a lore line until then.</b> The lore
 * fix costs one string and changes no mechanism; the alternative changes the base class's oldest
 * invariant.
 *
 * <h2>THE REFUSAL IS A BARRIER THAT IS ALL LORE. CLOSE IS A BARRIER WITH NO LORE AT ALL.</h2>
 *
 * <b>This screen carries TWO barriers, and the differentiator is stated because a boot row reads
 * both in one screenshot.</b> {@code MenuIcons.close()} is a barrier whose whole content is its
 * name; a refused preview is a barrier whose name is the instruction and whose lore is the detail.
 * They sit in different cells -- 49 and 24 -- and never in the same one.
 *
 * <p><b>Not {@code MenuIcons.placeholder}.</b> That method's own javadoc: <i>"Reaching for this
 * method is a claim that something is NOT BUILT."</i> A refusal is a WORKING readout that measured
 * a real answer, and the project has already shipped a working readout wearing placeholder clothes
 * once.
 *
 * <h2>SHIFT-CLICK, NUMBER KEYS AND F NEED NOTHING FROM THIS CLASS</h2>
 *
 * It declares {@link #inputSlots()} and nothing else. <b>No new arm in {@code MenuRouting}</b>, and
 * the router still knows nothing about anvils -- which is the reuse test {@code NEXT.md} sets for
 * this screen: <i>"if it needs changes to the base, the base was wrong."</i>
 *
 * <h2>*** REPAIR, 2026-12-19: THE SAME THREE CELLS, THE SAME CONFIRM ***</h2>
 *
 * Ben: <i>"Yes, add repair"</i>; <i>"I want the repair to use the same layout that the anvil has right now, The first
 * slot for the item you want repaired, and the middle slot for the repair material, the right slot as the output"</i>;
 * <i>"Use the confirm button as the anvil does today"</i>. <b>Which job the screen does is told by what the middle slot
 * holds:</b> gear of ours (or nothing) is the transfer above, unchanged; a plain vanilla item that {@code repair.yml}
 * names ({@link #isRepairMaterial}) is a repair. The repair has its own pin ({@link #displayedRepair}), its own repaint
 * ({@link #refreshRepair}) and its own confirm ({@link #attemptRepair}); the transfer's three are untouched.
 *
 * <p><b>THE MIDDLE SLOT NOW HOLDS A STACK, AND IT KEEPS ITS {@code EXCLUSIVE} POLICY ON PURPOSE.</b> {@code EXCLUSIVE} is
 * "one whole stack, into an empty slot only": a stack of ingots goes in whole and comes out whole, by every gesture the
 * router performs (left-click place and pick up, shift-click, the number keys, F), and nothing splits, merges, swaps or
 * drags into it. A {@code STACKING} slot (the crafting grid's) would also have changed what GEAR in that slot does (a
 * cursor swap, right-click places), and the transfer must not move. The double-click collect never draws from an
 * {@code EXCLUSIVE} slot ({@code MenuRouting.collectToCursor}). {@link #acceptsInput(int, ItemStack)} is what lets the
 * middle take a material the left refuses.
 */
public final class AnvilMenu extends Menu {

    private final WeaponRegistry weapons;
    private final ShieldRegistry shields;
    private final ArmorRegistry armor;
    private final ToolRegistry tools;
    private final AdapterContext adapters;

    /** The way back to the hub, or {@code null} when opened from a world block. */
    private final Supplier<Menu> hub;

    /**
     * Ticks left before the confirm button arms. <b>THE MUTABLE DEADLINE.</b>
     *
     * <p><b>A re-arm MOVES this number; it never starts a second task.</b> One {@link RepeatingTask}
     * runs for the menu's whole life and reads this field.
     *
     * <p><b>INITIALISED AT OPEN TIME</b>, so the first placement's three seconds are measured from
     * that placement and never from an undefined value.
     */
    private int remainingTicks = AnvilButton.ARM_TICKS;

    /**
     * *** THE DECISION THE PLAYER IS LOOKING AT. THE RECONCILE PIN. ***
     *
     * <p>Written by {@link #refreshPreview} and read by {@link #attemptTransfer}, so that what a
     * player pays for is what they were looking at. <b>It is a DECISION, not a rendering</b> -- see
     * {@code AnvilDecision}'s warning about comparing formatted text.
     *
     * <p><b>It also serves as the previous-state memory the arming deadline watches</b>, which is
     * why there is no second field: the repaint compares the new decision's actionability against
     * this one's before replacing it.
     */
    private AnvilDecision displayedDecision;

    /**
     * *** THE REPAIR THE PLAYER IS LOOKING AT: THE REPAIR'S RECONCILE PIN. ***
     *
     * <p>Non-null exactly while the middle slot holds a repair material (the screen is doing a repair); written by
     * {@link #refreshRepair}, read by {@link #attemptRepair}. A verdict, never a rendering, as {@link #displayedDecision}
     * is. While it is set, {@link #displayedDecision} is null, so a return to the transfer counts as becoming actionable
     * and re-arms.
     */
    private RepairVerdict displayedRepair;

    /** The last text painted on the button, so an unchanged face is not repainted. */
    private String lastConfirmText = null;

    private TaskHandle armingTask;

    /** Opened from a world block: no way back. */
    public AnvilMenu(Player viewer, WeaponRegistry weapons, ShieldRegistry shields,
                     ArmorRegistry armor, ToolRegistry tools, AdapterContext adapters) {
        this(viewer, weapons, shields, armor, tools, adapters, null);
    }

    /** Opened from the Nexus hub: {@code hub} rebuilds it for the Back button. */
    public AnvilMenu(Player viewer, WeaponRegistry weapons, ShieldRegistry shields,
                     ArmorRegistry armor, ToolRegistry tools, AdapterContext adapters,
                     Supplier<Menu> hub) {
        super(viewer, AnvilMenuLayout.SIZE, MenuIcons.line("Anvil", NamedTextColor.DARK_GRAY));
        this.weapons = weapons;
        this.shields = shields;
        this.armor = armor;
        this.tools = tools;
        this.adapters = adapters;
        this.hub = hub;
        render();
        startArmingTask();
    }

    /**
     * Derived, never stored.
     *
     * <p>A stored origin and a stored breadcrumb can disagree; one field cannot disagree with
     * itself. {@code GrindstoneMenu} and {@code EnchantMenu} carry the same rule, and the
     * CONSTRUCTOR SIGNATURE is what guarantees a block-opened screen has no way back -- there is no
     * constructor that takes a supplier on that path.
     */
    private boolean openedFromNexus() {
        return hub != null;
    }

    // ------------------------------------------------------------------ the two inputs

    @Override
    protected Set<Integer> inputSlots() {
        return AnvilMenuLayout.INPUT_SLOTS;
    }

    /**
     * Only scoreable-looking gear may enter either slot.
     *
     * <p><b>It speaks</b>, because it is asked once for the item on the player's cursor -- unlike a
     * tray walk, which would produce one chat line per cell per repaint.
     *
     * <p><b>It admits TOOLS, and that is deliberate.</b> The filter here is "is this ours at all",
     * not "can this transfer": a tool refused at the door would leave the player guessing whether
     * the item was wrong or the pair was, where letting it in produces a named refusal on the
     * preview cell that says exactly what is wrong. Same call {@code GrindstoneMenu} makes for an
     * unenchanted weapon, and the reason is the same: <b>the readout already distinguishes the two,
     * so the door does not have to.</b>
     */
    @Override
    protected boolean acceptsInput(ItemStack cursor) {
        if (cursor == null || cursor.getType().isAir()) return false;

        // Ruling A4, EXPLICIT and FIRST: the check below would refuse an accessory too, as "not one of
        // your weapons...", which is false -- it IS one of ours. Say the true reason.
        if (AccessoryItems.isAccessory(cursor, adapters.keys())) {
            say(AccessoryRefusals.ANVIL);
            return false;
        }

        if (resolve(cursor) == null) {
            say("That is not one of your weapons, shields, armor or tools.");
            return false;
        }
        if (cursor.getAmount() != 1) {
            say("One item at a time.");
            return false;
        }
        return true;
    }

    /**
     * THE REPAIR'S ONE DOOR: a repair material may go in the MIDDLE slot, as a stack, and nowhere else (Ben, 2026-12-19:
     * "the middle slot for the repair material"). Everything that is not a material is asked of
     * {@link #acceptsInput(ItemStack)} above, unchanged, so gear still enters either slot one item at a time and a
     * non-material still hears the same refusal.
     *
     * <p>A material and our gear cannot both answer here: {@link #isRepairMaterial} refuses any stack carrying a key of
     * ours, and {@link #resolve} admits only stacks carrying one.
     */
    @Override
    protected boolean acceptsInput(int slot, ItemStack cursor) {
        if (isRepairMaterial(cursor)) {
            if (slot == DONOR_SLOT) return true;
            say("Repair materials go in the middle slot.");   // SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN
            return false;
        }
        return acceptsInput(cursor);
    }

    @Override
    protected void onClick(MenuClick click) {
        if (click.slot() == CLOSE_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (click.slot() == BACK_SLOT && openedFromNexus()) {
            // navigateTo, Menu.open's rule since 2026-11-14: both items come back in this click, the
            // hub opens next tick, and its implicit close runs onClose (the arming task stops there).
            navigateTo(adapters.scheduler(), hub);
            return;
        }
        if (click.slot() == CONFIRM_SLOT) {
            // WHICH JOB THE PLAYER WAS LOOKING AT: a repair while its pin is set, else the transfer, exactly as before.
            if (displayedRepair != null) {
                attemptRepair();
            } else {
                attemptTransfer();
            }
            return;
        }
        if (click.itemMoved()) {
            // THE PAIR CHANGED, SO THE DELAY RE-ARMS. Placement AND removal, with no "removals are
            // safe" exception -- the grindstone considered and refused that exception, and an
            // exception is a boundary this project keeps paying for.
            //
            // rearm() runs SYNCHRONOUSLY and only the repaint is deferred, and the split matters:
            // rearm touches an int and needs no knowledge of the new contents, while a handler
            // reading the slots now would see them as they were, because InventoryClickEvent fires
            // BEFORE the move applies. Moving rearm() into the deferred lambda would let a click in
            // that tick act on a stale deadline.
            rearm();
            adapters.scheduler().onEntityLater(viewer, this::refreshPreview, 1);
        }
    }

    @Override
    protected void onDragPermitted() {
        rearm();
        adapters.scheduler().onEntityLater(viewer, this::refreshPreview, 1);
    }

    /**
     * Hand both items back, and stop the clock.
     *
     * <p><b>This javadoc said "There is no task to cancel and no state to flush -- this screen has
     * no clock, no arming delay and no wallet." 13b falsified every clause of it.</b>
     *
     * <p>{@code returnedSlots()} is still left at its default of {@link #inputSlots()}, which is the
     * two input cells and NOT the preview -- that half survives, and it is what makes a close
     * mid-arm return both items and consume nothing.
     *
     * <p>Idempotent, as {@code Menu.onClose}'s contract requires: {@code TaskHandle.cancel()} is
     * safe after the task has already stopped, and {@code returnEverything} clears each slot before
     * handing it over. Esc, the Close button, death, disconnect and shutdown all arrive here
     * independently.
     */
    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        if (armingTask != null) armingTask.cancel();
        returnEverything();
    }

    // ------------------------------------------------------------------ painting

    /**
     * Painted ONCE, from the constructor.
     *
     * <p><b>It never writes {@link AnvilMenuLayout#TARGET_SLOT}, {@link AnvilMenuLayout#DONOR_SLOT}
     * or {@link AnvilMenuLayout#OUTPUT_SLOT}</b>, and the filler loop cannot reach them because
     * {@link AnvilMenuLayout#FILLER_SLOTS} is built by subtracting all three. Painting filler over
     * an input cell would destroy a player's gear, not hide a button.
     *
     * <p><b>No filler is written to 48 on the block path.</b> The bar owns that cell there, and a
     * pane overwritten a tick later is worse than one never drawn.
     */
    private void render() {
        for (int slot : AnvilMenuLayout.FILLER_SLOTS) {
            getInventory().setItem(slot, MenuIcons.filler());
        }
        getInventory().setItem(CLOSE_SLOT, MenuIcons.close());
        if (openedFromNexus()) {
            getInventory().setItem(BACK_SLOT, MenuIcons.back(Material.ARROW, "the Nexus"));
        }
        getInventory().setItem(INFO_SLOT, MenuIcons.icon(Material.ANVIL,
                MenuIcons.name("Anvil"),
                List.of(MenuIcons.line("Move a gear score onto a better item.",
                                NamedTextColor.GRAY),
                        MenuIcons.line("Same kind only, and the sacrifice must score higher.",
                                NamedTextColor.GRAY),
                        // REPAIR (2026-12-19): SEAT PLACEHOLDERS, OPEN FOR BEN.
                        MenuIcons.line("Or repair: the worn item on the left,", NamedTextColor.GRAY),
                        MenuIcons.line("its material in the middle. No XP.", NamedTextColor.GRAY),
                        MenuIcons.blank(),
                        MenuIcons.line("Preview only -- nothing is spent or consumed yet.",
                                NamedTextColor.DARK_GRAY))));
        refreshPreview();
    }

    /**
     * *** THIS METHOD TOUCHES {@link AnvilMenuLayout#OUTPUT_SLOT} AND THE BAR CELLS, AND NOTHING
     * ELSE. ***
     *
     * <p><b>DO NOT CALL {@link #render()} FROM HERE.</b> A full re-render would paint filler over
     * the two input cells and destroy the player's gear -- {@code GrindstoneMenu.refreshConfirm}
     * records the same rule against a twenty-one cell tray, and the failure is unrecoverable rather
     * than cosmetic. Both writes below go to <b>named constant sets</b>, never to a loop over a
     * range, because a range is what someone later widens.
     *
     * <p><b>This javadoc said "this repaint is not on a clock … There is nothing here that repeats."
     * 13b falsified it</b> -- a {@link RepeatingTask} now drives it twice a second, so the
     * unchanged-face early return below is no longer optional.
     *
     * <h2>*** IT ALSO RE-ARMS, AND ONLY IN ONE DIRECTION ***</h2>
     *
     * <b>The deadline resets whenever the decision transitions INTO an actionable state, and never
     * on a transition OUT of one.</b> Ben's ruling, closing a path the arm did not otherwise watch:
     * a player looking at a RED cannot-afford button kills a mob, the wallet crosses the cost, and
     * without this the face would become <b>LIME with no countdown</b> -- a click already in flight
     * landing straight on an irreversible action.
     *
     * <p><b>The one-directional part is load-bearing.</b> If a decision getting WORSE also re-armed,
     * then "the wallet drops while the face is LIME" would be caught by the re-arm as well as by
     * re-evaluation, and the two guards would be entangled. <b>A decision that becomes refused needs
     * no arm; it is already refused.</b>
     */
    private void refreshPreview() {
        ItemStack target = getInventory().getItem(TARGET_SLOT);
        ItemStack donor = getInventory().getItem(DONOR_SLOT);

        // A REPAIR MATERIAL IN THE MIDDLE IS A REPAIR; anything else is the transfer, below, unchanged.
        if (isRepairMaterial(donor)) {
            refreshRepair(target, donor);
            return;
        }
        if (displayedRepair != null) {
            // LEAVING A REPAIR: drop its pin, and force the next face to paint (the two jobs share the button's text).
            displayedRepair = null;
            lastConfirmText = null;
        }

        AnvilDecision current = decide(target, donor);

        // INTO actionable only. See the javadoc: the other direction must NOT reset, or axis 1 and
        // axis 3 stop being separable.
        if (current.actionable() && (displayedDecision == null || !displayedDecision.actionable())) {
            rearm();
        }
        displayedDecision = current;

        AnvilButton.Face face = AnvilButton.faceFor(current, remainingTicks);
        if (face.text().equals(lastConfirmText)) return;
        lastConfirmText = face.text();

        getInventory().setItem(OUTPUT_SLOT, previewIcon(current, face.state(), target));
        getInventory().setItem(CONFIRM_SLOT, confirmIcon(face));
        paintStatus(face.state());
    }

    /**
     * *** THE ONE PRODUCER, AND IT IS CALLED FROM EXACTLY TWO PLACES. ***
     *
     * <p>{@link #refreshPreview} renders what it returns; {@link #attemptTransfer} recomputes with
     * it and reconciles. <b>If the rendered value were built by one path and the recomputed value by
     * another, a mismatch would stop meaning "something changed" and start meaning "the two paths
     * disagree"</b> -- a different fact wearing the same face.
     *
     * <p>The wallet is read here, in POINTS, from the two numbers on the player's screen.
     * {@code Player.getTotalExperience()} is never the input: it does not track spends and drifts
     * from what the client displays.
     */
    private AnvilDecision decide(ItemStack target, ItemStack donor) {
        return AnvilDecision.of(sideOf(target), sideOf(donor),
                XpCurve.totalPoints(viewer.getLevel(), viewer.getExp()));
    }

    // ------------------------------------------------------------------ the arming delay

    private void startArmingTask() {
        EntityTaskTarget target = new EntityTaskTarget(viewer, adapters.scheduler(), adapters.log());
        armingTask = RepeatingTask.start(target, AnvilButton.PERIOD_TICKS, "anvil-arming", () -> {
            if (remainingTicks > 0) {
                remainingTicks = Math.max(0, remainingTicks - AnvilButton.PERIOD_TICKS);
            }
            refreshPreview();
            return true;               // runs for the menu's whole life; onClose cancels it
        }, () -> { });
    }

    /** Move the deadline. Never starts a second task -- see {@link #remainingTicks}. */
    private void rearm() {
        remainingTicks = AnvilButton.ARM_TICKS;
    }

    // ------------------------------------------------------------------ the transfer

    /**
     * *** THE ONLY IRREVERSIBLE OPERATION IN THIS FEATURE. ***
     *
     * <h2>THE GATE IS SPLIT, AND EACH HALF READS THE SOURCE THAT MAKES IT TRUE</h2>
     *
     * <pre>
     *   armed                 the LIVE deadline. remainingTicks is state, never a rendering.
     *   displayed actionable  the DISPLAYED decision. What the player was LOOKING AT.
     * </pre>
     *
     * <p><b>THIS IS A DEVIATION FROM {@code GrindstoneMenu}, AND IT IS DELIBERATE.</b> That screen
     * does {@code Face face = currentFace(); if (!acts(face)) return;} -- it gates on the
     * <b>recomputed</b> face. Copied literally here, a wallet that dropped since the last repaint
     * would recompute to {@code CANNOT_AFFORD}, {@code acts()} would be false, and the click would
     * be <b>silent</b> -- which is exactly the case Ben ruled must SPEAK. The player did nothing
     * wrong; the screen misled them, and they are owed a sentence.
     *
     * <p>So the silence gate asks what the player could SEE, and the reconcile below asks what is
     * actually true. <b>A non-actionable displayed face is a silent no-op</b> -- the button has
     * already said why, and twenty clicks on it produce twenty nothings rather than twenty chat
     * lines.
     *
     * <h2>THE WINDOW THE RECONCILE ACTUALLY COVERS IS SMALL, AND THAT IS NOT A WEAKNESS</h2>
     *
     * The repaint runs every {@link AnvilButton#PERIOD_TICKS} ticks and re-decides, so a wallet
     * change turns the face RED within half a second and every click after that is silent.
     * <b>The reconcile therefore covers exactly the window in which the screen is lying</b> -- up to
     * ten ticks -- which is the only window in which it could. Its unit rows are the primary
     * witness; the boot row is best-effort by construction.
     *
     * <h2>THREE WRITES, ADJACENT, WITH NOTHING FALLIBLE BETWEEN THEM</h2>
     *
     * <pre>
     *   1  stamp the target    the score it was shown as gaining
     *   2  consume the donor
     *   3  deduct the wallet   LAST
     * </pre>
     *
     * <p><b>THE ORDERING IS {@code EnchantMenu}'S, AND THE FILE NEXT DOOR ARGUES THE OPPOSITE.</b>
     * {@code GrindstoneMenu.attemptStrip} is <i>grant-then-strip</i> because it REFUNDS, and its
     * javadoc exists to stop the next reader copying it. <b>The anvil CHARGES</b>, so it takes the
     * charge-last side; copying the grindstone literally would give <i>charge-then-consume</i>,
     * which fails AGAINST the player and invisibly.
     *
     * <p><b>THE THREE RESIDUALS, STATED BECAUSE THERE IS NO PRECEDENT FOR THREE WRITES:</b>
     *
     * <pre>
     *   throw after 1, before 2   target upgraded, donor still there, nothing paid
     *                             -> TOWARDS the player, VISIBLE on both items
     *   throw after 2, before 3   target upgraded, donor gone, nothing paid
     *                             -> TOWARDS the player, VISIBLE on the target
     *   (rejected) deduct first   paid, nothing changed -> AGAINST, visible NOWHERE
     *   (rejected) consume first  donor destroyed, nothing upgraded -> AGAINST, no trace at all
     * </pre>
     *
     * <p><b>No rollback</b>, for the reason both existing spenders record: a compensating write on
     * an error path no test can reach is worse than the residual, and it double-refunds if the throw
     * lands after the wallet was already restored.
     *
     * <p><b>*** AND THE ORDERING ARGUMENT IS ONLY VALID BECAUSE NOTHING HOPS A SCHEDULER BETWEEN THE
     * THREE. ***</b> {@code CraftingMenu.craftFromSuggestion} states it: <i>"Crafting first is
     * correct only because nothing hops a scheduler in between … so nothing can move underneath
     * them."</i> One synchronous click handler, or the argument evaporates.
     */
    private void attemptTransfer() {
        // THE LIVE DEADLINE. Not a rendering -- a click during the lockout is a silent no-op.
        if (remainingTicks > 0) return;
        // WHAT THE PLAYER WAS LOOKING AT. A non-actionable face has already said why.
        if (displayedDecision == null || !displayedDecision.actionable()) return;

        ItemStack target = getInventory().getItem(TARGET_SLOT);
        ItemStack donor = getInventory().getItem(DONOR_SLOT);
        AnvilDecision current = decide(target, donor);

        // *** RE-EVALUATED AT THE MOMENT OF THE CLICK, AND COMPARED AS A DECISION. ***
        // Never as text: two different decisions format identically -- see AnvilDecision.
        AnvilReconcile reconcile = AnvilReconcile.of(displayedDecision, current);
        Optional<String> complaint = reconcile.sentence();
        if (complaint.isPresent()) {
            say(complaint.get());
            rearm();
            refreshPreview();
            return;
        }

        // DEFENCE IN DEPTH, and NOT a duplicate of acceptsInput's identical-looking check. THIS is
        // the operation that mutates and destroys: an amount above one would stamp a whole stack
        // and consume a whole stack. The operation that can destroy guards itself instead of
        // trusting the insert seam to have held.
        if (target == null || target.getAmount() != 1 || donor == null || donor.getAmount() != 1) {
            say("One item at a time.");
            return;
        }
        GearDefinition definition = resolve(target);
        if (definition == null) {
            // REFUSE rather than half-edit. Writing a score we cannot re-render leaves an item
            // whose PDC and whose lore disagree, which is worse than nothing.
            say("That is not one of your weapons, shields, armor or tools.");
            return;
        }
        AnvilVerdict.Ready ready = (AnvilVerdict.Ready) current.verdict();

        // ---- the three writes, adjacent, nothing fallible between them --------------------------

        // 1. THE TARGET, MUTATED IN PLACE. Not remint: that returns a FRESH stack whose reference
        //    must be swapped in, and refreshLore is the compiler-policed door slice 12c added for
        //    exactly this -- a per-item value that is RENDERED has to be re-rendered wherever it is
        //    WRITTEN. The same two lines previewIcon already runs, on the real stack this time.
        target.editMeta(meta -> {
            GearScoreItems.write(meta, ready.newScore(), adapters.keys());
            GearItems.refreshLore(meta, definition, adapters);
        });
        // 2. THE DONOR. *** THE FIRST DELIBERATE DELETION OF A PLAYER'S ITEM IN THIS PACKAGE. ***
        //    MenuSafety has no discarding branch on purpose -- "there is no path through here that
        //    ends with the item gone" -- so there is no door to route this through, and that is
        //    stated rather than left for the next reader to go looking for one.
        //    Clearing the whole slot, not decrementing: the amount is one by two independent
        //    checks, and a clear is idempotent where a decrement re-read is not.
        getInventory().setItem(DONOR_SLOT, null);
        // 3. THE WALLET, LAST. Points in, points out. NOT giveExp(-n), which walks the levels down
        //    through float accumulation inside NMS and bumps the EXPERIENCE scoreboard criterion;
        //    NOT setLevel(getLevel() - levels), which discards the part-full bar. setLevel/setExp
        //    are only how the computed total is written back, through XpCurve's exact inverse of
        //    the read.
        int wallet = XpCurve.totalPoints(viewer.getLevel(), viewer.getExp());
        // max(0, ..) cannot fire -- the affordability check passed and nothing between here and it
        // yields this thread -- and is kept rather than argued away.
        int remaining = Math.max(0, wallet - ready.xpPoints());
        viewer.setLevel(XpCurve.levelFor(remaining));
        viewer.setExp(XpCurve.progressFor(remaining));

        // ---- and the screen catches up ----------------------------------------------------------

        // THE DONOR SLOT IS NOW EMPTY, so the next decision is SlotEmpty and the bar goes GRAY.
        // *** THAT SELF-LIMITS A DOUBLE-APPLY AND IT IS INTENDED, NOT INCIDENTAL. *** A second
        // confirm finds a non-actionable face and is a silent no-op, so the guard costs nothing and
        // needs no flag.
        rearm();
        refreshPreview();
        viewer.updateInventory();

        say("Raised to " + ready.newScore() + " for " + ready.xpPoints() + " XP.");
    }

    /**
     * The confirm button.
     *
     * <p><b>The name is the face's own text</b>, so the button and the bar are two renderings of one
     * state and cannot disagree about which state they are showing.
     *
     * <p>The lore says what the click does and that it cannot be undone. <b>It names no number</b> --
     * the numbers are in the name, which changes with them, and a figure repeated in two places is
     * a figure that can drift.
     */
    private ItemStack confirmIcon(AnvilButton.Face face) {
        return MenuIcons.icon(AnvilFace.dyeFor(face.state()),
                MenuIcons.line(face.text(), AnvilFace.nameColorFor(face.state())),
                List.of(MenuIcons.line("Moves the sacrifice's score onto the item on the left.",
                                NamedTextColor.GRAY),
                        MenuIcons.line("The sacrifice is consumed.", NamedTextColor.GRAY),
                        MenuIcons.blank(),
                        MenuIcons.line("This cannot be undone.", NamedTextColor.DARK_GRAY)));
    }

    /**
     * Repaint the bar in this state's colour.
     *
     * <p>Iterates {@link AnvilMenuLayout#statusSlots}, which is the bottom row MINUS Close and,
     * from the hub, Back. <b>There is no skip here to forget</b>: the set cannot contain 49, nor 48
     * on the path where a button is drawn there, so this loop has no way to paint over either
     * however often it runs.
     *
     * <p>{@code .clone()} per cell: one {@code ItemStack} written to eight slots would alias.
     */
    private void paintStatus(AnvilFace.State state) {
        ItemStack pane = MenuIcons.pane(AnvilFace.paneFor(state));
        for (int slot : AnvilMenuLayout.statusSlots(openedFromNexus())) {
            getInventory().setItem(slot, pane.clone());
        }
    }

    /**
     * What the preview cell shows.
     *
     * <p><b>READY renders the TARGET as it would become</b>: a copy carrying the donor's score, with
     * its lore rebuilt through {@code GearItems.refreshLore} -- the compiler-policed door slice 12c
     * added, so a fifth gear kind stops the build rather than showing stale lore. <b>The lore is not
     * hand-built</b>; the cost and the warning are appended after the door has run, because they
     * describe the OPERATION rather than the item.
     *
     * <p><b>Everything else renders a BARRIER whose display name is the verdict's own sentence.</b>
     * The sentence lives in {@code core} -- {@code VaultPageGate.refusal}'s precedent -- because
     * this class cannot be constructed without a server and a string written here has no unit test
     * that can read it.
     */
    private ItemStack previewIcon(AnvilDecision decision, AnvilFace.State state, ItemStack target) {
        // THE UNAFFORDABLE FACE IS ITS OWN, and it is a REFUSAL rather than a preview: the pair is
        // legal, so rendering the upgraded item would show a result the player cannot buy and the
        // barrier is what says the problem is the wallet.
        if (decision.affordability() instanceof Affordability.CannotAfford shortfall) {
            return MenuIcons.icon(Material.BARRIER,
                    MenuIcons.line(shortfall.sentence(), AnvilFace.nameColorFor(state)),
                    List.of(MenuIcons.line("Earn the XP and come back -- nothing is spent yet.",
                            NamedTextColor.DARK_GRAY)));
        }
        if (!(decision.verdict() instanceof AnvilVerdict.Ready ready)) {
            return MenuIcons.icon(Material.BARRIER,
                    MenuIcons.line(decision.verdict().sentence(), AnvilFace.nameColorFor(state)),
                    List.of(MenuIcons.line("Nothing is spent until you confirm.",
                            NamedTextColor.DARK_GRAY)));
        }

        GearDefinition definition = resolve(target);
        ItemStack preview = target.clone();
        preview.editMeta(meta -> {
            GearScoreItems.write(meta, ready.newScore(), adapters.keys());
            GearItems.refreshLore(meta, definition, adapters);

            List<Component> lore = new ArrayList<>(
                    meta.lore() == null ? List.of() : meta.lore());
            lore.add(MenuIcons.blank());
            lore.add(MenuIcons.line(ready.sentence(), AnvilFace.nameColorFor(state)));
            lore.add(MenuIcons.line("Costs " + ready.xpPoints() + " XP.", NamedTextColor.GRAY));
            lore.add(MenuIcons.blank());
            // *** THE DESTINATION, AND IT IS NOT DECORATION. ***
            //
            // Ben's spec asked for "an output slot with a preview item", and what this screen
            // actually does is mutate the TARGET in place: the result appears in the slot the
            // player LOADED, not the one they were WATCHING. Saying "you cannot take this" names
            // what the cell is NOT and leaves where the upgrade goes unstated, which is the half a
            // player needs at the moment they press confirm.
            //
            // THE LORE IS THE FIX, NOT THE MECHANISM. Making 24 takeable is a slice, not a patch --
            // see the class javadoc and GATE-anvil.md's never-cargo section.
            lore.add(MenuIcons.line("Preview only -- you cannot take this.",
                    NamedTextColor.DARK_GRAY));
            lore.add(MenuIcons.line("Confirm upgrades the item on the LEFT.",
                    NamedTextColor.DARK_GRAY));
            meta.lore(lore);
        });
        return preview;
    }

    // ------------------------------------------------------------------ the repair (2026-12-19)

    /**
     * The repair's repaint: {@link #refreshPreview}'s twin, and like it, it touches {@link AnvilMenuLayout#OUTPUT_SLOT},
     * the confirm cell and the bar cells, and nothing else.
     *
     * <p><b>The same one-directional re-arm</b>: the deadline restarts when the repair BECOMES actionable (from a refusal,
     * or from the transfer, whose pin it clears), never when it stops being so. A repair verdict carries no wallet, so in
     * practice the transition comes from a slot change, which {@link #onClick} has already re-armed; it is kept for the
     * same reason the transfer keeps it, a second guard that shares no premise with the first.
     */
    private void refreshRepair(ItemStack target, ItemStack material) {
        RepairVerdict current = decideRepair(target, material);

        if (displayedRepair == null) {
            // ENTERING A REPAIR: drop the transfer's pin, and force the next face to paint.
            displayedDecision = null;
            lastConfirmText = null;
        }
        if (AnvilRepair.actionable(current) && !AnvilRepair.actionable(displayedRepair)) {
            rearm();
        }
        displayedRepair = current;

        AnvilButton.Face face = AnvilButton.repairFaceFor(current, remainingTicks);
        if (face.text().equals(lastConfirmText)) return;
        lastConfirmText = face.text();

        getInventory().setItem(OUTPUT_SLOT, repairPreviewIcon(current, face.state(), target));
        getInventory().setItem(CONFIRM_SLOT, repairConfirmIcon(face));
        paintStatus(face.state());
    }

    /**
     * *** THE REPAIR'S ONE PRODUCER, CALLED FROM EXACTLY TWO PLACES: {@link #refreshRepair} RENDERS IT, AND
     * {@link #attemptRepair} RECOMPUTES WITH IT. ***
     */
    private RepairVerdict decideRepair(ItemStack target, ItemStack material) {
        return AnvilRepair.evaluate(repairSideOf(target), repairStackOf(material));
    }

    /**
     * The left slot, for a repair. Durability is a pure item question, as {@code /rpg repair} treats it: the stack's own
     * maximum ({@link WeaponDurability#maxOf}) and damage, and repair.yml's answer for its base material. No definition is
     * needed, because a repair writes only the damage. The damage is read through {@link Durability#clamp}, so a stack
     * carrying an out-of-range value (none should) is read as the nearest legal one rather than throwing in a repaint.
     */
    private RepairSide repairSideOf(ItemStack item) {
        if (item == null || item.getType().isAir()) return RepairSide.EMPTY;
        OptionalInt max = WeaponDurability.maxOf(item);
        if (max.isEmpty()) return RepairSide.NOT_DURABLE;
        int maximum = max.getAsInt();
        return new RepairSide.Durable(maximum, Durability.clamp(WeaponDurability.damageOf(item), maximum),
                adapters.repairs().materialsFor(itemIdOf(item)));
    }

    private static RepairStack repairStackOf(ItemStack material) {
        if (material == null || material.getType().isAir() || material.getAmount() <= 0) return RepairStack.EMPTY;
        return new RepairStack.Held(itemIdOf(material), material.getAmount());
    }

    /**
     * Is this stack a repair material: a PLAIN vanilla item (no key of ours at all, so never gear, an accessory, a fragment
     * or anything else we mint) that some row of {@code repair.yml} names? Whether it repairs the item on the left is the
     * decision's question, not this one's.
     */
    private boolean isRepairMaterial(ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) return false;
        if (carriesAnyKeyOfOurs(item)) return false;
        return adapters.repairs().isMaterial(itemIdOf(item));
    }

    /** Does this stack carry ANY persistent key in our namespace? */
    private boolean carriesAnyKeyOfOurs(ItemStack item) {
        if (!item.hasItemMeta()) return false;
        String ours = adapters.keys().weaponId.getNamespace();
        for (var key : item.getItemMeta().getPersistentDataContainer().getKeys()) {
            if (key.getNamespace().equals(ours)) return true;
        }
        return false;
    }

    /** The stack's item id as content writes it: {@code IRON_INGOT} is {@code iron_ingot}. */
    private static String itemIdOf(ItemStack item) {
        return item.getType().name().toLowerCase(Locale.ROOT);
    }

    /**
     * *** THE REPAIR'S CONFIRM. ***
     *
     * <p>The transfer's gate, split the same way: the LIVE deadline, then what the player was LOOKING AT; then the
     * decision is made again from the slots as they are at the click and compared with what was shown
     * ({@link AnvilRepair#reconcile}). If they differ, nothing is taken and the player is told.
     *
     * <h2>TWO WRITES, ADJACENT, WITH NOTHING FALLIBLE BETWEEN THEM, AND NO XP</h2>
     *
     * <pre>
     *   1  the item's damage, lowered IN PLACE     what the player was shown it would become
     *   2  the stack, less exactly the count used  LAST
     * </pre>
     *
     * <p><b>The item first, for the transfer's reason</b> (stamp, then consume): a throw between the two leaves the item
     * repaired and the materials still in the slot, TOWARDS the player and visible on the item's bar. The other order
     * would leave the materials gone and the item unrepaired, AGAINST the player and with no trace. No rollback, as in
     * the transfer, and nothing hops a scheduler between the two.
     *
     * <p><b>In place, through {@link WeaponDurability#set}</b>, the one writer of a stack's damage: the item keeps its
     * enchants, its score, its name and everything else, and is not re-minted. Its lore carries no durability (READ:
     * nothing in the lore builders reads the damage), and the broken gates read the damage live, so the write is all there
     * is; {@code updateInventory} moves the client's bar now, as {@code /rpg repair} does after its own write.
     *
     * <p>What is left of the stack stays in the slot and comes back through {@link #returnEverything} on close, like any
     * input.
     */
    private void attemptRepair() {
        // THE LIVE DEADLINE. A click during the lockout is a silent no-op.
        if (remainingTicks > 0) return;
        // WHAT THE PLAYER WAS LOOKING AT. A refused face has already said why.
        if (!AnvilRepair.actionable(displayedRepair)) return;

        ItemStack target = getInventory().getItem(TARGET_SLOT);
        ItemStack material = getInventory().getItem(DONOR_SLOT);
        RepairVerdict current = isRepairMaterial(material) ? decideRepair(target, material) : null;

        // *** RE-EVALUATED AT THE MOMENT OF THE CLICK, AND COMPARED AS A VERDICT. ***
        Optional<String> complaint = AnvilRepair.reconcile(displayedRepair, current);
        if (complaint.isPresent()) {
            say(complaint.get());
            rearm();
            refreshPreview();
            return;
        }
        // DEFENCE IN DEPTH, as the transfer's: the write lowers ONE item's damage.
        if (target == null || target.getAmount() != 1) {
            say("One item at a time.");
            return;
        }
        RepairVerdict.Ready ready = (RepairVerdict.Ready) current;

        // ---- the two writes, adjacent, nothing fallible between them ----------------------------

        // 1. THE ITEM, IN PLACE: the exact damage the player was shown, then written back to its own cell.
        WeaponDurability.set(target, ready.damageAfter());
        getInventory().setItem(TARGET_SLOT, target);
        // 2. THE STACK, LESS EXACTLY WHAT WAS USED. A copy with the new count, never a decrement of a live view; the slot
        //    is cleared when nothing is left. used <= the count: the reconcile above proved the stack is the one shown.
        int left = material.getAmount() - ready.used();
        if (left <= 0) {
            getInventory().setItem(DONOR_SLOT, null);
        } else {
            ItemStack rest = material.clone();
            rest.setAmount(left);
            getInventory().setItem(DONOR_SLOT, rest);
        }

        // ---- and the screen catches up ----------------------------------------------------------

        // A full repair reads NothingToRepair next, and a spent stack sends the screen back to the transfer: either way
        // the face is no longer actionable, so a second click is a silent no-op.
        rearm();
        refreshPreview();
        viewer.updateInventory();

        // SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN.
        say("Repaired to " + (ready.maximum() - ready.damageAfter()) + "/" + ready.maximum() + ", using "
                + ready.used() + " x " + ready.material().replace('_', ' ') + ".");
    }

    /** The confirm button for a repair. The name is the face's text; the lore says what a click does. */
    private ItemStack repairConfirmIcon(AnvilButton.Face face) {
        // SEAT PLACEHOLDERS 2026-12-19, OPEN FOR BEN.
        return MenuIcons.icon(AnvilFace.dyeFor(face.state()),
                MenuIcons.line(face.text(), AnvilFace.nameColorFor(face.state())),
                List.of(MenuIcons.line("Repairs the item on the left.", NamedTextColor.GRAY),
                        MenuIcons.line("The materials it uses are consumed. No XP.", NamedTextColor.GRAY),
                        MenuIcons.blank(),
                        MenuIcons.line("This cannot be undone.", NamedTextColor.DARK_GRAY)));
    }

    /**
     * The preview cell for a repair: READY renders the item as it would become (a copy, its damage lowered); a refusal
     * renders a barrier whose name is the verdict's sentence. Never takeable: the cell is not an input, as for the
     * transfer.
     */
    private ItemStack repairPreviewIcon(RepairVerdict verdict, AnvilFace.State state, ItemStack target) {
        // SEAT PLACEHOLDERS 2026-12-19, OPEN FOR BEN: every line below.
        if (!(verdict instanceof RepairVerdict.Ready ready)) {
            List<Component> lore = new ArrayList<>();
            if (verdict instanceof RepairVerdict.WrongMaterial wrong) {
                for (String line : wrap(wrong.remedy(), 40)) lore.add(MenuIcons.line(line, NamedTextColor.GRAY));
            }
            lore.add(MenuIcons.line("Nothing is used until you confirm.", NamedTextColor.DARK_GRAY));
            return MenuIcons.icon(Material.BARRIER,
                    MenuIcons.line(verdict.sentence(), AnvilFace.nameColorFor(state)), lore);
        }
        ItemStack preview = target.clone();
        WeaponDurability.set(preview, ready.damageAfter());
        preview.editMeta(meta -> {
            List<Component> lore = new ArrayList<>(meta.lore() == null ? List.of() : meta.lore());
            lore.add(MenuIcons.blank());
            lore.add(MenuIcons.line(ready.sentence(), AnvilFace.nameColorFor(state)));
            lore.add(MenuIcons.line("No XP is spent.", NamedTextColor.GRAY));
            lore.add(MenuIcons.blank());
            lore.add(MenuIcons.line("Preview only -- you cannot take this.", NamedTextColor.DARK_GRAY));
            lore.add(MenuIcons.line("Confirm repairs the item on the LEFT.", NamedTextColor.DARK_GRAY));
            meta.lore(lore);
        });
        return preview;
    }

    /** Split a sentence into lines of at most {@code width} characters, at spaces: a lore line does not wrap. */
    static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    // ------------------------------------------------------------------ gathering

    /**
     * One inventory slot, as {@code core} needs to see it.
     *
     * <h2>THIS IS THE WHOLE OF PAPER'S JOB IN THIS FEATURE</h2>
     *
     * <b>No {@code ItemStack} crosses the seam</b>, and no rule is decided here: this maps a slot to
     * one of {@code Side}'s three named states and hands it over. "The slot has nothing in it" is an
     * inventory fact -- paper's to observe -- and which refusal that produces is core's to name.
     *
     * <h2>*** IT ASKS THE COMPOSED DOOR, AND ASKING ONLY THE KIND-LEVEL RULE IS THE DEFECT ***</h2>
     *
     * {@code GearScore.carriesScore} composes TWO independent refusals: {@code scoreable(kind)} is
     * the kind-level rule (a pickaxe is not gear, whatever its content file says), and
     * {@code declaredUnscored} is the instance-level exception ({@code volley_stone} (deleted 2026-11) is a dev
     * fixture whose class is a fighting one). <b>That class's javadoc names the failure exactly: a
     * silent collapse from two refusals to one.</b> Here it would let a declared-unscored item into
     * a transfer and hand its score away.
     *
     * <p><b>An item whose definition cannot be found is UNSCOREABLE, not scored.</b> That is the
     * opposite default from {@code GearRefresher}'s -- which keeps a dangling item's score rather
     * than destroying it -- and the asymmetry is deliberate: <b>refusing to TRANSFER costs a player
     * nothing but a refusal sentence, where refusing to READ would silently lower their average.</b>
     * A content file renamed under an item must not make that item tradeable on a key nobody can
     * derive.
     */
    private Side sideOf(ItemStack item) {
        if (item == null || item.getType().isAir()) return Side.EMPTY;

        GearDefinition definition = resolve(item);
        if (definition == null) return Side.UNSCOREABLE;

        if (!GearScore.carriesScore(GearItems.gearClassOf(definition), declaredUnscored(definition))) {
            return Side.UNSCOREABLE;
        }

        return new Side.Scored(
                TransferKey.of(GearItems.gearClassOf(definition), armorSlotOf(definition)),
                GearScore.orAbsent(GearScoreItems.read(item, adapters.keys())),
                definition.rarity());
    }

    /**
     * Does this item's own definition declare that it carries no score?
     *
     * <p><b>Only a weapon can declare it today</b>, which is why this is an {@code instanceof}
     * rather than an accessor on {@code GearDefinition}: {@code unscored} is a component of
     * {@code WeaponDefinition} alone. {@code GearScoreItems} keeps a private twin of this method for
     * the stamp path; the two are separate because neither module may reach the other's private.
     */
    private static boolean declaredUnscored(GearDefinition definition) {
        // 2026-12-19, THE ELYTRA (BEN: "Enchants only"): an armour piece may now declare it too, so an elytra is
        // UNSCOREABLE here and a transfer with it on either side is refused, never handed a score.
        if (definition instanceof ArmorDefinition piece) return piece.unscored();
        return definition instanceof WeaponDefinition weapon && weapon.unscored();
    }

    /**
     * Which limb, for armour, and {@code null} for everything else.
     *
     * <p>{@code TransferKey.of} reads it only on the {@code ARMOR} arm and permits a null on every
     * other, so this does not have to know which kinds care.
     */
    private static ArmorSlot armorSlotOf(GearDefinition definition) {
        return definition instanceof ArmorDefinition piece ? piece.slot() : null;
    }

    /**
     * The gear this item is, or {@code null}.
     *
     * <p><b>Silent</b>, unlike {@code EnchantMenu.resolveGear}: it is called twice per repaint and a
     * version that messaged would chat at the player every time they moved an item.
     */
    private GearDefinition resolve(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;

        var keys = adapters.keys();
        // Ruling A4: an accessory is ours, and still not gear this station works on. An explicit
        // null, so it is a decision here rather than an absence from the chain below.
        if (AccessoryItems.isAccessory(item, keys)) return null;

        GearDefinition found = WeaponItems.weaponId(item, keys)
                .<GearDefinition>flatMap(id -> weapons.find(id).map(d -> d)).orElse(null);
        if (found != null) return found;

        found = ShieldItems.shieldId(item, keys)
                .<GearDefinition>flatMap(id -> shields.find(id).map(d -> d)).orElse(null);
        if (found != null) return found;

        found = ArmorItems.armorId(item, keys)
                .<GearDefinition>flatMap(id -> armor.find(id).map(d -> d)).orElse(null);
        if (found != null) return found;

        return ToolItems.toolId(item, keys)
                .<GearDefinition>flatMap(id -> tools.find(id).map(d -> d)).orElse(null);
    }

    private void say(String message) {
        viewer.sendMessage(MenuIcons.line(message, NamedTextColor.GRAY));
    }
}
