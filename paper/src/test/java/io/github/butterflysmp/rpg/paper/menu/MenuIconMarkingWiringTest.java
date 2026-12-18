package io.github.butterflysmp.rpg.paper.menu;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K5 (the seat's amendment 1, 2026-12-11): EVERY MENU ICON PASSES THROUGH THE ONE MARKING CALL, read from source.
 *
 * <p><b>Why from source.</b> {@code new ItemStack(Material)} cannot run in this loop. EXECUTED 2026-12-11 on the paper
 * module's test classpath (paper-api 26.3.build.273-stable): it throws {@code ExceptionInInitializerError}. READ (javap,
 * the same jar): the constructor delegates to {@code ItemStack.of(Material, int)}, which calls
 * {@code Material.asItemType()} and {@code ItemType.createItemStack}. So what can be pinned here is the wiring; what an
 * icon's tooltip LOOKS like in a client stays UNREAD until a boot.
 *
 * <p>The marking call is {@code MenuIcons.mark}, and the three constructors that build an icon from nothing
 * ({@code icon}, {@code pane}, {@code filler}) are the only {@code new ItemStack} in the menu package; {@code close},
 * {@code back} and {@code placeholder} build through {@code icon}. <b>A new constructor that skips the mark is red
 * here</b>, and so is an icon built with {@code new ItemStack} anywhere else in the menu package.
 */
class MenuIconMarkingWiringTest {

    private static final Path MENU = Path.of(
            "src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "menu");
    private static final Path ICONS = MENU.resolve("MenuIcons.java");
    private static final Path PLUGIN = Path.of(
            "src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "RpgPlugin.java");
    private static final Path KEYS = Path.of(
            "src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "adapter", "Keys.java");

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8).replace("\r", "");
    }

    /**
     * The source with its comment lines dropped. Prose names {@code new ItemStack(...)} in two places this scan reads
     * ({@code MenuIcons.backName}'s javadoc and {@code RecipeProbe}'s), and a hit there is not a stack being built.
     */
    private static String code(String src) {
        return String.join("\n", src.lines()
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

    /** THE ROW. Each of the three constructors builds a stack AND marks it, inside its own body. */
    @Test
    void everyIconConstructorPassesThroughTheMark() throws IOException {
        String src = read(ICONS);
        Matcher built = Pattern.compile("new ItemStack\\(").matcher(code(src));
        int stacks = 0;
        while (built.find()) stacks++;
        assertEquals(3, stacks, "CONTROL: MenuIcons builds a stack in exactly icon, pane and filler");

        for (String signature : List.of(
                "public static ItemStack icon(Material material, Component name, List<Component> lore) {",
                "public static ItemStack pane(Material material) {",
                "public static ItemStack filler() {")) {
            String body = body(src, signature);
            assertTrue(body.contains("new ItemStack("), "CONTROL: " + signature + " builds a stack");
            assertTrue(body.contains("mark(meta);"), signature + " marks its stack as a menu icon");
        }
    }

    /** close, back and placeholder build THROUGH icon, so they carry its mark; none builds a stack of its own. */
    @Test
    void theChromeBuildsThroughIcon() throws IOException {
        String src = read(ICONS);
        assertTrue(body(src, "public static ItemStack close() {").contains("return icon("));
        assertTrue(body(src, "public static ItemStack back(Material material, String destination) {")
                .contains("return icon("));
        assertTrue(body(src, "public static ItemStack placeholder(Material material, String name, String whatIsMissing) {")
                .contains("return icon("));
    }

    /**
     * The mark writes the one key it was given. (This said "and nothing else" until 2026-12-17; since then it also hides
     * vanilla's attribute block, on Ben's word, which {@code HideAttributesEverywhereTest} pins. It still writes no other
     * KEY: the PDC set below is its only one.)
     */
    @Test
    void theMarkWritesTheMenuIconKey() throws IOException {
        String mark = body(read(ICONS), "static void mark(ItemMeta meta) {");
        assertTrue(mark.contains("meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);"), mark);
        assertEquals(1, mark.split("getPersistentDataContainer\\(\\)", -1).length - 1, "one PDC write: " + mark);
        assertTrue(mark.contains("throw new IllegalStateException("), "an unwired mark fails loudly, never silently");
    }

    /** Wired once, at the one registration point, from the key Keys builds on the plugin. */
    @Test
    void thePluginHandsTheKeyToMenuIconsRightAfterBuildingKeys() throws IOException {
        String plugin = read(PLUGIN);
        int keys = plugin.indexOf("this.keys = new Keys(this);");
        int wired = plugin.indexOf("MenuIcons.markWith(keys.menuIcon);");
        assertTrue(keys > 0, "CONTROL: the plugin builds Keys");
        assertTrue(wired > keys, "MenuIcons is handed the marker after Keys is built");
        assertEquals(wired, plugin.lastIndexOf("MenuIcons.markWith("), "it is handed exactly once");

        String k = read(KEYS);
        assertTrue(k.contains("this.menuIcon = new NamespacedKey(plugin, MENU_ICON);"), "the key is the plugin's");
    }

    /** No icon is built with new ItemStack anywhere else in the menu package: it would skip the mark. */
    @Test
    void noOtherMenuSourceBuildsAStack() throws IOException {
        List<String> offenders = new ArrayList<>();
        int scanned = 0;
        int usingIcons = 0;
        try (Stream<Path> files = Files.list(MENU)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                if (file.getFileName().toString().equals("MenuIcons.java")) continue;
                String src = read(file);
                scanned++;
                if (src.contains("MenuIcons.icon(")) usingIcons++;
                if (code(src).contains("new ItemStack(")) offenders.add(file.getFileName().toString());
            }
        }
        assertTrue(scanned > 40, "CONTROL: the scan read the menu package, " + scanned + " files");
        assertTrue(usingIcons > 10, "CONTROL: the needle's form matches the screens that build icons, " + usingIcons);
        assertEquals(List.of(), offenders, "a menu source building its own stack skips MenuIcons.mark");
    }
}
