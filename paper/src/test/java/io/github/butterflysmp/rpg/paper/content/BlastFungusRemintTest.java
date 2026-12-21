package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponDurability;
import io.github.butterflysmp.rpg.paper.weapon.WeaponModel;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A BLAST FUNGUS A PLAYER ALREADY HOLDS BECOMES THE NEW ITEM AT ITS NEXT RE-MINT, AND KEEPS WHAT IT EARNED (the Blast
 * Fungus item piece, 2026-12-20, G4; the seat's amendment 1, item 2). The material changes under the held item, red
 * mushroom to popped chorus fruit.
 *
 * <p>Two halves, because no {@code ItemStack} can be built without a server (there is no MockBukkit):
 * <ul>
 *   <li><b>The new material and the model</b> come from {@code mint(current)}: {@code WeaponItems.remint} begins by minting
 *       FRESH from the definition loaded now, and the mint sets {@link WeaponModel}'s model. Held by a scan of the source,
 *       comments stripped. The definition's own material and model are {@code BlastFungusContentTest}'s.</li>
 *   <li><b>What it earned</b> is {@link GearItems#carryInstanceData}, EXECUTED here over two metas whose data is a map, with
 *       the two materials of this change: the id, the enchants (their levels are in that string), the conversion step,
 *       the gear score. Its name is display, rebuilt by the mint from the content's {@code display_name}, the same
 *       "Blast Fungus" as before. Wear: neither material has a maximum (ShippedDurability: red_mushroom 0,
 *       popped_chorus_fruit 0, READ in the 26.3 server jar), so there is none to carry and none is lost.</li>
 * </ul>
 */
class BlastFungusRemintTest {

    private static final Path WEAPON = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "weapon");

    private final Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
            new Class<?>[]{Plugin.class}, (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));

    /**
     * An item meta whose persistent data is a map. NOT Damageable: the wear arm asks {@code Material.getMaxDurability},
     * which throws without a server ("No RegistryAccess implementation found", EXECUTED 2026-12-20), so that arm is
     * executed on its own below, through the same {@link WeaponDurability#maximum}, with the measured figures. The call
     * on the real item's material is UNGUARDABLE, NOT UNGUARDED, headless: only a boot reads it.
     */
    private static final class FakeMeta {
        final Map<NamespacedKey, Object> pdc = new HashMap<>();
        final org.bukkit.inventory.meta.ItemMeta meta;

        FakeMeta() {
            PersistentDataContainer container = (PersistentDataContainer) Proxy.newProxyInstance(
                    PersistentDataContainer.class.getClassLoader(), new Class<?>[]{PersistentDataContainer.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "set" -> { pdc.put((NamespacedKey) a[0], a[2]); yield null; }
                        case "get" -> pdc.get((NamespacedKey) a[0]);
                        case "has" -> pdc.containsKey((NamespacedKey) a[0]);
                        default -> throw new UnsupportedOperationException(m.getName());
                    });
            meta = (org.bukkit.inventory.meta.ItemMeta) Proxy.newProxyInstance(
                    org.bukkit.inventory.meta.ItemMeta.class.getClassLoader(),
                    new Class<?>[]{org.bukkit.inventory.meta.ItemMeta.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "getPersistentDataContainer" -> container;
                        default -> throw new UnsupportedOperationException(m.getName());
                    });
        }
    }

    @Test
    void theCarryOnTheMaterialChangeKeepsWhatItEarned() {
        FakeMeta held = new FakeMeta();
        held.pdc.put(keys.weaponId, "blast_fungus");
        String enchants = "v1;fast_and_fungal=2:0;attunement=3:0";
        held.pdc.put(keys.enchantData, enchants);
        held.pdc.put(keys.enchantRolled, (byte) 1);
        held.pdc.put(keys.enchantStep, 2);
        held.pdc.put(keys.gearScore, 237);
        FakeMeta fresh = new FakeMeta();

        GearItems.carryInstanceData(held.meta, fresh.meta, keys.weaponId, keys, Material.RED_MUSHROOM,
                Material.POPPED_CHORUS_FRUIT);

        assertEquals("blast_fungus", fresh.pdc.get(keys.weaponId), "its id");
        assertEquals(enchants, fresh.pdc.get(keys.enchantData), "its enchants and their levels, as they were");
        assertEquals((byte) 1, fresh.pdc.get(keys.enchantRolled));
        assertEquals(2, fresh.pdc.get(keys.enchantStep), "its conversion step");
        assertEquals(237, fresh.pdc.get(keys.gearScore), "its gear score");
        assertEquals(held.pdc.keySet(), fresh.pdc.keySet(), "everything it carried, and nothing else");
    }

    /**
     * The wear arm, by the function carryWear asks, with each material's measured maximum (ShippedDurability, READ:
     * red_mushroom 0, popped_chorus_fruit 0) and no maximum of the item's own: none on the fresh item, so carryWear
     * returns before it writes anything; and none on the held one, so there was no wear to lose.
     */
    @Test
    void neitherMaterialHasAMaximum_soThereIsNoWearToCarryOrLose() {
        int redMushroom = ShippedDurability.MAX_DAMAGE.get("red_mushroom");
        int chorus = ShippedDurability.MAX_DAMAGE.get("popped_chorus_fruit");
        assertEquals(java.util.OptionalInt.empty(), WeaponDurability.maximum(null, () -> chorus), "the fresh item");
        assertEquals(java.util.OptionalInt.empty(), WeaponDurability.maximum(null, () -> redMushroom), "the held item");
        // CONTROL: a material with a maximum answers it, so the empty answers above are the figures', not the function's.
        assertEquals(java.util.OptionalInt.of(384), WeaponDurability.maximum(null, () -> 384));
    }

    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(WEAPON.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    /** The re-mint mints fresh from the current definition, so the material and the model are the content's now. */
    @Test
    void theRemintIsAFreshMintOfTheCurrentDefinition_whichWearsItsModel() throws IOException {
        String items = flat(Path.of("WeaponItems.java"));
        assertTrue(items.contains("public static ItemStack remint(ItemStack old, WeaponDefinition current, AdapterContext"
                + " adapters) { ItemStack fresh = mint(current, adapters);"), "remint begins with a fresh mint");
        assertTrue(items.contains("GearItems.carryInstanceData(oldMeta, meta, adapters.keys().weaponId, adapters.keys(),"
                + " old.getType(), fresh.getType());"), "then carries onto it");
        assertTrue(items.contains("WeaponModel.modelOf(weapon).ifPresent(meta::setItemModel);"), "the mint sets the model");
    }
}
