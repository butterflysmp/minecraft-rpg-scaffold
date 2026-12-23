package io.github.butterflysmp.rpg.paper.keyitem;

import io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E1 and E2 (the seat's Eye brief, 2026-12-21): the Eye's tooltip, EXECUTED ({@link KeyItems#lore} is pure), and the mint's
 * three values that need a server to execute (its material, its tag, its stack size of one), READ from the source.
 */
class KeyItemsTest {

    private static final Path P = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final KeyItemDefinition EYE =
            new KeyItemDefinition("eye_of_enderman", "Eye of Enderman", Rarity.RARE, "ender_eye", "dragon");

    private static String text(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    static String code(Path file) throws IOException {
        return Files.readString(P.resolve(file), StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    @Test
    void theTooltipIsTheUseLineABlankAndRareKeyItem() {
        List<Component> lore = KeyItems.lore(EYE);
        assertEquals(List.of("Right click to open a Rift to the Dragon Fight.", "", "Rare Key Item"),
                lore.stream().map(KeyItemsTest::text).toList());
        assertEquals(NamedTextColor.GRAY, lore.get(0).color());
        assertEquals(NamedTextColor.BLUE, lore.get(2).color(), "the footer wears the house's Rare colour");
        for (Component c : lore) {
            assertEquals(TextDecoration.State.FALSE, c.decoration(TextDecoration.ITALIC), "no line is italic");
        }
    }

    @Test
    void theMintTagsTheIdOnItsOwnKeyAndStacksToOne() throws IOException {
        String mint = code(Path.of("keyitem", "KeyItems.java"));
        int at = mint.indexOf("public static ItemStack mint(KeyItemDefinition def, Keys keys) {");
        assertTrue(at > 0, "the mint is not found: the read is blind");
        String body = mint.substring(at, mint.indexOf("\n    }\n", at));
        assertTrue(body.contains("new ItemStack(materialOf(def))"), body);
        assertTrue(body.contains("meta.getPersistentDataContainer().set(keys.keyItemId, PersistentDataType.STRING, def.id());"), body);
        assertTrue(body.contains("meta.setMaxStackSize(1);"), "the standing decision: no custom item stacks above 1");
        assertTrue(body.contains("meta.displayName(WeaponItems.displayName(def.displayName(), def.rarity()));"), body);
        assertTrue(body.contains("meta.lore(lore(def));"), body);
        // A key item is not gear: the mint takes no gear door.
        for (String gear : List.of("GearItems", "EnchantRollItems", "GearScoreItems", "Durability", "setUnbreakable")) {
            assertFalse(mint.contains(gear), gear);
        }
        assertTrue(code(Path.of("adapter", "Keys.java"))
                .contains("this.keyItemId = new NamespacedKey(plugin, \"key_item_id\");"));
    }

    /** Recognised by its tag, never by its material, so a plain Eye of Ender is never ours. */
    @Test
    void recognisedByTheTagNeverTheMaterial() throws IOException {
        String k = code(Path.of("keyitem", "KeyItems.java"));
        int at = k.indexOf("public static Optional<String> keyItemId(ItemStack item, Keys keys) {");
        String body = k.substring(at, k.indexOf("\n    }\n", at));
        assertTrue(body.contains(".get(keys.keyItemId,"), body);
        assertFalse(body.contains("Material") || body.contains("getType()"), body);
    }
}
