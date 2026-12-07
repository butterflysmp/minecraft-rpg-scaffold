package io.github.butterflysmp.rpg.paper.packet;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A8, AND THE GLUE NO OFFLINE TEST CAN RUN (the seat's brief, 2026-12-07), beside {@link PacketListenerBaseTest}.
 * PacketEvents' item types need its running API, so the listener's calls are pinned by their SOURCE: what they may
 * import, what they must never call, and the three lines the threading and byte-for-byte rules rest on. Each pin has a
 * control on a file that does the forbidden thing, so a pin that cannot fail is seen to fail.
 */
class AmmoTooltipSourceTest {

    private static final Path PACKET = Path.of("src/main/java/io/github/butterflysmp/rpg/paper/packet");
    private static final List<Path> SURFACE = List.of(PACKET.resolve("AmmoTooltipListener.java"),
            PACKET.resolve("AmmoTooltipRewrite.java"));

    /** Calls and types that would read or write the SERVER's item, or the Bukkit world. */
    private static final Pattern FORBIDDEN = Pattern.compile(
            "org\\.bukkit\\.inventory|org\\.bukkit\\.Material|ItemMeta|getInventory\\(|getItemInMainHand|"
                    + "getPersistentDataContainer|updateInventory|org\\.bukkit\\.Bukkit\\b|getOpenInventory");

    private static String code(Path p) throws IOException {
        // Comments are prose ABOUT the forbidden things (the class notes name them); strip them before scanning.
        String s = Files.readString(p);
        s = s.replaceAll("(?s)/\\*.*?\\*/", "");
        return s.replaceAll("//[^\\n]*", "");
    }

    private static List<String> bukkitImports(String code) {
        Matcher m = Pattern.compile("(?m)^import (org\\.bukkit\\.[\\w.]+);").matcher(code);
        List<String> out = new java.util.ArrayList<>();
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    void theListenersWholeSurfaceCallsNothingOnBukkitsInventoryOrItemTypes() throws IOException {
        for (Path p : SURFACE) {
            assertFalse(FORBIDDEN.matcher(code(p)).find(), p + " names a forbidden Bukkit item or inventory call");
        }
    }

    /** The control: the same scan finds the forbidden types in a file that uses them. */
    @Test
    void control_theScanFindsBukkitsItemTypesWhereTheyAre() throws IOException {
        Path plainItems = Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/PlainItems.java");
        assertTrue(FORBIDDEN.matcher(code(plainItems)).find());
    }

    @Test
    void theOnlyBukkitTypeIsThePlayerTheHopNeeds_andTheRewriteImportsNone() throws IOException {
        assertEquals(List.of("org.bukkit.entity.Player"), bukkitImports(code(SURFACE.get(0))));
        assertEquals(List.of(), bukkitImports(code(SURFACE.get(1))));
        assertEquals(List.of("org.bukkit.NamespacedKey", "org.bukkit.inventory.ItemStack"), bukkitImports(
                code(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/PlainItems.java"))), "control");
    }

    /** A7: the logger is reached only through the hop; a direct call would lock on the Netty thread. */
    @Test
    void theTraceLineIsLoggedOnlyThroughTheHop() throws IOException {
        String c = code(SURFACE.get(0));
        assertEquals(1, count(c, "log.accept("), "one logger call");
        assertEquals(1, count(c, "bukkit(player, () -> log.accept(line));"), "and it is inside bukkit(...)");
    }

    /** P2: an untouched packet's last wrapper is put back; a changed one is marked for re-encode. */
    @Test
    void anUntouchedPacketPassesAsItsOriginalBytes() throws IOException {
        String c = code(SURFACE.get(0));
        assertEquals(1, count(c, "PacketWrapper<?> before = event.getLastUsedWrapper();"));
        assertEquals(1, count(c, "else event.setLastUsedWrapper(before);"));
        assertEquals(1, count(c, "if (changed) event.markForReEncode(true);"));
    }

    /** P2: the stack read off the packet is never mutated; its copy is. */
    @Test
    void theStackReadIsNeverMutated_onlyItsCopy() throws IOException {
        String c = code(SURFACE.get(1));
        assertEquals(0, count(c, "stack.setComponent("));
        assertEquals(1, count(c, "ItemStack copy = stack.copy();"));
        assertEquals(1, count(c, "copy.setComponent(ComponentTypes.LORE,"));
    }

    @Test
    void theListenerIsRegisteredOnceWithTheHolderPublishedAtLoad() throws IOException {
        String plugin = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/RpgPlugin.java"));
        assertEquals(1, count(plugin, "new io.github.butterflysmp.rpg.paper.packet.AmmoTooltipListener(scheduler, ammoTooltips,"));
        assertEquals(1, count(plugin, "ammoTooltips.publish(io.github.butterflysmp.rpg.paper.packet.AmmoTooltipSnapshot.of(ammo));"));
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }
}
