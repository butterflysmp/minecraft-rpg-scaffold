package io.github.butterflysmp.rpg.paper.mining;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L2 (the seat's Playtest part 2, 2026-12-11): THE SERVER'S OWN PACK, CHECKED AT ENABLE. One INFO line always; off a
 * dev server one WARNING for each of: none set, a hash that differs or is absent, not required; on a dev server none.
 */
class ServerPackCheckTest {

    private static final String OURS = "0123456789abcdef0123456789abcdef01234567";
    private static final String THEIRS = "fedcba9876543210fedcba9876543210fedcba98";

    private static final class Capture extends Handler {
        final List<LogRecord> records = new ArrayList<>();
        @Override public void publish(LogRecord r) { records.add(r); }
        @Override public void flush() {}
        @Override public void close() {}
        List<String> at(Level level) {
            return records.stream().filter(r -> r.getLevel() == level).map(LogRecord::getMessage).toList();
        }
    }

    private static Capture run(Optional<ServerPackCheck.ServerPack> server, boolean devServer) {
        Capture c = new Capture();
        Logger log = Logger.getLogger("ServerPackCheckTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(c);
        ServerPackCheck.report(server, OURS, devServer, log);
        return c;
    }

    /**
     * RENAMED 2026-12-20 (Update 6 tidy, T1) from {@code ...NamingTheFiveAndTheDoc}: the warning now names every item the
     * pack carries, the five it named then among them. The list itself is pinned by
     * {@link #theWarningNamesEveryItemThePackCarries}.
     */
    @Test
    void noneSetIsOneInfoLineAndOffADevServerOneWarningNamingEveryPackItemAndTheDoc() {
        Capture c = run(Optional.empty(), false);
        assertEquals(List.of("PACK server=none required=false hash=absent"), c.at(Level.INFO));
        List<String> warnings = c.at(Level.WARNING);
        assertEquals(1, warnings.size(), "only the none-set warning: the other two have no pack to be about");
        String w = warnings.getFirst();
        for (String thing : List.of("Pylon marker", "Rift marker", "Short Bow", "Withered Shortbow", "Slingshot",
                "docs/LIVE-SERVER.md")) {
            assertTrue(w.contains(thing), "names " + thing + ": " + w);
        }
        assertTrue(w.contains(" on each of these: the Pylon marker, the Rift marker, the Short Bow, the Withered Shortbow,"
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): named after the other two scaled bows
                + " the Tattered Bow, the Gilded Bow, the Gilded Crossbow, the Slingshot, the Gilded Slingshot, the Blast Fungus. This jar's"), w);
    }

    /**
     * T1 (Update 6 tidy, 2026-12-20; from the review of #637): THE WARNING'S ITEMS ARE THE PACK'S ITEMS. The list read is
     * {@link PackBytes#FILES}, the one the zip is built from ({@code MiningPackTest} holds it equal to the pack's tree):
     * every {@code assets/rpg/items/<key>.json} in it must have an entry in {@link ServerPackCheck#PACK_ITEMS}, and every
     * entry must be a file the pack still carries. So the next pack item cannot be added without deciding its name here,
     * which is how the two gilded skins and the Blast Fungus came to be missing. Only the six mining patches are left
     * unnamed (no player on a live server can see one), and that set is pinned too, so an item cannot be hidden by
     * giving it an empty name.
     */
    @Test
    void theWarningNamesEveryItemThePackCarries() {
        String head = "assets/rpg/items/";
        List<String> carried = PackBytes.FILES.stream().filter(f -> f.startsWith(head) && f.endsWith(".json"))
                .map(f -> f.substring(head.length(), f.length() - ".json".length())).toList();
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 14 -> 15, bow/tattered_bow
        assertEquals(15, carried.size(), "CONTROL: the walk found the pack's item definitions: " + carried);
        assertTrue(carried.contains("weapon/blast_fungus") && carried.contains("bow/gilded_bow"), "CONTROL: " + carried);

        assertEquals(new java.util.TreeSet<>(carried), new java.util.TreeSet<>(ServerPackCheck.PACK_ITEMS.keySet()),
                "every item definition in the pack has an entry, and no entry names a file the pack lost");
        assertEquals(List.of("mining/crack", "mining/iron_patch_small", "mining/iron_patch_medium",
                        "mining/iron_patch_large", "mining/iron_patch_extra_large", "mining/spot"),
                ServerPackCheck.PACK_ITEMS.entrySet().stream().filter(e -> e.getValue().isEmpty())
                        .map(java.util.Map.Entry::getKey).toList(),
                "only the mining patches go unnamed");

        String w = run(Optional.empty(), false).at(Level.WARNING).getFirst();
        int named = 0;
        for (String name : ServerPackCheck.PACK_ITEMS.values()) {
            if (name.isEmpty()) continue;
            named++;
            assertTrue(w.contains(name), "the warning names " + name + ": " + w);
        }
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): eight -> nine
        assertEquals(9, named, "CONTROL: nine definitions are named (ten items: the Gilded Slingshot wears the Slingshot's)");
    }

    @Test
    void aMatchingRequiredPackIsOneInfoLineAndNoWarning() {
        Capture c = run(Optional.of(new ServerPackCheck.ServerPack("https://example.invalid/p.zip", OURS, true)), false);
        assertEquals(List.of("PACK server=set required=true hash=match"), c.at(Level.INFO));
        assertEquals(List.of(), c.at(Level.WARNING));
    }

    /** The server accepts either case ({@code ^[a-fA-F0-9]{40}$}, READ), so a hash typed in capitals still matches. */
    @Test
    void theHashIsComparedWithoutCase() {
        Capture c = run(Optional.of(new ServerPackCheck.ServerPack("u", OURS.toUpperCase(), true)), false);
        assertEquals(List.of("PACK server=set required=true hash=match"), c.at(Level.INFO));
    }

    @Test
    void aDifferingHashWarnsOnceNamingBothHashes() {
        Capture c = run(Optional.of(new ServerPackCheck.ServerPack("u", THEIRS, true)), false);
        assertEquals(List.of("PACK server=set required=true hash=differs"), c.at(Level.INFO));
        List<String> warnings = c.at(Level.WARNING);
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains(THEIRS) && warnings.getFirst().contains(OURS), warnings.getFirst());
    }

    @Test
    void anAbsentHashWarnsOnceNamingOursAndNone() {
        Capture c = run(Optional.of(new ServerPackCheck.ServerPack("u", "", true)), false);
        assertEquals(List.of("PACK server=set required=true hash=absent"), c.at(Level.INFO));
        List<String> warnings = c.at(Level.WARNING);
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains(OURS) && warnings.getFirst().contains("none"), warnings.getFirst());
    }

    @Test
    void notRequiredWarnsOnce() {
        Capture c = run(Optional.of(new ServerPackCheck.ServerPack("u", OURS, false)), false);
        assertEquals(List.of("PACK server=set required=false hash=match"), c.at(Level.INFO));
        List<String> warnings = c.at(Level.WARNING);
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("require-resource-pack"), warnings.getFirst());
    }

    @Test
    void aDifferingHashAndNotRequiredAreTwoWarnings() {
        Capture c = run(Optional.of(new ServerPackCheck.ServerPack("u", THEIRS, false)), false);
        assertEquals(2, c.at(Level.WARNING).size());
    }

    /** ON A DEV SERVER, no warning in any case; the INFO line still. */
    @Test
    void onADevServerNoCaseWarns() {
        for (Optional<ServerPackCheck.ServerPack> server : List.of(Optional.<ServerPackCheck.ServerPack>empty(),
                Optional.of(new ServerPackCheck.ServerPack("u", THEIRS, false)),
                Optional.of(new ServerPackCheck.ServerPack("u", "", false)))) {
            Capture c = run(server, true);
            assertEquals(1, c.at(Level.INFO).size(), server.toString());
            assertEquals(List.of(), c.at(Level.WARNING), server.toString());
        }
    }
}
