package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S4'S WIRING, READ FROM SOURCE (the seat's brief, 2026-12-06). The decisions are core's and are executed in
 * {@code SlingshotReleaseTest}; what no unit test can drive is the Bukkit event, the inventory and the data component,
 * so each hook is pinned in the method that must hold it, bounded by that method's own closing brace. The server half is
 * GATE-slingshot's rows.
 */
class SlingshotWiringTest {

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";

    private static String body(String file, String signature) throws IOException {
        String src = Files.readString(Path.of(P + file), StandardCharsets.UTF_8).replace("\r", "");
        int at = src.indexOf(signature);
        assertTrue(at > 0, file + ": '" + signature + "' is not found -- the scan is blind");
        int end = src.indexOf("\n    }\n", at);
        assertTrue(end > at, file + ": no closing brace after '" + signature + "'");
        return src.substring(at, end);
    }

    /** ONE release entry: the slingshot is asked first, and the bow's handler only when it was not a slingshot. */
    @Test
    void theOneReleaseEntryAsksTheSlingshotFirst() throws IOException {
        String release = body("listener/RpgListeners.java", "public void releaseBow(org.bukkit.entity.Player player,");
        int sling = release.indexOf("if (slingshotDraw.onRelease(player, released, ticksHeldFor)) return;");
        int bow = release.indexOf("plumeDraw.onRelease(player, released, ticksHeldFor);");
        assertTrue(sling > 0 && bow > sling, "slingshot at " + sling + ", bow at " + bow);
        // And the stop-using handler still hands its own ticks to that entry (N6's BowReleaseRouteTest pins it too).
        assertTrue(body("listener/RpgListeners.java", "public void onStopUsingItem(PlayerStopUsingItemEvent event) {")
                .contains("releaseBow(event.getPlayer(), event.getItem(), event.getTicksHeldFor());"));
    }

    /**
     * Ben's "Attack Speed: 0.6" (2026-12-06): the stat block asks the Slingshot's own rule with the weapon's wind_ticks,
     * FIRST, where a weapon's Attack Speed line sits. The value's rule is {@code SlingshotAttackSpeedLineTest}'s.
     */
    @Test
    void theStatBlockPrintsTheSlingshotsAttackSpeedFromItsWindUp() throws IOException {
        String src = Files.readString(Path.of(P + "weapon/WeaponLore.java"), StandardCharsets.UTF_8).replace("\r", "");
        int wind = src.indexOf("String wind = WeaponLoreLines.slingshotAttackSpeedLabel(weapon.storeType(), weapon.windTicks());");
        int first = src.indexOf("if (!wind.isBlank()) {\n                    stats.add(GearLore.plain(\"Attack Speed: \", NamedTextColor.GRAY)\n"
                + "                            .append(GearLore.plain(wind, NamedTextColor.RED)));\n"
                + "                } else if (!draw.isBlank()) {");
        assertTrue(wind > 0 && first > wind, "wind at " + wind + ", its line at " + first);
    }

    @Test
    void aSlingshotIsNeverConsumed() throws IOException {
        String src = Files.readString(Path.of(P + "listener/RpgListeners.java"), StandardCharsets.UTF_8).replace("\r", "");
        String sig = "public void onSlingshotConsume(org.bukkit.event.player.PlayerItemConsumeEvent event) {";
        int at = src.indexOf(sig);
        assertTrue(at > 0);
        assertTrue(src.substring(src.lastIndexOf("@EventHandler", at), at).strip()
                .equals("@EventHandler(priority = EventPriority.LOWEST)"), "annotated, at LOWEST");
        assertTrue(body("listener/RpgListeners.java", sig)
                .contains("if (slingshotDraw.slingshot(event.getItem()).isPresent()) event.setCancelled(true);"));
    }

