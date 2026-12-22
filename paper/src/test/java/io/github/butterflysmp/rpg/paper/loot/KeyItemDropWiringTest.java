package io.github.butterflysmp.rpg.paper.loot;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E3 (the seat's Eye brief, 2026-12-21): AN ITEM ID MAY BE A KEY ITEM, at the loader, the drop and {@code /rpg give}, and
 * a key item takes nothing gear-only (no enchant roll, no gear score, no gear score floor), BY ITS DEFINITION'S TYPE: gear
 * is asked first, and only an id no gear has is asked of the key items, whose door is {@code KeyItems.mint} alone.
 *
 * <p>Held by SOURCE SCANS, as {@link WorldDropWiringSignatureTest} holds the gear path, because each joint needs a
 * {@code Player} or an {@code ItemStack} and there is no MockBukkit. Comments are stripped first.
 */
class KeyItemDropWiringTest {

    private static final Path P = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(Path file) throws IOException {
        return Files.readString(P.resolve(file), StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String header) {
        int at = code.indexOf(header);
        assertTrue(at >= 0, "not found: " + header);
        int open = code.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(open, i + 1);
        }
        throw new AssertionError("unbalanced: " + header);
    }

    private static int count(String hay, String needle) {
        int n = 0;
        for (int i = hay.indexOf(needle); i >= 0; i = hay.indexOf(needle, i + 1)) n++;
        return n;
    }

    /** The gear-only calls of an acquisition (WorldDropMint.mintFor's three). A key item's door takes none of them. */
    private static void noGearCall(String body) {
        for (String gear : new String[] {"GearItems.mint(", "EnchantRollItems.", "GearScoreItems.", "stampOnAcquire",
                "rollOnAcquire"}) {
            assertFalse(body.contains(gear), gear + " in " + body);
        }
    }

    @Test
    void theDropsKeyDoorIsTheKeyItemMintAlone() throws IOException {
        String mint = body(code(Path.of("loot", "WorldDropMint.java")), "public static ItemStack mintKeyFor(");
        assertTrue(mint.contains("return io.github.butterflysmp.rpg.paper.keyitem.KeyItems.mint(definition, adapters.keys());"),
                mint);
        noGearCall(mint);
    }

    /** Gear first; a key item only for an id no gear has; each through its own door; one W9 line for either. */
    @Test
    void theLandingAsksGearFirstThenTheKeyItems() throws IOException {
        String land = body(code(Path.of("loot", "WorldDropService.java")), "public List<ItemStack> land(");
        int gear = land.indexOf("Optional<? extends GearDefinition> def = definitions.apply(rule.item());");
        int key = land.indexOf("Optional<KeyItemDefinition> key = def.isEmpty() ? keyItems.apply(rule.item()) : Optional.empty();");
        int gone = land.indexOf("if (def.isEmpty() && key.isEmpty()) {");
        int keyMint = land.indexOf("if (key.isPresent()) out.add(WorldDropMint.mintKeyFor(key.get(), player, adapters));");
        int gearMint = land.indexOf("else out.add(WorldDropMint.mintFor(def.get(), player, adapters));");
        int line = land.indexOf("log.info(traceLine(");
        assertTrue(gear >= 0 && key > gear && gone > key && keyMint > gone && gearMint > keyMint && line > gearMint,
                gear + " " + key + " " + gone + " " + keyMint + " " + gearMint + " " + line + ": " + land);
        assertEquals(1, count(land, "WorldDropMint.mintKeyFor("), land);
    }

    /** The plugin: the key items load after the fights and before the world drops, which accept a key item's id. */
    @Test
    void thePluginLoadsTheKeysBeforeTheDropsAndHandsThemOn() throws IOException {
        String p = code(Path.of("RpgPlugin.java"));
        int fights = p.indexOf(".loadAll(new File(contentDir, \"fights\"));");
        int keys = p.indexOf(".loadAll(new File(contentDir, \"keys\"));");
        int drops = p.indexOf(".loadAll(new File(new File(contentDir, \"loot\"), \"world\"));");
        assertTrue(fights > 0 && keys > fights && drops > keys, fights + " " + keys + " " + drops);
        assertEquals(1, count(p, "id -> gearDefinition(id).isPresent() || keyItems.find(id).isPresent(),"));
        assertTrue(p.contains("}, fights::containsKey, id -> gearDefinition(id).isPresent())"), "the fight it opens is asked");
        assertTrue(p.contains("new io.github.butterflysmp.rpg.paper.loot.WorldDropService(this::gearDefinition, keyItems::find,"));
        assertEquals(1, count(p, "RpgCommand.build(abilities, abilityService, adapters, profiles, weapons, shields, armor, tools,"
                + " keyItems, "));
    }

    /** /rpg give: suggests the key items, and gives one through KeyItems.mint after every gear kind missed. */
    @Test
    void giveKnowsTheKeyItems() throws IOException {
        String c = code(Path.of("command", "RpgCommand.java"));
        assertEquals(1, count(c, "keyItems.all().forEach(k -> builder.suggest(k.id()));"));
        String give = body(c, "private static int give(");
        int accessory = give.indexOf("if (definition == null) definition = accessories.find(id).orElse(null);");
        int key = give.indexOf("if (key != null) return giveKey(player, key, adapters);");
        int unknown = give.indexOf("\"Unknown weapon, shield, armor, tool or accessory: \"");
        assertTrue(accessory > 0 && key > accessory && unknown > key, accessory + " " + key + " " + unknown);
        String giveKey = body(c, "private static int giveKey(");
        assertTrue(giveKey.contains("player.getInventory().addItem(io.github.butterflysmp.rpg.paper.keyitem.KeyItems.mint(key, adapters.keys()));"),
                giveKey);
        noGearCall(giveKey);
    }
}
