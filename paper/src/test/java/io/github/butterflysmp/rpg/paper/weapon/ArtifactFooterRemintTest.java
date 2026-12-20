package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ITEMS PLAYERS ALREADY HOLD SHOW THE NEW LAST LINE ONCE RE-RENDERED (Artifacts, 2026-12-20, H8), and keep their enchant
 * levels. One Artifact (the Healing Tome) and one accessory (the Mana Necklace), each held at levels above the mint's.
 *
 * <p>Two halves, because no {@code ItemStack} can be built without a server (there is no MockBukkit):
 * <ul>
 *   <li><b>What the re-mint renders</b> is EXECUTED here: {@code AccessoryItems.remint} writes the old item's state as
 *       {@link AccessoryItems#honoured} reads it, then renders {@link AccessoryLore#build} of the definition loaded NOW over
 *       that state. Both run below over the shipped content, with stored levels the mint never gives.</li>
 *   <li><b>That the re-mint is that</b> (a fresh mint of the current definition, then the honoured state, then the lore
 *       rendered again) is held by a scan of {@code AccessoryItems}' source, comments stripped. The join's re-mint and the
 *       equipped-accessory read ({@code AccessoryItems.fromStore}) both go through {@code remint}.</li>
 * </ul>
 */
class ArtifactFooterRemintTest {

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    /** {@code levels[col]} is that column's level; 0 leaves the column as minted (locked, or column 1 at its start). */
    private static EnchantState stored(AccessoryDefinition def, int... levels) {
        EnchantState s = GuaranteedEnchant.minted(def.enchants());
        for (int col = 0; col < levels.length; col++) {
            if (levels[col] > 0) s = s.withLevel(col, 0, levels[col]).withActive(col, 0);
        }
        return s;
    }

    @Test
    void anArtifactHeldAtRaisedLevels_rendersRareArtifact_andKeepsItsLevels() {
        EnchantRegistry r = ManaNecklaceContentTestAccess.shippedEnchants();
        AccessoryDefinition tome = ManaNecklaceContentTestAccess.shippedAccessory("healing_tome");
        EnchantState held = stored(tome, 2, 3, 0, 1);
        EnchantState honoured = AccessoryItems.honoured(tome.enchants(), held, r);
        assertEquals(held, honoured, "every level under its cap is kept as bought");
        List<String> lore = plain(AccessoryLore.build(tome, honoured, r));
        assertEquals(List.of("Radiant Pulse II", "Pulsar III", "Refund I"), lore.subList(0, 3), "the levels it was held at");
        assertEquals("Rare Artifact", lore.get(lore.size() - 1),
                "the new last line (was \"Rare Mage Tome\" until 2026-12-20)");
    }

    @Test
    void anAccessoryHeldAtRaisedLevels_rendersCommonAccessory_andKeepsItsLevels() {
        EnchantRegistry r = ManaNecklaceContentTestAccess.shippedEnchants();
        AccessoryDefinition necklace = ManaNecklaceContentTestAccess.shippedAccessory("mana_necklace");
        EnchantState held = stored(necklace, 3, 2);
        EnchantState honoured = AccessoryItems.honoured(necklace.enchants(), held, r);
        assertEquals(held, honoured, "every level under its cap is kept as bought");
        List<String> lore = plain(AccessoryLore.build(necklace, honoured, r));
        assertEquals(List.of("Mana Bank III", "Mana Battery II"), lore.subList(0, 2), "the levels it was held at");
        assertEquals("Common Accessory", lore.get(lore.size() - 1),
                "the new last line (was \"Common Universal Accessory\" until 2026-12-20)");
    }

    private static String flat(String file) throws IOException {
        List<String> code = Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg",
                        "paper", "weapon", file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.replaceAll("\\s//\\s.*$", ""))   // a trailing comment
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    /** The re-mint is a fresh mint of the current definition, then the honoured state, then the lore rendered over it. */
    @Test
    void theRemintRendersTheCurrentDefinitionOverTheHonouredState() throws IOException {
        String items = flat("AccessoryItems.java");
        assertTrue(items.contains("public static ItemStack remint(ItemStack old, AccessoryDefinition current, AdapterContext"
                + " adapters) { ItemStack fresh = mint(current, adapters);"), "remint begins with a fresh mint");
        assertTrue(items.contains("EnchantItems.write(meta, honoured(declared, EnchantItems.read(oldMeta, adapters.keys()),"
                + " adapters), adapters.keys());"), "then writes the held state, honoured");
        assertTrue(items.contains("carryLadder(oldMeta, meta, adapters.keys()); refreshLore(meta, current, adapters);"),
                "then renders the lore of the current definition over it");
        assertTrue(items.contains("meta.lore(AccessoryLore.build(accessory, state, adapters.enchants()));"),
                "the lore it renders is AccessoryLore.build, the function executed above");
        assertTrue(items.contains("return def.isEmpty() ? decoded : Optional.of(remint(decoded.get(), def.get(), adapters));"),
                "the equipped-accessory read re-mints");
        assertTrue(flat("GearItems.java").contains("case AccessoryDefinition accessory -> AccessoryItems.remint(item, accessory,"
                + " adapters);"), "and the gear re-mint (the join's, /rpg refresh's) re-mints an accessory through it");
    }
}
