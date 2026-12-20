package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D1' to D5' (the seat, 2026-11-25), the paper wiring, by reading the source: every method here needs a live player, so
 * the decisions are pinned in core ({@code ArmorWearTest}) and this pins that paper asks them, ONCE.
 *
 * <ul>
 *   <li>ONE wear per hit: {@code applyWearOnHit} is called from exactly one place, the store's listener, and vanilla's
 *       own armor damage is cancelled for our pieces.</li>
 *   <li>A broken piece: no Defense (the scan), no Growth, no Mana Bank (their scanners), and it still counts toward the
 *       set (the real flag passed to the decision, which ignores it).</li>
 * </ul>
 */
class ArmorDurabilityWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path p) throws IOException {
        return Files.readAllLines(MAIN.resolve(p), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    @Test
    void wearIsAppliedFromExactlyOnePlaceTheStoresListener() throws IOException {
        long callers;
        try (Stream<Path> files = Files.walk(MAIN)) {
            callers = files.filter(f -> f.toString().endsWith(".java")).mapToLong(f -> {
                try {
                    return Files.readAllLines(f, StandardCharsets.UTF_8).stream()
                            .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*")))
                            .filter(l -> l.contains("ArmorDurability.applyWearOnHit(")).count();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }).sum();
        }
        assertEquals(1, callers, "one trigger, so a hit cannot wear twice");
        List<String> l = code(Path.of("health", "ArmorWearListener.java"));
        int gate = at(l, "if (!ArmorWear.wears(change)) return;");
        int wear = at(l, "scheduler.onEntity(player, () -> ArmorDurability.applyWearOnHit(player, keys, armor, cooldowns.get()));");
        assertTrue(gate > 0 && wear > gate, "core's decision first, then the hop to his own thread");
        List<String> p = code(Path.of("RpgPlugin.java"));
        assertTrue(at(p, "new io.github.butterflysmp.rpg.paper.health.ArmorWearListener(scheduler, keys, armor, () -> cooldowns)") > 0,
                "and the listener is in the store's composite");
    }

    @Test
    void vanillasOwnArmorDamageIsCancelledForOurPieces() throws IOException {
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        int handler = at(l, "public void onArmorItemDamage(PlayerItemDamageEvent event) {");
        assertTrue(handler > 0, "the handler exists");
        // RESTATED 2026-12-19 (the elytra, E5): the cancel asks the PIECE's wear rule, so a glide-worn piece is left to vanilla
        // (and floored by ToolDurability.floorVanillaWear); every hit-worn piece is cancelled as before. Was isOurArmor(...).
        assertTrue(l.get(handler + 1).contains("ArmorDurability.cancelsVanillaWear(event.getItem(), adapters.keys(), armor)")
                && l.get(handler + 2).contains("event.setCancelled(true);"), "it cancels for our hit-worn armor");
        assertTrue(l.get(handler - 1).contains("@EventHandler(ignoreCancelled = true)"), "and it is registered");
        // Mutation (5): cancelsVanillaWear returns true for the glide piece too -> ElytraPieceTest reddens (core's rule).
    }

    /**
     * E4/E5 (the elytra, 2026-12-19): the hit's wear skips a piece whose wear is not HIT, and the glide piece is the one
     * vanilla wear is floored on, through the same helper the tools use, with the armour's own notice.
     */
    @Test
    void theGlidePieceIsSkippedOnAHit_andItsVanillaWearIsFloored() throws IOException {
        List<String> a = code(Path.of("weapon", "ArmorDurability.java"));
        assertTrue(at(a, "if (worn(piece, slot, keys, armor).filter(ArmorWear::wearsOnHit).isEmpty()) continue;") > 0,
                "a hit wears only a piece whose wear is HIT");
        assertTrue(at(a, "return pieceOf(item, keys, armor).filter(ArmorWear::cancelsVanillaWear).isPresent();") > 0);
        assertTrue(at(a, "return pieceOf(item, keys, armor).filter(ArmorWear::floorsVanillaWear).isPresent();") > 0);
        List<String> t = code(Path.of("weapon", "ToolDurability.java"));
        assertTrue(at(t, "boolean glide = ArmorDurability.floorsVanillaWear(item, keys, armor);") > 0, "the floor asks the armour");
        assertTrue(at(t, "boolean ours = ToolItems.toolId(item, keys).isPresent() || glide;") > 0, "a glide piece is ours to floor");
        assertTrue(at(t, "if (decision.tellPlayer() && player != null && glide) ArmorBrokenNotice.notify(player, cooldowns);") > 0,
                "the glide piece's last use tells the player with the armour's notice");
    }

    @Test
    void aBrokenPieceGivesNoDefenseNoGrowthNoManaBankAndStillCountsTowardTheSet() throws IOException {
        List<String> d = code(Path.of("health", "DefenseModifierItems.java"));
        int nat = at(d, "nativeArmor += vanilla;");
        int skip = at(d, "if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(piece)) continue;");
        int put = at(d, "if (contributed > 0) defense.put(slot.name(), contributed);");
        assertTrue(nat > 0 && skip > nat && put > skip,
                "the native sum still counts it (it is worn), then a broken piece contributes no Defense");
        // 2026-11-27: + Mana Battery (the seat's B2: a broken piece gives nothing). 2026-11-28: + Recovery (R2).
        for (String scanner : List.of("GrowthModifierItems.java", "ManaBankModifierItems.java", "ManaBatteryModifierItems.java",
                "RecoveryModifierItems.java", "SoulBankModifierItems.java")) {   // + Soul Bank (S6), 2026-11-28
            List<String> g = code(Path.of("health", scanner));
            int loop = at(g, "for (EquipmentSlot slot : DefenseModifierItems.ARMOR_SLOTS) {");
            assertTrue(loop > 0 && g.get(loop + 1).contains(
                    "if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(equipment.getItem(slot))) continue;"),
                    scanner + ": a broken piece's enchant source is absent, so it is removed as if unequipped");
        }
        List<String> s = code(Path.of("health", "ArmorSetItems.java"));
        // NEEDLE MOVED 2026-12-20 (the Defense rework): the Worn gained the piece's score after the flag, so the flag's line
        // now ends in a comma. It was "...isBroken(item)));".
        assertTrue(at(s, "io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(item),") > 0,
                "the set decision is handed the real broken flag");
    }

    @Test
    void theBrokenPredicateIsTheWeaponsOwn() throws IOException {
        List<String> a = code(Path.of("weapon", "ArmorDurability.java"));
        int m = at(a, "public static boolean isBroken(ItemStack item) {");
        assertTrue(m > 0 && a.get(m + 1).contains("return WeaponDurability.isBroken(item);"), "no third implementation");
    }
}
