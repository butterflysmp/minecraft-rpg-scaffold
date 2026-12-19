package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.anvil.RepairVerdict;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ANVIL'S REPAIR ON THE SCREEN (Ben, 2026-12-19: "Use the confirm button as the anvil does today").
 *
 * <p>Two kinds of row, and they are not the same strength. The FACE rows and the MIDDLE SLOT's gesture table EXECUTE
 * ({@link AnvilButton#repairFaceFor}, {@link AnvilFace#stateOf(RepairVerdict)}, {@link GridClickIntent}: pure, no server).
 * The CONFIRM and DOOR rows are SOURCE SCANS of {@code AnvilMenu}, {@code Menu} and {@code MenuRouting}, which need a
 * running server to construct: <b>they prove a call is WRITTEN, in its place and order, and never that it WORKS.</b> The
 * behavioural guard on every figure the confirm writes is core's {@code AnvilRepairTest}; what only a server can show is
 * owed to the gate.
 */
class AnvilRepairScreenTest {

    private static final Path MENU_DIR = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "menu");

    // ------------------------------------------------------------------ the face, executed

    @Test
    void theRepairFace_refusalsShowTheirSentence_readyCountsDownThenNamesResultAndUse() {
        RepairVerdict.Ready ready = new RepairVerdict.Ready(1365, 1364, "iron_ingot", 3, 338);

        AnvilButton.Face arming = AnvilButton.repairFaceFor(ready, AnvilButton.ARM_TICKS);
        assertEquals(AnvilFace.State.ARMING, arming.state());
        assertEquals("Arming... 3", arming.text(), "the transfer's own countdown, on the same button");
        assertEquals("Arming... 1", AnvilButton.repairFaceFor(ready, 10).text());

        AnvilButton.Face armed = AnvilButton.repairFaceFor(ready, 0);
        assertEquals(AnvilFace.State.READY, armed.state());
        assertEquals("Repair to 1027/1365 -- 3 x iron ingot", armed.text());

        assertEquals(new AnvilButton.Face(AnvilFace.State.EMPTY, "Place the item to repair on the left."),
                AnvilButton.repairFaceFor(new RepairVerdict.SlotEmpty(), 0));
        assertEquals(new AnvilButton.Face(AnvilFace.State.REFUSED, "This item has no durability to repair."),
                AnvilButton.repairFaceFor(new RepairVerdict.NotDurable(), 0));
        assertEquals(new AnvilButton.Face(AnvilFace.State.REFUSED, "This item is not worn. There is nothing to repair."),
                AnvilButton.repairFaceFor(new RepairVerdict.NothingToRepair(), 0));
        assertEquals(new AnvilButton.Face(AnvilFace.State.REFUSED, "That does not repair this item."),
                AnvilButton.repairFaceFor(new RepairVerdict.WrongMaterial(List.of("iron_ingot")), 60),
                "a refusal never counts down");
    }

    /** The READY text must differ whenever the preview does: result, maximum, count or material. */
    @Test
    void theReadyTextIsInjectiveOverWhatThePreviewShows() {
        String base = AnvilButton.repairFaceFor(new RepairVerdict.Ready(596, 300, "iron_ingot", 3, 0), 0).text();
        List<RepairVerdict.Ready> others = List.of(
                new RepairVerdict.Ready(596, 300, "iron_ingot", 2, 2),
                new RepairVerdict.Ready(988, 300, "iron_ingot", 3, 0),
                new RepairVerdict.Ready(596, 300, "gold_ingot", 3, 0),
                new RepairVerdict.Ready(596, 300, "iron_ingot", 1, 151));
        for (RepairVerdict.Ready other : others) {
            assertFalse(base.equals(AnvilButton.repairFaceFor(other, 0).text()), other.toString());
        }
    }

    @Test
    void wrapKeepsEveryWordAndNoLineIsWiderThanAsked() {
        String remedy = new RepairVerdict.WrongMaterial(List.of("oak_planks", "spruce_planks", "birch_planks",
                "jungle_planks", "acacia_planks", "dark_oak_planks", "pale_oak_planks", "crimson_planks", "warped_planks",
                "mangrove_planks", "bamboo_planks", "cherry_planks", "poplar_planks")).remedy();
        List<String> lines = AnvilMenu.wrap(remedy, 40);
        for (String line : lines) assertTrue(line.length() <= 40, line);
        assertEquals(remedy, String.join(" ", lines));
        assertTrue(lines.size() > 1, "CONTROL: the planks sentence is long enough to wrap");
        assertEquals(List.of("It is repaired with iron ingot."),
                AnvilMenu.wrap(new RepairVerdict.WrongMaterial(List.of("iron_ingot")).remedy(), 40));
    }

    // ------------------------------------------------------------------ the middle slot's gestures, executed

    /**
     * THE MIDDLE SLOT STAYS {@code EXCLUSIVE}, SO A STACK MOVES ONLY WHOLE. Every click on it, executed through the
     * router's own decision for that policy: a whole-stack place into an EMPTY slot and a whole-stack pick-up are the
     * only moves; nothing splits (half, one, some), merges or swaps. With the scan below that {@code AnvilMenu} declares no
     * {@code slotPolicy}, this is the conservation argument for the click path.
     */
    @Test
    void theMiddleSlotMovesAStackOnlyWhole() {
        List<String> permitted = new ArrayList<>();
        for (InventoryAction action : InventoryAction.values()) {
            for (ClickType click : ClickType.values()) {
                for (boolean restingEmpty : new boolean[] {true, false}) {
                    GridClickIntent intent = GridClickIntent.of(action, click, SlotPolicy.EXCLUSIVE, restingEmpty,
                            !restingEmpty, true);
                    if (intent != GridClickIntent.REFUSE) {
                        permitted.add(action + "/" + click + "/" + (restingEmpty ? "empty" : "held") + "=" + intent);
                    }
                }
            }
        }
        assertEquals(List.of("PICKUP_ALL/LEFT/empty=PERMIT", "PICKUP_ALL/LEFT/held=PERMIT", "PLACE_ALL/LEFT/empty=PERMIT"),
                permitted, "whole in, whole out; nothing else on an EXCLUSIVE slot");
    }

    // ------------------------------------------------------------------ the door, scanned

    /** The per-slot door: Menu's default delegates, and the router's two inbound checks ask it with the slot. */
    @Test
    void thePerSlotDoorDefaultsToTheOldAnswer_andTheRouterAsksItWithTheSlot() throws IOException {
        List<String> menu = read("Menu.java", 300);
        int door = indexOf(menu, "protected boolean acceptsInput(int slot, ItemStack cursor) {", 0);
        assertTrue(door > 0, "the per-slot door exists");
        assertEquals(door + 1, indexOf(menu, "return acceptsInput(cursor);", door),
                "and its default is the one-argument answer, so no other screen moves");

        List<String> routing = read("MenuRouting.java", 300);
        assertEquals(2, count(routing, "menu.acceptsInput(slot, "), "the click and the place both ask with the slot");
        assertEquals(0, count(routing, "menu.acceptsInput(cursor)") + count(routing, "menu.acceptsInput(incoming)"),
                "and no inbound check in the router still asks without it");
    }

    /** A material enters only the middle; anything else is asked of today's door, unchanged. */
    @Test
    void aMaterialEntersOnlyTheMiddle_andGearAsksTodaysDoor() throws IOException {
        List<String> anvil = read("AnvilMenu.java", 400);
        int door = indexOf(anvil, "protected boolean acceptsInput(int slot, ItemStack cursor) {", 0);
        assertTrue(door > 0);
        int material = indexOf(anvil, "if (isRepairMaterial(cursor)) {", door);
        int middle = indexOf(anvil, "if (slot == DONOR_SLOT) return true;", door);
        int today = indexOf(anvil, "return acceptsInput(cursor);", door);
        assertEquals(door + 1, material);
        assertEquals(material + 1, middle, "the middle slot, and only it, takes a material");
        assertTrue(today > middle && today < middle + 5, "everything else is today's one-argument door");

        // TODAY'S DOOR STILL REFUSES ANY AMOUNT BUT ONE, so gear is still one item.
        int old = indexOf(anvil, "protected boolean acceptsInput(ItemStack cursor) {", 0);
        int one = indexOf(anvil, "if (cursor.getAmount() != 1) {", old);
        assertTrue(old > 0 && one > old && one < door, "the gear door's one-item rule is where it was");

        // THE MIDDLE KEEPS ITS EXCLUSIVE POLICY AND THE PREVIEW STAYS UNDISPATCHED.
        assertEquals(-1, indexOf(anvil, "slotPolicy(", 0), "AnvilMenu declares no slot policy: every slot is EXCLUSIVE");
        assertEquals(-1, indexOf(anvil, "shiftClickDispatches(", 0), "and the preview cell is not a shift target");
        assertEquals(-1, indexOf(anvil, "returnedSlots(", 0), "and a close returns both inputs, the stack included");

        // A MATERIAL IS NEVER ONE OF OURS.
        int is = indexOf(anvil, "private boolean isRepairMaterial(ItemStack item) {", 0);
        assertTrue(is > 0);
        assertEquals(is + 2, indexOf(anvil, "if (carriesAnyKeyOfOurs(item)) return false;", is),
                "a stack carrying any key of ours is never a material");
    }

    /** The repaint picks the job by the middle slot, and gear (or nothing) is the transfer, as before. */
    @Test
    void theRepaintPicksTheJobByTheMiddleSlot() throws IOException {
        List<String> anvil = read("AnvilMenu.java", 400);
        int repaint = indexOf(anvil, "private void refreshPreview() {", 0);
        int pick = indexOf(anvil, "if (isRepairMaterial(donor)) {", repaint);
        int transfer = indexOf(anvil, "AnvilDecision current = decide(target, donor);", repaint);
        assertTrue(pick > repaint && pick < transfer, "the job is picked before the transfer decides anything");
        assertEquals(pick + 1, indexOf(anvil, "refreshRepair(target, donor);", pick));

        int confirm = indexOf(anvil, "if (click.slot() == CONFIRM_SLOT) {", 0);
        int which = indexOf(anvil, "if (displayedRepair != null) {", confirm);
        assertEquals(confirm + 2, which, "the confirm acts on the job the player was looking at");
        assertEquals(which + 1, indexOf(anvil, "attemptRepair();", which));
        assertEquals(which + 3, indexOf(anvil, "attemptTransfer();", which));
    }

    /**
     * THE CONFIRM RE-EVALUATES, THEN TWO WRITES, ADJACENT: the item's damage in place, then the stack less exactly what
     * was used. No XP, no scheduler hop, nothing that speaks between them.
     */
    @Test
    void theConfirmReEvaluates_thenTheItemThenTheStack_andNoXp() throws IOException {
        List<String> anvil = read("AnvilMenu.java", 400);
        int start = indexOf(anvil, "private void attemptRepair() {", 0);
        int end = indexOf(anvil, "private ItemStack repairConfirmIcon(", start);
        assertTrue(start > 0 && end > start);

        int armed = indexOf(anvil, "if (remainingTicks > 0) return;", start);
        int shown = indexOf(anvil, "if (!AnvilRepair.actionable(displayedRepair)) return;", start);
        int recompute = indexOf(anvil,
                "RepairVerdict current = isRepairMaterial(material) ? decideRepair(target, material) : null;", start);
        int reconcile = indexOf(anvil, "Optional<String> complaint = AnvilRepair.reconcile(displayedRepair, current);", start);
        int item = indexOf(anvil, "WeaponDurability.set(target, ready.damageAfter());", start);
        int back = indexOf(anvil, "getInventory().setItem(TARGET_SLOT, target);", start);
        int left = indexOf(anvil, "int left = material.getAmount() - ready.used();", start);
        int clear = indexOf(anvil, "getInventory().setItem(DONOR_SLOT, null);", start);
        int rest = indexOf(anvil, "rest.setAmount(left);", start);
        int restWrite = indexOf(anvil, "getInventory().setItem(DONOR_SLOT, rest);", start);

        assertTrue(start < armed && armed < shown && shown < recompute && recompute < reconcile && reconcile < item,
                "the live deadline, what was shown, the decision made AGAIN, compared, and only then a write");
        assertEquals(item + 1, back, "1. the item, in place, written back to its own cell");
        assertTrue(left > back && clear > left && rest > clear && restWrite == rest + 1 && restWrite < end,
                "2. THEN the stack, less exactly what was used, emptied when nothing is left");

        for (int i = item; i <= restWrite; i++) {
            String line = anvil.get(i);
            if (isComment(line)) continue;
            assertFalse(line.contains("onEntity") || line.contains("say("),
                    "nothing deferred or spoken between the two writes: line " + (i + 1) + ": " + line.trim());
        }
        for (int i = start; i < end; i++) {
            String line = anvil.get(i);
            if (isComment(line)) continue;
            assertFalse(line.contains("XpCurve") || line.contains("setLevel") || line.contains("setExp"),
                    "A REPAIR SPENDS NO XP: line " + (i + 1) + ": " + line.trim());
            assertFalse(line.contains("getItem(OUTPUT_SLOT)"), "and never reads the preview");
        }
    }

    // ------------------------------------------------------------------ the scanner and its controls

    private static List<String> read(String file, int atLeast) throws IOException {
        List<String> lines = Files.readAllLines(MENU_DIR.resolve(file), StandardCharsets.UTF_8);
        assertTrue(lines.size() > atLeast, file + " read " + lines.size() + " lines; an empty read would pass every absence row");
        return lines;
    }

    private static int indexOf(List<String> lines, String needle, int from) {
        for (int i = Math.max(0, from); i < lines.size(); i++) {
            if (isComment(lines.get(i))) continue;
            if (lines.get(i).contains(needle)) return i;
        }
        return -1;
    }

    private static int count(List<String> lines, String needle) {
        int n = 0;
        for (String line : lines) if (!isComment(line) && line.contains(needle)) n++;
        return n;
    }

    private static boolean isComment(String line) {
        String t = line.trim();
        return t.startsWith("//") || t.startsWith("*") || t.startsWith("/*");
    }

    @Test
    void theScannerSkipsCommentaryAndStillSeesCode() {
        List<String> staged = List.of("     * slotPolicy(", "        // slotPolicy(", "        int code = slotPolicy(1);");
        assertEquals(2, indexOf(staged, "slotPolicy(", 0));
        assertEquals(1, count(staged, "slotPolicy("));
        assertEquals(-1, indexOf(List.of("alpha"), "gamma", 0));
    }
}
