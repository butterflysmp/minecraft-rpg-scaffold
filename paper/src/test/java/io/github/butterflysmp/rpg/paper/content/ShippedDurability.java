package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;

import java.util.Map;
import java.util.function.Predicate;

/**
 * U1 (2026-12-11; Ben: "Unbreaking shouldn't be available on magic weapons as they don't have durability"): THE DURABILITY
 * FACT ON SHIPPED CONTENT, for the tests that see the pool the roll sees. Production passes
 * {@code EnchantRollItems.durable(item)}, which reads {@code Material.getMaxDurability()} and needs a running server; a
 * test cannot, so it reads this table instead, through the SAME {@link Durability#isDurable}.
 *
 * <h2>WHERE THE NUMBERS CAME FROM: MEASURED, NOT RECALLED</h2>
 *
 * Every value is the {@code minecraft:max_damage} default component of that item in VANILLA 26.3, read on 2026-12-11 from
 * the vanilla data reports ({@code java -DbundlerMainClass=net.minecraft.data.Main -jar run/cache/mojang_26.3.jar
 * --reports}, one {@code reports/minecraft/components/item/<id>.json} per item, 1658 items, 84 with a max_damage; absent is
 * 0). Bukkit's read is the same component: {@code CraftItemType.getMaxDurability()} returns
 * {@code components().getOrDefault(DataComponents.MAX_DAMAGE, 0)} (javap of {@code run/versions/26.3/paper-26.3.jar}).
 * Control: the 84 durable items matches the "84 durable materials on a booted server" {@code tools/iron.yml} already
 * records. INVALIDATED BY a Minecraft version bump, which must re-measure this table.
 * 2026-12-14: + the seven spears, read by regenerating the same reports from the same jar (1658 items, 84 with a
 * max_damage: the control above, unchanged); each spear's figure equals its tier sword's, and every sword's read agreed
 * with this table.
 *
 * <p>The table covers every material token shipped gear names, and {@link #of} REFUSES a token it does not hold, so a new
 * item on a new material fails here, loudly, until its value is measured. It is UNGUARDABLE, NOT UNGUARDED, that the
 * server's material agrees with this table: only a boot reads {@code getMaxDurability()}.
 */
public final class ShippedDurability {

    private ShippedDurability() {}

    /** Material token (as authored in content, which is the vanilla item id) to vanilla 26.3's max_damage. */
    static final Map<String, Integer> MAX_DAMAGE = Map.ofEntries(
            Map.entry("amethyst_shard", 0),
            Map.entry("bee_nest", 0),   // 2026-12-22 (the Beehive): read from the regenerated 26.3 reports (1658 items, 84 with a max_damage); none
            Map.entry("blaze_rod", 0),
            Map.entry("bone", 0),
            Map.entry("book", 0),
            Map.entry("bow", 384),
            Map.entry("breeze_rod", 0),
            Map.entry("chainmail_boots", 195),
            Map.entry("chainmail_chestplate", 240),
            Map.entry("chainmail_helmet", 165),
            Map.entry("chainmail_leggings", 225),
            Map.entry("copper_axe", 190),
            Map.entry("copper_boots", 143),
            Map.entry("copper_chestplate", 176),
            Map.entry("copper_helmet", 121),
            Map.entry("copper_hoe", 190),
            Map.entry("copper_leggings", 165),
            Map.entry("copper_pickaxe", 190),
            Map.entry("copper_shovel", 190),
            Map.entry("copper_spear", 190),   // 2026-12-14: read from the regenerated 26.3 reports, as copper_sword
            Map.entry("copper_sword", 190),
            Map.entry("crossbow", 465),
            Map.entry("diamond_axe", 1561),
            Map.entry("diamond_boots", 429),
            Map.entry("diamond_chestplate", 528),
            Map.entry("diamond_helmet", 363),
            Map.entry("diamond_hoe", 1561),
            Map.entry("diamond_leggings", 495),
            Map.entry("diamond_pickaxe", 1561),
            Map.entry("diamond_shovel", 1561),
            Map.entry("diamond_spear", 1561),   // 2026-12-14: read from the regenerated 26.3 reports, as diamond_sword
            Map.entry("diamond_sword", 1561),
            Map.entry("echo_shard", 0),
            Map.entry("elytra", 432),   // 2026-12-19: READ, javap on the 26.3 server jar, Items.ELYTRA: durability(432)
            Map.entry("emerald", 0),
            Map.entry("glass_bottle", 0),
            Map.entry("golden_axe", 32),
            Map.entry("golden_boots", 91),
            Map.entry("golden_chestplate", 112),
            Map.entry("golden_helmet", 77),
            Map.entry("golden_hoe", 32),
            Map.entry("golden_leggings", 105),
            Map.entry("golden_pickaxe", 32),
            Map.entry("golden_shovel", 32),
            Map.entry("golden_spear", 32),   // 2026-12-14: read from the regenerated 26.3 reports, as golden_sword
            Map.entry("golden_sword", 32),
            Map.entry("iron_axe", 250),
            Map.entry("iron_boots", 195),
            Map.entry("iron_chestplate", 240),
            Map.entry("iron_helmet", 165),
            Map.entry("iron_hoe", 250),
            Map.entry("iron_leggings", 225),
            Map.entry("iron_pickaxe", 250),
            Map.entry("iron_shovel", 250),
            Map.entry("iron_spear", 250),   // 2026-12-14: read from the regenerated 26.3 reports, as iron_sword
            Map.entry("iron_sword", 250),
            Map.entry("lantern", 0),
            Map.entry("lapis_lazuli", 0),
            // 2026-12-24 (the Overgrown Totem): READ, javap on the 26.3 server jar, Items.NAUTILUS_SHELL is
            // registerItem(key, new Item.Properties().rarity(UNCOMMON)), a plain Item: no durability.
            Map.entry("nautilus_shell", 0),
            Map.entry("leather_boots", 65),
            Map.entry("leather_chestplate", 80),
            Map.entry("leather_helmet", 55),
            Map.entry("leather_leggings", 75),
            Map.entry("netherite_axe", 2031),
            Map.entry("netherite_boots", 481),
            Map.entry("netherite_chestplate", 592),
            Map.entry("netherite_helmet", 407),
            Map.entry("netherite_hoe", 2031),
            Map.entry("netherite_leggings", 555),
            Map.entry("netherite_pickaxe", 2031),
            Map.entry("netherite_scrap", 0),
            Map.entry("netherite_shovel", 2031),
            Map.entry("netherite_spear", 2031),   // 2026-12-14: read from the regenerated 26.3 reports, as netherite_sword
            Map.entry("netherite_sword", 2031),
            // 2026-12-20 (the Blast Fungus item piece): READ, javap on the 26.3 server jar, Items.POPPED_CHORUS_FRUIT is
            // registerItem(key), a plain Item on a bare Item.Properties(): no durability.
            Map.entry("popped_chorus_fruit", 0),
            Map.entry("prismarine_crystals", 0),
            Map.entry("pumpkin_seeds", 0),
            Map.entry("raw_gold", 0),
            Map.entry("red_mushroom", 0),
            Map.entry("shears", 238),
            Map.entry("shield", 336),
            Map.entry("shulker_shell", 0),
            Map.entry("stick", 0),
            Map.entry("stone_axe", 131),
            Map.entry("stone_hoe", 131),
            Map.entry("stone_pickaxe", 131),
            Map.entry("stone_shovel", 131),
            Map.entry("stone_spear", 131),   // 2026-12-14: read from the regenerated 26.3 reports, as stone_sword
            Map.entry("stone_sword", 131),
            Map.entry("wooden_axe", 59),
            Map.entry("wooden_hoe", 59),
            Map.entry("wooden_pickaxe", 59),
            Map.entry("wooden_shovel", 59),
            Map.entry("wooden_spear", 59),   // 2026-12-14: read from the regenerated 26.3 reports, as wooden_sword
            Map.entry("wooden_sword", 59)
    );

