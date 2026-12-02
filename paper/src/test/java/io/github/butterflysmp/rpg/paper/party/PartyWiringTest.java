package io.github.butterflysmp.rpg.paper.party;

import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.paper.command.Permissions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * /party's wiring (the seat's C and P-5, 2026-12-02), by source scan: there is no MockBukkit and the Brigadier tree needs a
 * running server. Anchored on whole statements, never a bare token (GearScoreWiringSignatureTest's lesson).
 */
class PartyWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> lines(Path p) throws IOException {
        return Files.readAllLines(p, StandardCharsets.UTF_8);
    }

    private static boolean has(List<String> lines, String exact) {
        return lines.stream().map(String::trim).anyMatch(l -> l.equals(exact) || l.startsWith(exact + "   //"));
    }

    @Test
    void theNodeIsDeclaredForEveryoneInBothPlaces() throws IOException {
        assertEquals("rpg.command.party", Permissions.PARTY);
        List<String> yml = lines(Path.of("src", "main", "resources", "paper-plugin.yml"));
        int at = -1;
        for (int i = 0; i < yml.size(); i++) if (yml.get(i).trim().equals("rpg.command.party:")) at = i;
        assertTrue(at >= 0, "declared in paper-plugin.yml (an undeclared node is op-only)");
        assertEquals("default: true", yml.get(at + 2).trim());
    }

    @Test
    void itIsATopLevelCommandWithItsSixVerbsBehindItsNode() throws IOException {
        List<String> cmd = lines(ROOT.resolve(Path.of("party", "PartyCommand.java")));
        assertTrue(has(cmd, "return Commands.literal(\"party\")"));
        assertTrue(has(cmd, ".requires(s -> s.getSender().hasPermission(Permissions.PARTY))"));
        for (String verb : List.of("create", "invite", "join", "leave", "disband", "kick")) {
            assertTrue(cmd.stream().anyMatch(l -> l.contains(".then(Commands.literal(\"" + verb + "\")")), verb);
        }
        List<String> plugin = lines(ROOT.resolve("RpgPlugin.java"));
        assertTrue(has(plugin, "io.github.butterflysmp.rpg.paper.party.PartyCommand.build(parties), \"Parties\"));"),
                "registered in the one COMMANDS handler");
    }

    @Test
    void aQuitStartsHisClockAJoinStopsItAndTheBookIsTickedEveryTick() throws IOException {
        List<String> listeners = lines(ROOT.resolve(Path.of("listener", "RpgListeners.java")));
        assertTrue(has(listeners, "if (parties != null) parties.joined(event.getPlayer());"));
        assertTrue(has(listeners, "if (parties != null) parties.quit(event.getPlayer());"));
        List<String> plugin = lines(ROOT.resolve("RpgPlugin.java"));
        assertTrue(has(plugin, "listeners.bindParties(parties);"));
        assertTrue(has(plugin, "sidebar.bindParty(parties::sidebarView);"));
        assertTrue(has(plugin, "parties.tick();"));
        // BOTH the first schedule and the self-reschedule inside the loop: a mutation of only the reschedule to 20 left a
        // one-occurrence check green (measured, MUT-EVERYTICK), since the first schedule still matched.
        assertEquals(2, plugin.stream().map(String::trim)
                .filter(l -> l.equals("scheduler.onGlobalLater(partyTick[0], 1);")).count(), "every tick, both schedules");
    }

    @Test
    void theTraceLineByNamedFields() {
        UUID a = new UUID(0, 1), b = new UUID(0, 2);
        Map<UUID, String> names = Map.of(a, "Ben", b, "Ann");
        var c = new PartyBook.Change(PartyBook.Kind.JOINED, 7, b, Optional.empty(),
                Optional.of(new PartyBook.Party(7, a, List.of(a, b))), Set.of(a, b));
        assertEquals("PARTY joined party=7 subject=Ann leader=Ben members=[Ben,Ann] promoted=none tick=812",
                PartyService.traceLine(c, 812, names::get));
        var gone = new PartyBook.Change(PartyBook.Kind.DISBANDED, 7, a, Optional.empty(), Optional.empty(), Set.of(a));
        assertEquals("PARTY disbanded party=7 subject=Ben leader=none members=[] promoted=none tick=9",
                PartyService.traceLine(gone, 9, names::get));
    }
}
