package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonFireball;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RIDDEN FIREBALL AND THE BOLT'S BODY ON THE SERVER SIDE (the seat's brief for the Blaze Lantern's polish, B3, B5 and
 * B6, 2026-12-19). It REPLACES {@code SaddleBurstWiringTest} (K1 to K9, 2026-12-17), which pinned the saddle burst this
 * brief removes. The decisions are core's ({@code SummonFireballTest}); the wiring needs a server, so it is pinned as the
 * saddle's bite and burst were: SOURCE-TEXT PINS on whole trimmed statements, each found exactly once, and their order.
 * The shipped files' numbers are EXECUTED through the real loader.
 */
class SaddleFireballWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final Path SUMMONS = Path.of("src", "main", "resources", "content", "summons");
    private static final Path LANTERN = Path.of("src", "main", "resources", "content", "weapons", "blaze_lantern.yml");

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

    /** Code lines (not comments) containing {@code token}. */
    private static long code(List<String> l, String token) {
        return l.stream().filter(s -> !s.startsWith("*") && !s.startsWith("/*") && !s.startsWith("//"))
                .filter(s -> s.contains(token)).count();
    }

    private static SummonDefinition shippedBlaze() {
        return new SummonLoader(Logger.getLogger("SaddleFireballWiringTest"), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(SUMMONS.toFile()).find("blaze_lantern_blaze").orElseThrow();
    }

    // ---- the hook ----

    /**
     * B5: ridden, the click is the fireball, BEFORE the ray and the charge, and so before the one line that stores an order
     * ({@code store().direct}), which the fireball's true never reaches. The wolf's bite is asked first and is unchanged.
     */
    @Test
    void b5_inTheSaddleASentrysClickIsTheFireball_beforeTheRayTheChargeAndTheOrder() throws IOException {
        List<String> s = lines("summon", "SummonService.java");
        // SUMMON COPIES (2026-12-20, C4): the body is the HELD COPY's own summon, by the main hand's hidden id.
        int body = at(s, "Optional<UUID> body = store().bodyOf(player.getUniqueId(), weapon.id(),");
        assertEquals("SummonItemIds.read(player.getInventory().getItemInMainHand(), ctx.keys()).orElse(\"\"));",
                s.get(body + 1), "the held copy's id");
        int bite = at(s, "if (rides.bite(player, body.get())) return Optional.empty();   // R10: in the saddle the click IS the bite: no ray, order or cost");
        int fireball = at(s, "if (rides.fireball(player, body.get())) return Optional.empty();   // B5: a ridden sentry's click IS its fireball: no ray, order or cost");
        int ray = at(s, "org.bukkit.util.RayTraceResult hit = player.getWorld().rayTrace(eye, eye.getDirection(), spec.reach(),");
        int charge = s.subList(ray, s.size()).indexOf("CastResult charged = charge.get();") + ray;   // the direct's own charge
        assertTrue(charge > ray, "present after the ray: the direct's charge");
        int order = at(s, "if (charged instanceof CastResult.Success) store().direct(body.get(), target.getUniqueId());");
        // RESTATED 2026-12-22 (Blaze Train, X4): the train's hook sits between them, asked first; it read
        // assertEquals(bite + 1, fireball, "B5: beside the bite's hook, where the burst's was").
        int train = at(s, "if (rides.train(player, body.get())) return Optional.empty();   // X4 (2026-12-22): a ridden blaze cast with Blaze Train: the click IS the train");
        assertEquals(bite + 1, train, "X4: beside the bite's hook");
        assertEquals(train + 1, fireball, "B5: the fireball's next, where the burst's was");
        assertTrue(body < bite && fireball < ray && ray < charge && charge < order, "before the ray, the charge and the order");
        assertEquals(1, code(s, "store().direct("), "the ONE order write, which a saddle click never reaches");
        assertEquals(0, code(s, "rides.burst("), "the saddle burst's hook is gone");
    }

    /** B5: the answers. PASS falls through to the Mark; REFUSED and THROW consume the click; only THROW starts the clock. */
    @Test
    void b5_theClickAsksCore_passIsFalse_refusedLogsOneLineAndIsTrue_throwStartsItsOwnClockAndIsTrue() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        int head = at(l, "public boolean fireball(Player him, UUID id) {");
        assertEquals("Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());", l.get(head + 1));
        assertEquals("boolean ridesThis = r.isPresent() && r.get().body().equals(id);", l.get(head + 2));
        int not = at(l, "if (!ridesThis || summon.isEmpty() || !(Bukkit.getEntity(id) instanceof Mob body)) return false;");
        int find = at(l, ".flatMap(SummonDefinition::ride).flatMap(SummonDefinition.Ride::fireball);");
        int clock = at(l, "long remaining = fireball.map(f -> ctx.summons().fireballRemaining(id, now, f.cooldownTicks())).orElse(0L);");
        // RESTATED 2026-12-22 (the Fireball enchant, W5): the click carries whether the cast carried the enchant.
        int ask = at(l, "return switch (SummonFireball.click(ridesThis, fireball, summon.get().enchants().carriesFireball(), remaining)) {");
        assertEquals("case PASS -> false;   // a ridden summon with no fireball: the click is what it is unridden", l.get(ask + 1));
        int none = at(l, "ctx.log().info(SummonTrace.rideClickNone(summon.get(), vec(body.getLocation()), now));");   // W5
        assertEquals("yield true;", l.get(none + 1), "W5: no enchant carried, consumed: no fireball, no order");
        assertTrue(ask < none, "W5: asked by the same switch");
        int refused = at(l, "ctx.log().info(SummonTrace.fireballRefused(summon.get(), vec(body.getLocation()), remaining, now));");
        assertEquals("yield true;   // consumed: no Mark, and nothing shown to him", l.get(refused + 1));
        int thrown = at(l, "ctx.summons().fireballThrown(id, now);   // its own clock, started before it leaves");
        int look = at(l, "Location look = him.getLocation();");
        int from = at(l, "Vec3 from = SummonBolt.eye(body, body.getEyeHeight());");
        int aim = at(l, "Vec3 aim = SummonSentry.saddleAim(from, look.getYaw(), look.getPitch(), fireball.get().range());");
        int line = at(l, "ctx.log().info(SummonTrace.fireball(summon.get(), from, look.getYaw(), look.getPitch(), aim, now));");
        int launch = at(l, "SummonBolt.fireball(ctx, summon.get(), body, from, aim, fireball.get());");
        assertEquals("yield true;", l.get(launch + 1), "thrown: consumed");
        assertTrue(head < not && not < find && find < clock && clock < ask && ask < refused && refused < thrown
                && thrown < look && look < from && from < aim && aim < line && line < launch);
        assertEquals(0, code(l, "sendMessage("), "nothing in chat");
        assertEquals(0, code(l, "burstRemaining(") + code(l, "burstBegan(") + code(l, "lastBurst("),
                "the fireball never reads or writes the burst clock");
        assertEquals(0, code(l, "public boolean burst(") + code(l, "saddleShot("), "the saddle burst is gone");
    }

    /** B5: the flight is core's; here one burst line, then THE bolt's own hit on each body, with the fireball's figures. */
    @Test
    void b5_theBurstLandsTheBoltsOneDamageCallOnEachVictim() throws IOException {
        List<String> b = lines("summon", "SummonBolt.java");
        // RESTATED 2026-12-22 (the Fireball enchant, W4): the amount is the cast's Fireball value, and so is the authored figure.
        int amount = at(b, "double amount = SummonFireball.damage(summon);   // W4 (2026-12-22): the Fireball enchant's value, read at the cast");
        int fly = at(b, "return SummonFireball.fly(world, caster, from, aim, fireball, () -> ctx.summons().owns(bodyId),");
        int burst = at(b, "ctx.log().info(SummonTrace.fireballBurst(summon, point, victims.size(), amount, Bukkit.getCurrentTick()));");
        int each = at(b, "for (Combatant victim : victims) hit(ctx, summon, bodyId, victim, amount, summon.enchants().fireball());");
        assertTrue(amount < fly && fly < burst && burst < each);
        // RESTATED 2026-12-21 (Mark, update 7): the call sends Mark's price of the amount (SummonMarks.sent), the amount
        // itself on every hit Mark does not touch.
        int mark = at(b, "double sent = SummonMarks.sent(ctx, summon, bodyId, struck.id(), amount, from, tick);");
        int damage = at(b, "struck.handle().applyDamageAs(MobHostility.Side.SUMMON, sent,");
        assertTrue(mark < damage, "priced, then sent");
        // RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, Y3): the accrual is the weapon's with the cast's Mana Burn stamp, the
        // line before the call; the call read "... summon.element(), HitAccrual.weapon());".
        assertEquals("HitAccrual accrual = HitAccrual.weapon().withScorchStamp(SummonEnchants.scorchStamp(summon.enchants(), struck.state().side()));",
                b.get(damage - 1), "Y3: the stamp, then the call");
        assertEquals("summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), accrual);",
                b.get(damage + 1), "the bolt's call: SUMMON, the owner credited, the weapon's element and accrual");
        assertEquals(1, code(b, "applyDamageAs("), "ONE damage call, shared by the bolt and the fireball");
        assertEquals(0, code(b, "static boolean saddle("), "the saddle's bolt is gone");
        assertEquals(0, code(b, "knockback") + code(b, "Knockback") + code(b, "createExplosion") + code(b, "setFireTicks"),
                "nothing else: no knockback, no vanilla explosion, no fire placed");
    }

    // ---- B3: the bolt's body ----

    @Test
    void b3_theSentryGoalHandsItsBoltBody_theVanguardHandsNone() throws IOException {
        List<String> sentry = lines("summon", "SummonSentryGoal.java");
        int launch = at(sentry, "SummonBolt.launch(ctx, summon, body, from, aim, def.boltSpeed(), def.boltLifetimeTicks(), def.boltTrail(),");
        assertEquals("def.shotVisual(), summon.damage(), summon.authoredDamage(), def.boltBody());   // B3: its bolt body, if any",
                sentry.get(launch + 1));
        List<String> golem = lines("summon", "SummonVanguardGoal.java");
        assertEquals(0, code(golem, "boltBody"), "the golem's goal asks for no bolt body");
        List<String> bolt = lines("summon", "SummonBolt.java");
        int none = at(bolt, "Optional.empty());   // B3: no bolt body, the look every bolt had before");
        int look = at(bolt, "SummonSentry.boltLook(trail, boltBody), null, () -> ctx.summons().owns(bodyId),");
        assertTrue(none < look);
    }

    // ---- the shipped file, EXECUTED ----

    @Test
    void theShippedFireball_60_3_100_free_andItsDamageAtTheScoresAGateMeets() {
        SummonDefinition blaze = shippedBlaze();
        SummonDefinition.Fireball f = blaze.ride().orElseThrow().fireball().orElseThrow();
        // RESTATED 2026-12-22 (the Fireball enchant, W2): the file authors no damage; the 60 is the enchant's level II, at the cast.
        SummonEnchants.AtCast two = SummonEnchants.AtCast.NONE.withFireball(60), three = SummonEnchants.AtCast.NONE.withFireball(80);
        assertEquals(3.0, f.radius(), 0.0, "BEN");
        assertEquals(100, f.cooldownTicks(), "BEN: 5 seconds");
        assertEquals(14, f.lifetimeTicks(), "24 at 1.8");
        UUID him = new UUID(12, 1), body = new UUID(12, 2);
        assertEquals(60.0, SummonFireball.damage(SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 100, "fire", two)), 0.0);
        assertEquals(72.0, SummonFireball.damage(SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 120, "fire", two)), 0.0);
        assertEquals(300.0, SummonFireball.damage(SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, GearScore.HARD_CAP,
                "fire", two)), 0.0);
        double worst = SummonFireball.damage(SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, GearScore.HARD_CAP,
                "fire", new SummonEnchants.AtCast(15.0, 0.0, 0.0).withFireball(80)));
        System.out.println("B5 worst fireball sent (score 500, Empower III, Fireball III) = " + worst);
        // RESTATED 2026-12-22 (the Fireball enchant): the worst is Fireball III now, 80 x 5 x 1.15; it was 345.0 (60 x 5 x 1.15).
        assertEquals(460.0, worst, 1e-9, "the worst: score 500, Empower III, Fireball III; it prices a MOB, never a player");
        assertEquals(400.0, SummonFireball.damage(SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, GearScore.HARD_CAP,
                "fire", three)), 0.0);
    }

    /**
     * Carried from {@code SaddleBurstWiringTest}'s read-and-report 2 (2026-12-17): what one BOLT sends, unchanged by this
     * brief (the bolt's damage is not in it). EXECUTED.
     */
    @Test
    void theBoltsDamage_isUnchanged_executedAtTheScoresAGateMeets() {
        SummonDefinition blaze = shippedBlaze();
        UUID him = new UUID(12, 1), body = new UUID(12, 2);
        assertEquals(30.0, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 100, "fire").damage(), 0.0);
        assertEquals(36.0, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 120, "fire").damage(), 0.0);
        assertEquals(150.0, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, GearScore.HARD_CAP, "fire").damage(), 0.0);
        assertEquals(172.5, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, GearScore.HARD_CAP, "fire",
                new SummonEnchants.AtCast(15.0, 0.0, 0.0)).damage(), 0.0, "the worst: score 500 and Empower III");
    }

    // ---- B6: the weapon's words ----

    /**
     * B6: the old saddle line is gone. RESTATED 2026-12-21 (the Summoner lore piece): the fireball is its own named riding
     * block now, and its 60 and 5s are no longer typed into the weapon's words at all: the tooltip works them out from the
     * summon file (SummonLoreLines; the whole tooltip in SummonerLoreTest). Until then this read B6's two lines,
     * "While riding it: hurls a fireball where you look," and "60 fire damage within 3 blocks, every 5s.", and matched
     * their 60, 3 and 5 against the file; and "Summons a blaze beside you: 160 health." as the right click's first line.
     */
    @Test
    void b6_theLanternsWordsHoldTheFireballsNumbers() throws IOException {
        String yml = Files.readString(LANTERN);
        assertTrue(yml.contains("      - \"Summons a blaze that fights beside you.\""), "no longer small, and no number");
        assertTrue(yml.contains("      - \"Hurls a fireball where you look.\""), "the Fireball riding block");
        Matcher m = Pattern.compile("      - \"(\\d+) fire damage within (\\d+) blocks, every (\\d+)s\\.\"").matcher(yml);
        assertTrue(!m.find(), "the numbers line is gone: the numbers are the summon file's, shown as rows");
        assertTrue(!yml.contains("- \"While riding it:"), "no \"While riding it:\" line is left");
        assertTrue(!yml.contains("      - \"While riding it: your blaze fires its burst where you look.\""), "K9's line is gone");
        assertTrue(!yml.contains("      - \"Summons a small blaze beside you: 160 health.\""), "the old first line is gone");
        assertTrue(yml.contains("  - \"Something small and bright keeps watch inside.\"   # SEAT PLACEHOLDER 2026-12-01"),
                "control: its flavor is untouched");
    }
}
