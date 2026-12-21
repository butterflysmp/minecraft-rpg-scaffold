package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CONVERSION LADDER'S WIRING (update 6, 2026-12-20). The rules are core's ({@code EnchantConversionTest}); this pins
 * where paper stamps, carries, converts and refunds, by reading the source, because no test here can hold an ItemStack
 * (no server). What only a running server shows (the chat line, the log line, the XP bar) is for a gate.
 */
class EnchantConversionWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space (EnchantRollDurabilityWiringTest's). */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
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

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    /** A NEW ITEM IS NEVER CONVERTED: the roll at acquisition stamps the current step, in the same edit as its write. */
    @Test
    void theRollAtAcquisitionStampsTheCurrentStep() throws IOException {
        String roll = body(flat(Path.of("weapon", "EnchantRollItems.java")),
                "public static void rollOnAcquire(ItemStack item, GearDefinition definition, AdapterContext adapters)");
        assertEquals(1, count(roll, "EnchantConversionItems.stamp(meta, io.github.butterflysmp.rpg.core.enchant.EnchantConversion.CURRENT_STEP, adapters.keys());"), roll);
        // Mutation: delete the stamp -> this reddens; every new item would be converted (and re-rolled) at its next login.
    }

    /** EXACTLY ONCE: every re-mint carries the stamp, beside the enchants it describes. */
    @Test
    void everyReMintCarriesTheStamp() throws IOException {
        String carry = body(flat(Path.of("weapon", "GearItems.java")),
                "public static void carryEnchants(ItemMeta from, ItemMeta to, Keys keys)");
        assertEquals(1, count(carry, "from.getPersistentDataContainer().get(keys.enchantStep, PersistentDataType.INTEGER);"), carry);
        assertEquals(1, count(carry, "to.getPersistentDataContainer().set(keys.enchantStep, PersistentDataType.INTEGER, step);"), carry);
    }

    /**
     * NO MINT STAMPS, AND NOTHING ELSE WRITES THE KEY: a re-mint calls mint, so a stamp in a mint would mark every held item
     * converted without converting it. The key is named only by Keys, the carry and EnchantConversionItems.
     */
    @Test
    void onlyTheCarryAndTheConversionNameTheKey() throws IOException {
        List<String> users = new ArrayList<>();
        try (var files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                if (count(flat(PAPER.relativize(p)), "enchantStep") > 0) users.add(p.getFileName().toString());
            }
        }
        // RESTATED 2026-12-20 (amendment 1, A1): + AccessoryItems, whose mint stamps and whose remint carries.
        assertEquals(List.of("Keys.java", "EnchantConversionItems.java", "GearItems.java", "AccessoryItems.java"),
                users.stream().sorted((a, b) -> order(a) - order(b)).toList());
    }

    private static int order(String file) {
        return List.of("Keys.java", "EnchantConversionItems.java", "GearItems.java", "AccessoryItems.java").indexOf(file);
    }

    /**
     * THE REFUND'S ROUTE IS THE GRINDSTONE'S, AND IT NEVER RAISES HIS LEVEL: setLevel and setExp through XpCurve, never
     * giveExp, never addLifetimeXp. READ (the pinned 26.3 server jar, javap): CraftPlayer.setLevel calls only
     * ServerPlayer.setExperienceLevels, which sets two fields; PlayerExpChangeEvent, the one event
     * RpgListeners.onPlayerExpChange turns into addLifetimeXp, is raised by ExperienceOrb's pickup.
     */
    @Test
    void theRefundIsTheGrindstonesRoute_andNeverCountsTowardHisLevel() throws IOException {
        String conv = flat(Path.of("weapon", "EnchantConversionItems.java"));
        String refund = body(conv, "static void refund(Player holder, int points)");
        assertEquals(1, count(refund, "int wallet = XpCurve.totalPoints(holder.getLevel(), holder.getExp());"), refund);
        assertEquals(1, count(refund, "holder.setLevel(XpCurve.levelFor(after));"), refund);
        assertEquals(1, count(refund, "holder.setExp(XpCurve.progressFor(after));"), refund);
        assertEquals(0, count(conv, "giveExp("), "never giveExp");
        assertEquals(0, count(conv, "addLifetimeXp("), "never the lifetime total");
        assertEquals(0, count(conv, "profiles"), "never the profile service at all");
        // The grindstone's own refund, the route this one copies, is the control.
        String grind = flat(Path.of("menu", "GrindstoneMenu.java"));
        assertEquals(1, count(grind, "int wallet = XpCurve.totalPoints(viewer.getLevel(), viewer.getExp());"));
        // Mutation: refund through holder.giveExp(points) -> the giveExp count reddens.
    }

    /** NO PLAYER, NO CONVERSION: the holder's presence is core's fourth condition, passed from the one null check. */
    @Test
    void theHolderIsPassedToCoresDue() throws IOException {
        String conv = body(flat(Path.of("weapon", "EnchantConversionItems.java")),
                "public static Optional<EnchantConversion.Result> convertIfDue(ItemStack item, GearDefinition definition, Player holder,");
        // RESTATED 2026-12-20 (amendment 2): the four conditions moved into the meta-level dueFor, which
        // EnchantLadderCarryTest drives as behaviour; this pins that convertIfDue passes the holder to it.
        assertEquals(1, count(conv, "if (!dueFor(read, holder != null, keys)) return Optional.empty();"), conv);
        assertTrue(conv.indexOf("dueFor(") < conv.indexOf("item.editMeta("), "decided before anything is written");
        String dueFor = body(flat(Path.of("weapon", "EnchantConversionItems.java")),
                "public static boolean dueFor(ItemMeta meta, boolean holderKnown, Keys keys)");
        assertEquals(1, count(dueFor, "EnchantConversion.due(stepOf(meta, keys), EnchantItems.isRolled(meta, keys), EnchantCodec.readable(raw), holderKnown);"), dueFor);
    }

    /**
     * THE ROUTES WITH A PLAYER (B6): the join and /rpg refresh (GearRefresher, before its re-mint), the table (on a placed
     * item and before any click) and the grindstone (before a strip). Every one passes its own player.
     */
    @Test
    void theRoutesWithAPlayerConvert() throws IOException {
        String refresh = flat(Path.of("weapon", "GearRefresher.java"));
        String loop = body(refresh, "public static int refresh(Player player,");
        assertEquals(1, count(loop, "EnchantConversionItems.convertIfDue(item, player, weapons, shields, armor, tools, adapters);"));
        assertTrue(loop.indexOf("convertIfDue(") < loop.indexOf("rebuild(item, keys.weaponId"), "converted before the re-mint renders it");
        String menu = flat(Path.of("menu", "EnchantMenu.java"));
        assertEquals(1, count(menu, "EnchantConversionItems.convertIfDue(placed, viewer, weapons, shields, armor, tools, adapters)"));
        assertEquals(1, count(menu, "adapters.scheduler().onEntityLater(viewer, this::convertInputThenRender, 1);"), "on a placed item");
        String click = body(menu, "private void applyCandidateClick(");
        assertTrue(click.indexOf("if (convertInputIfDue()) {") >= 0
                && click.indexOf("if (convertInputIfDue()) {") < click.indexOf("EnchantState before = stateOf(gear, input);"),
                "before any click reads the columns");
        String grind = flat(Path.of("menu", "GrindstoneMenu.java"));
        String strip = body(grind, "private void attemptStrip()");
        assertTrue(strip.indexOf("if (convertTray()) {") >= 0
                && strip.indexOf("if (convertTray()) {") < strip.indexOf("GrindstoneRefund.points(tray)"), "before the strip is priced");
        assertEquals(1, count(grind, "EnchantConversionItems.convertIfDue(item, gear, viewer, adapters)"));
    }

    /**
     * AMENDMENT 1, A3 AND A4 (the seat, 2026-12-20): only a conversion that CHANGED the columns voids the table's click or
     * the grindstone's press; a stamp-only one lets it go on. And only a changed or refunding one is logged. Which results
     * are changed and logged is core's, executed in EnchantConversionTest; this pins that the three sites ask it.
     */
    @Test
    void onlyAVisibleChangeVoidsTheActionOrIsLogged() throws IOException {
        String menu = body(flat(Path.of("menu", "EnchantMenu.java")), "private boolean convertInputIfDue()");
        assertEquals(1, count(menu, "return converted.get().changed();"), menu);
        assertEquals(0, count(menu, "return true;"), "no other way to void the click");
        String tray = body(flat(Path.of("menu", "GrindstoneMenu.java")), "private boolean convertTray()");
        assertEquals(1, count(tray, "if (converted.get().changed()) any = true;"), tray);
        assertEquals(1, count(tray, "any = true"), "no other way to void the press");
        String conv = flat(Path.of("weapon", "EnchantConversionItems.java"));
        assertEquals(1, count(conv, "if (result.logged()) adapters.log().info(EnchantConversion.logLine(holder.getName(), definition.id(), result));"));
        assertEquals(1, count(conv, "adapters.log()"), "the one log call is the guarded one");
    }

    /**
     * THE ROUTES WITHOUT ONE, OR THAT MUST NOT CONVERT: nothing else calls the conversion. /rpg enchant stages hand-built
     * states for the old gates (GATE-recovery-chronos stages Chronos in slot 0), so it never converts.
     */
    @Test
    void nothingElseConverts() throws IOException {
        List<String> callers = new ArrayList<>();
        try (var files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                int n = count(flat(PAPER.relativize(p)), "EnchantConversionItems.convertIfDue(");
                if (n > 0) callers.add(p.getFileName() + "=" + n);
            }
        }
        assertEquals(List.of("EnchantMenu.java=1", "GrindstoneMenu.java=1", "GearRefresher.java=1"), callers);
    }
}
