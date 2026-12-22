package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions.EnchantedSlot;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Blink's wiring (K1, K4, K5, K7, K9, K12; since 2026-12-01 the seat's B1 to B4). Its DECISIONS are core's tables
 * ({@code BlinksTest}, {@code BlinkChargesTest}); what can only be read here is which function each seam calls, the line
 * formats, and the block classification. A Bukkit-free test cannot run a tick or teleport anybody, so the clock's behaviour
 * is witnessed by the gate; these rows pin its shape.
 */
class BlinkTomesWiringTest {

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";

    private static String source(String file) throws IOException {
        return Files.readString(Path.of(P + file), StandardCharsets.UTF_8).replace("\r", "");
    }

    private static String body(String file, String signature) throws IOException {
        String src = source(file);
        int at = src.indexOf(signature);
        assertTrue(at > 0, file + ": '" + signature + "' is not found -- the scan is blind");
        int end = src.indexOf("\n    }\n", at);
        assertTrue(end > at, file + ": no closing brace after '" + signature + "'");
        return src.substring(at, end);
    }

    // --- K12 and B2: the trace lines, whole -----------------------------------------------------------------------------

    @Test
    void theTraceLines() {
        UUID z = UUID.fromString("00000000-0000-0000-0000-00000000000a");
        assertEquals("BLINK wearer=Ben tick=1000 trigger=zombie 00000000-0000-0000-0000-00000000000a dist=3.000"
                        + " from=200.500 201.000 0.500 to=210.500 201.000 -4.500 safe=412 forgot=1 charges=0/1 range=16"
                        + " invisibility=120",
                BlinkTomes.blinkLine("Ben", 1000, "zombie " + z, 3.0, new Vec3(200.5, 201, 0.5), new Vec3(210.5, 201, -4.5),
                        412, 1, 0, 1, 16.0, 120));
        assertEquals("BLINK recharge player=Ben charges=1/3 tick=2200", BlinkTomes.rechargeLine("Ben", 1, 3, 2200));
        assertEquals("BLINK NONE-SAFE wearer=Ben tick=1000 trigger=zombie " + z + " searched=3985",
                BlinkTomes.noneSafeLine("Ben", 1000, "zombie " + z, 3985));
        assertEquals("BLINK REFUSED-TARGET mob=zombie " + z + " tick=1005", BlinkTomes.refusedLine("zombie", z, 1005));
        for (Blinks.EndReason r : Blinks.EndReason.values()) {
            assertEquals("BLINK END wearer=Ben tick=1160 reason=" + r.name().toLowerCase(), BlinkTomes.endLine("Ben", 1160, r));
        }
        assertEquals(List.of("expired", "cast", "melee", "death", "quit", "cleared"),
                Stream.of(Blinks.EndReason.values()).map(Blinks.EndReason::token).toList(), "K12's five and the selftest's clear");
    }

    /** B1 (T2's mechanism): the Blink is found on a worn item's OWN levels, through the shipped files; nothing else is. */
    @Test
    void blinkOfFindsTheBlink_onOneItemsLevels() {
        EnchantRegistry r = ManaNecklaceContentTestAccess.shippedEnchants();
        assertTrue(BlinkTomes.blinkOf(List.of(), r::find).isEmpty());
        Map<String, Integer> tome = new LinkedHashMap<>();
        tome.put("blink", 2);
        tome.put("blink_range", 3);
        BlinkTomes.Found f = BlinkTomes.blinkOf(List.of(new EnchantedSlot(0, "blink_tome", tome)), r::find).orElseThrow();
        assertEquals("blink_tome", f.accessoryId());
        assertEquals(new Blinks.Terms(5, 28, 5, 120, 1200, 2), f.blink().terms());
        assertTrue(BlinkTomes.blinkOf(List.of(new EnchantedSlot(0, "healing_tome", Map.of("radiant_pulse", 1))), r::find)
                .isEmpty(), "the Healing Tome is no blink");
        assertTrue(BlinkTomes.blinkOf(List.of(new EnchantedSlot(0, "x", Map.of("mirage", 3))), r::find).isEmpty(),
                "a modifier alone is no blink");
    }

    // --- K3: the block classification ---------------------------------------------------------------------------------

