package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * VANILLA'S ATTRIBUTE BLOCK IS HIDDEN ON EVERY ITEM WE MINT AND EVERY MENU ICON WE BUILD (Ben, 2026-12-17: <i>"Can we
 * remove the "When in main hand" under pickaxes. I haven't checked where these appear across the game but I don't want
 * any of them"</i>; the seat's brief T, T1 to T3).
 *
 * <p><b>Read from source, the house's seam for an item flag</b> ({@code ToolMintPinsNothingTest} did the same):
 * {@code new ItemStack(Material)} cannot run in this loop ({@code MenuIconMarkingWiringTest}'s javadoc records the
 * {@code ExceptionInInitializerError}), so what is pinned here is that each construction point WRITES the flag. What the
 * client then draws stays UNREAD until a boot.
 *
 * <p>Each row names the method whose body must hold the write. For the gear kinds it is the method every render runs
 * ({@code applyLore}), so a re-render of an old item adds the flag too (T3); the mint, re-mint and refresh reaching
 * {@code applyLore} is pinned by {@code VanillaToolEnchantWiringSignatureTest} for tools and by
 * {@link #theShieldAndAccessoryRendersReachTheirApplyLore} here.
 */
class HideAttributesEverywhereTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final String FLAG = "meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);";

    /** A main source file under {@link #MAIN}, its comment lines dropped. */
    private static String source(String relative) {
        try {
            return code(Files.readString(MAIN.resolve(relative), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The source with its comment LINES dropped, so a commented-out write or prose naming the call is not a hit. */
    private static String code(String src) {
        return String.join("\n", src.replace("\r", "").lines()
                .filter(l -> {
                    String s = l.strip();
                    return !s.startsWith("*") && !s.startsWith("/*") && !s.startsWith("//");
                })
                .toList());
    }

    /** The body of the method whose declaration starts with {@code signature}, braces balanced. */
    private static String body(String src, String signature) {
        int at = src.indexOf(signature);
        assertTrue(at >= 0, "the scan finds " + signature);
        int open = src.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < src.length(); i++) {
            if (src.charAt(i) == '{') depth++;
            if (src.charAt(i) == '}' && --depth == 0) return src.substring(open, i + 1);
        }
        throw new AssertionError("unbalanced body: " + signature);
    }

    private static void writesTheFlag(String file, String signature) {
        String body = body(source(file), signature);
        assertTrue(body.contains(FLAG), file + ": " + signature + " must write " + FLAG + "\n" + body);
    }

    // ------------------------------------------------------------------ class (b): the flag added on 2026-12-17

    @Test
    void aToolHidesItAtEveryRender() {
        writesTheFlag("weapon/ToolItems.java",
                "private static void applyLore(ItemMeta meta, ToolDefinition tool, AdapterContext adapters)");
        // Mutation (run 2026-12-17): delete the write from ToolItems.applyLore -> this row reddens.
    }

    @Test
    void aToolWritesItAfterTheVanillaEnchantSync() {
        // sync removes HIDE_ENCHANTS only (CraftMetaItem.removeItemFlags removes that flag's own components), so the order
        // is not load-bearing today; the write is last so no later edit of sync can undo it unseen.
        String apply = body(source("weapon/ToolItems.java"),
                "private static void applyLore(ItemMeta meta, ToolDefinition tool, AdapterContext adapters)");
        int sync = apply.indexOf("VanillaToolEnchantItems.sync(");
        int flag = apply.indexOf(FLAG);
        assertTrue(sync >= 0 && flag > sync, "the flag is written after the sync: sync " + sync + ", flag " + flag);
    }

    @Test
    void aShieldHidesItAtEveryRender() {
        writesTheFlag("weapon/ShieldItems.java",
                "private static void applyLore(ItemMeta meta, ShieldDefinition shield, AdapterContext adapters)");
    }

    @Test
    void anAccessoryHidesItOnBothArmsOfItsRender() {
        String apply = body(source("weapon/AccessoryItems.java"),
                "private static void applyLore(ItemMeta meta, AccessoryDefinition accessory, AdapterContext adapters)");
        int flag = apply.indexOf(FLAG);
        int early = apply.indexOf("return;");
        assertTrue(early >= 0, "CONTROL: the unenchantable arm returns early: " + apply);
        assertTrue(flag >= 0 && flag < early, "the flag is written ABOVE the early return, so both arms carry it: " + apply);
    }

    @Test
    void theShieldAndAccessoryRendersReachTheirApplyLore() {
        String shields = source("weapon/ShieldItems.java");
        assertTrue(body(shields, "public static ItemStack mint(ShieldDefinition shield, AdapterContext adapters)")
                .contains("applyLore(meta, shield, adapters);"), "the shield mint renders");
        assertTrue(body(shields, "public static void refreshLore(ItemMeta meta, ShieldDefinition shield, AdapterContext adapters)")
                .contains("applyLore(meta, shield, adapters);"), "the shield's in-place refresh renders");
        String accessories = source("weapon/AccessoryItems.java");
        assertTrue(body(accessories, "public static ItemStack mint(AccessoryDefinition accessory, AdapterContext adapters)")
                .contains("refreshLore(meta, accessory, adapters);"), "the accessory mint renders");
        assertTrue(body(accessories, "public static void refreshLore(ItemMeta meta, AccessoryDefinition accessory, AdapterContext adapters)")
                .contains("applyLore(meta, accessory, adapters);"), "the accessory's in-place refresh renders");
    }

    @Test
    void everyMenuIconHidesItThroughTheOneMark() {
        writesTheFlag("menu/MenuIcons.java", "static void mark(ItemMeta meta)");
        // That icon, pane and filler all call mark is MenuIconMarkingWiringTest's row; with this, every icon built from
        // nothing carries the flag. Mutation (run 2026-12-17): delete the write from MenuIcons.mark -> this row reddens.
    }

    @Test
    void theAbilityStoneHidesItAtMintAndAtRefresh() {
        writesTheFlag("build/StoneItems.java", "public static ItemStack mint(Keys keys, Optional<Equipped> equipped,");
        writesTheFlag("build/StoneItems.java", "public static void refreshLore(ItemStack item, Keys keys,");
    }

    @Test
    void theNexusStarHidesIt_andItsMirrorCopiesTheStarsMeta() {
        writesTheFlag("nexus/NexusItems.java", "public static ItemStack mint(Keys keys)");
        assertTrue(body(source("nexus/NexusItems.java"), "public static ItemStack mirror(Keys keys, int count)")
                .contains("arrows.setItemMeta(star.getItemMeta());"), "the mirror is built from the star's meta");
    }

    @Test
    void theTwoWeaponPackageDevFixturesHideIt() {
        writesTheFlag("weapon/AttackSpeedModifierItems.java", "public static ItemStack mint(Keys keys, double amount)");
        writesTheFlag("weapon/ClassDamageModifierItems.java",
                "public static ItemStack mint(Keys keys, WeaponClass weaponClass, double amount)");
    }

    // ------------------------------------------------------------------ class (a): already hidden before 2026-12-17

    @Test
    void theControl_weaponsAndArmourAlreadyHideItAtMint() {
        writesTheFlag("weapon/WeaponItems.java", "public static ItemStack mint(WeaponDefinition weapon, AdapterContext adapters)");
        writesTheFlag("weapon/ArmorItems.java", "public static ItemStack mint(ArmorDefinition armor, AdapterContext adapters)");
    }

    // ------------------------------------------------------------------ T2: display only, everywhere

    /**
     * DISPLAY ONLY (T2). No main source strips an item's modifiers, and none takes the flag back off. The javadocs that
     * WARN against {@code setAttributeModifiers} are prose, and the control below is that the raw text holds them.
     */
    @Test
    void nothingStripsTheModifiersOrRemovesTheFlag() throws IOException {
        List<String> offenders = new ArrayList<>();
        int scanned = 0;
        int rawMentions = 0;
        try (Stream<Path> all = Files.walk(MAIN)) {
            for (Path p : all.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                String raw = Files.readString(p, StandardCharsets.UTF_8);
                scanned++;
                if (raw.contains("setAttributeModifiers")) rawMentions++;
                String code = code(raw);
                if (code.contains("setAttributeModifiers(") || code.contains("removeItemFlags(ItemFlag.HIDE_ATTRIBUTES")) {
                    offenders.add(MAIN.relativize(p).toString());
                }
            }
        }
        assertTrue(scanned > 300, "CONTROL: the scan read the paper sources, " + scanned + " files");
        assertTrue(rawMentions >= 3, "CONTROL: the needle matches the prose that warns against it, " + rawMentions);
        assertEquals(List.of(), offenders, "a main source strips modifiers or removes HIDE_ATTRIBUTES");
    }
}
