package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonRide;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.KeybindComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R2 to R17 on the server side (the seat's brief, PR 4, 2026-12-08). The rules are core's ({@code SummonRideTest}); the
 * wiring needs a server, so it is pinned by source scans anchored on whole trimmed statements, each found exactly once,
 * and their ORDER where the brief gives one. Comment lines are skipped where a scan counts what must be absent.
 */
class SummonRideWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> lines(String... path) throws IOException {
        return Files.readAllLines(PAPER.resolve(Path.of("", path)), StandardCharsets.UTF_8).stream().map(String::trim)
                .toList();
    }

    private static int at(List<String> l, String exact) {
        int found = -1;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).equals(exact)) {
                assertEquals(-1, found, "once: " + exact);
                found = i;
            }
        }
        assertTrue(found >= 0, "present: " + exact);
        return found;
    }

    private static int at(List<String> l, int from, String exact) {
        for (int i = from; i < l.size(); i++) if (l.get(i).equals(exact)) return i;
        throw new AssertionError("present after line " + from + ": " + exact);
    }

    /** Code lines (not comments) containing {@code token}. */
    private static long code(List<String> l, String token) {
        return l.stream().filter(s -> !s.startsWith("*") && !s.startsWith("/*") && !s.startsWith("//"))
                .filter(s -> s.contains(token)).count();
    }

    private static List<String> rides() throws IOException {
        return lines("summon", "SummonRides.java");
    }

    @Test
    void theGoalYieldsWhileRidden_asTheFirstThingItsTickDoes_beforeDecide() throws IOException {
        List<String> l = lines("summon", "SummonGoal.java");
        int tick = at(l, "@Override public void tick() {");
        int yield = at(l, "if (ctx.summons().riderOf(body.getUniqueId()).isPresent()) {   // R4: ridden, it yields entirely, before decide");
        assertEquals(tick + 1, yield, "R4: the first statement");
        assertEquals(yield + 1, at(l, "current = Optional.empty();   // R3: its held target is dropped (the store's was cleared at the mount)"));
        assertEquals("return;", l.get(yield + 2), "R4: it returns");
        int decide = at(l, "SummonGuard.Decision d = SummonGuard.decide(def, him, at, directed, current, candidates(owner, directed), now);");
        assertTrue(yield < decide, "R4: before decide");
    }

    /**
     * J3 (the seat's brief "J", 2026-12-17) PINNED THAT, RIDDEN, THE SENTRY GOAL STOOD DOWN WHOLE: its first statement asked
     * the store for a rider, dropped the held target and the burst in progress, and returned before decide. REWRITTEN
     * 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B4; Ben: "1. While riding the Blaze Lantern, it's main 3
     * round burst attack auto fires", and his answer "Nearest mob (Recommended)"): RIDDEN, IT DECIDES AND SHOOTS, AND
     * NEVER TELEPORTS, HOVERS OR TURNS. The rider is read once, after the owner and before decide; nothing returns between
     * it and the shot; the teleport asks {@code !ridden}; and the ONE {@code if (ridden) return;} stands after the shot and
     * before the hover write and the look. Nothing drops the held target or the burst on a rider any more.
     */
    @Test
    void j3_b4_theSentryGoalRidden_decidesAndShoots_andNeverTeleportsHoversOrTurns() throws IOException {
        List<String> l = lines("summon", "SummonSentryGoal.java");
        int tick = at(l, "@Override public void tick() {");
        int owner = at(l, "Player owner = Bukkit.getPlayer(summon.owner());");
        assertEquals(tick + 1, owner, "the owner first, as unridden");
        int ridden = at(l, "boolean ridden = ctx.summons().riderOf(body.getUniqueId()).isPresent();   // B4: ridden, it moves and turns nothing");
        assertEquals(owner + 2, ridden, "after the owner's check");
        int decide = at(l, "SummonSentry.Decision d = SummonSentry.decide(def, him, at, directed, held, candidates, now);");
        int clear = at(l, "if (d.clearDirected()) ctx.summons().clearDirected(body.getUniqueId());");
        int teleport = at(l, "if (d.teleport() && !ridden) {   // B4: never put back while he rides it");
        int held = at(l, "held = d.held();");
        int slot = at(l, "ctx.summons().setCurrent(body.getUniqueId(), held.map(h -> new SummonGuard.Held(h.id(),");
        // RESTATED 2026-12-22 (Blaze Train, X8): + the hold, the line before it; it read "... heldInSight, now);".
        int step = at(l, "SummonSentry.BurstStep step = SummonSentry.burst(def, burst, lastStart, d.target(), heldInSight, now, onHold);");
        assertEquals("boolean onHold = io.github.butterflysmp.rpg.core.summon.SummonTrain.burstOnHold(ctx.summons().train(body.getUniqueId()), now);",
                l.get(step - 1), "X8: the hold is the dash's, read from the run this tick");
        int shoot = at(l, "shoot(owner, victim, step.fire().get(), step.lastStart(), now);");
        int stop = at(l, "if (ridden) return;   // B4: ridden, the ride loop alone moves and turns the body: no hover, no look");
        int hover = at(l, "body.setVelocity(new Vector(v.x(), v.y(), v.z()));");
        int look = at(l, "if (target != null) body.lookAt(target); else body.lookAt(owner);");
        assertTrue(ridden < decide && decide < clear && clear < teleport && teleport < held && held < slot && slot < step
                && step < shoot && shoot < stop && stop < hover && stop < look, "B4's order");
        for (int i = ridden + 1; i < stop; i++) {
            assertTrue(!l.get(i).startsWith("if (ridden") && !l.get(i).equals("return;"),
                    "nothing returns on a rider before the shot: line " + i + ": " + l.get(i));
        }
        assertEquals(1, code(l, "riderOf("), "the rider is read once");
        assertEquals(3, code(l, "ridden"), "three lines: declared once, asked by the teleport and by the one stop: "
                + l.stream().filter(s -> s.contains("ridden")).toList());
        assertEquals(0, code(l.subList(tick, l.size()), "held = Optional.empty();") + code(l.subList(tick, l.size()), "burst = Optional.empty();"),
                "a mount drops neither the held target nor the burst (only the two fields' initialisers, above the tick, say so)");
        assertEquals(0, code(l, "setTarget("), "never Mob#setTarget");
        // K3: the goal reads the store's one clock and writes it only when a burst of its own began (carried from
        // SaddleBurstWiringTest's k3 goal test, deleted 2026-12-19 with the saddle burst).
        assertEquals(1, code(l, "lastStart = "), "the one local, read from the store");
        at(l, "if (step.lastStart() != lastStart) ctx.summons().burstBegan(body.getUniqueId(), step.lastStart());   // K3: a goal burst began");
    }

    @Test
    void theClickIsCancelledFirst_thenOfferedToTheMount_andTheMountStartsTheRideInTheBriefsOrder() throws IOException {
        List<String> ls = lines("listener", "RpgListeners.java");
        int head = at(ls, "public void onSummonInteract(org.bukkit.event.player.PlayerInteractEntityEvent event) {");
        assertEquals("if (!isSummon(event.getRightClicked())) return;", ls.get(head + 1));
        assertEquals("event.setCancelled(true);", ls.get(head + 2), "fork 5: cancelled before anything else");
        assertEquals("summons.rides().interact(event.getPlayer(), event.getRightClicked(), event.getHand());   // R2", ls.get(head + 3));

        List<String> l = rides();
        at(l, "if (verdict.isEmpty()) return;   // R1: no ride block, no line");
        at(l, "ctx.log().info(SummonTrace.rideMount(him.getUniqueId(), id, summon.get().summonId(), result, now));");
        int seed = at(l, "java.util.OptionalLong serial = ctx.summons().mounted(id, him.getUniqueId(), input(him.getCurrentInput()));   // R3: the seed, once");
        int add = at(l, "if (!body.addPassenger(him)) {");
        assertEquals("return SummonRide.Mount.SERVER;", l.get(add + 2), "R2: a false addPassenger is reason=server");
        int current = at(l, "ctx.summons().setCurrent(id, Optional.empty());   // R3: the store's current; the goal drops its own (R4)");
        int stop = at(l, "body.getPathfinder().stopPathfinding();   // R3: once");
        int step = at(l, "stepOn(body, ride, ctx.keys());   // R8");
        int loop = at(l, "loop(him, body, ride, serial.getAsLong());   // R7");
        int notice = at(l, "notice(him, ride, now);   // R14");
        assertTrue(seed < add && add < current && current < stop && stop < step && step < loop && loop < notice,
                "R3's order (the seed is taken with the store's mount, before the passenger is added)");
        assertEquals(1, code(l, "getCurrentInput()"), "R5: polled once, at the mount, never after");
    }

    /**
     * H1 (the seat's ruling 7, 2026-12-08): ONE CLICK, ONE LINE. The listener still cancels every click on a summon first;
     * then a click whose hand is not HAND returns before anything is asked or written, so the off-hand packet of a real
     * click (READ, the gate's ruling 7) leaves no {@code RIDE mount} line. The verdict no longer carries a hand.
     */
    @Test
    void h1_anotherHandsClickIsCancelled_asksNothing_andWritesNoLine() throws IOException {
        List<String> ls = lines("listener", "RpgListeners.java");
        int head = at(ls, "public void onSummonInteract(org.bukkit.event.player.PlayerInteractEntityEvent event) {");
        assertEquals("event.setCancelled(true);", ls.get(head + 2), "still cancelled, every hand");
        List<String> l = rides();
        int sig = at(l, "public void interact(Player him, Entity clicked, EquipmentSlot hand) {");
        assertEquals("if (hand != EquipmentSlot.HAND) return;   // H1: another hand's click asks nothing and writes no line (still cancelled)",
                l.get(sig + 1), "H1: the first statement, before the store, the registry or the verdict");
        int line = at(l, "ctx.log().info(SummonTrace.rideMount(him.getUniqueId(), id, summon.get().summonId(), result, now));");
        assertTrue(sig + 1 < line);
        at(l, "SummonRide.Ask ask = new SummonRide.Ask(summon.get().owner().equals(him.getUniqueId()),");
        assertEquals(1, code(l, "EquipmentSlot.HAND"), "the hand is read once, by H1's return, and never by the verdict");
    }

    @Test
    void theLoopRunsEveryTickOnTheBodysEntityScheduler_turnsIt_andNeverWritesTheVertical() throws IOException {
        List<String> l = rides();
        int task = at(l, "RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), 1, \"summon-ride\",");
        int ended = at(l, "if (r.isEmpty() || r.get().serial() != serial) return false;   // dismounted, or a newer ride");
        int gone = at(l, "if (!body.isValid() || !body.getPassengers().contains(him)) return false;");
        int turn = at(l, "body.setRotation(yaw, 0f);");
        // RESTATED 2026-12-17 (the seat's brief "J", J2): this line read SummonRide.tickVelocity(ctx.summons().inFlight(id),
        // yaw, r.get().input(), ride.speed(), and now hands the whole ride to core's chooser, which is exactly tickVelocity
        // for a ride without fly (SummonRideFlyTest.j2_aRideWithoutFlyIsTheWolfsTickVelocity_exactly_overAGrid) and the
        // flown arithmetic for one with it. The body's own vertical is still passed, and the wolf's path still returns it.
        int vel = at(l, "SummonRide.rideVelocity(ctx.summons().inFlight(id), yaw, r.get().input(), ride,");
        assertEquals("body.getVelocity().getY())", l.get(vel + 1), "R7: the vertical is the body's own");
        assertEquals(0, code(l, "tickVelocity("), "J2: the loop's one velocity call is the chooser");
        assertEquals(0, code(l, "flownVelocity("), "J2: the loop never picks the arithmetic itself");
        // RESTATED 2026-12-17 (the seat's brief "L", L2): this read the write at vel + 2. The headroom guard's one line now
        // stands between the chooser and the write; for a ride without fly it hands v through untouched (L1,
        // RideHeadroomWiringTest), so the wolf's write is still the chooser's value.
        assertEquals(".map(v -> RideHeadroom.applies(ride) ? headroom(him, id, v, guard) : v)   // L1, L2", l.get(vel + 2));
        assertEquals(".ifPresent(v -> body.setVelocity(new Vector(v.x(), v.y(), v.z())));", l.get(vel + 3));
        assertTrue(task < ended && ended < gone && gone < turn && turn < vel, "R7's order");
        assertEquals(0, code(l, "moveTo("), "R7: never the pathfinder");
        // RESTATED 2026-12-22 (Blaze Train, X6): 2 -> 3, + the dash's write in the same loop (RideHeadroomWiringTest pins it).
        assertEquals(3, code(l, ".setVelocity("), "the loop's two (his steering, the dash) and the dismount's zeroing; no other write");
        assertEquals(0, code(l, "setFlying") + code(l, "setAllowFlight") + code(l, "setFallDistance")
                + code(l, "setSprinting") + code(l, "setPersistent"), "R16: no flight, fall, sprint or storage");
        assertEquals(0, code(l, "retrooper") + code(l, "PacketEvents"), "R5: never PacketEvents");
    }

    @Test
    void hisKeysAreStoredOnlyWhileHeRides_andTheJumpsPressLeapsAlongHisYaw() throws IOException {
        List<String> ls = lines("listener", "RpgListeners.java");
        at(ls, "summons.rides().input(event.getPlayer(), event.getInput());");
        List<String> l = rides();
        int store = at(l, "Optional<SummonRide.Input> before = ctx.summons().input(him.getUniqueId(), now);");
        assertEquals("if (before.isEmpty()) return;   // not a rider", l.get(store + 1));
        at(l, "if (ctx.mobTrace().getAsBoolean()) ctx.log().info(SummonTrace.rideInput(him.getUniqueId(), r.get().body(), now, tick));");
        at(l, "if (SummonRide.jumpPressed(before.get(), now)) jump(him, r.get().body(), tick);");
        // W1 (Ben, 2026-12-17: "Remove the cooldown on the jump while riding"): the saddle's form, saddle = true, so the
        // clock never refuses his jump (SummonLeapTest holds the rule); it is the ONLY mayLaunch call in this file.
        int refused = at(l, "Optional<SummonLeap.Refusal> refused = SummonLeap.mayLaunch(body.isOnGround(), remaining, ctx.summons().inFlight(id), true);");
        assertEquals(1, code(l, "SummonLeap.mayLaunch("), "W1: one decision in the saddle, and it is the saddle's");
        at(l, "long remaining = ctx.summons().leapRemaining(id, now, leap.get().cooldownTicks());   // the line's figure only (W1)");
        int line = at(l, "ctx.log().info(SummonTrace.leapRefused(summon.get(), vec(body.getLocation()), refused.get(), remaining, now));");
        int launch = at(l, "SummonLeaps.launch(ctx, summon.get(), leap.get(), body, him.getLocation().getYaw(), leap.get().distance(), true, now);");
        assertTrue(refused < line && line < launch, "R9: L4 first, then the leap");

        SummonRide.Input in = SummonRides.input(new FakeInput(true, false, true, false, true, true, true));
        assertEquals(new SummonRide.Input(true, false, true, false, true), in, "R5: the five keys; sneak and sprint dropped");
    }

    @Test
    void inTheSaddleTheWhistlesClickIsTheBite_beforeTheRay_withNoOrderOrCost() throws IOException {
        List<String> s = lines("summon", "SummonService.java");
        // SUMMON COPIES (2026-12-20, C4): the body is the HELD COPY's own summon, by the main hand's hidden id.
        int body = at(s, "Optional<UUID> body = store().bodyOf(player.getUniqueId(), weapon.id(),");
        assertEquals("SummonItemIds.read(player.getInventory().getItemInMainHand(), ctx.keys()).orElse(\"\"));",
                s.get(body + 1), "the held copy's id");
        int bite = at(s, "if (rides.bite(player, body.get())) return Optional.empty();   // R10: in the saddle the click IS the bite: no ray, order or cost");
        int ray = at(s, "org.bukkit.util.RayTraceResult hit = player.getWorld().rayTrace(eye, eye.getDirection(), spec.reach(),");
        int charge = at(s, bite, "CastResult charged = charge.get();");
        assertTrue(body < bite && bite < ray, "R10: before the ray");
        assertTrue(bite < charge, "R10: and before the charge, so it costs nothing");
        List<String> l = rides();
        // RESTATED 2026-12-17 (brief "K", K4): this read at(l, "if (remaining > 0) {"), found once in the file; the saddle's
        // burst now has its own clock check of the same words, so the bite's is found from the bite's own head.
        int clock = at(l, at(l, "public boolean bite(Player him, UUID id) {"), "if (remaining > 0) {");
        assertEquals("ctx.log().info(SummonTrace.biteRefused(summon.get(), vec(body.getLocation()), remaining, now));", l.get(clock + 1));
        int lands = at(l, "SummonBites.bite(ctx, summon.get(), def.get().bite().get(), body, body.getEyeHeight(),");
        assertEquals("him.getLocation().getYaw(), null, true, now);", l.get(lands + 1),
                "R10: his yaw, ridden=true; A1 (the seat's amendment 1): aimed at nothing, so every passive body is spared");
        assertTrue(clock < lands);
    }

    @Test
    void theOneDismountListenerNeverCancels_andUndoesTheRide() throws IOException {
        List<String> ls = lines("listener", "RpgListeners.java");
        int head = at(ls, "public void onRideDismount(org.bukkit.event.entity.EntityDismountEvent event) {");
        assertEquals("@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)", ls.get(head - 1));
        assertEquals("if (event.getEntity() instanceof Player him) summons.rides().dismounted(him, event.getDismounted());",
                ls.get(head + 1));
        assertEquals("}", ls.get(head + 2), "R11: nothing else, and no cancel");
        List<String> l = rides();
        int reason = at(l, "SummonRide.Dismount reason = ctx.summons().takeEjecting(rider).orElseGet(() -> SummonRide.vanilla(him.isSneaking()));");
        int drop = at(l, reason, "ctx.summons().dismounted(rider);");
        int off = at(l, "if (vehicle instanceof LivingEntity body) stepOff(body, ctx.keys());");
        // RESTATED 2026-12-22 (the seat's amendment 1, A2): y is zeroed too when the dismount ended a dash; it read
        // "vehicle.setVelocity(new Vector(0, v.getY(), 0));". BlazeTrainEndsTest pins which dismounts.
        int zero = at(l, "vehicle.setVelocity(new Vector(0, dead ? 0.0 : v.getY(), 0));");
        int line = at(l, "ctx.log().info(SummonTrace.rideDismount(rider, vehicle.getUniqueId(), reason, Bukkit.getCurrentTick()));");
        assertTrue(reason < drop && drop < off && off < zero && zero < line);
        assertEquals(0, code(l, "setCancelled"), "R11: never cancelling");
    }

    @Test
    void theStepIsATransientModifierOn_atTheMount_offAtTheDismount() throws IOException {
        List<String> l = rides();
        int get = l.indexOf("AttributeInstance step = body.getAttribute(Attribute.STEP_HEIGHT);");
        assertTrue(get >= 0, "present: the step attribute read");
        at(l, "if (step == null || step.getModifier(keys.rideStep) != null) return;");
        int on = at(l, "step.addTransientModifier(new AttributeModifier(keys.rideStep, ride.stepHeight() - step.getValue(),");
        assertEquals("AttributeModifier.Operation.ADD_NUMBER));", l.get(on + 1));
        at(l, "if (step != null) step.removeModifier(keys.rideStep);");
        assertEquals(0, code(l, "addModifier("), "R8: never a saved modifier");
    }

    @Test
    void everyRemovalOfOursEjectsHimFirst_andARecastFromTheSaddleIsBornAtTheOldFeet() throws IOException {
        List<String> r = lines("summon", "SummonRemovals.java");
        // RESTATED 2026-12-22 (the Beehive amendment 1, A2): each is a step of discard's one list, every step run; the order is unchanged.
        int eject = at(r, "new SummonEnd.Step(\"eject\", () -> { if (body != null) SummonRides.eject(ctx, body, SummonRide.of(why), s.weaponId()); }),   // R12: him off first, in this tick");
        int remove = at(r, "new SummonEnd.Step(\"body\", () -> { if (body != null && body.isValid()) body.remove(); })));");
        assertEquals(eject + 1, remove, "R12: ejected, then removed, in the one place every removal passes");
        List<String> l = rides();
        int set = at(l, "ctx.summons().ejecting(rider.getUniqueId(), reason);");
        assertEquals("body.removePassenger(rider);", l.get(set + 1));
        assertEquals("ctx.summons().takeEjecting(rider.getUniqueId());", l.get(set + 2), "nothing outlives the eject");

        List<String> s = lines("summon", "SummonService.java");
        // SUMMON COPIES (2026-12-20): "the body it replaces" is this item's own slot, else the body the cap evicted.
        int replacing = at(s, "Optional<UUID> replacing = store().slotBody(owner.getUniqueId(), weaponId, itemId).or(() -> evict);");
        int riding = at(s, "if (riding != null && replacing.filter(riding.getUniqueId()::equals).isPresent()) {");
        assertEquals(replacing + 1, riding);
        int feet = at(s, "at = new Location(feet.getWorld(), feet.getX(), feet.getY(), feet.getZ(), owner.getLocation().getYaw(), 0);");
        int spawn = at(s, "Mob body = (Mob) at.getWorld().spawn(at, type.getEntityClass(), e -> {");
        int replaced = at(s, "replaced[0].ifPresent(old -> SummonRemovals.discard(ctx, old, SummonRemoval.REPLACE));");
        assertTrue(riding < feet && feet < spawn && spawn < replaced, "R13: born at the old feet, then the old one goes");
        List<String> ls = lines("listener", "RpgListeners.java");
        int quit = at(ls, "io.github.butterflysmp.rpg.core.summon.SummonRemoval.QUIT);");
        int clear = at(ls, "summons.rides().quit(event.getPlayer());   // R5: his ride and its snapshot (he was ejected just above, R12)");
        assertTrue(quit < clear, "R5: cleared at quit, after the removal ejected him");
    }

    @Test
    void theNoticeIsHisOwnSneakKey_redAsThePickaxes_heldForTheBlocksTicks() throws IOException {
        Component n = SummonRides.notice();
        assertEquals(NamedTextColor.RED, n.color());
        assertEquals(3, n.children().size());
        assertEquals("Press ", ((TextComponent) n.children().get(0)).content());
        assertEquals("key.sneak", ((KeybindComponent) n.children().get(1)).keybind(), "R14: his key, whatever it is bound to");
        assertEquals(" to dismount", ((TextComponent) n.children().get(2)).content());
        List<String> l = rides();
        // RESTATED 2026-12-12 (the notice-holds brief's H1): holds.hold(him.getUniqueId(), text, HOLD_REASON, now, ...) and
        // him.sendActionBar(text) are now the one door's one call; its time is still the block's own ride.noticeTicks().
        at(l, "ctx.notices().send(him, text, HOLD_REASON, now, ride.noticeTicks(), ctx.mobTrace().getAsBoolean());   // held, and sent at once");
        assertTrue(l.stream().noneMatch(x -> x.contains("sendActionBar(")), "no direct send");
    }

    @Test
    void theWhistlesLeftClickSaysWhatItDoesInTheSaddle() throws IOException {
        String yml = Files.readString(Path.of("src", "main", "resources", "content", "weapons", "bone_whistle.yml"));
        // RESTATED 2026-12-21 (the Summoner lore piece; Ben: "Name them as abilities"): the saddle's bite is its own named
        // riding block, "Bite", keyed as the summon file's bite. Was R17's line in the left click's description,
        // "      - \"While riding it: your wolf bites in front of it.\"   # SEAT PLACEHOLDER 2026-12-08 (R17)".
        assertTrue(yml.contains("  bite:\r\n    name: \"Bite\"") || yml.contains("  bite:\n    name: \"Bite\""), "the Bite block");
        assertTrue(yml.contains("      - \"Your wolf bites in front of it.\"           # SEAT PLACEHOLDER 2026-12-21"),
                "R17's words, as the Bite block's description");
        assertTrue(!yml.contains("- \"While riding it:"), "R17's line is gone");
    }

    /** An {@code org.bukkit.Input} with fixed keys: the interface has seven getters and no state. */
    private record FakeInput(boolean isForward, boolean isBackward, boolean isLeft, boolean isRight, boolean isJump,
                             boolean isSneak, boolean isSprint) implements org.bukkit.Input { }
}
