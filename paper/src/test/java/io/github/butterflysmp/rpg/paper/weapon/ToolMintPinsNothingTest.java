package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T4 (the seat's brief of 2026-12-02): A MINTED TOOL PINS NO ATTRIBUTE, for every tier, because every tool is minted,
 * re-minted and upgraded by the code in one file and none of it names an attribute API. So a minted tool digs, harvests
 * and wears exactly as vanilla's item of its material does (iron.yml's header, {@code ToolItems}' class javadoc).
 *
 * <p><b>RESTATED 2026-12-17, NOT DELETED.</b> Until then this also pinned that a tool SET NO ITEM FLAG, so that
 * vanilla's own tooltip lines still showed. Ben, that day: <i>"Can we remove the "When in main hand" under pickaxes. I
 * haven't checked where these appear across the game but I don't want any of them"</i>. So the flag half is turned
 * round: {@code ToolItems} now names exactly ONE flag, {@code HIDE_ATTRIBUTES}, once; that it sits in the render every
 * path runs is {@code HideAttributesEverywhereTest}'s row. The attribute half stands unchanged.
 *
 * <p>Held from the source, comments stripped (the javadoc names {@code setAttributeModifiers} to say it is never called),
 * with a CONTROL: the same needles over {@code WeaponItems}, which does pin and hide, must hit. A needle that cannot match
 * anything would otherwise pass here forever. The footer noun coming from the kind is {@code ToolLoreTest}'s
 * {@code theFooterNounIsTheKindNotTheGenericWordTool} and {@code ToolsContentTest}'s per-tool footer row.
 */
class ToolMintPinsNothingTest {

    private static final Path WEAPON = Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon");
    private static final String[] ATTRIBUTE_NEEDLES = {"addAttributeModifier", "setAttributeModifiers"};

    private static String code(String file) throws IOException {
        String src = Files.readString(WEAPON.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int at = haystack.indexOf(needle); at >= 0; at = haystack.indexOf(needle, at + needle.length())) n++;
        return n;
    }

    /** Was {@code toolItemsNamesNoAttributeAndNoFlag} until 2026-12-17; its attribute half, unchanged. */
    @Test
    void toolItemsNamesNoAttribute() throws IOException {
        String tools = code("ToolItems.java");
        for (String needle : ATTRIBUTE_NEEDLES) {
            assertFalse(tools.contains(needle), "ToolItems names " + needle);
        }
        // Mutation: add meta.addAttributeModifier(...) to ToolItems.mint -> reddens.
    }

    /**
     * The flag half, RESTATED (2026-12-17): it said "no flag"; it says "exactly the one, HIDE_ATTRIBUTES". One
     * {@code addItemFlags} call and one {@code ItemFlag.} reference in the code, and that reference is the attribute flag.
     * (HIDE_ENCHANTS is set by {@code VanillaToolEnchantItems}, its own file, not here.)
     */
    @Test
    void toolItemsNamesExactlyOneFlag_hideAttributes() throws IOException {
        String tools = code("ToolItems.java");
        assertEquals(1, count(tools, "addItemFlags("), "ToolItems adds item flags in exactly one place");
        assertEquals(1, count(tools, "ItemFlag."), "ToolItems names exactly one item flag");
        assertEquals(1, count(tools, "ItemFlag.HIDE_ATTRIBUTES"), "and it is HIDE_ATTRIBUTES");
    }

    @Test
    void theControl_theNeedlesHitWhereTheyAreUsed() throws IOException {
        String weapons = code("WeaponItems.java");
        assertTrue(weapons.contains("addAttributeModifier"), "WeaponItems pins attack damage");
        assertTrue(weapons.contains("addItemFlags"), "WeaponItems hides attributes");
        assertTrue(weapons.contains("ItemFlag."), "WeaponItems names the flag");
    }
}
