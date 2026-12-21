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
 * C4 (the seat's review of #657, 2026-12-21): THE LEGACY OVERLOAD HAS NO MAIN CALLER. {@code EnchantConversion.convert(int,
 * EnchantState, boolean, Supplier)} builds a Gear with EMPTY pools ({@code Gear.untouchedByStepTwo}); under it step 4 would
 * move every Unique-column Fortune (its pool "no longer offers" Fortune) and add no Smelting Touch. So every main-code call
 * of the ladder must pass a real Gear. Read from the source of all three modules, because the call's type cannot be seen
 * from a test any other way here.
 *
 * <p>BOUNDED STRUCTURALLY: every {@code EnchantConversion.convert(} in main code is found, its arguments are split at the
 * top level, and its THIRD argument must be the {@code gear} that {@code EnchantConversionItems} builds as an
 * {@code EnchantConversion.Gear}. {@code Gear.untouchedByStepTwo(} is used once, inside the overload itself. The controls:
 * the walk reads every module's main tree and finds the one sanctioned call, and the splitter reads a hand-written
 * legacy call's third argument as {@code true}.
 */
class EnchantConversionLegacyOverloadTest {

    private static final Path ROOT = Path.of("..");
    private static final List<Path> MAINS = List.of(ROOT.resolve(Path.of("core", "src", "main", "java")),
            ROOT.resolve(Path.of("storage", "src", "main", "java")), Path.of("src", "main", "java"));

    /** Comment lines dropped, every run of whitespace one space (EnchantConversionWiringTest's). */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    /** The top-level arguments of the call whose open parenthesis is at {@code open}. */
    static List<String> arguments(String code, int open) {
        List<String> args = new ArrayList<>();
        int depth = 0;
        StringBuilder arg = new StringBuilder();
        for (int i = open + 1; i < code.length(); i++) {
            char ch = code.charAt(i);
            if (ch == '(' || ch == '{' || ch == '[') depth++;
            if (ch == ')' || ch == '}' || ch == ']') {
                if (depth == 0) {
                    args.add(arg.toString().trim());
                    return args;
                }
                depth--;
            }
            if (ch == ',' && depth == 0) {
                args.add(arg.toString().trim());
                arg.setLength(0);
            } else {
                arg.append(ch);
            }
        }
        throw new AssertionError("unbalanced call at " + open);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    @Test
    void theSplitterReadsALegacyCallsThirdArgument() {
        String legacy = "x = EnchantConversion.convert(stamped, read(a, b), true, () -> roll(c, d));";
        List<String> args = arguments(legacy, legacy.indexOf("convert(") + "convert".length());
        assertEquals(List.of("stamped", "read(a, b)", "true", "() -> roll(c, d)"), args, "the control: a legacy call is seen");
    }

    @Test
    void everyMainCallOfTheLadderPassesARealGear() throws IOException {
        List<String> calls = new ArrayList<>();
        int files = 0;
        int untouched = 0;
        for (Path main : MAINS) {
            assertTrue(Files.isDirectory(main), "the walk has a tree to walk: " + main.toAbsolutePath());
            try (var walk = Files.walk(main)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                    files++;
                    String code = flat(p);
                    untouched += count(code, "Gear.untouchedByStepTwo(");
                    assertEquals(0, count(code, "import static io.github.butterflysmp.rpg.core.enchant.EnchantConversion.convert"),
                            p + ": no static import hides a call");
                    String needle = "EnchantConversion.convert(";
                    for (int at = code.indexOf(needle); at >= 0; at = code.indexOf(needle, at + 1)) {
                        List<String> args = arguments(code, at + needle.length() - 1);
                        calls.add(p.getFileName() + " " + args.size() + " " + args.get(2));
                    }
                }
            }
        }
        assertTrue(files > 300, "the control: the walk read every module's main tree (" + files + " files)");
        assertEquals(List.of("EnchantConversionItems.java 4 gear"), calls, "the one main call, with a Gear");
        String items = flat(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon",
                "EnchantConversionItems.java"));
        assertEquals(1, count(items, "EnchantConversion.Gear gear = new EnchantConversion.Gear("), "that gear is a real Gear");
        assertEquals(1, untouched, "Gear.untouchedByStepTwo is used once: by the legacy overload itself, never by a caller");
    }
}
