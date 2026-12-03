package io.github.butterflysmp.rpg.paper.catalogue;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** K5's STAGING COMMAND (the seat's brief, 2026-12-03). Each test names its rule. */
class CatalogueDevCommandTest {

    /** The list reply is one line by named fields. */
    @Test
    void theListReply_byNamedFields() {
        assertEquals("CATALOGUE list count=2 ids=boltor,iron_sword", CatalogueDevCommand.listLine(List.of("boltor", "iron_sword")));
        assertEquals("CATALOGUE list count=0 ids=", CatalogueDevCommand.listLine(List.of()));
    }

    /** Op AND a dev server, on the literal's own line, as souls and mining are: clear wipes a player's progress. */
    @Test
    void theCommandIsOpAndDevServerOnly() throws IOException {
        String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/command/RpgCommand.java"))
                .replace("\r", "");
        int at = src.indexOf(".then(Commands.literal(\"catalogue\")\n");
        assertTrue(at >= 0, "the literal");
        String next = src.substring(at).split("\n", 3)[1].trim();
        assertEquals(".requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))",
                next, "gated on the line after the literal");
    }

    /** A staged add goes through the same decision and trace line as a real one, via=dev, with no chat line. */
    @Test
    void aStagedAdd_isTheSameDecision_viaDev() {
        List<String> lines = new java.util.ArrayList<>();
        DiscoveryService service = new DiscoveryService(new DiscoveryServiceTest.FakeRepository(),
                DiscoveryServiceTest.capturing(lines));
        Catalogue catalogue = new Catalogue(List.of(new io.github.butterflysmp.rpg.core.weapon.ToolDefinition(
                "iron_pickaxe", "Iron Pickaxe", io.github.butterflysmp.rpg.core.weapon.Rarity.COMMON, "iron_pickaxe",
                io.github.butterflysmp.rpg.core.weapon.ToolKind.PICKAXE, List.of())), List.of(),
                new io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades(List.of()), service, null, null,
                DiscoveryServiceTest.capturing(lines));
        java.util.UUID ben = java.util.UUID.randomUUID();
        service.onJoin(ben);
        assertTrue(catalogue.isListed("iron_pickaxe"));
        assertTrue(!catalogue.isListed("no_such_gear"));
        assertTrue(catalogue.addByDev(ben, "Ben", "iron_pickaxe"));
        assertTrue(!catalogue.addByDev(ben, "Ben", "iron_pickaxe"), "a second add is not new");
        assertEquals(List.of("INFO CATALOGUE DISCOVERED player=Ben id=iron_pickaxe via=dev total=1"),
                lines.stream().filter(l -> l.contains("CATALOGUE DISCOVERED")).toList());
    }
}
