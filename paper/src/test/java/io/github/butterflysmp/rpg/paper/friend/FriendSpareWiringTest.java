package io.github.butterflysmp.rpg.paper.friend;

import io.github.butterflysmp.rpg.core.friend.FriendBook;
import io.github.butterflysmp.rpg.core.friend.Friendship;
import io.github.butterflysmp.rpg.core.party.Allegiance;
import io.github.butterflysmp.rpg.paper.party.AllyGuard;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * FRIENDS CANNOT HURT EACH OTHER, THE PAPER HALF (Friends piece 2, 2026-12-21). The vanilla ally guard's rule with a
 * friend, on its facts; then the wiring, which needs a server, pinned by source scans anchored on whole statements: the
 * port is bound over the live book at enable, the vanilla guard and the armour strike ask it, and the HELP side (the
 * summons' defence, the Healing Tome's pulse, the waypoints) never reads it.
 */
class FriendSpareWiringTest {

    private static final UUID ALEX = new UUID(0, 1), ANN = new UUID(0, 2), CY = new UUID(0, 3);

    private static Friendship alexAndAnn() {
        FriendBook book = FriendBook.EMPTY.add(ALEX, ANN).after().accept(ANN, ALEX).after();
        return Friendship.over(() -> book);
    }

    // ---- the vanilla guard (A3's guard, widened on the harm side only)

    @Test
    void theVanillaGuardRefusesAFriendsHitAsItRefusesAnAllys() {
        Friendship friends = alexAndAnn();
        assertTrue(AllyGuard.refuses(ALEX, true, ANN, true, Allegiance.SELF_ONLY, friends), "a friend's vanilla hit");
        assertTrue(AllyGuard.refuses(ANN, true, ALEX, true, Allegiance.SELF_ONLY, friends), "both ways");
        assertFalse(AllyGuard.refuses(ALEX, true, CY, true, Allegiance.SELF_ONLY, friends), "a stranger's: as today");
        assertFalse(AllyGuard.refuses(ALEX, true, ALEX, true, Allegiance.SELF_ONLY, friends), "his own: as today");
        assertFalse(AllyGuard.refuses(ALEX, false, ANN, true, Allegiance.SELF_ONLY, friends), "a non-player cause");
        assertFalse(AllyGuard.refuses(null, false, ANN, true, Allegiance.SELF_ONLY, friends), "no causing entity");
        assertFalse(AllyGuard.refuses(ALEX, true, ANN, false, Allegiance.SELF_ONLY, friends), "a non-player victim");
    }

    @Test
    void aWaitingRequestOrARemovedFriendIsNotRefused() {
        FriendBook asked = FriendBook.EMPTY.add(ALEX, ANN).after();
        assertFalse(AllyGuard.refuses(ALEX, true, ANN, true, Allegiance.SELF_ONLY, Friendship.over(() -> asked)),
                "a waiting request spares nobody");
        FriendBook removed = asked.accept(ANN, ALEX).after().remove(ALEX, ANN).after();
        assertFalse(AllyGuard.refuses(ALEX, true, ANN, true, Allegiance.SELF_ONLY, Friendship.over(() -> removed)),
                "a removed friend is a stranger again");
    }

    // ---- the wiring

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final Path CORE = Path.of("..", "core", "src", "main", "java", "io", "github", "butterflysmp", "rpg",
            "core");

    private static List<String> src(Path root, String... path) throws IOException {
        return Files.readAllLines(root.resolve(Path.of("", path)), StandardCharsets.UTF_8);
    }

    private static boolean has(List<String> lines, String exact) {
        return lines.stream().map(String::trim).anyMatch(l -> l.equals(exact));
    }

    @Test
    void thePortIsBoundOverTheLiveBookAtEnable() throws IOException {
        List<String> plugin = src(PAPER, "RpgPlugin.java");
        assertTrue(has(plugin, "adapters.friendship().bind(io.github.butterflysmp.rpg.core.friend.Friendship.over(friends::book));"));
        int bind = -1;
        int made = -1;
        for (int i = 0; i < plugin.size(); i++) {
            if (plugin.get(i).trim().startsWith("adapters.friendship().bind(")) bind = i;
            if (plugin.get(i).trim().startsWith("this.friends = new io.github.butterflysmp.rpg.paper.friend.FriendService(")) made = i;
        }
        assertTrue(made > 0 && bind > made, "bound AFTER the service exists: made=" + made + " bind=" + bind);
        assertTrue(has(src(PAPER, "adapter", "PaperCombatWorld.java"), "return ctx.friendship();"), "the engine's port");
        assertTrue(has(src(PAPER, "adapter", "AdapterContext.java"), "new io.github.butterflysmp.rpg.core.friend.Friendship.Late(),"),   // RESTATED 2026-12-24 (u8/l-gunslinger): one more argument follows; was "Late());"
                "one Late per server, NOBODY until bound");
    }

    @Test
    void theVanillaGuardAndTheArmourStrikeAskThePort() throws IOException {
        assertTrue(has(src(PAPER, "listener", "RpgListeners.java"),
                "causing instanceof Player, victim.getUniqueId(), true, adapters.allegiance(), adapters.friendship())) {"));
        assertTrue(has(src(PAPER, "health", "ArmorStrikeDriver.java"), "ctx.friendship().friends(him, l.getUniqueId()),"));
    }

    /**
     * H2: NOTHING THAT HELPS READS THE FRIEND PORT. The summons' defence, the Healing Tome's pulse, Purify's ally rule and
     * the waypoints name neither the port nor the book. A control: the scan finds the port where it IS read.
     */
    @Test
    void nothingThatHelpsReadsTheFriendPort() throws IOException {
        List<Path> help = List.of(
                PAPER.resolve(Path.of("summon", "SummonCandidates.java")),
                PAPER.resolve(Path.of("accessory", "TomePulses.java")),
                PAPER.resolve(Path.of("waypoint", "WaypointService.java")),
                CORE.resolve(Path.of("accessory", "RadiantPulse.java")),
                CORE.resolve(Path.of("ability", "effect", "Purification.java")),
                CORE.resolve(Path.of("waypoint", "WaypointBook.java")));
        for (Path f : help) {
            String text = Files.readString(f, StandardCharsets.UTF_8);
            assertFalse(text.contains("friendship()") || text.contains("Friendship") || text.contains("FriendBook")
                    || text.contains("FriendService"), f.getFileName() + " reads the friend port");
            assertTrue(text.contains("allegiance") || text.contains("allied"), f.getFileName() + ": CONTROL, it reads the party");
        }
        String control = Files.readString(PAPER.resolve(Path.of("health", "ArmorStrikeDriver.java")), StandardCharsets.UTF_8);
        assertTrue(control.contains("friendship()"), "CONTROL: the scan sees the port where it is read");
    }

    /** Purify reaches its allies by the party answer alone: its one ally line names allied, never friends. */
    @Test
    void purifysAllyLineReadsThePartyOnly() throws IOException {
        List<String> applier = src(CORE, "ability", "effect", "EffectApplier.java");
        assertTrue(has(applier,
                "if (!Purification.isAlly(casterId, feet, p.radius(), c, world.allegiance().allied(casterId, c.id()))) continue;"));
    }
}