    @Test
    void theFloorAndBodyClassification() {
        assertEquals(Blinks.Floor.SAFE, BlinkTomes.floorOf(Material.STONE, true));
        assertEquals(Blinks.Floor.NOT_SOLID, BlinkTomes.floorOf(Material.AIR, false));
        assertEquals(Blinks.Floor.NOT_SOLID, BlinkTomes.floorOf(Material.WATER, false));
        for (Material m : List.of(Material.MAGMA_BLOCK, Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.CACTUS,
                Material.POINTED_DRIPSTONE, Material.LAVA_CAULDRON, Material.SCULK_SHRIEKER, Material.BIG_DRIPLEAF)) {
            assertEquals(Blinks.Floor.HARMFUL, BlinkTomes.floorOf(m, true), m + " is solid and harmful: refused");
        }
        assertEquals(Blinks.Body.CLEAR, BlinkTomes.bodyOf(Material.AIR, false, true));
        assertEquals(Blinks.Body.CLEAR, BlinkTomes.bodyOf(Material.SHORT_GRASS, false, true), "a plant he walks through");
        assertEquals(Blinks.Body.SOLID, BlinkTomes.bodyOf(Material.STONE, false, false));
        assertEquals(Blinks.Body.FLUID, BlinkTomes.bodyOf(Material.WATER, true, true));
        assertEquals(Blinks.Body.FLUID, BlinkTomes.bodyOf(Material.LAVA, true, true));
        assertEquals(Blinks.Body.FLUID, BlinkTomes.bodyOf(Material.SEAGRASS, true, true), "waterlogged");
        for (Material m : List.of(Material.FIRE, Material.SOUL_FIRE, Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE,
                Material.POWDER_SNOW, Material.NETHER_PORTAL, Material.END_PORTAL, Material.END_GATEWAY, Material.COBWEB)) {
            assertEquals(Blinks.Body.HARMFUL, BlinkTomes.bodyOf(m, false, true), m + " is passable and harmful: refused");
        }
    }

    // --- K1: when it runs ---------------------------------------------------------------------------------------------

    @Test
    void theClockIsReconciledFromTheOneReading_andReChecksThroughIt() throws IOException {
        String h = source("health/PlayerHealthSystem.java");
        assertTrue(h.contains("if (blinkTomes != null) blinkTomes.reconcile(player, fromAccessories.enchantedSlots());"),
                "the reconcile pass hands its ONE reading's per-item levels");
        String start = body("accessory/BlinkTomes.java", "private void startClock(Player player, Found active) {");
        assertTrue(start.contains("blinkOf(contributions.apply(id).enchantedSlots(), enchants)"),
                "each check re-asks the same function, the item's levels at that check");
        assertTrue(start.contains("Blinks.CHECK_PERIOD_TICKS"));
        assertEquals(5, Blinks.CHECK_PERIOD_TICKS, "CC'S CALL: within the brief's 10");
        String src = source("accessory/BlinkTomes.java");
        for (String store : List.of("accessories()", "AccessoryService", "readSlot", ".slots(", "CooldownTracker")) {
            assertFalse(src.contains(store), "BlinkTomes reads no slot and no cooldown store: " + store);
        }
        String rp = source("RpgPlugin.java");
        assertTrue(rp.contains("adapters.blinked(), id -> this.adapters.enchants().find(id), getLogger(),"));
        assertTrue(rp.replaceAll("\\s+", " ").contains("adapters.targetGuard().bind(io.github.butterflysmp.rpg.paper.adapter.TargetGuard.all(blinkTomes, oneOfUs, io.github.butterflysmp.rpg.paper.adapter.TargetGuard.unhurtableSummons(adapters.summons()), decoys));") /* G2a: the blink is one named rule of the one guard; RESTATED 2026-12-19 (the Voidren set, V5): + a third rule, unhurtableSummons; RESTATED 2026-12-21 (Levitate, update 7 piece o): + a fourth rule, decoys */ && rp.contains("adapters.attacks().bind(blinkTomes);"));
    }

    // --- K4, K5 and B4: the state's end -------------------------------------------------------------------------------

