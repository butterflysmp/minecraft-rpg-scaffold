package io.github.butterflysmp.rpg.paper.catalogue;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueEntry;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.paper.content.CatalogueShippedContent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PREDISCOVERED (Ben, 2026-12-17: "all common, uncommon, and rare items come prediscovered in the catalogue"; the seat's
 * brief H, H1 to H5). One listed piece at each rarity, so each of the six is either prediscovered or not. Each test
 * names its rule.
 */
class CataloguePreDiscoveredTest {

    private static ArmorDefinition piece(String id, Rarity rarity) {
        return new ArmorDefinition(id, id, rarity, "iron_helmet", ArmorSlot.HEAD, 10, List.of());
    }

    private static final List<GearDefinition> GEAR = List.of(
            piece("c_helmet", Rarity.COMMON), piece("u_helmet", Rarity.UNCOMMON), piece("r_helmet", Rarity.RARE),
            piece("e_helmet", Rarity.EPIC), piece("l_helmet", Rarity.LEGENDARY), piece("x_helmet", Rarity.EXOTIC));

    private static final Set<String> PRE = Set.of("c_helmet", "u_helmet", "r_helmet");

    private final List<String> lines = new ArrayList<>();
    private DiscoveryServiceTest.FakeRepository repo;
    private DiscoveryService service;
    private Catalogue catalogue;
    private final UUID ben = UUID.fromString("7f8091a2-b3c4-45d6-a7e8-f9a0b1c2d3e4");

    @BeforeEach
    void setUp() {
        repo = new DiscoveryServiceTest.FakeRepository();
        service = new DiscoveryService(repo, DiscoveryServiceTest.capturing(lines));
        catalogue = new Catalogue(GEAR, List.of("fire"), new SmithingUpgrades(List.of()), service, null, null,
                DiscoveryServiceTest.capturing(lines));
    }

    private List<String> traceLines() {
        return lines.stream().filter(l -> l.contains("CATALOGUE DISCOVERED")).toList();
    }

    /** H2: what his Catalogue shows as discovered is his SAVED ids together with the prediscovered ones. */
    @Test
    void discoveredBy_isSavedPlusPreDiscovered() {
        service.onJoin(ben);
        assertEquals(PRE, catalogue.discoveredBy(ben), "nothing held yet: the three rarities alone");
        assertTrue(catalogue.addByDev(ben, "Ben", "e_helmet"));
        assertEquals(Set.of("c_helmet", "u_helmet", "r_helmet", "e_helmet"), catalogue.discoveredBy(ben));
        assertEquals(List.of("e_helmet"), service.discoveries(ben).orElseThrow().ids(),
                "H1: only what he held is in his file; the prediscovered ids are never written");
    }

    /** H2: with his file NOT loaded (never joined, still loading, or failed), it is the prediscovered set, not empty. */
    @Test
    void discoveredBy_withHisFileNotLoaded_isThePreDiscoveredSet() {
        assertEquals(PRE, catalogue.discoveredBy(UUID.randomUUID()), "never joined");

        repo.pendingLoad = new CompletableFuture<>();
        service.onJoin(ben);
        assertEquals(PRE, catalogue.discoveredBy(ben), "still loading");

        UUID failed = UUID.randomUUID();
        repo.pendingLoad = null;
        repo.loadFailure = new RuntimeException("disk on fire");
        service.onJoin(failed);
        assertEquals(PRE, catalogue.discoveredBy(failed), "failed to load");
    }

    /** H3: a held RARE id is still added to his file and still traced, with the same total= as before. */
    @Test
    void aHeldRareId_isStillRecordedAndTraced() {
        service.onJoin(ben);
        assertEquals(Optional.of("r_helmet"),
                catalogue.discover(ben, "Ben", Optional.of("r_helmet"), "slot-change").map(GearDefinition::id));
        assertEquals(List.of("r_helmet"), service.discoveries(ben).orElseThrow().ids());
        assertEquals(List.of("INFO CATALOGUE DISCOVERED player=Ben id=r_helmet via=slot-change total=1"), traceLines());
        assertEquals(Optional.empty(), catalogue.discover(ben, "Ben", Optional.of("r_helmet"), "slot-change"),
                "a second copy discovers nothing");
    }

