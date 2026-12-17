package io.github.butterflysmp.rpg.paper.mining;

import io.github.butterflysmp.rpg.core.mining.ClickOutcome;
import io.github.butterflysmp.rpg.core.mining.Payout;
import io.github.butterflysmp.rpg.core.mining.WallFace;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Wiring that no unit test can exercise without a server, pinned by reading the source
 * (PLAN-mining.md 5.4). Every scan is bounded STRUCTURALLY (the next line, or one named file), never
 * by a line count, and each has a positive control so a needle that stopped matching reads red.
 */
class MiningWiringSignatureTest {

    private static final Path MAIN = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static List<String> lines(String rel) throws IOException {
        return Files.readAllLines(MAIN.resolve(rel), StandardCharsets.UTF_8);
    }

    private static int indexOf(List<String> lines, String needle) {
        int found = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains(needle)) {
                assertEquals(-1, found, "'" + needle + "' must appear exactly once");
                found = i;
            }
        }
        assertTrue(found >= 0, "'" + needle + "' not found: the needle is stale, so this check reads nothing");
        return found;
    }

    @Test
    void theMiningBranchIsGatedByTheDevRuleOnTheLineAfterItsLiteral() throws IOException {
        // The seat's ruling, 2026-11-14: Permissions.DEV AND the dev-server marker, for the WHOLE branch. Anchored at
        // both ends (the closing parens), so a widened or narrowed call cannot keep matching.
        List<String> cmd = lines("command/RpgCommand.java");
        int at = indexOf(cmd, "Commands.literal(\"mining\")");
        assertEquals(".requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))",
                cmd.get(at + 1).strip(), "the whole /rpg mining branch is DEV AND dev-server only");
        // Mutation: move the requires below .executes(MiningDevCommand::usage) -> reddens.
    }

    @Test
    void theMiningRuleIsTheDevPermissionAndADevServerAndNothingElse() {
        assertTrue(MiningDevCommand.permitted(true, true), "an op on a dev server");
        assertFalse(MiningDevCommand.permitted(true, false), "an op on a server dev-server.sh did not boot: absent");
        assertFalse(MiningDevCommand.permitted(false, true), "a non-op on a dev server: absent, as before");
        assertFalse(MiningDevCommand.permitted(false, false));
        // Nothing else: the rule takes no world, player count or game mode (the selftest's RUN conditions).
        assertEquals(2, java.util.Arrays.stream(MiningDevCommand.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("permitted")).findFirst().orElseThrow().getParameterCount());
    }

    @Test
    void theDevMarkerIsDefinedOnceReadOnceAndHandedToBothGuards() throws IOException {
        // The seat: reuse the selftest's ONE definition of the property, do not add a second. Scanned over every main
        // source file: the property NAME appears as a literal once (SelfTestGuard), and it is READ once (RpgPlugin).
        List<String> literals = new ArrayList<>();
        List<String> reads = new ArrayList<>();
        int scanned = 0;
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                scanned++;
                for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    String code = line.strip();
                    if (code.startsWith("*") || code.startsWith("//") || code.startsWith("/*")) continue;   // prose
                    if (code.contains("\"rpg.dev\"")) literals.add(f.getFileName() + ": " + code);
                    if (code.contains("Boolean.getBoolean(")) reads.add(f.getFileName() + ": " + code);
                }
            }
        }
        assertTrue(scanned > 100, "the scan reached the paper sources (" + scanned + " files)");
        assertEquals(List.of("SelfTestGuard.java: public static final String DEV_PROPERTY = \"rpg.dev\";"), literals);
        assertEquals(List.of("RpgPlugin.java: boolean devServer = Boolean.getBoolean(SelfTestGuard.DEV_PROPERTY);"), reads);

        List<String> plugin = lines("RpgPlugin.java");
        indexOf(plugin, "buildCommit(), devServer, ScenarioLoader.load(this::getResource), mobElements,");
        indexOf(plugin, "fireCadence, vaults, mining, souls, devServer);");   // souls joined the call, S10 2026-11-28
        // Mutations: give RpgCommand its own Boolean.getBoolean, or pass true to build() -> reddens.
    }

    @Test
    void theBlockDamageHandlerIsNotIgnoreCancelled() throws IOException {
        // The stone handler may cancel the same event first; the patch block must still be judged.
        List<String> listeners = lines("listener/RpgListeners.java");
        int at = indexOf(listeners, "public void onMiningBlockDamage(BlockDamageEvent event)");
        assertEquals("@EventHandler", listeners.get(at - 1).strip());
    }

    @Test
    void miningInstallsNoPacketListener() throws IOException {
        // THREADING: slice 1 reads its input from a Bukkit event, so nothing of mining runs on a Netty
        // thread. A PacketListener in the mining package would be a new Netty-thread surface.
        List<String> offenders = new ArrayList<>();
        int scanned = 0;
        try (Stream<Path> files = Files.list(MAIN.resolve("mining"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                scanned++;
                String src = Files.readString(f, StandardCharsets.UTF_8);
                for (String token : List.of("PacketListenerBase", "PacketListener", "onPacketReceive", "registerListener")) {
                    if (src.contains(token)) offenders.add(f.getFileName() + ": " + token);
                }
            }
        }
        assertTrue(scanned >= 4, "the scan reached the mining package (" + scanned + " files)");
        assertEquals(List.of(), offenders);
        // Positive control: the spike's listener carried the token this scan looks for.
        assertTrue("final class MineSpikeListener extends PacketListenerBase".contains("PacketListenerBase"));
    }

    @Test
    void thePopupsAndMiningShareOneEntityIdCounter() throws IOException {
        List<String> plugin = lines("RpgPlugin.java");
        int built = indexOf(plugin, "new PopupEntityIds()");
        assertTrue(plugin.get(built).contains("this.fakeEntityIds = new PopupEntityIds();"), plugin.get(built));
        indexOf(plugin, "new PacketDamagePopupSender(), elements, fakeEntityIds)");
        indexOf(plugin, "new MiningPack(getLogger()), fakeEntityIds,");
        // Mutation: give mining its own new PopupEntityIds() -> "exactly once" reddens.
    }

    /** Lines from {@code from} up to the next line that closes a block at {@code indent}. */
    private static List<String> blockAt(List<String> lines, int from, String indent) {
        int end = from + 1;
        while (!lines.get(end).equals(indent + "}")) end++;
        return lines.subList(from, end + 1);
    }

    @Test
    void showReArmsTheRegrowthTaskWhenItFindsThePatchRegrowing() throws IOException {
        // The seat's D1: a rejoin's chunk load reaches show(), finds the patch regrowing, and must
        // schedule the task the quit dropped. Bounded by the if-block's own closing brace.
        List<String> svc = lines("mining/MiningService.java");
        int at = indexOf(svc, "if (patch.isEmpty()) {");
        List<String> branch = blockAt(svc, at, "        ");
        assertTrue(branch.stream().anyMatch(l -> l.strip().equals("ensureRegrowthTask(player, slot);")), branch.toString());
        assertTrue(branch.size() < 10, "the brace scan found the if's own close: " + branch.size());
        // Mutation: delete the ensureRegrowthTask call in that branch -> reddens.
    }

    @Test
    void aQuitForgetsTheSessionsRegrowthTasks() throws IOException {
        List<String> svc = lines("mining/MiningService.java");
        int at = indexOf(svc, "public void onQuit(Player player) {");
        List<String> body = blockAt(svc, at, "    ");
        assertTrue(body.stream().anyMatch(l -> l.strip().startsWith("book.forgetSession(player.getUniqueId());")), body.toString());
    }

    // --- S1-c: the DENIED hold on the action bar, and the logged place refusals --------------------

    @Test
    void inAHoldTheStatsBarReSendsTheHeldMessageAndDrawsNothingElse() throws IOException {
        // The seat's ruling 1: on each beat inside a hold, RE-SEND the held message, and return before
        // the stats line is drawn. Bounded by the case's own next two lines.
        List<String> bar = lines("hud/StatsBarSystem.java");
        int at = indexOf(bar, "case ActionBarHolds.Beat.Held<Component> held -> {");
        // RESTATED 2026-12-12 (the cooldown-lines brief, L2): held.hold().message() -> held.message(), the text drawn at this beat
        // (a fixed notice's own; a cooldown line's live text).
        assertEquals("player.sendActionBar(held.message());", bar.get(at + 1).strip(), "the re-send");
        assertEquals("return true;", bar.get(at + 2).strip(), "and nothing else this beat");
        // Mutations: delete the re-send, or the return (the stats line would overwrite it) -> reddens.
    }

    @Test
    void aQuitEndsTheHold() throws IOException {
        List<String> bar = lines("hud/StatsBarSystem.java");
        int at = indexOf(bar, "public void onQuit(UUID playerId) {");
        List<String> body = blockAt(bar, at, "    ");
        assertTrue(body.stream().anyMatch(l -> l.strip().startsWith("holds.clear(playerId);")), body.toString());
    }

    @Test
    void deniedTakesTheBarForTheNamedTicksAndSendsAtOnce() throws IOException {
        List<String> svc = lines("mining/MiningService.java");
        assertEquals("case ClickOutcome.Denied denied -> deny(player, slot, ore.get(), tick);",
                svc.get(indexOf(svc, "case ClickOutcome.Denied denied ->")).strip());
        int at = indexOf(svc, "private void deny(Player player, Slot slot, OreDefinition ore, long tick) {");
        List<String> body = blockAt(svc, at, "    ");
        String joined = String.join("\n", body);
        assertTrue(joined.contains("MiningNotices.DENIED_HOLD_TICKS"), "the ONE named value (ruling 3)");
        assertTrue(joined.contains("MiningNotices.DENIED_TEXT"), joined);
        // RESTATED 2026-12-12 (the notice-holds brief's H1): "player.sendActionBar(text);" after holds.hold(...) became the one
        // door's send, which holds and sends at once (ActionBarNoticesTest executes that order).
        assertTrue(body.stream().anyMatch(l -> l.strip().startsWith("ActionBarHolds.Hold<Component> hold = notices.send(player, text, \"denied\", tick,")), "held and sent at once");
        assertTrue(body.stream().noneMatch(l -> l.contains("sendActionBar(")), "no direct send");
        assertTrue(body.stream().noneMatch(l -> l.matches(".*[^A-Za-z_]30[^0-9].*")), "no literal 30 at the call site");
        // Mutation: replace MiningNotices.DENIED_HOLD_TICKS with 30 -> reddens twice over.
    }

    @Test
    void everyPlaceRefusalIsLoggedWithItsChatText() throws IOException {
        List<String> svc = lines("mining/MiningService.java");
        List<String> place = blockAt(svc, indexOf(svc, "public Component place(Player player, String oreId, String sizeId) {"), "    ");
        long refusals = place.stream().filter(l -> l.contains("return refuse(player, ")).count();
        assertEquals(8, refusals, "every refusal in place() goes through refuse(): the 8 counted when S1-c wired it");
        assertTrue(place.stream().noneMatch(l -> l.contains("return error(")), "no refusal bypasses the log");
        List<String> refuse = blockAt(svc, indexOf(svc, "private Component refuse(Player player, String text) {"), "    ");
        assertEquals("log.info(MiningTraceLine.placeRefused(player.getName(), text));", refuse.get(1).strip());
        // Mutation: refuse() without its log line -> reddens.
    }

    // --- S2: the two sound rulings, the outside rule and the roll command -------------------------

    @Test
    void theDeniedSoundPlaysOnlyWhenNoHoldWasLiveAskedBeforeTheNewHold() throws IOException {
        // The seat's ruling 8. isLive must be asked BEFORE hold() replaces the old hold, or the new hold
        // is always live and the sound never plays. Bounded by deny's own closing brace.
        List<String> svc = lines("mining/MiningService.java");
        List<String> body = blockAt(svc, indexOf(svc, "private void deny(Player player, Slot slot, OreDefinition ore, long tick) {"), "    ");
        int asked = indexOfIn(body, "boolean noLiveHold = !holds.isLive(player.getUniqueId(), tick);");
        // RESTATED 2026-12-12 (H1): the new hold starts in the door's send, not in holds.hold(player.getUniqueId(), ...).
        int held = indexOfIn(body, "ActionBarHolds.Hold<Component> hold = notices.send(player, text, \"denied\", tick,");
        assertTrue(asked < held, "isLive is asked before the new hold: " + body);
        indexOfIn(body, "if (noLiveHold) playAt(player, slot, ore.deniedSound());");
        // Mutations: move the isLive line below hold() -> reddens; drop "if (noLiveHold)" -> reddens.
    }

    @Test
    void aMissPlaysItsSoundOnlyWhenTheCooldownAllowsIt() throws IOException {
        // The seat's ruling 9. The rule is core's (MissSoundCooldownTest); this pins that the paper side
        // asks it for a MISS only, and plays only on its yes.
        List<String> svc = lines("mining/MiningService.java");
        assertEquals("boolean missPlayed = outcome instanceof ClickOutcome.Miss && missSounds.tryPlay(player.getUniqueId(), tick);",
                svc.get(indexOf(svc, "boolean missPlayed =")).strip());
        assertEquals("case ClickOutcome.Miss miss -> { if (missPlayed) playAt(player, slot, ore.get().missSound()); }",
                svc.get(indexOf(svc, "case ClickOutcome.Miss miss ->")).strip());
    }

    @Test
    void aClickOutsideThePatchIsTracedAndReturnsBeforeAnySound() throws IOException {
        // The seat's ruling 4: judged as nothing. The branch logs its own line and returns; it plays
        // nothing. Bounded by the if-block's own closing brace.
        List<String> svc = lines("mining/MiningService.java");
        List<String> branch = blockAt(svc, indexOf(svc, "if (judged.isEmpty()) {"), "        ");
        assertTrue(branch.stream().anyMatch(l -> l.contains("MiningTraceLine.clickOutside(")), branch.toString());
        assertEquals("return;", branch.get(branch.size() - 2).strip(), branch.toString());
        assertTrue(branch.stream().noneMatch(l -> l.contains("playAt(") || l.contains("playSound(")), branch.toString());
    }

    @Test
    void theRollCommandIsInsideTheDevGatedMiningBranch() throws IOException {
        // The seat's ruling 7: Permissions.DEV like the others. Every /rpg mining child sits under the one
        // literal whose next line requires DEV (pinned above); roll's literal lies between it and pack's.
        List<String> cmd = lines("command/RpgCommand.java");
        int mining = indexOf(cmd, "Commands.literal(\"mining\")");
        int roll = indexOf(cmd, "Commands.literal(\"roll\")");
        int pack = indexOf(cmd, "Commands.literal(\"pack\")");
        assertTrue(mining < roll && roll < pack, "roll is a child of /rpg mining: " + mining + " < " + roll + " < " + pack);
        assertEquals(".executes(ctx -> MiningDevCommand.roll(ctx, mining,", cmd.get(roll + 3).strip());
    }

    @Test
    void theRollCommandLogsAlwaysOnSuccessAndOnEveryRefusal() throws IOException {
        List<String> svc = lines("mining/MiningService.java");
        List<String> roll = blockAt(svc, indexOf(svc, "public Component roll(Player player, String sizeId) {"), "    ");
        assertTrue(roll.stream().anyMatch(l -> l.strip().startsWith("log.info(MiningTraceLine.roll(")), roll.toString());
        assertTrue(roll.stream().noneMatch(l -> l.contains("return error(")), "no refusal bypasses the log");
        assertEquals(4, roll.stream().filter(l -> l.contains("return refuseRoll(player, ")).count(),
                "the four refusals counted when S2 wired it");
        List<String> refuse = blockAt(svc, indexOf(svc, "private Component refuseRoll(Player player, String text) {"), "    ");
        assertEquals("log.info(MiningTraceLine.rollRefused(player.getName(), text));", refuse.get(1).strip());
    }

    private static int indexOfIn(List<String> body, String exact) {
        int found = -1;
        for (int i = 0; i < body.size(); i++) {
            if (body.get(i).contains(exact)) {
                assertEquals(-1, found, "'" + exact + "' must appear exactly once");
                found = i;
            }
        }
        assertTrue(found >= 0, "'" + exact + "' not found in " + body);
        return found;
    }

    // --- MiningService's pure helpers -----------------------------------------------------------

    @Test
    void wallFacesMapToBlockFacesBothWaysAndUpAndDownAreRefused() {
        for (WallFace f : WallFace.values()) {
            assertEquals(f, MiningService.toWallFace(MiningService.toBlockFace(f)), f.name());
        }
        assertNull(MiningService.toWallFace(BlockFace.UP));
        assertNull(MiningService.toWallFace(BlockFace.DOWN));
        assertEquals(BlockFace.NORTH, MiningService.toBlockFace(WallFace.NORTH));
    }

    @Test
    void outcomeNamesAreTheTraceLinesWords() {
        assertEquals("HIT", MiningService.name(new ClickOutcome.Hit(0, 1)));
        assertEquals("BROKE", MiningService.name(new ClickOutcome.Broke(1, new Payout(List.of(2), 5))));
        assertEquals("MISS", MiningService.name(ClickOutcome.Miss.INSTANCE));
        assertEquals("UNCHARGED", MiningService.name(ClickOutcome.Uncharged.INSTANCE));
        assertEquals("DENIED", MiningService.name(ClickOutcome.Denied.INSTANCE));
        assertEquals("NOT_LIVE", MiningService.name(ClickOutcome.NotLive.INSTANCE));
    }

    @Test
    void theStatusOnlyLogsOurPack() {
        assertEquals(java.util.Optional.of("MINING pack status player=Ben status=SUCCESSFULLY_LOADED"),
                MiningService.packStatusLine("Ben", MiningPack.PACK_ID, "SUCCESSFULLY_LOADED"));
        assertTrue(MiningService.packStatusLine("Ben", new java.util.UUID(9, 9), "DECLINED").isEmpty(),
                "another pack's status is not ours to log");
    }

    @Test
    void theDisplayOffsetsAreTheSeatsRuledValues() {
        assertEquals(0.0005, MiningService.PATCH_OUTSET, "the seat's ruling 6");
        assertEquals(0.001, MiningService.SPOT_OUTSET, "the seat's ruling 6");
        assertEquals(3f / 16f, MiningService.SPOT_SCALE, "Ben: a 3x3 visible spot");
    }
}