    /**
     * B4 (the seat, 2026-12-01): THE ONE PLACE A CAST ENDS IT is AbilityService's accept path, through its cast-accepted
     * listener, bound once in RpgPlugin; exempt by the cast TYPE ({@code endsBlink}), never a weapon's class. WeaponFire no
     * longer has a site of its own.
     */
    @Test
    void b4_aCastEndsIt_atTheServicesOneAcceptPath_exemptByCastType() throws IOException {
        String rp = source("RpgPlugin.java");
        int bind = rp.indexOf("this.abilityService.onCastAccepted((caster, ability) -> {");
        assertTrue(bind > 0, "bound once");
        String listener = rp.substring(bind, rp.indexOf("});", bind));
        assertTrue(listener.contains("if (!ability.cast().endsBlink()) return;"), "the declared exemption");
        assertTrue(listener.contains("adapters.attacks().attacked(who, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.CAST);"));
        assertFalse(listener.contains("weaponClass") || listener.contains("SUMMONER"), "never the weapon's class");
        assertEquals(1, count(rp, "onCastAccepted("));
        assertEquals(0, count(source("weapon/WeaponFire.java"), "Blinks.EndReason.CAST"), "WeaponFire's own site is gone");
        int casts = 0;
        try (Stream<Path> files = Files.walk(Path.of(P))) {
            for (Path p : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                casts += count(Files.readString(p, StandardCharsets.UTF_8), "Blinks.EndReason.CAST");
            }
        }
        assertEquals(1, casts, "one place in paper names CAST: the listener");
        // Mutation: drop the endsBlink() check -> the whistle would end it (core AbilityServiceCastAcceptedTest holds the type).
    }

    /**
     * K5: THE MELEE RULE STAYS ITS OWN, so there are two rules (B4's READ, 2026-12-01). A vanilla-driven melee swing never
     * reaches AbilityService: {@code WeaponFire} returns empty for {@code BasicMelee.isVanillaDriven} before any trigger
     * fires, and the hit lands through vanilla's attack, so no accepted cast exists to tell. The CAST rule covers every
     * accepted cast; this one covers his melee HIT where it lands, after the summon refusal and the broken cancel.
     */
    @Test
    void aMeleeHitEndsIt_whereItLands_aRuleOfItsOwn() throws IOException {
        assertTrue(source("weapon/WeaponFire.java").contains(
                        "if (BasicMelee.isVanillaDriven(binding.get().ability())) return Optional.empty();"),
                "READ: a vanilla-driven swing leaves WeaponFire before the service");
        String melee = body("listener/RpgListeners.java", "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event) {");
        int hook = melee.indexOf("adapters.attacks().attacked(attacker, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.MELEE);");
        assertTrue(hook > melee.indexOf("if (refusedForPlayer(victim, event)) return;"), "after the summon refusal");
        assertTrue(hook > melee.indexOf("WeaponDurability.isHeldWeaponBroken"), "after the broken weapon's cancel");
        assertTrue(hook > melee.indexOf("DamageCause.ENTITY_ATTACK) return;"), "an ENTITY_ATTACK only");
        assertEquals(1, count(source("listener/RpgListeners.java"), "Blinks.EndReason.MELEE"), "one place");
    }

    @Test
    void deathAndQuitEndIt_andQuitDropsTheCharges() throws IOException {
        assertTrue(body("listener/RpgListeners.java", "public void onPlayerDeath(PlayerDeathEvent event) {")
                .contains("healthSystem.blinkTomes().ifPresent(b -> b.onDeath(event.getPlayer()));"));
        String quit = body("listener/RpgListeners.java", "public void onQuit(PlayerQuitEvent event) {");
        int hook = quit.indexOf("healthSystem.blinkTomes().ifPresent(b -> b.onQuit(event.getPlayer()));");
        assertTrue(hook > 0 && hook < quit.indexOf("healthSystem.onQuit(playerId);"), "while he is valid, before the store drops him");
        assertTrue(body("accessory/BlinkTomes.java", "public void onQuit(Player player) {").contains("charges.remove(id);"),
                "B2: a relog refills, the old cooldown's quit-clear");
        assertFalse(body("accessory/BlinkTomes.java", "public void onDeath(Player player) {").contains("charges"),
                "B2: death keeps them");
        String attacked = body("accessory/BlinkTomes.java", "public void attacked(Player player, Blinks.EndReason reason) {");
        assertTrue(attacked.contains("if (reason == Blinks.EndReason.CLEARED) {") && attacked.contains("charges.remove("),
                "B2: the selftest's clears drop them, as they cleared the cooldown");
    }

    // --- K7: the targeting seams ----------------------------------------------------------------------------------------

