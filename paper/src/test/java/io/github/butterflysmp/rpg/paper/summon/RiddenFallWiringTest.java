package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.paper.listener.RpgListeners;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BEN'S BUG (2026-12-18): A RIDDEN FALL IS THE SUMMON'S. The rule is {@code SummonWorldDamageTest}'s and the price
 * {@code RiddenFallPriceTest}'s; this reads its joints from the source:
 * <ul>
 *   <li>the rider's arm, FIRST in {@code onSummonDamaged}: his FALL cancelled, and his safe-landing mark spent once
 *       right after, as his own FALL spent it before (amendment 1, R2);</li>
 *   <li>the summon's arm asks the three-argument rule with whether a player rides it, and leaves RIDDEN_FALL
 *       uncancelled;</li>
 *   <li>the reroute keys a ridden fall on the fall itself ({@code SummonWorldDamage.isRiddenFall}, R3;
 *       {@code isWorldHit} since 2026-12-19), prices it on a
 *       player's share (R1, Ben: "Same share as a player"), and lands it as a MOB-side hit credited to the body; every
 *       other event, on every body, as before;</li>
 *   <li>the two priorities the rule stands on: the cancel at LOWEST, the reroute at HIGH and ignoreCancelled (R4).</li>
 * </ul>
 * RE-PINNED 2026-12-19 (Ben: "Bug, Summons aren't taking damage to lava. Probably every environmental damage too"): the
 * summon's arm leaves {@code WORLD_HIT} uncancelled beside {@code RIDDEN_FALL}, and the reroute's key is
 * {@code SummonWorldDamage.isWorldHit} (every world cause that lands on a summon, ridden or not; the ridden fall is one of
 * its cells), on the same player's-share basis and the same MOB-side landing. The four positions read are unchanged.
 * UNGUARDABLE, NOT UNGUARDED, here: that one landing raises the rider's FALL and then the summon's, and that the
 * summon's custom HP falls by the price, are facts of a running server (READ from the jar; owed as gate rows).
 */
class RiddenFallWiringTest {

    private static final Path LISTENERS = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "listener", "RpgListeners.java");

    /** The file's CODE, flattened: comment lines dropped, a trailing {@code //} cut, whitespace runs to one space. */
    private static String flat() throws IOException {
        List<String> code = Files.readAllLines(LISTENERS, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    /** R2: the cancel, then the mark spent once, inside the rider's arm, which opens the handler. */
    @Test
    void theRidersFallIsCancelledFirst_andHisMarkIsStillSpent() throws IOException {
        String s = flat();
        String open = "public void onSummonDamaged(EntityDamageEvent event) { ";
        int handler = s.indexOf(open);
        int rider = s.indexOf("if (event.getEntity() instanceof Player rider) { Entity vehicle = rider.getVehicle();"
                + " if (io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.cancelsRiderFall(event.getCause(),"
                + " vehicle != null && isSummon(vehicle))) { event.setCancelled(true);"
                + " adapters.safeLandings().consumeFall(rider); } return; }", handler);
        int gate = s.indexOf("if (!(event.getEntity() instanceof LivingEntity body) || !isSummon(body)) return;", handler);
        assertTrue(handler > 0 && rider == handler + open.length() && gate > rider,
                "the rider's arm (cancel, then the mark spent) opens the handler, before the summon gate: " + handler
                        + " " + rider + " " + gate);
        int body = s.indexOf(open, handler + 1);
        assertEquals(-1, body, "CONTROL: one onSummonDamaged");
    }

    @Test
    void aRiddenSummonsFallIsLeftForTheReroute() throws IOException {
        String s = flat();
        int handler = s.indexOf("public void onSummonDamaged(EntityDamageEvent event) {");
        int carries = s.indexOf("boolean carriesPlayer = body.getPassengers().stream().anyMatch(p -> p instanceof Player);",
                handler);
        int decide = s.indexOf("SummonWorldDamage.decide(event.getCause(), mob.isPresent(), carriesPlayer)", handler);
        int ridden = s.indexOf("case RIDDEN_FALL, WORLD_HIT -> { }", handler);
        int next = s.indexOf("case MOB_HIT -> {", handler);
        assertTrue(handler > 0 && carries > handler && decide > carries && ridden > decide && next > ridden,
                "passengers read, the rule asked with them, RIDDEN_FALL left alone: " + carries + " " + decide + " "
                        + ridden + " " + next);
    }

    /** R1 and R3: one key, read off the fall; it prices on a player's share and selects the summon's landing. */
    @Test
    void theRerouteKeysTheRiddenFall_pricesItOnAPlayersShare_andLandsItOnTheBody() throws IOException {
        String s = flat();
        int env = s.indexOf("public void onEnvironmentalDamage(EntityDamageEvent event) {");
        int key = s.indexOf("boolean summonWorldHit = io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.isWorldHit("
                + " event.getCause(), isSummon(target));",
                env);
        int price = s.indexOf("double applied = RerouteDamagePrice.of(", env);
        int basis = s.indexOf("adapters.stats().isBarPuppeted(id) || summonWorldHit);", price);
        int arm = s.indexOf("if (summonWorldHit) { BukkitCombatant.of(target, adapters).handle().applyDamageAs("
                + " io.github.butterflysmp.rpg.core.mob.MobHostility.Side.MOB, applied, id,"
                + " io.github.butterflysmp.rpg.core.combat.CritState.NORMAL,"
                + " io.github.butterflysmp.rpg.core.combat.DefenseRule.APPLIES, null, HitAccrual.weapon()); return; }", env);
        int others = s.indexOf("BukkitCombatant.of(target, adapters).handle() .applyDamage(applied, attributableId(event,"
                + " target)); }", env);
        assertTrue(env > 0 && key > env && price > key && basis > price && arm > basis && others > arm,
                "the key, the price on its basis, the summon's arm, then everyone else's: " + env + " " + key + " "
                        + price + " " + basis + " " + arm + " " + others);
        assertEquals(-1, s.indexOf("if (isSummon(target)) {", env), "CONTROL: the arm is never keyed on the tag alone");
    }

    /** R4: the order the rule stands on. */
    @Test
    void theCancelIsLowest_andTheRerouteIsHighAndSkipsACancelledEvent() throws Exception {
        EventHandler summon = RpgListeners.class.getDeclaredMethod("onSummonDamaged", EntityDamageEvent.class)
                .getAnnotation(EventHandler.class);
        assertEquals(EventPriority.LOWEST, summon.priority(), "the rider's cancel and the summon's rule: LOWEST");
        assertTrue(summon.ignoreCancelled(), "onSummonDamaged ignores a cancelled event");
        EventHandler reroute = RpgListeners.class.getDeclaredMethod("onEnvironmentalDamage", EntityDamageEvent.class)
                .getAnnotation(EventHandler.class);
        assertEquals(EventPriority.HIGH, reroute.priority(), "the reroute: HIGH, after the cancel");
        assertTrue(reroute.ignoreCancelled(), "the reroute never meets his cancelled fall");
    }
}
