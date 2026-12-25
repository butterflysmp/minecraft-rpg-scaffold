package io.github.butterflysmp.rpg.paper.decoy;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Update 7's Levitate (the seat's O3 to O9, 2026-12-21): what cannot run without a server, pinned by source. Each pin reads
 * ONE method's body, bounded from its signature to the first line that closes a member ({@code "\n    }\n"}); a control
 * per file shows the bound is not vacuous (it ends before the next member, so a pin cannot be met by a later method).
 */
class DecoyWiringTest {

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";

    private static String source(String rel) throws IOException {
        return Files.readString(Path.of(P + rel), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    /** One member's body: from its signature to the first member-closing line after it. */
    static String body(String src, String signature) {
        int at = src.indexOf(signature);
        assertTrue(at >= 0, "no member: " + signature);
        assertEquals(at, src.lastIndexOf(signature), "the signature is unique: " + signature);
        int end = src.indexOf("\n    }\n", at);
        assertTrue(end > at, "the member closes: " + signature);
        return src.substring(at, end);
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }

    @Test
    void theBoundIsNotVacuous() throws IOException {
        String svc = source("decoy/DecoyService.java");
        String hides = body(svc, "public boolean hides(Entity entity) {");
        assertFalse(hides.contains("public boolean refuses("), "CONTROL: the bound stops before the next member");
        assertTrue(svc.contains("public boolean refuses("), "CONTROL: ...which does exist after it");
    }

    // --- O3/O9: the one plugin -------------------------------------------------------------------------------------

    @Test
    void thePluginBindsTheGuardTheAcceptListenerTheRefusalsAndTheStop() throws IOException {
        String rp = source("RpgPlugin.java").replaceAll("\\s+", " ");
        assertTrue(rp.contains("TargetGuard.unhurtableSummons(adapters.summons()), decoys));"), "O5: the fourth named rule");
        assertTrue(rp.contains("this.abilityService.onCastAcceptedBy((caster, ability, weaponTrigger) -> decoys.onAcceptedCast(caster, weaponTrigger));"),
                "O8: every accepted cast, with whether a weapon fired it");
        assertEquals(1, count(rp, "onCastAcceptedBy("), "bound once");
        assertTrue(rp.contains("decoys.bindRefusals(e -> shooter.isShot(e) || pouncer.blocksTarget(e));"),
                "O6: the lure asks the event rules it bypasses");
        String disable = body(source("RpgPlugin.java"), "public void onDisable() {");
        assertTrue(disable.contains("if (decoys != null) decoys.onDisable();"), "O9: STOPPED");
        assertTrue(rp.contains("new StoneCaster(abilityService, adapters, profiles, cooldowns, adapters.stones(), ultimateWindows, decoys, rapidFire);"));   // RESTATED 2026-12-24 (u8/l-gunslinger): + rapidFire
    }

    @Test
    void theStoneStartsADecoyInsteadOfRunningIt() throws IOException {
        // Line comments dropped, then whitespace collapsed: the arm carries a comment line.
        String caster = source("build/StoneCaster.java").replaceAll("//[^\n]*", "").replaceAll("\\s+", " ");
        assertEquals(1, count(caster, "} else if (success.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Decoy decoy) {"
                // RESTATED 2026-12-24 (u8/l-gunslinger): a rapid_fire arm between the decoy's and the run; was "...decoy); } else { run(...); }".
                + " decoys.start(player, decoy); } else if (success.ability().cast() instanceof"
                + " io.github.butterflysmp.rpg.core.ability.CastSpec.RapidFire faster) { rapidFire.start(player, faster); } else {"
                + " run(player, eye, success); }"));
    }

    // --- O7/O8/O9: the listeners -------------------------------------------------------------------------------------

    @Test
    void theListenersEndItAndGuardTheBody() throws IOException {
        String l = source("listener/RpgListeners.java");
        String quit = body(l, "public void onQuit(PlayerQuitEvent event) {");
        int ours = quit.indexOf("stoneCaster.decoys().onQuit(event.getPlayer());");
        assertTrue(ours > 0, "O9: QUIT");
        assertTrue(ours < quit.indexOf("FIRST, ahead of the clears"), "before his inventory and data are written");
        assertTrue(body(l, "public void onPlayerDeath(PlayerDeathEvent event) {")
                .contains("stoneCaster.decoys().onDeath(event.getPlayer());"), "O9: DIED");
        assertTrue(body(l, "public void onDecoyWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {")
                .contains("stoneCaster.decoys().onWorldChange(event.getPlayer());"), "O9: LEFT_WORLD");
        String melee = body(l, "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event) {");
        int blink = melee.indexOf("adapters.attacks().attacked(attacker, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.MELEE);");
        int decoy = melee.lastIndexOf("stoneCaster.decoys().onHitLanded(attacker);");
        assertTrue(blink > 0 && decoy > blink, "O8: the landed hit, where the Blink's ends");
        // AMENDMENT 1's A2b (2026-12-22): a hit on ANOTHER PLAYER is told before the player return; the Blink's line is
        // unchanged, once, after that return (so, as before, never reached for a player victim).
        int toPlayer = melee.indexOf("if (event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) stoneCaster.decoys().onHitLanded(attacker);");
        int playerReturn = melee.indexOf("if (victim instanceof Player) {");
        assertTrue(playerReturn > 0 && toPlayer > playerReturn && toPlayer < blink, "A2b: told before the player return");
        assertEquals(2, count(melee, "stoneCaster.decoys().onHitLanded(attacker);"), "A2b: the player's and the mob's");
        assertEquals(1, count(melee, "adapters.attacks().attacked(attacker, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.MELEE);"),
                "A2b: the Blink's line unchanged");
        assertEquals(1, count(l, "adapters.attacks().attacked(attacker, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.MELEE);"));

        int handler = l.indexOf("public void onDecoyBodyDamaged(EntityDamageEvent event) {");
        assertTrue(l.substring(l.lastIndexOf("@EventHandler", handler), handler)
                .contains("@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)"), "O7: after the LOWEST cancellers");
        String damaged = body(l, "public void onDecoyBodyDamaged(EntityDamageEvent event) {");
        assertTrue(damaged.indexOf("if (!io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(body)) return;")
                < damaged.indexOf("event.setCancelled(true);"), "only the body's");
        // RESTATED 2026-12-22 (AMENDMENT 2's C3): a mob's hit is priced in onDecoyBodyHitByMob (DecoyAmendmentWiringTest).
        String byMob = body(l, "public void onDecoyBodyHitByMob(EntityDamageEvent event) {");
        // RESTATED 2026-12-22 (AMENDMENT 3's D1): core decides what is recorded AND admitted, in the decoy's tally.
        assertTrue(byMob.contains("stoneCaster.decoys().recordHit(body, causing.getType().name().toLowerCase(java.util.Locale.ROOT), hitter, melee,")
                        && byMob.contains("attack, raw, mobSourceOf(event));"), "O7: core decides what is recorded");
        assertTrue(byMob.contains("stoneCaster.decoys().recordHit(body,"));
        assertTrue(body(l, "public void onDecoyBodyManipulated(PlayerArmorStandManipulateEvent event) {")
                .contains("isBody(event.getRightClicked())) event.setCancelled(true);"), "O6: not editable");
        assertTrue(body(l, "public void onDecoyBodyInteracted(org.bukkit.event.player.PlayerInteractEntityEvent event) {")
                .contains("isBody(event.getRightClicked())) event.setCancelled(true);"), "A4: every right click, not only At");
    }

    // --- the service ----------------------------------------------------------------------------------------------------

    @Test
    void theLookIsAnUnsavedTaggedInvulnerableMarkerWearingHisHead() throws IOException {
        String dress = body(source("decoy/DecoyService.java"), "private void dress(ArmorStand stand, Player player) {");
        for (String line : new String[]{"stand.setPersistent(false);", "stand.setGravity(false);", "stand.setArms(true);",
                "stand.setBasePlate(false);", "stand.setInvulnerable(true);", "stand.setMarker(true);",   // A3: the look
                "stand.addScoreboardTag(BODY_TAG);",
                "stand.getPersistentDataContainer().set(adapters.keys().markerEntity, PersistentDataType.BYTE, (byte) 1);",
                "stand.getEquipment().setHelmet(head);"}) {
            assertTrue(dress.contains(line), line);
        }
    }

    @Test
    void theEffectsGoOnAndComeOffThroughCore() throws IOException {
        String svc = source("decoy/DecoyService.java");
        // RESTATED 2026-12-22 (AMENDMENT 2's C2): the start's work is in begin, the end's steps in endSteps.
        String start = body(svc, "private void begin(Player player, CastSpec.Decoy spec, Entity[] spawned) {");
        assertTrue(start.contains("speed.addTransientModifier(new AttributeModifier(adapters.keys().decoySpeed, spec.speedBonus(),"),
                "O4: keyed and transient");
        assertTrue(start.contains("Decoys.atStart(ticks, 0, effect(player, PotionEffectType.INVISIBILITY));"));
        assertTrue(start.contains("Decoys.atStart(ticks, jumpAmp, effect(player, PotionEffectType.JUMP_BOOST));"));
        assertTrue(start.contains("adapters.scheduler().onEntityLater(player, () -> end(player, Decoys.EndReason.EXPIRED, now), ticks);"),
                "O9: the expiry ends only THIS decoy");
        String end = body(svc, "private java.util.List<Decoys.Step> endSteps(Player player, DecoyStates.State s, Decoys.EndReason why) {");
        for (String line : new String[]{"effect(player, PotionEffectType.INVISIBILITY), blinkNeeds(id, now)))),",
                "elapsed, effect(player, PotionEffectType.JUMP_BOOST), 0))),",
                "if (speed != null) speed.removeModifier(adapters.keys().decoySpeed);",
                "new Decoys.Step(\"tasks\", () -> cancelTasks(id)),", "removeHitBox(s.body(), s.spec().endVisual())",
                "adapters.log().info(Decoys.endLine(player.getName(), why, s.tally().hits(),"}) {
            assertTrue(end.contains(line), line);
        }
    }

    @Test
    void theLureIsOneTaskThroughTheOneSeam() throws IOException {
        String svc = source("decoy/DecoyService.java");
        // RESTATED 2026-12-22 (AMENDMENT 1's A4): two per decoy, the lure and the anchor.
        assertEquals(2, count(svc, "RepeatingTask.start("), "O6 and A4: the lure and the anchor");
        String lure = body(svc, "private void lure(Player player, LivingEntity body, double radius) {");
        assertTrue(lure.contains("if (!Decoys.lures(near, radius)) continue;"), "core decides");
        assertTrue(lure.contains("MobTargets.set(m, body, adapters.targetGuard());"), "the one seam");
        assertEquals(0, count(svc.replace("MobTargets.set(", ""), "setTarget("), "no target is set but through the seam");
        assertTrue(body(svc, "public boolean refuses(Entity mob, LivingEntity target) {")
                .contains("Decoys.refuses(states.running(p.getUniqueId()), isBoss(mob))"), "O5");
        assertTrue(body(svc, "public void onAcceptedCast(UUID caster, boolean weaponTrigger) {")
                .contains("if (Decoys.endsOnCast(weaponTrigger, heldClass(p))) end(p, Decoys.EndReason.BROKEN, -1);"), "O8");
        assertTrue(body(svc, "public void onHitLanded(Player player) {")
                .contains("if (Decoys.endsOnHit(heldClass(player))) end(player, Decoys.EndReason.BROKEN, -1);"), "O8");
        assertTrue(body(svc, "boolean isBoss(Entity mob) {")
                .contains("return mob instanceof EnderDragon || mob.getPersistentDataContainer().has(adapters.keys().fightMage);"),
                "O5: the dragon and the Mage");
    }

    // --- Time Bomb (update 7 piece p, P2 to P6) -----------------------------------------------------------------------

    /**
     * RESTATED 2026-12-22 (AMENDMENT 1's B1): the burst is a guarded end step, captured before the body step; for BROKEN
     * it runs on the next tick through the Scheduler at the captured place, for EXPIRED at once (core decides which).
     */
    @Test
    void p4_theEndFiresTheBodysEffectsCapturedBeforeTheBodyIsRemoved() throws IOException {
        String svc = source("decoy/DecoyService.java");
        // RESTATED 2026-12-22 (AMENDMENT 2's C2): the steps live in endSteps, and the body's removal is the hit box's.
        String end = body(svc, "private java.util.List<Decoys.Step> endSteps(Player player, DecoyStates.State s, Decoys.EndReason why) {");
        int fire = end.indexOf("new Decoys.Step(\"burst\", () -> detonate(player, s, why)),");
        int remove = end.indexOf("new Decoys.Step(\"body\", () -> removeHitBox(s.body(), s.spec().endVisual())),");
        assertTrue(fire >= 0, "P4: the end fires them, as a guarded step (A1)");
        assertTrue(remove > fire, "B1: captured while the body still stands");
        assertEquals(1, count(end, "detonate("), "fires once per end");
        String det = body(svc, "private void detonate(Player player, DecoyStates.State s, Decoys.EndReason why) {");
        assertFalse(det.contains("private void removeHitBox("), "CONTROL: the bound stops before the next member");
        assertTrue(det.contains("if (onEnd.isEmpty() || !Decoys.firesOnEnd(why)) return;"), "P4: only at the ends core admits");
        assertTrue(det.contains("if (body.isEmpty()) return;"), "P4: never when the body is already gone");
        assertTrue(det.contains("RecordedDamages.filled(onEnd, recorded)"), "P2: the body's sum, filled in");
        assertTrue(det.indexOf("Location at = body.get().getLocation();") < det.indexOf("Runnable burst = () -> {"),
                "B1: the place is captured at the end");
        assertTrue(det.contains(".detonateAt(\"decoy\", snapshot, filled, vec(at));"), "P3: centred on the captured place");
        assertTrue(det.contains("adapters.log().info(Decoys.timeBombLine("), "P6: the line, always on");
        assertTrue(det.contains("int delay = Decoys.burstDelayTicks(why);"), "B1: core decides when");
        assertTrue(det.contains("adapters.scheduler().onRegionLater(at, burst, delay);"), "B1: next tick, at the captured place");
        assertTrue(det.contains("adapters.log().warning(Decoys.failureLine(name, new Decoys.Failure(\"burst\", e)));"),
                "A1: a burst that throws is logged");
    }
}
