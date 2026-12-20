package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Place;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RIFTS AND PYLONS SCREEN (the seat's W6, 2026-12-03). Its slots and lines are pure and tested here; what needs a
 * server to see (display only, a click starts the channel and closes, the command and the hub open the same screen) is
 * read from the source, bounded structurally, as {@code CatalogueScreensSignatureTest} does.
 */
class RiftsAndPylonsScreenTest {

    private static final Path MENU = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "menu");

    private static String read(String file) throws IOException {
        return Files.readString(MENU.resolve(file)).replace("\r\n", "\n");
    }

    private static String body(String src, String signature) {
        int start = src.indexOf(signature);
        assertTrue(start >= 0, "declared: " + signature);
        int end = src.length();
        for (String next : new String[] {"\n    @Override", "\n    /**", "\n    // ---"}) {
            int at = src.indexOf(next, start + signature.length());
            if (at >= 0) end = Math.min(end, at);
        }
        return src.substring(start, end);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    // ---- the layout

    @Test
    void theSlotsPartitionTheScreen() {
        Set<Integer> seen = new HashSet<>(RiftsAndPylonsLayout.ENTRY_SLOTS);
        for (int s : List.of(RiftsAndPylonsLayout.BACK_SLOT, RiftsAndPylonsLayout.PLACE_SLOT,
                RiftsAndPylonsLayout.REMOVE_SLOT, RiftsAndPylonsLayout.CLOSE_SLOT)) {
            assertTrue(seen.add(s), "slot " + s + " once");
        }
        for (int s : RiftsAndPylonsLayout.FILLER) assertTrue(seen.add(s), "filler " + s + " once");
        assertEquals(RiftsAndPylonsLayout.SIZE, seen.size(), "every slot is exactly one thing");
        assertEquals(18, RiftsAndPylonsLayout.ENTRY_SLOTS.size(), "room for a party of 6's pylons and the Rift");
        assertEquals(java.util.OptionalInt.of(0), RiftsAndPylonsLayout.entryIndexOf(0));
        assertTrue(RiftsAndPylonsLayout.entryIndexOf(RiftsAndPylonsLayout.PLACE_SLOT).isEmpty());
    }

    // ---- the lines

    @Test
    void anEntrySaysWhereTimeLeftUsesLeftAndWhatAClickDoes() {
        Waypoint w = new Waypoint(1, Kind.PYLON, new UUID(0, 1), Optional.of(new Place("world", 10.5, 64, -3.5)), 0,
                24000, 6, 0, false, Optional.empty());
        assertEquals(List.of("Where: world 10 64 -4", "Time left: 20:00", "Uses left: 6",
                "Click to travel: stand still for 15 s"), RiftsAndPylonsMenu.entryLines(w, 0));
        assertEquals("Time left: 0:02", RiftsAndPylonsMenu.entryLines(w, 23960).get(1));
    }

    @Test
    void aRiftNotYetBegunSaysSo() {
        Waypoint r = new Waypoint(2, Kind.RIFT, new UUID(0, 1), Optional.empty(), 0, 24000, 6, 0, false,
                Optional.empty());
        assertEquals("Where: the Dragon Fight (it begins at the first arrival)", RiftsAndPylonsMenu.entryLines(r, 0).get(0));
    }

    @Test
    void thePlaceButtonSaysItReplacesHisPylonOnlyWhenHeHasOne() {
        assertEquals(List.of("Uses all your mana."), RiftsAndPylonsMenu.placeLines(Optional.empty()));
        Waypoint his = new Waypoint(1, Kind.PYLON, new UUID(0, 1), Optional.of(new Place("world", 1, 2, 3)), 0, 24000, 6,
                0, false, Optional.empty());
        assertEquals(List.of("Uses all your mana.", "Replaces your Pylon at world 1 2 3."),
                RiftsAndPylonsMenu.placeLines(Optional.of(his)));
    }

    // ---- what a server would show, read from the source

    @Test
    void theScreenIsDisplayOnly_byTheFrameworksGuards() throws IOException {
        String src = read("RiftsAndPylonsMenu.java");
        assertTrue(body(src, "protected Set<Integer> inputSlots()").contains("return Set.of();"));
        assertTrue(body(src, "protected boolean acceptsInput(ItemStack cursor)").contains("return false;"));
        for (String gives : new String[] {"MenuSafety.give", "addItem(", "setItemOnCursor", "returnedSlots"}) {
            assertEquals(0, count(src, gives), "never gives an item: " + gives);
        }
    }

    @Test
    void aClickOnAnEntryClosesTheScreenAndStartsTheChannel_andTheButtonsCallTheService() throws IOException {
        String click = body(read("RiftsAndPylonsMenu.java"), "protected void onClick(MenuClick click)");
        int start = click.indexOf("s.startChannel(viewer, shown.get(entry.waypoint()).id());");
        int close = click.lastIndexOf("viewer.closeInventory();");
        assertTrue(start >= 0 && close > start, "the channel starts, then the screen closes (the census's action close)");
        assertEquals(1, count(click, "s.place(viewer);"), "the place button calls the one placing");
        assertEquals(1, count(click, "s.remove(viewer);"), "the remove button calls the one removal");
    }

    // ---- HIS BED (Ben, 2026-12-19: "First in the list")

    @Test
    void hisBedIsTheFirstEntry_thenEveryWaypointInTheServicesOrder() {
        RiftsAndPylonsLayout.Entry bed = RiftsAndPylonsLayout.Entry.BED;
        assertEquals(List.of(bed, new RiftsAndPylonsLayout.Entry(false, 0), new RiftsAndPylonsLayout.Entry(false, 1),
                new RiftsAndPylonsLayout.Entry(false, 2)), RiftsAndPylonsLayout.order(true, 3));
        assertEquals(0, RiftsAndPylonsLayout.order(true, 3).get(1).waypoint(),
                "entry 1 with a bed is the FIRST waypoint");
        assertEquals(List.of(bed), RiftsAndPylonsLayout.order(true, 0), "his bed alone");
    }

    @Test
    void withNoBedTheListIsTodays_andEmptyIsEmpty() {
        assertEquals(List.of(new RiftsAndPylonsLayout.Entry(false, 0), new RiftsAndPylonsLayout.Entry(false, 1)),
                RiftsAndPylonsLayout.order(false, 2));
        assertTrue(RiftsAndPylonsLayout.order(false, 0).isEmpty(), "no entry at all: the barrier shows");
    }

    @Test
    void withABedSeventeenWaypointsFit_andTheRestAreNotShown() {
        List<RiftsAndPylonsLayout.Entry> full = RiftsAndPylonsLayout.order(true, 30);
        assertEquals(18, full.size());
        assertTrue(full.getFirst().bed());
        assertEquals(16, full.getLast().waypoint(), "waypoints 0..16: seventeen");
        assertEquals(18, RiftsAndPylonsLayout.order(false, 30).size());
        assertEquals(17, RiftsAndPylonsLayout.order(false, 30).getLast().waypoint());
    }

    @Test
    void hisBedSaysWhereAndWhatAClickDoes_andNothingElse() {
        assertEquals(List.of("Where: world 10 64 -4", "Click to travel: stand still for 15 s"),
                RiftsAndPylonsMenu.bedLines(new Place("world", 10.5, 64.0, -3.5)));
    }

    @Test
    void aClickOnHisBedStartsTheBedChannelAndCloses_andTheScreenShowsIt() throws IOException {
        String src = read("RiftsAndPylonsMenu.java");
        String click = body(src, "protected void onClick(MenuClick click)");
        int bed = click.indexOf("if (entry.bed()) {");
        int start = click.indexOf("s.startBedChannel(viewer);", bed);
        int close = click.indexOf("viewer.closeInventory();", start);
        int pylon = click.indexOf("s.startChannel(viewer, shown.get(entry.waypoint()).id());");
        assertTrue(bed >= 0 && start > bed && close > start && pylon > close, "his bed's own arm, before a waypoint's");
        assertEquals(1, count(click, "s.startBedChannel(viewer);"));
        String render = body(src, "private void render()");
        assertTrue(render.contains("entries = RiftsAndPylonsLayout.order(bed.isPresent(), shown.size());"),
                "the screen draws the one order the click reads");
        assertTrue(render.contains("service.flatMap(s -> s.bedOf(viewer))"), "the cheap read, on the screen");
        assertTrue(render.contains("if (entries.isEmpty()) {"), "the barrier only when there is no entry, bed included");
        assertTrue(src.contains("MenuIcons.icon(Material.RED_BED, MenuIcons.line(WaypointWords.BED_NAME,"
                + " NamedTextColor.YELLOW),"), "a red bed, Your Bed in yellow");
    }

    @Test
    void theCommandAndTheHubButtonOpenTheSameScreen() throws IOException {
        assertTrue(read("NexusScreens.java").contains("case RIFTS -> new RiftsAndPylonsMenu(player, adapters, hub);"));
        assertTrue(body(read("NexusMenu.java"), "protected void onClick(MenuClick click)")
                .contains("new RiftsAndPylonsMenu(viewer, adapters,"));
        assertTrue(read("NexusMenu.java").contains("MenuIcons.name(\"Rifts and Pylons\")"), "Ben's name on the button");
        assertFalse(NexusScreens.Screen.RIFTS.unlockLevel() > 1, "no level gate");
    }
}