    /** The engine's one targeting seam: no other non-null setTarget in main code. */
    @Test
    void everySetTargetOfOursGoesThroughTheSeam() throws IOException {
        Pattern call = Pattern.compile("\\.setTarget\\(([^)]*)\\)");
        List<String> outside = new ArrayList<>();
        int seen = 0;
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String file = p.toString().replace('\\', '/');
                for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    String t = line.trim();
                    if (t.startsWith("*") || t.startsWith("//") || t.startsWith("/*")) continue;
                    Matcher m = call.matcher(line);
                    while (m.find()) {
                        seen++;
                        if (m.group(1).trim().equals("null")) continue;          // forgetting is never refused
                        if (file.endsWith("adapter/MobTargets.java")) continue;   // the seam itself
                        outside.add(file + ": " + t);
                    }
                }
            }
        }
        assertTrue(seen >= 2, "control: the scan sees the seam's call and the forget's (" + seen + ")");
        assertEquals(List.of(), outside, "a target set outside MobTargets would bypass the blink's refusal");
        assertTrue(source("adapter/BukkitCombatant.java").contains("MobTargets.set(mob, attacker, ctx.targetGuard(), ctx.provocation());") /* P1: the hit form, which asks the same guard */);
        assertTrue(source("selftest/SelfTestDrivers.java").contains("MobTargets.set((org.bukkit.entity.Mob) best, clear ? null : p,"),
                "the driver's set, and its clear form (G-S2, 2026-11-26), both through the seam");
    }

    @Test
    void vanillasTargetEventIsRefusedAtHighest() throws IOException {
        String l = source("listener/RpgListeners.java");
        String sig = "public void onHiddenTarget(org.bukkit.event.entity.EntityTargetLivingEntityEvent event) {";
        int at = l.indexOf(sig);
        assertTrue(at > 0);
        String ann = l.substring(l.lastIndexOf("@EventHandler", at), at);
        assertTrue(ann.contains("EventPriority.HIGHEST") && !ann.contains("ignoreCancelled"), ann);
        assertTrue(body("listener/RpgListeners.java", sig).contains("adapters.targetGuard().refuses(event.getEntity(), event.getTarget())"));
    }

    @Test
    void ourMobAbilitiesSkipAHiddenPlayer_forANewVictimOnly() throws IOException {
        assertTrue(body("health/MobBeamer.java", "private boolean eligible(Mob mob, LivingEntity l, MobBeam beam, Vec3 eye) {")
                .contains("adapters.targetGuard().hides(l)"));
        assertTrue(body("health/MobPouncer.java", "private LivingEntity choose(Pair p, Vec3 feet) {")
                .contains("adapters.targetGuard().hides(l)"));
        String shooter = source("health/MobShooter.java");
        String choose = body("health/MobShooter.java", "private LivingEntity choose(Mob mob, MobShot shot, Vec3 eye, boolean blinked) {");
        assertEquals(2, count(choose, "chooseable("), "the vanilla target and the scan");
        assertTrue(body("health/MobShooter.java", "private LivingEntity reacquire(Owner o, Live s) {").contains("chooseable("));
        assertTrue(shooter.contains("if (s.target != null && !eligible(o.mob, s.target)) {"),
                "a shot already flying at him keeps him: damage on its way still reaches him");
    }

    // --- B2: the charges --------------------------------------------------------------------------------------------------

    @Test
    void b2_aChargeIsSpentOnlyOnASuccessfulBlink_rechargeThroughTheSeam() throws IOException {
        String blink = body("accessory/BlinkTomes.java",
                "private void blink(Player player, BlinkTerms.Resolved resolved, Blinks.Trigger trigger, int now) {");
        int none = blink.indexOf("return;   // K3 and B3: nothing happens, NO charge is spent");
        int spend = blink.indexOf("BlinkCharges.spend(was, blink.maxCharges(), start.ticks(), now);");
        assertTrue(none > 0 && spend > none, "a charge is spent only after a safe spot was found");
        String recharge = body("accessory/BlinkTomes.java",
                "static io.github.butterflysmp.rpg.core.combat.CooldownReduction.Start recharge(Blinks.Terms t) {");
        assertTrue(recharge.contains("CooldownReduction.start(t.rechargeTicks(), 0.0,") && recharge.contains("Kind.ACCESSORY);"),
                "an ACCESSORY start of the recharge's own length: Chronos does not reduce it");
        assertTrue(body("accessory/BlinkTomes.java", "private void check(Player player, BlinkTerms.Resolved blink) {")
                .contains("BlinkCharges.State held = settled(player, blink.terms(), now);"), "settled at every check");
        assertFalse(source("accessory/BlinkTomes.java").contains("ResourcePool"), "K9: no mana is read or spent");
        assertEquals(1200, BlinkTomes.recharge(new Blinks.Terms(5, 16, 5, 120, 1200, 1)).ticks(), "unreduced");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
