package io.github.butterflysmp.rpg.paper.party;

import io.github.butterflysmp.rpg.core.party.PartyGlow;
import io.github.butterflysmp.rpg.paper.packet.PartyGlowHolder;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PARTY GLOW'S GLUE (update 7, 2026-12-21; the seat's G2 to G8). A packet listener cannot run without a server here, so
 * its decisions live in {@link PartyGlow} (executed by {@code PartyGlowTest}) and its surface is pinned by SOURCE, as
 * {@code AmmoTooltipSourceTest} pins the ammo tooltip's: what it may import, what it must never call, and the lines the
 * threading and byte-for-byte rules rest on. Every scan has a control on a file that does the forbidden thing.
 */
class PartyGlowSourceTest {

    private static final Path MAIN = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");
    private static final Path LISTENER = MAIN.resolve("packet/PartyGlowListener.java");
    private static final Path HOLDER = MAIN.resolve("packet/PartyGlowHolder.java");
    private static final Path SERVICE = MAIN.resolve("party/PartyGlowService.java");

    /** Any Bukkit call or type, a lock, or a log: none may run on the Netty thread. */
    private static final Pattern FORBIDDEN_ON_NETTY = Pattern.compile(
            "org\\.bukkit|Bukkit\\.|synchronized|\\.lock\\(|ReentrantLock|log\\.|Logger|getLogger|bukkit\\(|"
                    + "PacketEvents\\.getAPI|sendPacket");

