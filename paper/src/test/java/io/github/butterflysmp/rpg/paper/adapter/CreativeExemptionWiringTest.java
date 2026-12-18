package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.mob.CreativeExemption;
import org.bukkit.GameMode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * NOBODY IN CREATIVE TAKES DAMAGE, ITS TWO DOORS, read from the source (brief M, M1 and M6, 2026-12-17). THESE ARE
 * SOURCE-TEXT PINS, as the sides guard's ({@code CombatSidesTest}) and Soul Bond's ({@code SoulBondWiringTest}) are: the
 * doors need a live player and a server, which no unit test here has. The RULE is core's {@code CreativeExemption}
 * ({@code CreativeExemptionTest}, its whole grid); the ORDER, the THREAD and the WIRING are pinned here.
 */
class CreativeExemptionWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space (SoulBondWiringTest's flat). */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static String combatant() throws IOException {
        return flat(PAPER.resolve(Path.of("adapter", "BukkitCombatant.java")));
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

    private static final String DOOR = "if (refusedByMode(sourceId, amount, element, voidTick)) return null;";
    private static final String STATUS_DOOR = "if (refusedStatusByMode(applierId, statusId)) return;";

    /**
     * M1: the door is asked in applyNow right after the sides guard, and BEFORE the shot, the shield, the mage's gate,
     * the ultimate's reduction, Soul Bond's redirect, the bonded summon's reduction and the store. Once.
     */
    @Test
    void m1_theDoorIsAskedBeforeEverythingThatCanActForHim() throws IOException {
        String now = body(combatant(), "private DamageOutcome applyNow(");
        String[] order = {
                "if (refusedBySides(sourceId, attackerSide, \"damage\")) return null;",
                DOOR,
                "if (ctx.shots().strike(entity, String.format(",
                "if (ctx.shields().absorb(entity, amount, String.format(",
                "if (ctx.gate().refuses(entity.getUniqueId(), amount,",
                "amount = io.github.butterflysmp.rpg.core.combat.DamageReduction.cut(",
                "takenByBond(rider, attackerSide, amount, sourceId, crit, defense, element, accrual, voidTick)",
                "amount = io.github.butterflysmp.rpg.core.summon.SoulBond.reduced(in, bonded.get().enchants().bond());",
                "outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,"};
        int at = -1;
        for (String step : order) {
            int i = now.indexOf(step);
            assertTrue(i > at, "in order, after " + at + ": " + step + " at " + i);
            at = i;
        }
        assertEquals(1, count(now, "refusedByMode("), "one door in applyNow");
        assertEquals(2, count(combatant(), "refusedByMode("), "its definition and its one call");
    }

    /**
     * M1: THE MODE IS READ INSIDE THE DEFERRED TASK, on his thread, at the hit. The door reads the mode itself
     * (ExemptModes.of(entity), no mode argument a caller could compute a tick early), it runs only inside applyNow, and
     * every applyNow is reached from inside an onEntity task, or from takenByBond, which runs inside applyNow on a body.
     */
    @Test
    void m1_theModeIsReadInsideTheDeferredTask() throws IOException {
        String c = combatant();
        String door = body(c, "private boolean refusedByMode(");
        assertTrue(door.startsWith("private boolean refusedByMode(UUID sourceId, double amount, String element, boolean voidTick) {"),
                "no mode parameter: " + door);
        assertTrue(door.contains("CreativeExemption.Mode mode = ExemptModes.of(entity);"), door);
        assertTrue(door.contains("CreativeExemption.refusesHit(entity instanceof Player, mode, voidTick)"), door);

        for (String head : new String[] {
                "@Override public void applyDamage(double amount, UUID sourceId, CritState crit,",
                "@Override public void applyDamageAs(",
                "@Override public void applyDamageIf(",
                "void applyVoidTick(double amount, CritState crit, DefenseRule defense) {"}) {
            String m = body(c, head);
            int defer = m.indexOf("ctx.scheduler().onEntity(entity, () ->");
            int call = m.indexOf("applyNow(");
            assertTrue(defer > 0 && call > defer, "applyNow inside the deferred task: " + m);
        }
        // Five calls of applyNow: the four deferred ones above, and takenByBond's, on the body inside applyNow.
        assertEquals(6, count(c, "applyNow("), "the definition, four deferred calls and takenByBond's");
        assertTrue(body(c, "private boolean takenByBond(").contains("new Handle(body, ctx).applyNow("));
        // The only getGameMode read is ExemptModes': nothing in the adapter decides the mode elsewhere.
        assertEquals(0, count(c, "getGameMode("), "BukkitCombatant reads no mode itself");
    }

    /** Amendment 1: the void bit reaches the door as applyNow received it, so the void tick passes. */
    @Test
    void amendment1_theVoidTickIsToldToTheDoor() throws IOException {
        String c = combatant();
        assertTrue(body(c, "void applyVoidTick(double amount, CritState crit, DefenseRule defense) {")
                .contains("HitAccrual.weapon(), HitOrigin.SORTED, true));"), "the void tick says it is the void");
        assertTrue(body(c, "private DamageOutcome applyNow(").contains(DOOR));
    }

    /**
     * M6: applyStatus asks the status door inside its deferred task, after the sides guard and BEFORE the shot, the
     * shield and the switch that sets fire ticks, a potion or a stored status. "Himself" is his own id as the applier.
     */
    @Test
    void m6_theStatusDoorIsAskedInsideTheTaskBeforeAnythingIsApplied() throws IOException {
        String c = combatant();
        String status = body(c, "@Override public void applyStatus(String statusId, int durationTicks, int amplifier,");
        String[] order = {
                "ctx.scheduler().onEntity(entity, () -> {",
                "if (refusedBySides(applierId, null, \"status=\" + statusId)) return;",
                STATUS_DOOR,
                "if (ctx.shots().strike(entity, \"ability status=\" + statusId)) return;",
                "if (ctx.shields().suppressRider(entity, \"status=\" + statusId)) return;",
                "switch (def) {"};
        int at = -1;
        for (String step : order) {
            int i = status.indexOf(step);
            assertTrue(i > at, "in order, after " + at + ": " + step + " at " + i);
            at = i;
        }
        assertEquals(1, count(status, "refusedStatusByMode("), "one status door");
        String door = body(c, "private boolean refusedStatusByMode(");
        assertTrue(door.contains("CreativeExemption.Mode mode = ExemptModes.of(entity);"), door);
        assertTrue(door.contains("CreativeExemption.refusesStatus(entity instanceof Player, mode, entity.getUniqueId().equals(applierId))"),
                door);
    }

    /**
     * M7 (amendment 2): applyKnockback asks the knockback door inside its deferred task, after the shot and the shield,
     * and BEFORE the velocity is written. The dash's impulse is his own movement and is not asked.
     */
    @Test
    void m7_theKnockbackDoorIsAskedInsideTheTaskBeforeTheVelocity() throws IOException {
        String c = combatant();
        String kb = body(c, "@Override public void applyKnockback(Vec3 direction, double strength) {");
        String[] order = {
                "ctx.scheduler().onEntity(entity, () -> {",
                "if (ctx.shots().strike(entity, String.format(java.util.Locale.ROOT, \"ability knockback=%.3f\", strength))) {",
                "if (ctx.shields().suppressRider(entity, String.format(java.util.Locale.ROOT, \"knockback=%.3f\", strength))) return;",
                "if (refusedKnockbackByMode(strength)) return;",
                "entity.setVelocity("};
        int at = -1;
        for (String step : order) {
            int i = kb.indexOf(step);
            assertTrue(i > at, "in order, after " + at + ": " + step + " at " + i);
            at = i;
        }
        assertEquals(2, count(c, "refusedKnockbackByMode("), "its definition and its one call");
        String door = body(c, "private boolean refusedKnockbackByMode(");
        assertTrue(door.contains("CreativeExemption.Mode mode = ExemptModes.of(entity);"), door);
        assertTrue(door.contains("CreativeExemption.exempt(entity instanceof Player, mode)"), door);
        assertEquals(0, count(body(c, "@Override public void applyImpulse(Vec3 velocity) {"), "refusedKnockbackByMode("),
                "the dash is his own movement");
    }

    /** The one read of the mode, from Bukkit's enum to ours, every value named. */
    @Test
    void exemptModesMapsEveryBukkitMode() {
        assertEquals(CreativeExemption.Mode.SURVIVAL, ExemptModes.of(GameMode.SURVIVAL));
        assertEquals(CreativeExemption.Mode.ADVENTURE, ExemptModes.of(GameMode.ADVENTURE));
        assertEquals(CreativeExemption.Mode.CREATIVE, ExemptModes.of(GameMode.CREATIVE));
        assertEquals(CreativeExemption.Mode.SPECTATOR, ExemptModes.of(GameMode.SPECTATOR));
        assertEquals(4, GameMode.values().length, "four Bukkit modes, four arms");
    }

    /** The paper module reads a player's mode for this rule in ExemptModes only. */
    @Test
    void theRuleIsAskedOnlyAtTheTwoDoors() throws IOException {
        StringBuilder all = new StringBuilder();
        try (Stream<Path> files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) all.append(flat(p)).append('\n');
        }
        assertEquals(1, count(all.toString(), "CreativeExemption.refusesHit("), "the damage door");
        assertEquals(1, count(all.toString(), "CreativeExemption.refusesStatus("), "the status door");
    }
}
