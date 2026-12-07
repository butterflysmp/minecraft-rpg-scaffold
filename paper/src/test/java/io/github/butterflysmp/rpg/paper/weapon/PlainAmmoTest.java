package io.github.butterflysmp.rpg.paper.weapon;

import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SLINGSHOT FIRES ONLY A PLAIN ITEM (the seat's A1, 2026-12-06, after GATE-slingshot-R's SL6 shot and spent the
 * {@code crit_chance_boost_TEMP} dev item, a GOLD_NUGGET carrying our key): an item that carries NO persistent data key
 * in our plugin's namespace, whatever the key. Not a list of our item kinds. Asked at the pick and again at the spend.
 */
class PlainAmmoTest {

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";
    private static final String OURS = "rpg";

    private static String body(String file, String signature) throws IOException {
        String src = Files.readString(Path.of(P + file), StandardCharsets.UTF_8).replace("\r", "");
        int at = src.indexOf(signature);
        assertTrue(at > 0, file + ": '" + signature + "' is not found -- the scan is blind");
        int end = src.indexOf("\n    }\n", at);
        assertTrue(end > at, file + ": no closing brace after '" + signature + "'");
        return src.substring(at, end);
    }

    /** The rule, on key sets: any key of ours at all makes an item not plain; none, or only foreign keys, leaves it plain. */
    @Test
    void anyKeyInOurNamespaceMakesAnItemNotPlain() {
        assertTrue(PlainItems.plain(Set.of(), OURS), "no key: a plain nugget");
        assertFalse(PlainItems.plain(Set.of(new NamespacedKey(OURS, "crit_chance_boost_temp")), OURS),
                "SL6's item: the dev crit nugget");
        // Not a list of kinds: a key no item kind uses today is still ours.
        assertFalse(PlainItems.plain(Set.of(new NamespacedKey(OURS, "some_key_added_next_year")), OURS));
        assertTrue(PlainItems.plain(Set.of(new NamespacedKey("someplugin", "crit_chance_boost_temp")), OURS),
                "another plugin's key, even one spelt as ours: plain to us");
        assertTrue(PlainItems.plain(Set.of(NamespacedKey.minecraft("anything")), OURS));
        assertFalse(PlainItems.plain(List.of(new NamespacedKey("someplugin", "x"), new NamespacedKey(OURS, "nexus")), OURS),
                "one key of ours among foreign ones");
    }

    /**
     * "Any key of ours" covers every item kind only because every key we write is built on the plugin: one
     * {@code NamespacedKey} in {@code Keys} on anything else would be a kind the rule cannot see.
     */
    @Test
    void everyKeyWeBuildIsInOurNamespace() throws IOException {
        String keys = Files.readString(Path.of(P + "adapter/Keys.java"), StandardCharsets.UTF_8);
        Matcher all = Pattern.compile("new NamespacedKey\\(").matcher(keys);
        Matcher ours = Pattern.compile("new NamespacedKey\\(plugin,").matcher(keys);
        int a = 0, o = 0;
        while (all.find()) a++;
        while (ours.find()) o++;
        assertTrue(a >= 50, "control: the scan finds Keys' constructors, " + a);
        assertEquals(a, o, "every key Keys builds is the plugin's");
        assertFalse(keys.contains("NamespacedKey.minecraft(") || keys.contains("NamespacedKey.fromString("), "no other form");
    }

    /** A3: ONE predicate, asked by the pick and by the spend's re-check, so the two cannot drift. */
    @Test
    void thePickAndTheSpendAskTheOnePredicate() throws IOException {
        String slot = body("weapon/SlingshotDraw.java", "private AmmoPick.Slot slot(int index, ItemStack item) {");
        String spend = body("weapon/SlingshotDraw.java", "private void spend(Player player, AmmoPick.Picked picked) {");
        assertTrue(slot.contains("!PlainItems.isPlain(item, adapters.keys())"), slot);
        assertTrue(spend.contains("PlainItems.isPlain(stack, adapters.keys())"), spend);
        for (String b : List.of(slot, spend)) {
            assertFalse(b.contains("neverAnIngredient"), "the narrower gear-and-Nexus test is gone: " + b);
        }
        String plain = body("weapon/PlainItems.java", "public static boolean isPlain(ItemStack item, Keys keys) {");
        assertTrue(plain.contains("plain(item.getPersistentDataContainer().getKeys(), keys.namespace())"), plain);
    }

    /**
     * A4 (the seat's ruling 4 on GATE-slingshot-R's readings): {@code MIRROR slotchange} is written under the trace only.
     * MR1 read it under the scenario's {@code trace: on}, so no frozen gate's bound line moves.
     */
    @Test
    void theMirrorsSlotChangeLineIsWrittenUnderTheTraceOnly() throws IOException {
        String sig = "public void onInventorySlotChange(io.papermc.paper.event.player.PlayerInventorySlotChangeEvent event) {";
        String listener = body("listener/RpgListeners.java", sig);
        assertTrue(listener.contains(".redrawForSlotChange(holder, adapters.keys(),\n"
                + "                            line -> { if (adapters.mobTrace().getAsBoolean()) plugin.getLogger().info(line); }));"),
                listener);
        assertFalse(listener.contains("line -> plugin.getLogger().info(line)"), "no unconditional writer is left");
    }
}