    @Test
    void theMintWritesTheWindUpAndTheModel() throws IOException {
        String mint = body("weapon/WeaponItems.java", "public static ItemStack mint(WeaponDefinition weapon, AdapterContext adapters) {");
        assertTrue(mint.contains("SlingshotItems.modelOf(weapon).ifPresent(meta::setItemModel);"), "the model");
        int lore = mint.indexOf("applyLore(meta, weapon, adapters);");
        int windUp = mint.indexOf("SlingshotItems.applyWindUp(item, weapon);");
        assertTrue(lore > 0 && windUp > lore, "the component after the meta is written");
        String apply = body("weapon/SlingshotItems.java", "public static void applyWindUp(ItemStack item, WeaponDefinition weapon) {");
        assertTrue(apply.contains(".animation(ItemUseAnimation.BOW)"));
        assertTrue(apply.contains(".sound(SILENT)"));
        assertTrue(apply.contains(".hasConsumeParticles(false)"));
        assertTrue(apply.contains(".consumeSeconds(CONSUME_SECONDS)"));
    }

    /**
     * S5's damage and crit reach the hit through the cast-time snapshot: WeaponFire hands the shot's two terms to the
     * five-argument snapshot, and the snapshot ADDS the attack term to the frozen attack damage. The arithmetic is
     * {@code SlingshotContentTest}'s; this pins the joint no unit test can drive (a live LivingEntity).
     */
    @Test
    void theShotsTermsReachTheSnapshot() throws IOException {
        String src = Files.readString(Path.of(P + "weapon/WeaponFire.java"), StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(src.contains("BukkitCombatant.snapshot(player, adapters.stats(), adapters.keys(), sling.shot().critBonus(),\n"
                + "                        sling.shot().attackBonus());"), "the shot's terms are handed over");
        String snap = body("adapter/BukkitCombatant.java", "public static CombatantSnapshot snapshot(LivingEntity entity, CombatantStats stats, Keys keys, double critBonus,\n");
        assertTrue(snap.contains("stats.attackValue(entity.getUniqueId()) + attackBonus,"), "added to the frozen attack damage");
        assertTrue(snap.contains("double critChance = stats.critChanceValue(entity.getUniqueId()) + critBonus;"), "and to the one roll");
    }

    /** The shot's 100% is the plain Bow's draw speed, read at the shot; a creative release spends nothing (S4). */
    @Test
    void theBowIsTheSpeedsSource_andCreativeSpendsNothing() throws IOException {
        String fire = body("weapon/SlingshotDraw.java", "private void fire(Player player, WeaponDefinition weapon,");
        assertTrue(fire.contains("Optional<Double> bowSpeed = drawSpeed(weapons.find(BOW_ID));"), fire);
        assertTrue(fire.contains("Optional<Double> unit = drawSpeed(Optional.of(weapon));"), fire);
        String spend = body("weapon/SlingshotDraw.java", "private void spend(Player player, AmmoPick.Picked picked) {");
        assertTrue(spend.contains("boolean creative = player.getGameMode() == GameMode.CREATIVE;"), spend);
        assertTrue(spend.contains("if (still && !creative) {"), spend);
        assertTrue(spend.contains("if (before <= 1) inventory.setItem(picked.slot(), null);"), "one item: the last one empties the slot");
        assertTrue(spend.contains("else stack.setAmount(before - 1);"), "one item: never more");
    }

    /** The ammunition is spent on a SUCCESS only, beside the bow's round, before the region hop. */
    @Test
    void theAmmunitionIsSpentOnASuccessOnly() throws IOException {
        // COMMENTS STRIPPED FIRST: mutation MD10 (2026-12-06) commented the spend out and this test, reading raw source,
        // found the line inside the comment and stayed green.
        String src = Files.readString(Path.of(P + "weapon/WeaponFire.java"), StandardCharsets.UTF_8).replace("\r", "")
                .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        int success = src.indexOf("if (r instanceof CastResult.Success success) {");
        int spend = src.indexOf("if (sling != null) sling.spend().run();");
        int hop = src.indexOf("adapters.scheduler().onRegion(eye, () -> {");
        assertTrue(success > 0 && spend > success && hop > spend, "success " + success + ", spend " + spend + ", hop " + hop);
        assertTrue(src.indexOf("sling.spend()") == spend + "if (sling != null) ".length(), "spent in ONE place");
        String draw = body("weapon/SlingshotDraw.java", "private void fire(Player player, WeaponDefinition weapon,");
        assertTrue(draw.contains("() -> spend(player, picked));"), "the spend is handed to WeaponFire, never run here");
    }
}
