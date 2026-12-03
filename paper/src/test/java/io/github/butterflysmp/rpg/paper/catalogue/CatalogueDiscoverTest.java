package io.github.butterflysmp.rpg.paper.catalogue;

import io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K3, THE ONE PLACE A DISCOVERY IS DECIDED, without an ItemStack (none can be built in this module's tests): the
 * item-free half of {@code Catalogue.possess}. Each test names its rule.
 */
class CatalogueDiscoverTest {

    private static final List<GearDefinition> GEAR = List.of(
            new ArmorDefinition("iron_helmet", "Iron Helmet", Rarity.COMMON, "iron_helmet", ArmorSlot.HEAD, 10, List.of()),
            new ToolDefinition("iron_pickaxe", "Iron Pickaxe", Rarity.COMMON, "iron_pickaxe", ToolKind.PICKAXE, List.of()),
            new AccessoryDefinition("keen_charm", "Keen Charm", Rarity.UNCOMMON, "echo_shard", AccessorySlotKind.UNIVERSAL,
                    null, null, Map.of(AccessoryStat.DEFENSE, 3.0), List.of(), List.of(), true));

    private final List<String> lines = new ArrayList<>();
    private DiscoveryService service;
    private Catalogue catalogue;
    private final UUID ben = UUID.fromString("6e7f8091-a2b3-44c5-96d7-e8f9a0b1c2d3");

    @BeforeEach
    void setUp() {
        service = new DiscoveryService(new DiscoveryServiceTest.FakeRepository(), DiscoveryServiceTest.capturing(lines));
        catalogue = new Catalogue(GEAR, List.of("fire"), new io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades(List.of()), service, null, null, DiscoveryServiceTest.capturing(lines));
        service.onJoin(ben);
    }

    private List<String> traceLines() {
        return lines.stream().filter(l -> l.contains("CATALOGUE DISCOVERED")).toList();
    }

    /**
     * CT3's unit half: an item reaching him is discovered ONCE, with one trace line by named fields; a second copy writes
     * no second line.
     */
    @Test
    void aListedItem_isDiscoveredOnce_withOneTraceLine() {
        assertEquals(Optional.of("iron_helmet"), catalogue.discover(ben, "Ben", Optional.of("iron_helmet"), "slot-change")
                .map(GearDefinition::id));
        assertEquals(Optional.empty(), catalogue.discover(ben, "Ben", Optional.of("iron_helmet"), "slot-change"));
        assertEquals(List.of("INFO CATALOGUE DISCOVERED player=Ben id=iron_helmet via=slot-change total=1"), traceLines());
    }

    /** A dev item, an unknown id and an item with no id discover nothing, and write no line. */
    @Test
    void aDevItemAnUnknownIdAndNoId_discoverNothing() {
        assertEquals(Optional.empty(), catalogue.discover(ben, "Ben", Optional.of("keen_charm"), "slot-change"));
        assertEquals(Optional.empty(), catalogue.discover(ben, "Ben", Optional.of("no_such_gear"), "slot-change"));
        assertEquals(Optional.empty(), catalogue.discover(ben, "Ben", Optional.empty(), "slot-change"));
        assertEquals(List.of(), traceLines());
        assertEquals(List.of(), service.discoveries(ben).orElseThrow().ids());
    }

    /** Before his file has loaded nothing is discovered; the catch-up reads him at settle. */
    @Test
    void beforeHisFileLoads_nothingIsDiscovered() {
        UUID stranger = UUID.randomUUID();
        assertEquals(Optional.empty(), catalogue.discover(stranger, "X", Optional.of("iron_helmet"), "slot-change"));
        assertEquals(List.of(), traceLines());
    }

    /** The listing leaves the dev item out, and the element ids are the ones passed. */
    @Test
    void theListing_leavesTheDevItemOut() {
        assertEquals(List.of("iron_helmet", "iron_pickaxe"), catalogue.listing().stream().map(e -> e.id()).toList());
        assertEquals(List.of("fire"), catalogue.elementIds());
    }

    /** The chat line reads "Added to your Catalogue: " and the item's name (SEAT PLACEHOLDER wording). */
    @Test
    void theChatLine_namesTheItem() {
        String plain = PlainTextComponentSerializer.plainText().serialize(Catalogue.chatLine(GEAR.get(0)));
        assertEquals("Added to your Catalogue: Iron Helmet", plain);
    }

    /** The trace line's fields, by name and in order. */
    @Test
    void theTraceLine_byNamedFields() {
        assertEquals("CATALOGUE DISCOVERED player=Ben id=boltor via=join-vault total=7",
                Catalogue.traceLine("Ben", "boltor", "join-vault", 7));
        assertTrue(Catalogue.traceLine("Ben", "x", "slot-change", 1).startsWith("CATALOGUE DISCOVERED "));
    }
}