    /** H4 (SEAT PLACEHOLDER 2026-12-17): no chat line for COMMON, UNCOMMON or RARE; EPIC and above announce. */
    @Test
    void theChatLine_isSentOnlyForEpicAndAbove() {
        assertFalse(catalogue.announces("c_helmet", true), "COMMON");
        assertFalse(catalogue.announces("u_helmet", true), "UNCOMMON");
        assertFalse(catalogue.announces("r_helmet", true), "RARE");
        assertTrue(catalogue.announces("e_helmet", true), "EPIC");
        assertTrue(catalogue.announces("l_helmet", true), "LEGENDARY");
        assertTrue(catalogue.announces("x_helmet", true), "EXOTIC");
        assertFalse(catalogue.announces("e_helmet", false), "the silent catch-up stays silent");
    }

    /**
     * H4's wiring, by the source (no ItemStack can be built here): {@code possess} sends the chat line only through
     * {@link Catalogue#announces}, and sends it nowhere else.
     */
    @Test
    void possess_sendsTheChatLineOnlyThroughAnnounces() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "catalogue", "Catalogue.java"), StandardCharsets.UTF_8);
        assertTrue(src.contains(
                "if (fresh.isPresent() && announces(fresh.get().id(), announce)) player.sendMessage(chatLine(fresh.get()));"),
                "possess asks announces");
        assertEquals(1, src.split("sendMessage\\(", -1).length - 1, "one sendMessage in the file");
    }

    /**
     * ON THE SHIPPED CONTENT, EXECUTED: how many listed entries the Catalogue holds at each rarity, and the total. The
     * first three are what every player now sees discovered before he holds anything.
     */
    @Test
    void theShippedListing_byRarity() {
        List<CatalogueEntry> listing = CatalogueShippedContent.listing();
        Map<Rarity, Integer> by = new EnumMap<>(Rarity.class);
        for (Rarity r : Rarity.values()) by.put(r, 0);
        for (CatalogueEntry e : listing) by.merge(e.rarity(), 1, Integer::sum);
        assertEquals(Map.of(Rarity.COMMON, COMMON, Rarity.UNCOMMON, UNCOMMON, Rarity.RARE, RARE, Rarity.EPIC, EPIC,
                Rarity.LEGENDARY, LEGENDARY, Rarity.EXOTIC, EXOTIC), by);
        assertEquals(TOTAL, listing.size());
    }

    // EXECUTED 2026-12-17 at 8f391dab's content (read off this test's first run, which held -1 in each). A content change
    // that adds, removes or re-rarities a listed piece moves these; restate them with the date.
    // RESTATED 2026-12-18 (R1): + whisper_of_the_void, epic, listed: EPIC 1 -> 2, TOTAL 108 -> 109.
    // RESTATED 2026-12-18 (R2): + voidren_eye, rare, listed: RARE 9 -> 10, TOTAL 109 -> 110.
    // RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): voidren_eye rare -> epic, so it is no longer
    // prediscovered: RARE 10 -> 9, EPIC 2 -> 3, TOTAL unchanged at 110.
    // RESTATED 2026-12-18 (K1: + skreel_spear), epic, listed: EPIC 3 -> 4, TOTAL 110 -> 111.
    // RESTATED 2026-12-18 (Ben: + buckler), common, listed: COMMON 65 -> 66, TOTAL 111 -> 112.
    // RESTATED 2026-12-19 (the Voidren set, V1): + the four voidren pieces, rare, listed: RARE 9 -> 13, TOTAL 112 -> 116.
    // RESTATED 2026-12-19 (the Voidren Eye weapon deleted): - voidren_eye, epic, was listed: EPIC 4 -> 3, TOTAL 116 -> 115.
    // RESTATED 2026-12-22 (the Beehive, uncommon, listed: no recipe, not a dev item): UNCOMMON 30 -> 31, TOTAL 116 -> 117.
    // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): common, listed (no recipe, not a dev item): COMMON 66 -> 67, TOTAL 117 -> 118
    // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): common, listed (no recipe, not a dev item): COMMON 67 -> 68, TOTAL 118 -> 119
    // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): common, listed (no recipe, not a dev item): COMMON 68 -> 69, TOTAL 119 -> 120
    // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): common, listed (no recipe, not a dev item): COMMON 69 -> 70, TOTAL 120 -> 121
    private static final int COMMON = 70, UNCOMMON = 31, RARE = 14, EPIC = 3, LEGENDARY = 3, EXOTIC = 0, TOTAL = 121;   // RESTATED 2026-12-19 (the elytra, Rare: + 1): RARE 13 -> 14, TOTAL 115 -> 116
}
