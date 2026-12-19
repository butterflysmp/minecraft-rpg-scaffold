package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BEN'S BUG (2026-12-18): A RIDDEN FALL IS THE SUMMON'S. The rule is {@code SummonWorldDamageTest}'s; this reads its
 * three joints from the source:
 * <ul>
 *   <li>the rider's arm, FIRST in {@code onSummonDamaged} (LOWEST), before the summon gate, and so before
 *       {@code onEnvironmentalDamage} (HIGH, ignoreCancelled) could spend a safe-landing mark on his fall;</li>
 *   <li>the summon's arm asks the three-argument rule with whether a player rides it, and leaves RIDDEN_FALL
 *       uncancelled;</li>
 *   <li>the reroute lands a summon's fall as a MOB-side hit credited to the body (a SUMMON -> SUMMON hit is refused by
 *       the sides guard), and every other victim as before.</li>
 * </ul>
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

    @Test
    void theRidersFallIsCancelledFirst_beforeTheSummonGate() throws IOException {
        String s = flat();
        int handler = s.indexOf("public void onSummonDamaged(EntityDamageEvent event) {");
        int rider = s.indexOf("if (event.getEntity() instanceof Player rider) { Entity vehicle = rider.getVehicle();"
                + " if (io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.cancelsRiderFall(event.getCause(),"
                + " vehicle != null && isSummon(vehicle))) { event.setCancelled(true); } return; }", handler);
        int gate = s.indexOf("if (!(event.getEntity() instanceof LivingEntity body) || !isSummon(body)) return;", handler);
        assertTrue(handler > 0 && rider == handler + "public void onSummonDamaged(EntityDamageEvent event) { ".length()
                && gate > rider, "the rider's arm opens the handler, before the summon gate: " + handler + " " + rider
                + " " + gate);
    }

    @Test
    void aRiddenSummonsFallIsLeftForTheReroute() throws IOException {
        String s = flat();
        int handler = s.indexOf("public void onSummonDamaged(EntityDamageEvent event) {");
        int carries = s.indexOf("boolean carriesPlayer = body.getPassengers().stream().anyMatch(p -> p instanceof Player);",
                handler);
        int decide = s.indexOf("SummonWorldDamage.decide(event.getCause(), mob.isPresent(), carriesPlayer)", handler);
        int ridden = s.indexOf("case RIDDEN_FALL -> { }", handler);
        int next = s.indexOf("case MOB_HIT -> {", handler);
        assertTrue(handler > 0 && carries > handler && decide > carries && ridden > decide && next > ridden,
                "passengers read, the rule asked with them, RIDDEN_FALL left alone: " + carries + " " + decide + " "
                        + ridden + " " + next);
    }

    @Test
    void theRerouteLandsASummonsFallAsAMobSideHitOnTheBody() throws IOException {
        String s = flat();
        int env = s.indexOf("public void onEnvironmentalDamage(EntityDamageEvent event) {");
        int summon = s.indexOf("if (isSummon(target)) { BukkitCombatant.of(target, adapters).handle().applyDamageAs("
                + " io.github.butterflysmp.rpg.core.mob.MobHostility.Side.MOB, applied, id,"
                + " io.github.butterflysmp.rpg.core.combat.CritState.NORMAL,"
                + " io.github.butterflysmp.rpg.core.combat.DefenseRule.APPLIES, null, HitAccrual.weapon()); return; }", env);
        int others = s.indexOf("BukkitCombatant.of(target, adapters).handle() .applyDamage(applied, attributableId(event,"
                + " target)); }", env);
        assertTrue(env > 0 && summon > env && others > summon, "the summon's arm, then everyone else's: " + env + " "
                + summon + " " + others);
    }
}
