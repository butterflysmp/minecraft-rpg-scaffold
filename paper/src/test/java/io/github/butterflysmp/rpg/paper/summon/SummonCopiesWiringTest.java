package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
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
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SUMMON COPIES (Ben, 2026-12-20: "I want players to be able to use duplicates of summons if they have multiple weapons
 * for it"; "Yes, stamp a hidden ID"; "Only that whistle's wolf"). The rules are {@code SummonCopiesTest}'s (core); this
 * holds the paper joints:
 * <ul>
 *   <li>C1, THE CARRY: {@link GearItems#carryInstanceData} moves the id, EXECUTED here over two metas whose data is a
 *       map. That every re-mint reaches {@code carryInstanceData} is the existing re-mint tests' (the Blast Fungus,
 *       smithing and ladder carries).</li>
 *   <li>C1, THE KEY: {@code summon_item}, a STRING, in the item's container.</li>
 *   <li>C4: the left click's order, the dismiss and the saddle's sweep resolve by the HELD COPY's id; the left click
 *       never falls back to the weapon id.</li>
 *   <li>C5, C6: the refused line and the probe carry the item token, last.</li>
 * </ul>
 * UNGUARDABLE, NOT UNGUARDED, headless: {@code SummonItemIds.stamp} itself, which reads and writes a real player's main
 * hand (no {@code ItemStack} or {@code Player} can be built without a server; there is no MockBukkit). Its place in the
 * cast, after the charge's success and before the spawn, is {@code SummonWiringTest.theCapIsDecidedBeforeTheCharge}'s; what
 * it writes is owed to a gate row.
 */
class SummonCopiesWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private final Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
            new Class<?>[]{Plugin.class}, (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));

    /** An item meta whose persistent data is a map (the shape of {@code BlastFungusRemintTest}'s). Not Damageable. */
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

    // ------------------------------------------------------------------------------------------------ C1

    @Test
    void theKeyIsSummonItem() {
        assertEquals("rpg:summon_item", keys.summonItem.toString());
    }

    /** A re-minted copy keeps its id, so it still owns, commands and dismisses the summon it cast. EXECUTED. */
    @Test
    void theReMintCarriesTheId() {
        FakeMeta held = new FakeMeta();
        held.pdc.put(keys.weaponId, "bone_whistle");
        held.pdc.put(keys.summonItem, "aaaaaaaa-0000-4000-8000-000000000001");
        FakeMeta fresh = new FakeMeta();
        GearItems.carryInstanceData(held.meta, fresh.meta, keys.weaponId, keys, Material.BONE, Material.BONE);
        assertEquals("aaaaaaaa-0000-4000-8000-000000000001", fresh.pdc.get(keys.summonItem), "the id, as it was");
        assertEquals(held.pdc.keySet(), fresh.pdc.keySet(), "everything it carried, and nothing else");
    }

    /** An item never stamped stays unstamped: the carry invents no id (only a cast stamps one). EXECUTED. */
    @Test
    void anUnstampedItemStaysUnstamped() {
        FakeMeta held = new FakeMeta();
        held.pdc.put(keys.weaponId, "bone_whistle");
        FakeMeta fresh = new FakeMeta();
        GearItems.carryInstanceData(held.meta, fresh.meta, keys.weaponId, keys, Material.BONE, Material.BONE);
        assertFalse(fresh.pdc.containsKey(keys.summonItem));
        assertEquals(Optional.empty(), SummonItemIds.read(fresh.meta, keys));
    }

    @Test
    void theReadAnswersTheStampAndNothingElse() {
        FakeMeta m = new FakeMeta();
        assertEquals(Optional.empty(), SummonItemIds.read(m.meta, keys), "none");
        m.pdc.put(keys.summonItem, "");
        assertEquals(Optional.empty(), SummonItemIds.read(m.meta, keys), "a blank value is none");
        m.pdc.put(keys.summonItem, "x1");
        assertEquals(Optional.of("x1"), SummonItemIds.read(m.meta, keys));
        assertEquals(Optional.empty(), SummonItemIds.read((org.bukkit.inventory.meta.ItemMeta) null, keys));
    }

    /** The stamp writes only its key, through the item's own meta, and puts the stack back in his main hand. */
    @Test
    void theStampWritesOnlyItsKey_toTheMainHand() throws IOException {
        String s = flat("summon/SummonItemIds.java");
        String stamp = body(s, "static String stamp(Player player, Keys keys) {");
        assertTrue(stamp.contains("ItemStack held = player.getInventory().getItemInMainHand();"), "the main hand");
        assertTrue(stamp.contains("if (have.isPresent()) return have.get();"), "an id already stamped is kept");
        assertTrue(stamp.contains("String id = UUID.randomUUID().toString();"), "a random UUID");
        assertTrue(stamp.contains("held.editMeta(meta -> meta.getPersistentDataContainer().set(keys.summonItem,"
                + " PersistentDataType.STRING, id));"), "one write: the key, a STRING");
        assertTrue(stamp.contains("player.getInventory().setItemInMainHand(held);"), "put back in his hand");
        for (String visible : new String[] {"lore", "displayName", "customName", "Glint", "setItemModel"}) {
            assertFalse(s.contains(visible), "nothing a player sees: " + visible);
        }
    }

    // ------------------------------------------------------------------------------------------------ C4

    /** The left click (Sic, Mark, Charge; the ridden bite and fireball) resolves the HELD COPY's summon, never the kind's. */
    @Test
    void theLeftClickResolvesTheHeldCopysSummon_andNeverFallsBackToTheWeaponId() throws IOException {
        String direct = body(flat("summon/SummonService.java"), "public Optional<CastResult> direct(Player player,");
        assertEquals(1, count(direct, "bodyOf("), "one body lookup in the left click");
        assertTrue(direct.contains("Optional<UUID> body = store().bodyOf(player.getUniqueId(), weapon.id(),"
                + " SummonItemIds.read(player.getInventory().getItemInMainHand(), ctx.keys()).orElse(\"\"));"));
        assertFalse(direct.contains(".or("), "no fallback");
        assertTrue(direct.indexOf("bodyOf(") < direct.indexOf("rides.bite(player, body.get())")
                && direct.indexOf("rides.bite(") < direct.indexOf("rides.fireball(player, body.get())"),
                "the bite and the fireball are asked of that body");
    }

    @Test
    void theSaddlesSweepFollowsOnlyTheCopyThatCastTheRide() throws IOException {
        String held = body(flat("summon/SummonRides.java"), "public void heldChanged(Player him, org.bukkit.inventory.ItemStack now) {");
        int kind = held.indexOf(".filter(summon.get().weaponId()::equals).isEmpty()) return;");
        int copy = held.indexOf("if (SummonItemIds.read(now, ctx.keys()).filter(summon.get().itemId()::equals).isEmpty()) return;");
        int sweep = held.indexOf("sweep(him, r.get().body(), Bukkit.getCurrentTick());");
        assertTrue(kind > 0 && copy > kind && sweep > copy, kind + " " + copy + " " + sweep);
    }

    /** Mounting asks his EMPTY main hand, not the weapon in it (R2): it is not tied to a copy, and is left as it was. */
    @Test
    void mountingIsNotTiedToTheHeldWeapon_andIsUnchanged() throws IOException {
        String interact = body(flat("summon/SummonRides.java"), "public void interact(Player him, Entity clicked, EquipmentSlot hand) {");
        assertTrue(interact.contains("him.getInventory().getItemInMainHand().getType().isAir(),"));
        assertFalse(interact.contains("SummonItemIds"), "no copy rule at the mount");
    }

    // ------------------------------------------------------------------------------------------------ C5, C6

    @Test
    void theRefusedLineEndsWithTheHeldCopysToken() throws IOException {
        String cast = body(flat("summon/SummonService.java"), "public CastResult cast(Player player,");
        assertTrue(cast.contains("ctx.log().info(\"SUMMON refused owner=\" + player.getUniqueId() + \" weapon=\" + weapon.id()"
                + " + \" verdict=\" + verdict + \" max=\" + (max.isPresent() ? max.getAsInt() : \"unknown\") + \" \""
                + " + SummonTrace.itemToken(heldItem));"), "the same token, last");
    }

    @Test
    void theProbeEndsWithTheItemToken() throws IOException {
        String probe = body(flat("selftest/SelfTestDrivers.java"), "private Optional<String> probeSummon(Player p, String arg) {");
        int scale = probe.indexOf("+ \" scale=\" + scaleOf(body)");
        int item = probe.indexOf("+ \" \" + io.github.butterflysmp.rpg.core.summon.SummonTrace.itemToken(s.itemId()));");
        assertTrue(scale > 0 && item > scale, "after scale=, last: " + scale + " " + item);
    }

    /** THREADING: the id is read and written only on the thread a cast, click or re-mint runs on; no packet code asks it. */
    @Test
    void noPacketCodeTouchesTheId() throws IOException {
        try (Stream<Path> files = Files.walk(PAPER.resolve("packet"))) {
            List<Path> java = files.filter(f -> f.toString().endsWith(".java")).toList();
            assertTrue(java.size() > 0, "control: the packet code was walked");
            for (Path f : java) {
                String code = Files.readString(f, StandardCharsets.UTF_8);
                assertFalse(code.contains("SummonItemIds") || code.contains("summonItem"), f.toString());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** The file's CODE, flattened: comment lines dropped, a trailing {@code //} cut, whitespace runs to one space. */
    private static String flat(String relative) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(relative), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    /** One method's body, from its signature to the next member's {@code public }/{@code private }/{@code static } or the end. */
    private static String body(String s, String signature) {
        int at = s.indexOf(signature);
        assertTrue(at >= 0, "CONTROL: found " + signature);
        assertEquals(-1, s.indexOf(signature, at + 1), "CONTROL: one " + signature);
        int end = s.length();
        for (String next : new String[] {" public ", " private ", " static ", " void ", " @EventHandler"}) {
            int n = s.indexOf(next, at + signature.length());
            if (n > 0 && n < end) end = n;
        }
        return s.substring(at, end);
    }

    private static int count(String s, String needle) {
        return s.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }
}
