package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PLAYER'S QUIVER, WIRED (the seat's Q3, Q5 to Q7, Q10 and Q11, 2026-12-07). The live paths need a server; these
 * rows read the source that wires them, each with the needle's own control, and render a bow's tooltip off real content.
 */
class PlayerQuiverWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(String relative) throws IOException {
        String raw = Files.readString(MAIN.resolve(relative), StandardCharsets.UTF_8);
        return raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
    }

    private static String body(String code, String head) {
        int at = code.indexOf(head);
        assertTrue(at >= 0, "not found: " + head);
        int depth = 0;
        for (int i = code.indexOf('{', at); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(at, i + 1);
        }
        throw new AssertionError("unbalanced: " + head);
    }

    /** Q6: at a quit his quiver is cached BEFORE the profile saves; at a stop, BEFORE saveAllAndClear. */
    @Test
    void theQuitAndTheStopCacheHisQuiverBeforeTheProfileSaves() throws IOException {
        String quit = body(code("listener/RpgListeners.java"), "public void onQuit(");
        int cached = quit.indexOf("adapters.quivers().onQuit(playerId, event.getPlayer().getName());");
        int saved = quit.indexOf("profiles.onQuit(playerId);");
        assertTrue(cached >= 0 && saved >= 0 && cached < saved, "quit: quiver at " + cached + ", profile at " + saved);
        String disable = body(code("RpgPlugin.java"), "public void onDisable()");
        int all = disable.indexOf("adapters.quivers().saveAll();");
        int flush = disable.indexOf("profiles.saveAllAndClear()");
        assertTrue(all >= 0 && flush >= 0 && all < flush, "stop: quiver at " + all + ", profile at " + flush);
        assertTrue(code("RpgPlugin.java").contains("adapters.quivers().bind(io.github.butterflysmp.rpg.paper.weapon"
                + ".PlayerQuivers.Profiles.over(profiles));"), "bound to his profile at enable");
    }

    /**
     * Q6: A DEATH CHANGES NOTHING, and only the quit and the stop save it: the two calls are in exactly those two files,
     * and the death and respawn handlers call nothing on his quiver.
     */
    @Test
    void nothingButTheQuitAndTheStopSavesIt_andADeathTouchesNothing() throws IOException {
        TreeSet<String> savers = new TreeSet<>();
        int scanned = 0;
        try (var walk = Files.walk(MAIN)) {
            for (Path f : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                scanned++;
                String c = Files.readString(f, StandardCharsets.UTF_8)
                        .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
                if (c.contains("quivers().onQuit(") || c.contains("quivers().saveAll(")) savers.add(f.getFileName().toString());
            }
        }
        assertTrue(scanned > 100, "only " + scanned + " scanned");
        assertEquals(new TreeSet<>(List.of("RpgListeners.java", "RpgPlugin.java")), savers);
        String listeners = code("listener/RpgListeners.java");
        // EVERY handler of a player's death or respawn, found by its event type: none touches his quiver.
        var heads = java.util.regex.Pattern.compile("public void \\w+\\((PlayerDeathEvent|PlayerRespawnEvent) event\\)")
                .matcher(listeners);
        List<String> read = new ArrayList<>();
        while (heads.find()) {
            assertFalse(body(listeners, heads.group()).contains("quivers()"), heads.group() + " touches his quiver");
            read.add(heads.group());
        }
        assertTrue(read.size() >= 5, "the control: the death and respawn handlers were found and read: " + read);
    }

    /**
     * THE THIRD SAVER (the seat's S1, 2026-12-11): the timed save's pull. {@link #nothingButTheQuitAndTheStopSavesIt_andADeathTouchesNothing}
     * scans for {@code onQuit} and {@code saveAll} only, so it cannot see this one; this does. The pull is called in
     * exactly one file, once: {@code RpgPlugin}'s binding of {@code ProfileService.bindFlushPulls}.
     */
    @Test
    void theTimedPullIsCalledOnlyInThePluginsFlushBinding() throws IOException {
        TreeSet<String> pullers = new TreeSet<>();
        int calls = 0;
        try (var walk = Files.walk(MAIN)) {
            for (Path f : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String c = Files.readString(f, StandardCharsets.UTF_8)
                        .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
                for (int i = c.indexOf("quivers().pull("); i >= 0; i = c.indexOf("quivers().pull(", i + 1)) {
                    pullers.add(f.getFileName().toString());
                    calls++;
                }
            }
        }
        assertEquals(new TreeSet<>(List.of("RpgPlugin.java")), pullers);
        assertEquals(1, calls, "one call, the binding");
        assertTrue(code("RpgPlugin.java").contains("profiles.bindFlushPulls("), "inside the flush's binding");
    }

    /**
     * Q1: every WRITE of a bow's rounds goes through PlayerQuivers.write, called only from Quivers and /rpg rounds, or
     * (2026-12-23) through PlayerQuivers.refill, called only from the refill pass.
     */
    @Test
    void everyWriteOfHisRoundsIsInQuiversOrTheRoundsCommand() throws IOException {
        TreeSet<String> writers = new TreeSet<>();
        TreeSet<String> refillers = new TreeSet<>();
        try (var walk = Files.walk(MAIN)) {
            for (Path f : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String c = Files.readString(f, StandardCharsets.UTF_8)
                        .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
                if (c.contains("quivers().write(")) writers.add(f.getFileName().toString());
                if (c.contains("quivers().refill(")) refillers.add(f.getFileName().toString());
            }
        }
        assertEquals(new TreeSet<>(List.of("Quivers.java", "RpgCommand.java")), writers);
        assertEquals(new TreeSet<>(List.of("QuiverRefillSystem.java")), refillers);
    }

    /**
     * THE REFILL PASS IS WIRED (u8/e-bow-refill, B2, B3, B5a, B8; Ben, 2026-12-23), as text, because each needs a live player:
     * a join and a respawn start it, a quit ends it BEFORE his quiver is saved and forgotten, his two hands are read where the
     * rules say, the Nexus slot is redrawn on a change only, and the reconcile loop marks his size read after BOTH of its
     * quiver terms and nowhere else.
     */
    @Test
    void theRefillPassIsWired() throws IOException {
        String listeners = code("listener/RpgListeners.java");
        assertEquals(1, count(listeners, "quiverRefill.onJoin(event.getPlayer());"));
        assertEquals(1, count(listeners, "quiverRefill.onRespawn(event.getPlayer());"));
        String quit = body(listeners, "public void onQuit(");
        int ends = quit.indexOf("quiverRefill.onQuit(playerId);");
        assertTrue(ends >= 0 && ends < quit.indexOf("adapters.quivers().onQuit("), "the loop ends first: " + ends);
        assertEquals(1, count(code("RpgPlugin.java"), "listeners.bindQuiverRefill("));

        String system = code("weapon/QuiverRefillSystem.java");
        assertTrue(system.contains("new OnlinePlayerTaskTarget(player, scheduler, adapters.log())"), "join to quit, deaths included");
        assertTrue(system.contains("static final int REFILL_PERIOD_TICKS = 1;"));
        assertTrue(system.contains("player.hasActiveItem() && isBow(definition(player.getActiveItem())"), "B3's read");
        assertTrue(body(system, "public static int rate(").contains("getItemInMainHand()"), "B4: the main hand");
        assertFalse(system.contains("OffHand"), "and only that");
        assertTrue(system.contains("if (change != QuiverRefill.Change.NONE) NexusMirror.redraw(player, adapters);"), "B8");

        String health = code("health/PlayerHealthSystem.java");
        int flat = health.indexOf("stats.reconcileQuiverSizeModifiers(");
        int percent = health.indexOf("stats.reconcileQuiverSizePercentModifiers(");
        int marked = health.indexOf("stats.quiverSizeConverged(id);");
        assertTrue(flat >= 0 && percent > flat && marked > percent, flat + " " + percent + " " + marked);
        assertEquals(1, count(health, "quiverSizeConverged("));
        assertTrue(code("adapter/AdapterContext.java").contains("id -> stats.quiverSizeReady(id)"));
    }

    /**
     * Q3 and Q7: the shot gate and the spend ask "uses a store at all", and Quivers branches each public method on the
     * weapon's store before anything else reads the item. RESTATED 2026-12-23 (Ben: "Left-click does nothing on a bow."): the
     * gate asks {@code usesRounds} (it was {@code hasReload}, which a bow no longer answers), and a bow's reload arms return
     * at once.
     */
    @Test
    void theShotAndTheSpendAskUsesAStore_andQuiversBranchesFirst() throws IOException {
        String fire = code("weapon/WeaponFire.java");
        assertEquals(2, count(fire, "if (weapon.usesRounds() && !input.equals(\"left_click\")) {"));
        assertEquals(0, count(fire, "weapon.hasQuiver() && !input.equals(\"left_click\")"), "the old gate is gone");
        String quivers = code("weapon/Quivers.java");
        for (String head : List.of("public static Optional<CastResult> resolveForShot(", "public static void settleMaturedReload(",
                "public static void spendRounds(", "public static boolean beginReload(")) {
            String b = body(quivers, head);
            int branch = b.indexOf("weapon.roundStore().players()");
            int item = b.indexOf("getItemInMainHand()");
            assertTrue(branch >= 0 && item > branch, head + ": the store is asked before the item is read");
        }
        assertTrue(body(quivers, "public static boolean tryReloadHeldWeapon(").contains(".filter(WeaponDefinition::hasReload)"));
        assertTrue(body(quivers, "public static boolean beginReload(").contains("if (weapon.roundStore().players()) return false;"),
                "B1: a left-click begins nothing on a bow");
        assertTrue(body(quivers, "public static void settleMaturedReload(").contains("if (weapon.roundStore().players()) return;"));
        assertFalse(quivers.contains("beginPlayerReload"), "the player's reload is gone");
    }

    /**
     * Q11: A BOW'S OLD QUIVER KEYS ARE NEVER READ. The player's half of Quivers names no item key and no QuiverItems
     * reader; the mirror asks the store before it reads a stamped count. (Until 2026-12-23 the cue read the player's deadline
     * for a bow; a bow books no cue now, so the cue and the sweep ask nothing of his quiver.)
     */
    @Test
    void aBowsOldQuiverKeysAreNeverRead() throws IOException {
        String quivers = code("weapon/Quivers.java");
        String players = quivers.substring(quivers.indexOf("playerQuiver(Player player,"),
                quivers.indexOf("private static void finishReload("));
        assertTrue(players.contains("adapters.quivers()"), "the control: the player's half was found");
        assertFalse(players.contains("QuiverItems."), "the player's half reads an item key");
        assertFalse(players.contains("keys.quiver"), "the player's half names an item key");
        assertFalse(players.contains("stateOf("), "the player's half reads the item's state");
        String mirror = body(code("nexus/NexusMirror.java"), "static java.util.OptionalInt heldRounds(");
        int asks = mirror.indexOf("roundStore().players()");
        int stamped = mirror.indexOf("QuiverItems.loadedIn(");
        assertTrue(asks >= 0 && stamped > asks, "the mirror asks the store first");
        for (String magazines : List.of("weapon/QuiverReloadCue.java", "weapon/QuiverSweep.java")) {
            assertFalse(code(magazines).contains("quivers()"), magazines);
        }
    }

    /**
     * Q10 and Q11, RENDERED off the shipped content: a bow carrying an old stamp of 5 out of 8 renders NO store line, and
     * its tooltip is the tooltip of a bow with no stamp at all: the stale count neither adds nor subtracts. The control:
     * the Crossbow with the same stamp renders "Magazine: 5/8".
     */
    @Test
    void aBowsTooltipHasNoStoreLine_evenWithAStaleStamp() {
        var content = TrueTooltipsConsistencyTest.load();
        for (WeaponDefinition bow : content.weapons()) {
            if (!bow.roundStore().players()) continue;
            List<String> stale = plain(WeaponLore.build(bow, content.elements(), OptionalInt.of(5), OptionalInt.of(8),
                    OptionalInt.empty()));
            List<String> clean = plain(WeaponLore.build(bow, content.elements(), OptionalInt.empty(), OptionalInt.empty(),
                    OptionalInt.empty()));
            assertEquals(clean, stale, bow.id());
            assertTrue(stale.stream().noneMatch(l -> l.startsWith("Quiver:") || l.startsWith("Magazine:")), bow.id() + stale);
        }
        WeaponDefinition crossbow = content.weapons().stream().filter(w -> w.id().equals("crossbow")).findFirst().orElseThrow();
        assertTrue(plain(WeaponLore.build(crossbow, content.elements(), OptionalInt.of(5), OptionalInt.of(8),
                OptionalInt.empty())).contains("Magazine: 5/8"), "the control");
    }

    /**
     * Q9, Q10, Q12: WITH A BOW HELD, EVERY READOUT AND THE PLUME'S CAP READ HIS QUIVER, each asking the store before the
     * item: the Plume's cap (his rounds, through the one read), the stats bar's field (his count out of his capacity),
     * {@code /rpg stats} (his capacity), and {@code /rpg rounds} (his count, set as a write: clamped).
     */
    @Test
    void theCapTheReadoutsAndTheRoundsCommandReadHisQuiverWithABowHeld() throws IOException {
        String cap = body(code("weapon/PlumeDraw.java"), "private int cap(WeaponDefinition weapon, Player player)");
        assertTrue(cap.indexOf("Quivers.playerQuiver(player, adapters)") >= 0
                && cap.indexOf("Quivers.playerQuiver(player, adapters)") < cap.indexOf("weapon.hasQuiver()"), cap);
        String bar = body(code("hud/StatsBarSystem.java"), "private Optional<Field> heldMagazine(Player player)");
        assertTrue(bar.indexOf("Quivers.playerQuiver(player, adapters)") >= 0
                && bar.indexOf("Quivers.playerQuiver(player, adapters)") < bar.indexOf("Quivers.stateOf("), bar);
        assertTrue(bar.contains("adapters.quivers().capacity(player.getUniqueId())"), bar);
        assertTrue(code("hud/StatsSheetProjection.java").contains(
                "weapon.roundStore().players() ? adapters.quivers().capacity(id)"));
        String rounds = body(code("command/RpgCommand.java"), "private static int setRounds(");
        assertTrue(rounds.contains("ready = adapters.quivers().readyCapacity(id);"), rounds);
        assertTrue(rounds.indexOf("q -> q.set(count, ready)") >= 0
                && rounds.indexOf("q -> q.set(count, ready)") < rounds.indexOf("QuiverItems.setLoaded("), rounds);
        // B7: the sheet's refill line is the refill's own rate, on the bow's branch.
        String sheet = code("hud/StatsSheetProjection.java");
        assertTrue(sheet.contains("values.refillingQuiver(size, io.github.butterflysmp.rpg.paper.weapon.QuiverRefillSystem.rate(player, adapters), label);"));
    }

    /**
     * E3 (the seat, 2026-12-07): A CROSSBOW'S MAGAZINE READS NO PLAYER QUIVER STAT. The two quiver stats are read in
     * exactly two files: AdapterContext, which binds them to HIS quiver (PlayerQuivers), and /rpg's boost message, on its
     * bow branch. Every crossbow capacity site resolves through QuiverSize.magazine instead.
     */
    @Test
    void onlyHisQuiverReadsTheQuiverStats() throws IOException {
        TreeSet<String> readers = new TreeSet<>();
        try (var walk = Files.walk(MAIN)) {
            for (Path f : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String c = Files.readString(f, StandardCharsets.UTF_8)
                        .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
                if (c.contains("quiverSizeBonusValue(") || c.contains("quiverSizePercentValue(")) {
                    readers.add(f.getFileName().toString());
                }
            }
        }
        assertEquals(new TreeSet<>(List.of("AdapterContext.java", "RpgCommand.java")), readers);
        String boost = body(code("command/RpgCommand.java"), "private static int quiverSizeBoost(");
        int bow = boost.indexOf("weapon.roundStore().players()");
        int stat = boost.indexOf("quiverSizeBonusValue(");
        int crossbow = boost.indexOf("QuiverSize.magazine(");
        assertTrue(bow >= 0 && stat > bow && crossbow > stat, "the stat is read on the bow branch only");
        // M2 (2026-12-07): the crossbow's own percent, Extended Mag, is the only other term (QuiverItems.magazinePercent).
        assertTrue(code("weapon/QuiverItems.java").contains(
                "return QuiverSize.magazine(weapon.quiverSize(), magazinePercent(meta, adapters));"));
        assertTrue(code("hud/StatsSheetProjection.java").replaceAll("\\s+", " ").contains("QuiverSize.magazine(weapon.quiverSize(), "
                + "io.github.butterflysmp.rpg.paper.weapon.QuiverItems.magazinePercent( player.getInventory().getItemInMainHand(), "
                + "adapters))"), "the sheet reads the held crossbow's Extended Mag");
    }

    /**
     * M2 (the seat, 2026-12-07): EXTENDED MAG IS READ OFF THE CROSSBOW'S OWN ITEM, AND IT IS EXTENDED MAG THAT IS READ.
     * Both overloads of {@code QuiverItems.magazinePercent} total the MAGAZINE_SIZE effect, and nothing else in main code
     * totals it. Measured before this row existed: pointing one overload at QUIVER_SIZE reddened nothing (M2T).
     */
    @Test
    void theCrossbowsPercentIsExtendedMagOffItsOwnItem() throws IOException {
        String items = code("weapon/QuiverItems.java");
        for (String head : List.of("public static double magazinePercent(ItemMeta meta, AdapterContext adapters)",
                "public static double magazinePercent(ItemStack item, AdapterContext adapters)")) {
            String b = body(items, head);
            assertTrue(b.contains("EnchantEffect.MAGAZINE_SIZE)"), head + b);
            assertFalse(b.contains("QUIVER_SIZE"), head);
        }
        assertTrue(body(items, "public static double magazinePercent(ItemMeta meta, AdapterContext adapters)")
                .contains("EnchantItems.read(meta, adapters.keys())"), "off the item being written");
        TreeSet<String> readers = new TreeSet<>();
        try (var walk = Files.walk(MAIN)) {
            for (Path f : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String c = Files.readString(f, StandardCharsets.UTF_8)
                        .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
                if (c.contains("EnchantEffect.MAGAZINE_SIZE")) readers.add(f.getFileName().toString());
            }
        }
        assertEquals(new TreeSet<>(List.of("QuiverItems.java")), readers);
    }

    private static List<String> plain(List<Component> lore) {
        List<String> out = new ArrayList<>();
        for (Component c : lore) out.add(PlainTextComponentSerializer.plainText().serialize(c));
        return out;
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }
}
