package io.github.butterflysmp.rpg.paper.decoy;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AMENDMENT 1 to the Levitate brief (the seat, 2026-12-22): the paper wiring of A1 to A5, pinned from the source (the
 * service and the listeners need a running server; their decisions are core's, executed in {@code DecoyAmendmentTest}).
 */
class DecoyAmendmentWiringTest {

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";

    private static String source(String rel) throws IOException {
        return Files.readString(Path.of(P + rel), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }

    private static void inOrder(String in, String... needles) {
        int last = -1;
        for (String n : needles) {
            int at = in.indexOf(n);
            assertTrue(at > last, "in order, and present: " + n);
            last = at;
        }
    }

    @Test
    void a1_everyStepOfAnEndRunsInOrderAndAFailureIsLoggedOnce() throws IOException {
        String svc = source("decoy/DecoyService.java");
        String end = DecoyWiringTest.body(svc, "public Optional<DecoyStates.State> end(Player player, Decoys.EndReason why, long startTick) {");
        // RESTATED 2026-12-22 (AMENDMENT 2's C2): the steps moved into endSteps, which undoStart runs too.
        inOrder(end, "Decoys.runEach(endSteps(player, s, why))",
                ".ifPresent(f -> adapters.log().warning(Decoys.failureLine(player.getName(), f)));");
        assertEquals(0, count(end, "lure.cancel()"), "no step runs outside the guard");
        String steps = DecoyWiringTest.body(svc,
                "private java.util.List<Decoys.Step> endSteps(Player player, DecoyStates.State s, Decoys.EndReason why) {");
        inOrder(steps, "new Decoys.Step(\"invisibility\"", "new Decoys.Step(\"jump\"", "new Decoys.Step(\"speed\"",
                "new Decoys.Step(\"tasks\"", "new Decoys.Step(\"body\", () -> removeHitBox(s.body(), s.spec().endVisual())),",
                "new Decoys.Step(\"look\", () -> removeLook(id)),", "new Decoys.Step(\"line\"");
        String disable = DecoyWiringTest.body(svc, "public void onDisable() {");
        inOrder(disable, "for (UUID id : states.players()) {", "try {", "end(p, Decoys.EndReason.STOPPED, -1);",
                "new Decoys.Step(\"tasks\", () -> cancelTasks(id)),", "new Decoys.Step(\"body\", () -> removeHitBox(s.body(), null)),",
                "new Decoys.Step(\"look\", () -> removeLook(id))",
                "} catch (RuntimeException e) {", "adapters.log().warning(\"LEVITATE stop-failed player=\" + id");
        String cancel = DecoyWiringTest.body(svc, "private void cancelTasks(UUID id) {");
        assertTrue(cancel.contains("if (lure != null) lure.cancel();") && cancel.contains("if (anchor != null) anchor.cancel();"));
    }

    @Test
    void a2a_aLaunchEndsItAtMonitorThroughCore() throws IOException {
        String l = source("listener/RpgListeners.java");
        String h = DecoyWiringTest.body(l, "public void onDecoyLaunch(ProjectileLaunchEvent event) {");
        assertTrue(h.contains("if (event.getEntity().getShooter() instanceof Player p) stoneCaster.decoys().onLaunch(p);"));
        int at = l.indexOf("public void onDecoyLaunch(ProjectileLaunchEvent event) {");
        assertTrue(l.substring(l.lastIndexOf("@EventHandler", at), at)
                .contains("@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)"), "only a launch that happened");
        // RESTATED 2026-12-22 (AMENDMENT 2's C5): every launch of his ends it; no hand is asked.
        String on = DecoyWiringTest.body(source("decoy/DecoyService.java"), "public void onLaunch(Player player) {");
        assertTrue(on.contains("if (states.running(player.getUniqueId())) end(player, Decoys.EndReason.BROKEN, -1);"));
        assertEquals(0, count(on, "heldClass("), "C5: no exemption");
    }

    @Test
    void a3_theHitBoxIsAMannequinNoClientSeesAndTheLookAMarker() throws IOException {
        String svc = source("decoy/DecoyService.java");
        String box = DecoyWiringTest.body(svc, "private void hitBox(Mannequin m) {");
        for (String line : new String[]{"m.setPersistent(false);", "m.setVisibleByDefault(false);", "m.setSilent(true);",
                "m.setGravity(false);", "m.setImmovable(true);", "m.setCollidable(true);", "m.setNoPhysics(true);",
                "m.setCanPickupItems(false);",
                "m.setInvulnerable(false);", "m.addScoreboardTag(BODY_TAG);",
                "m.getPersistentDataContainer().set(adapters.keys().markerEntity, PersistentDataType.BYTE, (byte) 1);"}) {
            assertTrue(box.contains(line), line);
        }
        String start = DecoyWiringTest.body(svc, "private void begin(Player player, CastSpec.Decoy spec, Entity[] spawned) {");
        inOrder(start, "Mannequin body = at.getWorld().spawn(at, Mannequin.class, this::hitBox);",
                "ArmorStand look = at.getWorld().spawn(at, ArmorStand.class, s -> dress(s, player));",
                "startLure(player, body, spec);", "startAnchor(id, body, look, at);");
        assertTrue(svc.contains("return (entity instanceof ArmorStand || entity instanceof Mannequin) && entity.getScoreboardTags().contains(BODY_TAG);"),
                "both are the body");
        // RESTATED 2026-12-22 (AMENDMENT 2's C6 b): ONE refusal, the seed's first line, covers the look and the hit box.
        String np = source("health/MobNameplateManager.java");
        assertTrue(np.contains("if (mob instanceof Player || mob instanceof ArmorStand"
                + " || io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(mob)) return null;"), "never seeded as a mob");
        assertEquals(1, count(np, "DecoyService.isBody("), "exactly one refusal");
        assertTrue(source("adapter/LiveTargets.java").contains("DecoyService.isBody"), "no summon or scan counts it");
    }

    @Test
    void a4_everyPushThatRaisesAnEventIsCancelledAndTheAnchorUndoesTheRest() throws IOException {
        String l = source("listener/RpgListeners.java");
        for (String sig : new String[]{
                "public void onDecoyBodyInteracted(org.bukkit.event.player.PlayerInteractEntityEvent event) {",
                "public void onDecoyBodyKnockback(org.bukkit.event.entity.EntityKnockbackEvent event) {",
                "public void onDecoyBodyFished(org.bukkit.event.player.PlayerFishEvent event) {",
                "public void onDecoyBodyEntered(org.bukkit.event.vehicle.VehicleEnterEvent event) {"}) {
            assertTrue(DecoyWiringTest.body(l, sig).contains("event.setCancelled(true);"), sig);
        }
        String collided = DecoyWiringTest.body(l, "public void onDecoyBodyCollided(org.bukkit.event.vehicle.VehicleEntityCollisionEvent event) {");
        assertTrue(collided.contains("event.setCollisionCancelled(true);") && collided.contains("event.setPickupCancelled(true);"));
        String mounted = DecoyWiringTest.body(l, "public void onDecoyBodyMounted(org.bukkit.event.entity.EntityMountEvent event) {");
        assertTrue(mounted.contains("isBody(event.getEntity())") && mounted.contains("isBody(event.getMount())"), "either way round");
        String hold = DecoyWiringTest.body(source("decoy/DecoyService.java"), "private static void hold(Entity e, Location at) {");
        for (String line : new String[]{"if (e.isInsideVehicle()) e.leaveVehicle();", "if (!e.getPassengers().isEmpty()) e.eject();",
                "if (e.getLocation().distanceSquared(at) > 1.0e-6) e.teleport(at);"}) {
            assertTrue(hold.contains(line), line);
        }
    }

    @Test
    void a5_theBodyStandsWhereCoreSaysFacingHisWay() throws IOException {
        String start = DecoyWiringTest.body(source("decoy/DecoyService.java"), "private void begin(Player player, CastSpec.Decoy spec, Entity[] spawned) {");
        inOrder(start, "Vec3 stand = Decoys.standAt(vec(here), false, spec.groundDrop(), y -> topOf(here, y));",
                "Location at = new Location(here.getWorld(), stand.x(), stand.y(), stand.z(), here.getYaw(), 0f);");
        String top = DecoyWiringTest.body(source("decoy/DecoyService.java"), "private static java.util.OptionalDouble topOf(Location here, int y) {");
        inOrder(top, "if (!w.isChunkLoaded(bx >> 4, bz >> 4)) return java.util.OptionalDouble.empty();",
                "return java.util.OptionalDouble.of(b.getBoundingBox().getMaxY());");
    }

    // --- AMENDMENT 2 (the seat, 2026-12-22) --------------------------------------------------------------------------

    @Test
    void c2_aStartThatThrowsIsUndoneThroughTheEndsSteps() throws IOException {
        String svc = source("decoy/DecoyService.java");
        String start = DecoyWiringTest.body(svc, "public void start(Player player, CastSpec.Decoy spec) {");
        inOrder(start, "Entity[] spawned = new Entity[2];", "try {", "begin(player, spec, spawned);",
                "} catch (RuntimeException e) {", "undoStart(player, spawned, e);");
        String undo = DecoyWiringTest.body(svc, "private void undoStart(Player player, Entity[] spawned, RuntimeException cause) {");
        inOrder(undo, "states.end(id).ifPresent(s -> steps.addAll(endSteps(player, s, Decoys.EndReason.FAILED)));",
                "new Decoys.Step(\"tasks\", () -> cancelTasks(id))", "new Decoys.Step(\"spawned-body\", () -> removeEntity(spawned[0]))",
                "new Decoys.Step(\"spawned-look\"", "Optional<Decoys.Failure> undo = Decoys.runEach(steps);",
                // RESTATED 2026-12-22 (AMENDMENT 4's E3): the warning names a failure while building the list first.
                "adapters.log().warning(Decoys.startFailedLine(player.getName(), cause, building.isPresent() ? building : undo));");
        assertEquals(1, count(undo, "adapters.log()"), "one WARNING");
        String begin = DecoyWiringTest.body(svc, "private void begin(Player player, CastSpec.Decoy spec, Entity[] spawned) {");
        inOrder(begin, "spawned[0] = body;", "spawned[1] = look;", "states.begin(id,",
                "adapters.scheduler().onEntityLater(player, () -> end(player, Decoys.EndReason.EXPIRED, now), ticks);",
                "if (!(e instanceof Mob m) || !player.equals(m.getTarget()) || isBoss(m)) continue;");
        assertEquals(0, count(svc, "refund"), "no refund: the cost and cooldown stand");
    }

    @Test
    void c3_aMobsHitIsRecordedAfterEveryCancellerAndCancelledAlways() throws IOException {
        String l = source("listener/RpgListeners.java");
        int low = l.indexOf("public void onDecoyBodyDamaged(EntityDamageEvent event) {");
        assertTrue(l.substring(l.lastIndexOf("@EventHandler", low), low)
                .contains("@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)"));
        String early = DecoyWiringTest.body(l, "public void onDecoyBodyDamaged(EntityDamageEvent event) {");
        inOrder(early, "if (io.github.butterflysmp.rpg.core.ability.Decoys.waitsForCancellers(hitter)) return;",
                "event.setCancelled(true);", "stoneCaster.decoys().recordHit(");
        int late = l.indexOf("public void onDecoyBodyHitByMob(EntityDamageEvent event) {");
        String annotation = l.substring(l.lastIndexOf("@EventHandler", late), late);
        assertTrue(annotation.contains("@EventHandler(priority = EventPriority.HIGHEST)"), "after every canceller of ours");
        assertTrue(!annotation.contains("ignoreCancelled"), "sees a hit another handler cancelled");
        String mob = DecoyWiringTest.body(l, "public void onDecoyBodyHitByMob(EntityDamageEvent event) {");
        inOrder(mob, "if (!io.github.butterflysmp.rpg.core.ability.Decoys.waitsForCancellers(hitter)) return;",
                "boolean refused = event.isCancelled();", "event.setCancelled(true);", "if (refused) return;",
                "stoneCaster.decoys().recordHit(body, causing.getType().name().toLowerCase(java.util.Locale.ROOT), hitter, melee,",
                "attack, raw, mobSourceOf(event));");
        // CONTROL: of every handler of ours on a damage event, the body's is the only HIGHEST, and the one MONITOR only reads.
        java.util.regex.Matcher dm = java.util.regex.Pattern.compile("(@EventHandler[^\n]*)\n    public void (\\w+)\\((?:org\\.bukkit\\.event\\.entity\\.)?EntityDamage\\w*Event ").matcher(l);
        java.util.List<String> late2 = new java.util.ArrayList<>();
        int handlers = 0;
        while (dm.find()) {
            handlers++;
            if (dm.group(1).contains("HIGHEST") || dm.group(1).contains("MONITOR")) late2.add(dm.group(2));
        }
        assertTrue(handlers >= 19, "CONTROL: the scan found the damage handlers, " + handlers);
        assertEquals(java.util.List.of("onDecoyBodyHitByMob", "onHitWearCancelled"), late2.stream().sorted().toList());
        assertTrue(!DecoyWiringTest.body(l, "public void onHitWearCancelled(EntityDamageByEntityEvent event) {").contains("setCancelled"));
        int frozen = l.indexOf("public void onFrozenMeleeAttack(EntityDamageByEntityEvent event) {");
        assertTrue(frozen > 0, "CONTROL: the frozen rule was found");
        assertTrue(l.substring(l.lastIndexOf("@EventHandler", frozen), frozen).trim().equals("@EventHandler"),
                "CONTROL: the frozen rule is NORMAL, between the two");
    }

    // --- AMENDMENT 3 (the seat, 2026-12-22): D1 ---------------------------------------------------------------------

    @Test
    void d1_aHitIsAdmittedByTheBodysOwnWindowInCore() throws IOException {
        String svc = source("decoy/DecoyService.java");
        String rec = DecoyWiringTest.body(svc, "public void recordHit(Entity body, String by, Decoys.Hitter hitter, boolean melee, double meleeAttack, double rawAmount,");
        assertTrue(rec.contains("double amount = s.get().tally().record(hitter, melee, meleeAttack, rawAmount, source);"), "core decides");
        assertEquals(0, count(svc, "tally().add("), "A7's tick-stamped add is gone");
        assertTrue(svc.contains("invis, jump, Bukkit::getCurrentTick));"), "the body's window reads the server's tick");
        String l = source("listener/RpgListeners.java");
        assertTrue(DecoyWiringTest.body(l, "public void onDecoyBodyDamaged(EntityDamageEvent event) {")
                .contains("hitter, false, 0.0, event.getDamage(), Optional.empty());"), "a non-mob's hit claims nothing");
        // CONTROL: the player path this mirrors still claims its window on the raw amount, and melee still claims none.
        assertTrue(DecoyWiringTest.body(l, "public void onEnvironmentalDamage(EntityDamageEvent event) {")
                .contains("double toDeal = damageWindow.claim(id, vanillaAmount, false);"));
        assertEquals(0, count(DecoyWiringTest.body(l, "public void onMobMeleeAttack(EntityDamageByEntityEvent event) {"), "damageWindow"));
    }

    // --- AMENDMENT 4 (the seat, 2026-12-22): E1, E2, E3 ---------------------------------------------------------------

    @Test
    void e1e2_theRawAmountIsUndifficultedAndATakenArrowIsDroppedAfterTheRecord() throws IOException {
        String l = source("listener/RpgListeners.java");
        String mob = DecoyWiringTest.body(l, "public void onDecoyBodyHitByMob(EntityDamageEvent event) {");
        inOrder(mob, "if (refused) return;",
                "double raw = io.github.butterflysmp.rpg.core.ability.Decoys.bodyRawAmount(event.getDamage(),",
                "difficultyOf(body.getWorld()), isGuardianBeam(event));",
                "stoneCaster.decoys().recordHit(body,", "attack, raw, mobSourceOf(event));",
                "io.github.butterflysmp.rpg.core.ability.Decoys.removesProjectile(direct instanceof org.bukkit.entity.AbstractArrow,",
                "hitter, melee, raw)) {",
                "stoneCaster.decoys().dropTakenProjectile((org.bukkit.entity.AbstractArrow) direct);");
        assertEquals(1, count(mob, "dropTakenProjectile("), "once, and only after the refused return");
        // CONTROL: the player path's call this mirrors.
        assertTrue(DecoyWiringTest.body(l, "public void onEnvironmentalDamage(EntityDamageEvent event) {")
                .contains("event.getDamageSource().scalesWithDifficulty(), isGuardianBeam(event))"));
        String drop = DecoyWiringTest.body(source("decoy/DecoyService.java"),
                "public void dropTakenProjectile(org.bukkit.entity.AbstractArrow arrow) {");
        inOrder(drop, "try {", "arrow.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.DISALLOWED);",
                "arrow.setVelocity(new org.bukkit.util.Vector());", "adapters.scheduler().onEntityLater(arrow, () -> {",
                "if (arrow.isValid()) arrow.remove();", "}, 1);", "} catch (RuntimeException e) {",
                "adapters.log().warning(\"LEVITATE arrow-failed arrow=\"");
    }

    @Test
    void e3_theUndoListIsBuiltUnderAGuard() throws IOException {
        String undo = DecoyWiringTest.body(source("decoy/DecoyService.java"),
                "private void undoStart(Player player, Entity[] spawned, RuntimeException cause) {");
        inOrder(undo, "Optional<Decoys.Failure> building = Optional.empty();", "try {",
                "states.end(id).ifPresent(s -> steps.addAll(endSteps(player, s, Decoys.EndReason.FAILED)));",
                "} catch (RuntimeException e) {", "building = Optional.of(new Decoys.Failure(\"end-steps\", e));",
                "new Decoys.Step(\"spawned-body\", () -> removeEntity(spawned[0]))",
                "new Decoys.Step(\"spawned-look\"", "Optional<Decoys.Failure> undo = Decoys.runEach(steps);",
                "Decoys.startFailedLine(player.getName(), cause, building.isPresent() ? building : undo)");
        assertEquals(1, count(undo, "endSteps("), "built once, inside the guard");
    }
}