    /**
     * THE SHIPPED RARITY TABLE, {@code content/durability.yml}, read by the production loader (Ben, 2026-12-19: "We need to
     * do a Durability Balance across all items").
     */
    public static final io.github.butterflysmp.rpg.core.weapon.DurabilityTable TABLE = loadTable();

    private static io.github.butterflysmp.rpg.core.weapon.DurabilityTable loadTable() {
        java.util.logging.Logger quiet = java.util.logging.Logger.getLogger("ShippedDurability-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        // No fallback (a null jar copy): a refused shipped file throws here, rather than being read again as itself.
        return new DurabilityLoader(quiet).load(java.nio.file.Path.of("src", "main", "resources", "content",
                "durability.yml").toFile(), () -> null);
    }

    /**
     * THE MAXIMUM THIS GEAR IS MINTED WITH, 0 when it has none: since 2026-12-19 its rarity's ({@link #TABLE}) when it is
     * durable, by the mint's own {@code GearItems.maximumAtMint} over its material's measured maximum. An accessory's mint
     * writes none, and every accessory material measures 0, so it answers 0 here too.
     * (Until 2026-12-19 this answered the material's maximum, or a slingshot's authored 384.)
     */
    public static int maxOf(GearDefinition gear) {
        if (gear instanceof io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition) return 0;
        return io.github.butterflysmp.rpg.paper.weapon.GearItems.maximumAtMint(gear, materialMaxOf(gear), TABLE).orElse(0);
    }

    /** The vanilla max_damage of this gear's material; refuses a token the table does not hold. */
    public static int materialMaxOf(GearDefinition gear) {
        Integer max = MAX_DAMAGE.get(gear.material());
        if (max == null) {
            throw new IllegalStateException("gear '" + gear.id() + "' mints on '" + gear.material()
                    + "', which ShippedDurability has not measured: read its max_damage from the vanilla reports and add it");
        }
        return max;
    }

    /** Does this gear's material have durability: the fact production reads off the item, by the same function. */
    public static boolean of(GearDefinition gear) {
        return Durability.isDurable(maxOf(gear));
    }

    /** {@code EnchantRollItems.has} as the roll asks it, with this table's durability and NO ride (the old one-argument form). */
    public static EnchantRoll.Has has(GearDefinition gear) {
        return EnchantRollItems.has(gear, id -> false, of(gear));
    }

    /** {@code EnchantRollItems.has} as the roll asks it, with this table's durability and the given ride predicate. */
    public static EnchantRoll.Has has(GearDefinition gear, Predicate<String> rides) {
        return EnchantRollItems.has(gear, rides, of(gear));
    }
}
