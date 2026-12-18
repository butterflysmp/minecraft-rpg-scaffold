package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;

import java.nio.file.Path;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * THE SHIPPED TOOLS, as a test's shipped-enchant load is handed them (the seat's R3, 2026-12-17): since Silk Touch and
 * Fortune name tools, a loader built without {@link EnchantLoader#withTools} skips both with a warning, as the server
 * would if the tools loaded after the enchants. One place, so every shipped load sees the same tools.
 */
public final class ShippedTools {

    private ShippedTools() {}

    /** Whether an id is a shipped tool, read from {@code content/tools} as {@code RpgPlugin} reads it. */
    public static Predicate<String> ids() {
        ToolRegistry tools = new ToolLoader(Logger.getLogger("ShippedTools-" + System.nanoTime()))
                .loadAll(Path.of("src", "main", "resources", "content", "tools").toFile());
        return id -> tools.find(id).isPresent();
    }
}
