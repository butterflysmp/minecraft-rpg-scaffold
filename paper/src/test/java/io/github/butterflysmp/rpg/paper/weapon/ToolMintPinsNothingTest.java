package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T4 (the seat's brief of 2026-12-02): A MINTED TOOL PINS NO ATTRIBUTE AND SETS NO ITEM FLAG, for every tier, because
 * every tool is minted, re-minted and upgraded by the code in one file and none of it names either API. So a minted tool
 * digs, harvests and wears exactly as vanilla's item of its material does, and vanilla's own tooltip lines still show
 * (iron.yml's header, {@code ToolItems}' class javadoc).
 *
 * <p>Held from the source, comments stripped (the javadoc names {@code setAttributeModifiers} to say it is never called),
 * with a CONTROL: the same needles over {@code WeaponItems}, which does pin and hide, must hit. A needle that cannot match
 * anything would otherwise pass here forever. The footer noun coming from the kind is {@code ToolLoreTest}'s
 * {@code theFooterNounIsTheKindNotTheGenericWordTool} and {@code ToolsContentTest}'s per-tool footer row.
 */
class ToolMintPinsNothingTest {

    private static final Path WEAPON = Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon");
    private static final String[] NEEDLES = {"addAttributeModifier", "setAttributeModifiers", "addItemFlags", "ItemFlag."};

    private static String code(String file) throws IOException {
        String src = Files.readString(WEAPON.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    @Test
    void toolItemsNamesNoAttributeAndNoFlag() throws IOException {
        String tools = code("ToolItems.java");
        for (String needle : NEEDLES) {
            assertFalse(tools.contains(needle), "ToolItems names " + needle);
        }
        // Mutation: add meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES) to ToolItems.mint -> reddens.
    }

    @Test
    void theControl_theNeedlesHitWhereTheyAreUsed() throws IOException {
        String weapons = code("WeaponItems.java");
        assertTrue(weapons.contains("addAttributeModifier"), "WeaponItems pins attack damage");
        assertTrue(weapons.contains("addItemFlags"), "WeaponItems hides attributes");
        assertTrue(weapons.contains("ItemFlag."), "WeaponItems names the flag");
    }
}
