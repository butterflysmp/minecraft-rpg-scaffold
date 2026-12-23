package io.github.butterflysmp.rpg.paper.loot;

import io.github.butterflysmp.rpg.core.loot.WorldDropEvent;
import io.github.butterflysmp.rpg.core.loot.WorldDropKind;
import io.github.butterflysmp.rpg.core.loot.WorldDropRule;
import io.github.butterflysmp.rpg.core.loot.WorldDrops;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * X1 (the seat's gate brief "THE SECOND UPDATE'S ONE GATE" and its Amendment 1, M5, 2026-12-15): the dev-only
 * {@code /rpg loot force on|off}. EXECUTED on the service itself (a service needs no server: its constructor only stores
 * what it is handed): off when built, refused and unchanged off a dev server, and while on every hook's draw is core's
 * {@link WorldDrops#EVERY_RULE_LANDS}, which lands every applicable rule through core's own {@link WorldDrops#decide}.
 * The command's half is a source scan: {@code force} hangs under the ONE gated loot node and reaches the switch only
 * through the {@code Forcer} it is handed.
 *
 * <p>MUTATIONS (run before this PR was pushed, each red here): the switch answering off a dev server (the refusal
 * removed); and, in {@code WorldDropWiringSignatureTest}, a hook that ignores the switch.
 */
class WorldDropForceTest {

    private static final class Lines extends Handler {
        final List<String> lines = new ArrayList<>();

        @Override
        public void publish(LogRecord r) {
            lines.add(r.getMessage());
        }

        @Override
        public void flush() { }

        @Override
        public void close() { }
    }

    private static Lines lines;

    private static WorldDropService service() {
        Logger log = Logger.getLogger("WorldDropForceTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        lines = new Lines();
        log.addHandler(lines);
        return new WorldDropService(id -> java.util.Optional.empty(), id -> java.util.Optional.empty(), null, null, log);
    }

    /**
     * The shipped rules through the real loader. Its four checks are answered yes here: the file's items, mob types and
     * table keys are held against the server's lists by {@code WorldDropContentTest}, not by this test.
     */
    static List<WorldDropRule> shippedRules() {
        Logger log = Logger.getLogger("WorldDropForceTest-load-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return new io.github.butterflysmp.rpg.paper.content.WorldDropLoader(log, id -> true, id -> false, k -> true,
                k -> true).loadAll(Path.of("src", "main", "resources", "content", "loot", "world").toFile());
    }

    /** Off at every boot: a service starts off, and its draw is the real random source, not every-rule-lands. */
    @Test
    void aNewServiceIsOff() {
        WorldDropService s = service();
        assertFalse(s.forced());
        assertNotSame(WorldDrops.EVERY_RULE_LANDS, s.draw());
    }

    /** THE MUTATION'S GUARD: off a dev server the switch is refused, says so, changes nothing and writes no line. */
    @Test
    void offADevServerTheSwitchIsRefusedAndNothingChanges() {
        WorldDropService s = service();
        assertEquals(WorldDropService.FORCE_REFUSED, s.force(true, false));
        assertFalse(s.forced(), "refused: still off");
        assertNotSame(WorldDrops.EVERY_RULE_LANDS, s.draw());
        assertEquals(List.of(), lines.lines, "a refusal writes no force line");

        assertTrue(s.force(true, true).startsWith("Loot force on"), "control: on a dev server it turns on");
        assertEquals(WorldDropService.FORCE_REFUSED, s.force(false, false));
        assertTrue(s.forced(), "refused: still on, the off is refused as the on was");
    }

    /** On a dev server: on, then off, each with its one line; while on every hook draws every-rule-lands. */
    @Test
    void onADevServerOnThenOff_eachWithItsLine() {
        WorldDropService s = service();
        assertEquals("Loot force on: every world drop rule that applies now lands, for the player each hook finds.",
                s.force(true, true));
        assertTrue(s.forced());
        assertSame(WorldDrops.EVERY_RULE_LANDS, s.draw());
        assertEquals("Loot force off: world drops roll their own chances again.", s.force(false, true));
        assertFalse(s.forced());
        assertNotSame(WorldDrops.EVERY_RULE_LANDS, s.draw());
        assertEquals(List.of("WORLDDROP force=on", "WORLDDROP force=off"), lines.lines);
    }

    /**
     * What the draw does to a hook's decision, through core's own decide on the SHIPPED rules: while forced, a skeleton's
     * death lands the bone club and a stray's lands nothing (the rule is EXACTLY its type), and a mob of ours lands
     * nothing. LT2's two predictions, executed.
     */
    @Test
    void forcedTheSkeletonLandsTheBoneClub_theStrayNothing() {
        WorldDropService s = service();
        List<WorldDropRule> shipped = shippedRules();
        // RESTATED 2026-12-18 (Ben: Blaze Lantern from blazes): 15 -> 16, + mob_death:blaze.
        // RESTATED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): 16 -> 17, + mob_death:enderman.
        // RESTATED 2026-12-22 (u7/bd-beehive; Ben: "This item should be a 1/20 drop from bees for now"): 17 -> 18, + mob_death:bee.
        // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "Set the Eye of Enderman drop chance to 0%"): 18 -> 17, - mob_death:enderman.
        assertEquals(17, shipped.size(), "control: the shipped file's seventeen rules were read");
        // ADDED 2026-12-23 (u8/a-eye-drop-off): while FORCED (every rule lands), a plain Enderman's death lands nothing.
        assertEquals(List.of(), WorldDrops.decide(shipped,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "enderman", false, true), WorldDrops.EVERY_RULE_LANDS),
                "the Eye never lands");
        s.force(true, true);
        List<WorldDropRule> skeleton = WorldDrops.decide(shipped,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "skeleton", false, true), s.draw());
        assertEquals(List.of("bone_club"), skeleton.stream().map(WorldDropRule::item).toList());
        // RESTATED 2026-12-19 (Ben: "decrease the chance of the bone club to 1 in 100"): was 0.025.
        assertEquals(0.01, skeleton.getFirst().chance(), 0.0);
        assertEquals(List.of(), WorldDrops.decide(shipped,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "stray", false, true), s.draw()));
        assertEquals(List.of(), WorldDrops.decide(shipped,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "skeleton", true, true), s.draw()), "a mob of ours");
    }

    /**
     * GATE-second-update's WORLDDROP lines (M1, M4b), through the writer itself on the shipped rules, NAME standing for his
     * name: LT1's two from the land command (found=command, in the file's order), LT2's one from the skeleton's death
     * under the switch (found=named; chance= is the RULE's chance, printed as authored, whatever drew).
     */
    @Test
    void theGatesWorldDropLines() {
        List<WorldDropRule> shipped = shippedRules();
        List<WorldDropRule> chest = WorldDrops.decide(shipped,
                new WorldDropEvent(WorldDropKind.CHEST, "desert_pyramid", false, true), WorldDrops.EVERY_RULE_LANDS);
        assertEquals(List.of(
                "WORLDDROP kind=chest key=desert_pyramid item=soul_knife player=NAME found=command chance=0.2",
                "WORLDDROP kind=chest key=desert_pyramid item=mana_necklace player=NAME found=command chance=0.2"),
                chest.stream().map(r -> WorldDropService.traceLine(WorldDropKind.CHEST, "desert_pyramid", r.item(), "NAME",
                        WorldDropService.Found.COMMAND, r.chance())).toList());
        WorldDropRule club = WorldDrops.decide(shipped, new WorldDropEvent(WorldDropKind.MOB_DEATH, "skeleton", false, true),
                WorldDrops.EVERY_RULE_LANDS).getFirst();
        // RESTATED 2026-12-19 (u5/h-drop-rates): GATE-second-update's LT2 line was read at the skeleton's chance of THAT
        // day, 0.025, so the gate's line keeps it as a FROZEN literal (the gate's number, dated 2026-12-17), no longer
        // read from the shipped rule. The shipped rule now prints Ben's 2026-12-19 chance, asserted on the next line.
        final double gateSecondUpdateSkeletonChance = 0.025;   // FROZEN: GATE-second-update, 2026-12-17
        assertEquals("WORLDDROP kind=mob_death key=skeleton item=bone_club player=NAME found=named chance=0.025",
                WorldDropService.traceLine(WorldDropKind.MOB_DEATH, "skeleton", club.item(), "NAME",
                        WorldDropService.Found.NAMED, gateSecondUpdateSkeletonChance));
        // ADDED 2026-12-19 (Ben: "decrease the chance of the bone club to 1 in 100"): the same line off today's file.
        assertEquals("WORLDDROP kind=mob_death key=skeleton item=bone_club player=NAME found=named chance=0.01",
                WorldDropService.traceLine(WorldDropKind.MOB_DEATH, "skeleton", club.item(), "NAME",
                        WorldDropService.Found.NAMED, club.chance()));
    }

    /** The command: force hangs under the ONE gated node, on and off, and reaches the switch only through its Forcer. */
    @Test
    void theCommandHangsForceUnderTheGatedNode() throws IOException {
        String c = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/command/LootDevCommand.java"),
                StandardCharsets.UTF_8).replace("\r\n", "\n").replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
        int gate = c.indexOf(".requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))");
        int force = c.indexOf("Commands.literal(\"force\")");
        assertTrue(gate > 0 && force > gate, "force hangs under the gated node");
        assertTrue(c.contains(".then(Commands.literal(\"on\").executes(ctx -> force(ctx, forcer, true, devServer)))"));
        assertTrue(c.contains(".then(Commands.literal(\"off\").executes(ctx -> force(ctx, forcer, false, devServer))))"));
        assertTrue(c.contains("return say(ctx, List.of(forcer.force(on, devServer)), NamedTextColor.GOLD);"));
        String plugin = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/RpgPlugin.java"),
                StandardCharsets.UTF_8);
        assertTrue(plugin.contains("(on, dev) -> worldDrops.force(on, dev)"), "the plugin hands the service's switch");
    }
}
