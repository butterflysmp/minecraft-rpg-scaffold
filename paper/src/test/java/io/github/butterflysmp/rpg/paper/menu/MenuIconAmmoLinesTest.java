package io.github.butterflysmp.rpg.paper.menu;

import com.github.retrooper.packetevents.protocol.nbt.NBTByte;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoEffect;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.packet.AmmoTooltipRewrite;
import io.github.butterflysmp.rpg.paper.packet.AmmoTooltipSnapshot;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K2 (the seat's amendment 1, 2026-12-11): a MENU ICON CARRIES NO AMMO LINES, BECAUSE IT CARRIES {@link Keys#MENU_ICON}.
 *
 * <p>Ben, 2026-12-11: <i>"the power and can dye sheep tooltips for dyes is shown on some of the fragments in the build
 * menu. this shouldn't be the case"</i>. The lines are ours, not vanilla's: {@code AmmoTooltipRewrite} appends the ammo
 * block to any PLAIN stack of an ammo material (no key in our namespace), and a menu icon was plain. The fix marks every
 * icon with one key of ours ({@code MenuIcons.mark}) and leaves the rewrite exactly as it shipped.
 *
 * <p><b>The rewrite is called as it stands, by reflection.</b> Its decision ({@code decorated}) is package-private, and
 * the amendment's stop rule forbids changing any file under {@code paper/**}{@code /packet/**}, the test tree included, so
 * this test lives in {@code menu} and reaches the method by name. The key's NAME is {@link Keys#MENU_ICON}, the
 * constant {@code Keys} builds the real key from; its namespace here is {@code "rpg"}, as in
 * {@code AmmoTooltipRewriteTest}, because the real one comes from the plugin and no plugin runs offline.
 *
 * <p>The dye here is authored as {@code content/ammo/dye.yml} authors it (power 1.00, damage 0, "Can Dye Sheep", off
 * hand only), so the lines a plain red dye gains are the lines Ben saw.
 */
class MenuIconAmmoLinesTest {

    private static final String NS = "rpg";

    private static final AmmoTooltipSnapshot SNAPSHOT = AmmoTooltipSnapshot.of(AmmoRegistry.of(List.of(
            new AmmoDefinition("dye", List.of("red_dye", "lime_dye"), Rarity.COMMON, 0, 1.0, 0,
                    Optional.of(AmmoEffect.DYE_SHEEP), true, Optional.of("Can Dye Sheep")))));

    /** custom_data as the wire carries a Bukkit-keyed item: {"PublicBukkitValues": {"<key>": 1b}}. */
    private static NBTCompound keyed(String key) {
        NBTCompound bukkit = new NBTCompound();
        bukkit.setTag(key, new NBTByte((byte) 1));
        NBTCompound data = new NBTCompound();
        data.setTag("PublicBukkitValues", bukkit);
        return data;
    }

    /** The menu icon's key as the wire names it. Mutation 2 renames this OUTSIDE our namespace. */
    private static String iconKey() {
        return NS + ":" + Keys.MENU_ICON;
    }

    private static Component line(String text) {
        return Component.text(text, NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false);
    }

    @SuppressWarnings("unchecked")
    private static Optional<List<Component>> decorated(String itemId, NBTCompound customData, List<Component> lore)
            throws ReflectiveOperationException {
        Method m = AmmoTooltipRewrite.class.getDeclaredMethod("decorated", String.class, NBTCompound.class, List.class,
                AmmoTooltipSnapshot.class, String.class);
        m.setAccessible(true);
        return (Optional<List<Component>>) m.invoke(null, itemId, customData, lore, SNAPSHOT, NS);
    }

    @Test
    void theKeysNameIsTheMenuIconMarker() {
        assertEquals("menu_icon", Keys.MENU_ICON);
    }

    /** THE ROW. A red dye icon with our name and lore and the marker: nothing appended. */
    @Test
    void anAmmoMaterialCarryingTheIconKeyIsNotDecorated() throws ReflectiveOperationException {
        List<Component> ours = List.of(line("Fragment of Vigor"), line("+2 Max Health"));
        assertEquals(Optional.empty(), decorated("minecraft:red_dye", keyed(iconKey()), ours));
        assertEquals(Optional.empty(), decorated("minecraft:lime_dye", keyed(iconKey()), List.of()));
    }

    /** CONTROL, the same material with no key of ours: still decorated, with exactly the dye's lines. */
    @Test
    void theSameMaterialWithNoKeyOfOursStillIs() throws ReflectiveOperationException {
        List<Component> dye = SNAPSHOT.lines("red_dye").orElseThrow();
        assertEquals(5, dye.size(), "the dye's block: Power, Can Dye Sheep, off hand, blank, Common Ammo");
        assertEquals(Optional.of(dye), decorated("minecraft:red_dye", null, List.of()));
        assertEquals(Optional.of(dye), decorated("minecraft:red_dye", keyed("otherplugin:menu_icon"), List.of()),
                "a key in ANOTHER namespace is not ours, so it does not stop the lines");
    }

    /** A real minted item (a key of ours that is not the marker) is as before: not decorated. */
    @Test
    void aRealMintedItemIsAsBefore() throws ReflectiveOperationException {
        assertEquals(Optional.empty(), decorated("minecraft:red_dye", keyed(NS + ":weapon_id"), List.of()));
        assertTrue(decorated("minecraft:stone", keyed(iconKey()), List.of()).isEmpty(), "not ammo at all");
    }
}
