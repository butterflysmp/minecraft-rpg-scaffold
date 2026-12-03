package io.github.butterflysmp.rpg.paper.catalogue;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K3's WIRING, read from the source (no server runs in a unit test). Each method body is bounded STRUCTURALLY, from
 * its declaration to the next member's annotation or javadoc, never by a line count. Each test names its rule.
 */
class CatalogueWiringSignatureTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String read(String relative) throws IOException {
        return Files.readString(MAIN.resolve(relative)).replace("\r\n", "\n");
    }

    /** The body of the member declared by {@code signature}: up to the next member's annotation or javadoc. */
    static String body(String src, String signature) {
        int start = src.indexOf(signature);
        assertTrue(start >= 0, "declared: " + signature);
        int end = src.length();
        for (String next : new String[] {"\n    @EventHandler", "\n    /**", "\n    @Override"}) {
            int at = src.indexOf(next, start + signature.length());
            if (at >= 0) end = Math.min(end, at);
        }
        return src.substring(start, end);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    /** ONE place decides: the existing slot-change handler, and no other call in the main sources. */
    @Test
    void theSlotChangePath_isTheOnePlaceThatDecides() throws IOException {
        String listeners = read("listener/RpgListeners.java");
        String handler = body(listeners, "public void onInventorySlotChange(");
        assertTrue(handler.contains("getNewItemStack"), "control: the bounded body is the slot-change handler");
        assertEquals(1, count(handler, "adapters.catalogue().possess("), "the handler asks the Catalogue");

        int calls = 0;
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                calls += count(Files.readString(f), "catalogue().possess(");
            }
        }
        assertEquals(1, calls, "no second caller of the slot-change entry anywhere in the main sources");
    }

    /** The join loads the discoveries AFTER the vault and the accessories, so the catch-up reads them settled. */
    @Test
    void theJoin_startsTheCatalogue_afterTheVaultAndTheAccessories() throws IOException {
        String join = body(read("listener/RpgListeners.java"), "public void onJoin(PlayerJoinEvent event)");
        int vault = join.indexOf("vaults.onJoin(");
        int accessories = join.indexOf("adapters.accessories().service().onJoin(");
        int catalogue = join.indexOf("adapters.catalogue().onJoin(");
        assertTrue(vault >= 0 && accessories >= 0 && catalogue >= 0, "all three in the join handler");
        assertTrue(vault < catalogue && accessories < catalogue, "the Catalogue's load is queued after both");
    }

    /** The quit forgets him; the disable flushes the discoveries before the storage executor drains. */
    @Test
    void theQuitForgets_andTheDisableFlushesBeforeTheDrain() throws IOException {
        String quit = body(read("listener/RpgListeners.java"), "public void onQuit(PlayerQuitEvent event)");
        assertEquals(1, count(quit, "adapters.catalogue().onQuit("), "the quit forgets him");

        String plugin = read("RpgPlugin.java");
        int flush = plugin.indexOf("discoveries.saveAllAndClear()");
        int drain = plugin.indexOf("storageIo.shutdown();");
        assertTrue(flush >= 0 && drain >= 0, "both present");
        assertTrue(flush < drain, "the flush is awaited before the executor drains");
        assertEquals(1, count(plugin, "adapters.catalogue().bind("), "bound once at enable");
    }
}
