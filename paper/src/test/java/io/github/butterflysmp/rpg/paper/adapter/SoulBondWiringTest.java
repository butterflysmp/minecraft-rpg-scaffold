package io.github.butterflysmp.rpg.paper.adapter;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SOUL BOND'S SEAM, read from the source (S3, S5, S6, S7; the seat's brief of 2026-12-08). The seam needs a live player, a
 * ridden summon and a server, which no unit test here has: the RULES are core's {@code SoulBond} (SoulBondTest), the ORDER and
 * the WIRING are pinned here, and the behaviour is read by GATE-summon-enchants' SE3 to SE5.
 */
class SoulBondWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space. */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static String body(String code, String head) {
        int at = code.indexOf(head);
        assertTrue(at >= 0, "not found: " + head);
        int depth = 0;
        for (int i = code.indexOf('{', at); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(at, i + 1);
        }
        throw new AssertionError("unbalanced: " + head);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    /** S5 and S3: the sides guard, then the redirect, then the bond's reduction, then the store, in that order, once each. */
    @Test
    void s5_theRedirectIsAfterTheSidesGuardAndBeforeTheStore_andS3IsBetweenItAndTheStore() throws IOException {
        String now = body(flat(Path.of("adapter", "BukkitCombatant.java")), "private DamageOutcome applyNow(");
        int guard = now.indexOf("if (refusedBySides(sourceId, attackerSide, \"damage\")) return null;");
        int redirect = now.indexOf("if (entity instanceof Player rider && takenByBond(rider, attackerSide, amount, sourceId, crit,"
                + " defense, element, accrual, voidTick)) { return null; }");
        int reduce = now.indexOf("amount = io.github.butterflysmp.rpg.core.summon.SoulBond.reduced(in, bonded.get().enchants().bond());");
        int store = now.indexOf("outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,");
        assertTrue(guard > 0 && redirect > guard && reduce > redirect && store > reduce,
                "guard, redirect, reduction, store: " + guard + " " + redirect + " " + reduce + " " + store);
        assertEquals(1, count(now, "takenByBond("), "one redirect");
        assertEquals(1, count(now, "SoulBond.reduced("), "one reduction (S3: once)");
        assertEquals(1, count(now, "SummonTrace.bondReduced("), "S8: the reduction is readable on every hit it reduces");
        assertTrue(now.endsWith("return outcome; }"), "applyNow returns the store's outcome, which takenByBond reads");
    }

    /** S4 and S5: what takenByBond asks, and how it applies the hit to the body. */
    @Test
    void s5_theRedirectAsksTheStoreTheVehicleAndTheRule_thenAppliesAMobSideHitToTheBody() throws IOException {
        String t = body(flat(Path.of("adapter", "BukkitCombatant.java")), "private boolean takenByBond(");
        String[] order = {
                "ctx.summons().riding(him);",
                "if (!(rider.getVehicle() instanceof LivingEntity body) || !body.getUniqueId().equals(bodyId)) return false;",
                "boolean seatedOnOwn = summon.isPresent() && summon.get().owner().equals(him);",
                "SoulBond.classify( voidTick, CombatSides.attackerOf(attackerSide, () -> CombatSides.ofSource(sourceId, ctx.keys())),"
                        + " him.equals(sourceId), sourceId == null);",
                "if (!io.github.butterflysmp.rpg.core.summon.SoulBond.takenBySummon(seatedOnOwn, bond, source, amount)) return false;",
                "UUID credit = source == io.github.butterflysmp.rpg.core.summon.SoulBond.Source.WORLD_OR_SELF ? bodyId : sourceId;",
                "new Handle(body, ctx).applyNow(io.github.butterflysmp.rpg.core.mob.MobHostility.Side.MOB, amount, credit, crit,"
                        + " defense, element, accrual, HitOrigin.SORTED, false);",   // 2026-12-15 (A3): the redirect's hit on the body is SORTED
                "SummonTrace.rideBond(him, bodyId, amount, took == null ? 0.0 : took.dealt(), source, Bukkit.getCurrentTick())",
                "return true;"};
        int at = 0;
        for (String step : order) {
            int i = t.indexOf(step, at);
            assertTrue(i >= at, "in order, after " + at + ": " + step + "\n" + t);
            at = i;
        }
    }

    /** S7: the void tick is the one call that tells the seam it is the void; every other applyNow says it is not. */
    @Test
    void s7_onlyTheVoidTickIsToldItIsTheVoid() throws IOException {
        String combatant = flat(Path.of("adapter", "BukkitCombatant.java"));
        Matcher m = Pattern.compile("applyNow\\(([^;]*?)\\);").matcher(combatant);
        int voidCalls = 0;
        int calls = 0;
        while (m.find()) {
            String args = m.group(1).replaceAll("\\)$", "");   // a call ending in "...weapon(), true))" leaves one ")"
            if (args.startsWith("io.github.butterflysmp.rpg.core.mob.MobHostility.Side attackerSide")) continue;   // the signature
            calls++;
            if (args.endsWith(", true")) voidCalls++;
            else assertTrue(args.endsWith(", false"), "an applyNow that is not the void: " + args);
        }
        assertEquals(5, calls, "applyDamage, applyDamageAs, applyDamageIf, the redirect, the void tick");
        assertEquals(1, voidCalls);
        assertTrue(body(combatant, "void applyVoidTick(double amount, CritState crit, DefenseRule defense)")
                .contains("HitAccrual.weapon(), HitOrigin.SORTED, true)"), "the void entry passes true");   // 2026-12-15 (A3): after its SORTED origin
        String listeners = flat(Path.of("listener", "RpgListeners.java"));
        String tick = body(listeners, "private void onPlayerVoidTick(EntityDamageEvent event, Player player)");
        assertEquals(1, count(tick, "BukkitCombatant.applyVoidTick(player, adapters, hit.amount(),"));
        assertEquals(0, count(tick, ".applyDamage("), "the void tick no longer takes the plain damage port");
        assertEquals(1, count(listeners, "BukkitCombatant.applyVoidTick("), "and nothing else calls the void entry");
    }

    /** S2's wiring: every roll in main asks the ride quantity, and the plugin binds it over the loaded content. */
    @Test
    void s2_everyRollAsksTheRideQuantity_andThePluginBindsIt() throws IOException {
        String items = flat(Path.of("weapon", "EnchantRollItems.java"));
        assertEquals(7, count(items, "has(definition, adapters.rideable()::rides, "),   // 2026-12-11 (U1): + the durability argument, which EnchantRollDurabilityWiringTest pins; RESTATED 2026-12-20 (update 6): + freshRoll (5 -> 6); RESTATED 2026-12-20 (unbreakable gear): + poolForColumn (6 -> 7)
                "rollOnAcquire, freshRoll, normalPoolFor, uniquePoolFor, weaponPoolFor, rollStats, poolForColumn");
        assertEquals(0, count(items, "has(definition),"), "no roll in main uses the one-argument form");
        String plugin = flat(Path.of("RpgPlugin.java"));
        assertEquals(1, count(plugin, "adapters.rideable().bind(weaponId -> weapons.find(weaponId)"
                + " .map(w -> io.github.butterflysmp.rpg.paper.summon.RideableWeapons.rides(w, id -> summonDefs.find(id)))"
                + " .orElse(false));"));
    }
}