    private static String code(Path p) throws IOException {
        String s = Files.readString(p).replace("\r\n", "\n");   // a Windows checkout is CRLF, CI's is LF
        s = s.replaceAll("(?s)/\\*.*?\\*/", "");
        return s.replaceAll("//[^\\n]*", "");
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    // ------------------------------------------------------------------------------------------ G2: the Netty side

    @Test
    void theListenerAndItsHolderCallNothingOnBukkit_takeNoLock_andLogNothing() throws IOException {
        for (Path p : List.of(LISTENER, HOLDER)) {
            Matcher m = FORBIDDEN_ON_NETTY.matcher(code(p));
            assertFalse(m.find(), () -> p + " names a forbidden call: " + m.group());
        }
    }

    /** The control: the same scan finds Bukkit and a send in the service, which runs on the main thread. */
    @Test
    void control_theNettyScanFindsBukkitAndASendWhereTheyAre() throws IOException {
        String s = code(SERVICE);
        Matcher m = FORBIDDEN_ON_NETTY.matcher(s);
        assertTrue(m.find());
        assertTrue(s.contains("Bukkit.getOnlinePlayers()"));
        assertTrue(s.contains("sendPacket(viewer, packet)"));
    }

    @Test
    void theSnapshotIsOneVolatileReference_publishedWhole() throws IOException {
        String h = code(HOLDER);
        assertEquals(1, count(h, "volatile"), "one volatile field");
        assertEquals(1, count(h, "private volatile Map<UUID, Set<Integer>> current = Map.of();"));
        assertEquals(1, count(h, "this.current = Map.copyOf(copy);"), "an immutable copy, assigned once");
        assertEquals(1, count(code(LISTENER), "glows.glowingFor(viewer)"), "the listener reads it once per packet");
    }

    @Test
    void theHoldersSnapshotIsACopy_thatNoLaterChangeReaches() {
        UUID ben = new UUID(0, 1), ann = new UUID(0, 2);
        PartyGlowHolder h = new PartyGlowHolder();
        assertEquals(Set.of(), h.glowingFor(ben), "nothing before a publish");
        Map<UUID, Set<Integer>> m = new HashMap<>();
        Set<Integer> ids = new HashSet<>(Set.of(7));
        m.put(ben, ids);
        m.put(ann, Set.of());
        h.publish(m);
        ids.add(8);
        m.put(ann, Set.of(9));
        assertEquals(Set.of(7), h.glowingFor(ben), "the builder's later change is not seen");
        assertEquals(Set.of(), h.glowingFor(ann), "an empty set is no entry");
        assertThrows(UnsupportedOperationException.class, () -> h.glowingFor(ben).add(1), "and it cannot be changed");
    }

    @Test
    void anUntouchedPacketPassesAsItsOriginalBytes_andOnlyTheFlagsByteIsWritten() throws IOException {
        String c = code(LISTENER);
        assertEquals(1, count(c, "PacketWrapper<?> before = event.getLastUsedWrapper();"));
        assertEquals(1, count(c, "if (changed) event.markForReEncode(true);"));
        assertEquals(1, count(c, "else event.setLastUsedWrapper(before);"));
        assertEquals(1, count(c, "} finally {"), "restored in a finally, the early return included");
        assertEquals(1, count(c, "if (event.getPacketType() != PacketType.Play.Server.ENTITY_METADATA) return;"));
        // G3: the bit is only ever ADDED, through the core rule; nothing here clears a bit or writes another index.
        assertEquals(1, count(c, "byte lit = PartyGlow.withGlow(flags);"));
        assertEquals(1, count(c, "new EntityData<>(PartyGlow.FLAGS_INDEX, type, lit)"));
        assertEquals(1, count(c, "Optional<List<EntityData<?>>> lit = lit(w.getEntityMetadata());"),
                "the packet runs the same lit() PartyGlowRewriteTest executes");
        assertEquals(0, count(c, "~"), "no bit is cleared");
        // The viewer's snapshot is asked BEFORE any wrapper is made: a viewer who sees no one costs no decode.
        assertTrue(c.indexOf("if (glowing.isEmpty()) return;") < c.indexOf("new WrapperPlayServerEntityMetadata(event)"));
    }

    // ------------------------------------------------------------------------------------------ G3, G4: the main side

    @Test
    void theServersOwnGlowAndScoreboardAreNeverTouched() throws IOException {
        // R4 READS the viewer's scoreboard (getScoreboard().getEntryTeam); nothing may write one or reach the main board.
        Pattern serverSide = Pattern.compile("setGlowing\\(|getMainScoreboard|registerNewTeam|addEntry\\(|setScoreboard|"
                + "addPotionEffect|PotionEffectType\\.GLOWING|REMOVE_ENTITIES|ADD_ENTITIES");
        String s = code(SERVICE);
        Matcher m = serverSide.matcher(s);
        assertFalse(m.find(), "the service sets no server glow, touches no server scoreboard, and never sends an entry "
                + "removal the client throws on");
        // Control: the same pattern finds MobShooter's main-board team, the one server team the plugin has.
        assertTrue(serverSide.matcher(code(MAIN.resolve("health/MobShooter.java"))).find(), "control");
    }

    @Test
    void theTeamChangesNothingButTheColour() throws IOException {
        String s = code(SERVICE);
        assertEquals(1, count(s, "Component.empty(), Component.empty(), Component.empty(),"), "no name, prefix, suffix");
        assertEquals(1, count(s, "WrapperPlayServerTeams.NameTagVisibility.ALWAYS, WrapperPlayServerTeams.CollisionRule.ALWAYS,"));
        assertEquals(1, count(s, "named(colour), WrapperPlayServerTeams.OptionData.ALL);"));
        assertEquals(1, count(s, "WrapperPlayServerTeams.TeamMode.CREATE"));
        assertEquals(1, count(s, "WrapperPlayServerTeams.TeamMode.UPDATE"));
        assertEquals(1, count(s, "WrapperPlayServerTeams.TeamMode.REMOVE"));
    }

    @Test
    void theColoursAndTheTeamName() {
        assertEquals(NamedTextColor.GREEN, PartyGlowService.named(PartyGlow.Colour.GREEN));
        assertEquals(NamedTextColor.GOLD, PartyGlowService.named(PartyGlow.Colour.GOLD));
        assertEquals(NamedTextColor.RED, PartyGlowService.named(PartyGlow.Colour.RED));
        assertEquals("rpg_glow_00000000000000010000000000000002", PartyGlowService.teamName(new UUID(1, 2)));
    }

    /** G4: a player entry is on one team per client, so no other code of ours may send a team that holds one. */
    @Test
    void noOtherCodeOfOursSendsATeamPacket() throws IOException {
        List<Path> senders;
        try (var files = Files.walk(MAIN)) {
            senders = files.filter(p -> p.toString().endsWith(".java")).filter(p -> {
                try {
                    return code(p).contains("WrapperPlayServerTeams");
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).toList();
        }
        assertEquals(List.of(SERVICE), senders);
    }

    // ------------------------------------------------------------------------------------------ G5: the wiring

    @Test
    void thePartyBooksSecondConsumerFollowsTheSidebarsUnchangedCall() throws IOException {
        String p = code(MAIN.resolve("party/PartyService.java"));
        String changed = p.substring(p.indexOf("private void changed(PartyBook.Change c) {"));
        changed = changed.substring(0, changed.indexOf("\n    }") + 6);
        int sidebar = changed.indexOf("for (UUID id : c.touched()) sidebar.refreshSoon(id);");
        int glow = changed.indexOf("if (g != null) g.partyChanged(c);");
        assertTrue(sidebar >= 0 && glow > sidebar, "the sidebar's call stands, the glow follows it");
        assertTrue(p.contains("book.rejoin(player.getUniqueId());\n        PartyGlowService g = glow;\n        if (g != null) g.join(player);"));
        assertTrue(p.contains("book.quit(player.getUniqueId());\n        PartyGlowService g = glow;\n        if (g != null) g.quit(player.getUniqueId());"));
    }

    @Test
    void thePluginBuildsOneServiceAndRegistersTheListenerOnce() throws IOException {
        String plugin = code(MAIN.resolve("RpgPlugin.java"));
        assertEquals(1, count(plugin, "new io.github.butterflysmp.rpg.paper.party.PartyGlowService(adapters, parties.book(), partyGlows,"));
        assertEquals(1, count(plugin, "new io.github.butterflysmp.rpg.paper.packet.PartyGlowListener(scheduler, partyGlows)"));
        assertEquals(1, count(plugin, "parties.bindGlow(partyGlow);"));
        assertEquals(1, count(plugin, "listeners.bindPartyGlow(partyGlow);"));
        assertEquals(1, count(plugin, "if (glow != null) glow.onHealth(change);"), "the store's composite reaches it");
        String l = code(MAIN.resolve("listener/RpgListeners.java"));
        assertEquals(1, count(l, "@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)\n"
                + "    public void onPartyGlowTrack(io.papermc.paper.event.player.PlayerTrackEntityEvent event) {"));
        assertEquals(1, count(l, "if (partyGlow != null && event.getEntity() instanceof Player target) partyGlow.tracked(event.getPlayer(), target);"));
    }

    @Test
    void theSnapshotIsPublishedBeforeAnyPairIsSent() throws IOException {
        String s = code(SERVICE);
        String r = s.substring(s.indexOf("void reconcile(String why) {"));
        int publish = r.indexOf("holder.publish(ids);");
        assertTrue(publish > 0);
        assertTrue(publish < r.indexOf("for (PartyGlow.Pair p : plan.stop())"), "a stop's plain byte is not re-lit");
        assertTrue(publish < r.indexOf("for (PartyGlow.Pair p : plan.start())"));
    }

    @Test
    void aHealthChangeSchedulesOnlyWhenTheBucketMoves() throws IOException {
        String s = code(SERVICE);
        String h = s.substring(s.indexOf("public void onHealth(HealthChange change) {"));
        h = h.substring(0, h.indexOf("\n    }") + 6);
        // R2: the colour is recorded for EVERY player first; only then is the party asked, and only to schedule.
        int record = h.indexOf("PartyGlow.Colour was = heard.put(id, now);");
        int decide = h.indexOf("if (PartyGlow.bucketMoved(was, now, book.partyOf(id).isPresent())) "
                + "ctx.scheduler().onGlobal(() -> reconcile(\"health\"));");
        assertTrue(record > 0 && decide > record, "record, then decide");
        assertEquals(1, count(h, "return;"), "one return only: the non-player one, before the record");
        assertTrue(h.indexOf("if (!change.targetIsPlayer()) return;") < record);
        assertEquals(0, count(h, "isEmpty()"), "no early return for a player in no party");
    }

    /** R1: a respawn and a world change each forget his heard colour and reconcile, from handlers after the new body. */
    @Test
    void aRespawnAndAWorldChangeReconcile() throws IOException {
        String s = code(SERVICE);
        String r = s.substring(s.indexOf("public void respawned(Player player) {"));
        r = r.substring(0, r.indexOf("\n    }") + 6);
        assertEquals(1, count(r, "heard.remove(player.getUniqueId());"));
        assertEquals(1, count(r, "reconcile(\"respawn\");"));
        String w = s.substring(s.indexOf("public void changedWorld(Player player) {"));
        w = w.substring(0, w.indexOf("\n    }") + 6);
        assertEquals(1, count(w, "heard.remove(player.getUniqueId());"));
        assertEquals(1, count(w, "reconcile(\"world\");"));
        String l = code(MAIN.resolve("listener/RpgListeners.java"));
        assertEquals(1, count(l, "public void onPartyGlowRespawn(com.destroystokyo.paper.event.player.PlayerPostRespawnEvent event) {\n"
                + "        if (partyGlow != null) partyGlow.respawned(event.getPlayer());"));
        assertEquals(1, count(l, "public void onPartyGlowWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {\n"
                + "        if (partyGlow != null) partyGlow.changedWorld(event.getPlayer());"));
    }

    /** R3 (a): every send runs inside a guard, and the failures of one reconcile are reported once. */
    @Test
    void everySendIsGuarded_andAFailureIsReportedOncePerReconcile() throws IOException {
        String s = code(SERVICE);
        assertEquals(3, count(s, "() -> send(viewer,"), "team remove, create and update, each in a guard");
        String f = s.substring(s.indexOf("private static void sendFlags("));
        f = f.substring(0, f.indexOf("\n    }") + 6);
        assertTrue(f.indexOf("guarded(viewer,") < f.indexOf("send(viewer, new WrapperPlayServerEntityMetadata("),
                "the flags send is inside its guard");
        assertEquals(4, count(s, "send(viewer,"), "the three above and the one in sendFlags: no unguarded send");
        String g = s.substring(s.indexOf("private static void guarded("));
        g = g.substring(0, g.indexOf("\n    }") + 6);
        assertEquals(1, count(g, "} catch (RuntimeException e) {"));
        assertEquals(1, count(s, "failures.report(why);"), "the reconcile reports once, at its end");
        assertEquals(1, count(s, "if (count++ == 0) {"), "only the first failure is kept for the line");
        assertEquals(1, count(s, "java.util.logging.Level.WARNING"));
    }

    /** R3 (b): the disable stops every shown pair, and is called from the plugin's disable. */
    @Test
    void aDisableStopsEveryPair() throws IOException {
        String s = code(SERVICE);
        String d = s.substring(s.indexOf("public void onDisable() {"));
        d = d.substring(0, d.indexOf("\n    }\n") + 6);
        assertEquals(1, count(d, "for (UUID t : targets.keySet()) stopPair(viewer, t, failures);"));
        assertEquals(1, count(d, "holder.publish(Map.of());"));
        assertEquals(1, count(d, "if (PacketEvents.getAPI() == null || PacketEvents.getAPI().isTerminated()) {"));
        String plugin = code(MAIN.resolve("RpgPlugin.java"));
        String dis = plugin.substring(plugin.indexOf("public void onDisable() {"));
        assertEquals(1, count(dis, "if (partyGlow != null) partyGlow.onDisable();"));
    }

    /** R4: the viewer's own scoreboard is asked at every reconcile, and its answer reaches the pure view. */
    @Test
    void aTargetOnTheViewersTeamIsAskedEveryReconcile() throws IOException {
        String s = code(SERVICE);
        String r = s.substring(s.indexOf("void reconcile(String why) {"));
        assertEquals(1, count(r, "book::sameParty, onATeam, colours::get);"));
        assertEquals(1, count(s, "return viewer != null && target != null && viewer.getScoreboard().getEntryTeam(target.getName()) != null;"));
        assertEquals(1, count(r, "trace(\"stop\", p, team ? \"on-a-team\" : why);"));
    }

    /** G7 (CLAUDE.md invariant 3): no static field holds players; every map is the one service's own. */
    @Test
    void noStaticFieldHoldsAPlayer() throws IOException {
        Pattern staticField = Pattern.compile("(?m)^\\s+(private |public |protected )?static (final )?(Map|Set|List)<");
        for (Path p : List.of(SERVICE, HOLDER, LISTENER)) assertFalse(staticField.matcher(code(p)).find(), p.toString());
        // Control: the pattern finds a static map where one is declared.
        assertTrue(staticField.matcher("class X {\n    private static final Map<UUID, Integer> m = null;\n}").find());
    }

    // ------------------------------------------------------------------------------------------ G8: the lines

    @Test
    void theLinesByNamedFields() {
        assertEquals("PARTYGLOW start viewer=Ben target=Ann why=joined colour=gold tick=812",
                PartyGlowService.pairLine("start", "Ben", "Ann", "joined", PartyGlow.Colour.GOLD, 812));
        assertEquals("PARTYGLOW stop viewer=Ann target=Ben why=left colour=green tick=9",
                PartyGlowService.pairLine("stop", "Ann", "Ben", "left", PartyGlow.Colour.GREEN, 9));
        assertEquals("PARTYGLOW bucket target=Ann from=green to=red fraction=0.2500 tick=40",
                PartyGlowService.bucketLine("Ann", PartyGlow.Colour.GREEN, PartyGlow.Colour.RED, 0.25, 40));
    }

    @Test
    void theLinesAreTracedOnlyUnderTheSwitch() throws IOException {
        String s = code(SERVICE);
        assertEquals(2, count(s, "ctx.log().info("), "the pair line and the bucket line");
        assertEquals(1, count(s, "if (!tracing.getAsBoolean()) return;"));
        assertEquals(1, count(s, "if (was != null && was != c && tracing.getAsBoolean()) {"));
    }
}
