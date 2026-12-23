package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VOIDREN SET'S KEPT SUMMON, WIRED (the seat's brief V4 and V5, 2026-12-19). The decisions are {@code SetSummonTest}'s
 * (core); this reads the joints from the source:
 * <ul>
 *   <li>the driver is called from the reconcile pass with the sets that pass already read, after the strike;</li>
 *   <li>it spawns through the summon service's ONE spawn path (one {@code World.spawn} in the service), which is
 *       package-private, and removes with {@code UNEQUIP} through {@code SummonRemovals.remove};</li>
 *   <li>no charge, cooldown, mana, cast or notice is reachable from it;</li>
 *   <li>he is able only alive and not a spectator;</li>
 *   <li>the cannot-be-hurt rule is asked at the vanilla damage handler, at the one custom-damage door (and the status,
 *       knockback and pull doors), and as a named rule of the one target guard.</li>
 * </ul>
 * UNGUARDABLE, NOT UNGUARDED, here: that the body appears within a pass of the fourth piece going on, and goes within a
 * pass of one coming off, on a running server (the loop's period and the store are boot-witnessed; a gate row is owed).
 */
class ArmorSummonDriverWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's CODE, flattened: comment lines dropped, a trailing {@code //} cut, whitespace runs to one space. */
    private static String flat(String relative) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(relative), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    @Test
    void theDriverIsCalledFromTheReconcilePass_withTheSetsItAlreadyRead() throws IOException {
        String health = flat("health/PlayerHealthSystem.java");
        int read = health.indexOf("activeSets = ArmorSetItems.active(player, keys, armor);");
        int strike = health.indexOf("if (armorStrikes != null) armorStrikes.pass(player, activeSets);");
        int kept = health.indexOf("if (armorSummons != null) armorSummons.pass(player, activeSets);");
        assertTrue(read > 0, "control: the one read of the four slots");
        assertTrue(strike > read, "control: the strike after the read");
        assertTrue(kept > strike, "the kept summon is asked after the strike, with the same reading");
        assertEquals(1, count(health, "armorSummons.pass("), "asked once a pass");
        assertEquals(1, count(health, "ArmorSetItems.active("), "the slots are read once a pass");
        String plugin = flat("RpgPlugin.java");
        assertTrue(plugin.contains("this.healthSystem.bindArmorSummons(new io.github.butterflysmp.rpg.paper.summon"
                + ".ArmorSummonDriver(adapters, summons, () -> summonDefs, armor));"), "bound, with the service");
        assertTrue(plugin.indexOf("bindArmorSummons(") > plugin.indexOf("this.summons = new io.github.butterflysmp.rpg"
                + ".paper.summon.SummonService("), "bound after the service exists");
    }

    @Test
    void itSpawnsThroughTheOneSpawnPath_andRemovesWithUnequip() throws IOException {
        String driver = flat("summon/ArmorSummonDriver.java");
        assertEquals(1, count(driver, "summons.spawn(player, key, def.get(), score, terms.element(), "
                + "SummonEnchants.AtCast.NONE, terms.canBeHurt());"), "one spawn, through the service, no enchant");
        assertEquals(1, count(driver, "SummonRemovals.remove(ctx, body.get(), SummonRemoval.UNEQUIP);"));
        assertEquals(2, count(driver, "SummonRemoval."), "no other cause is named: UNEQUIP, and BACKSTOP for a record a throw left bodiless (amendment 1, A2; was 1)");
        assertEquals(1, count(driver, "SummonRemovals.remove(ctx, id, SummonRemoval.BACKSTOP);"), "the bodiless record, at the catch");
        assertFalse(driver.contains("getWorld().spawn"), "no spawn of its own");
        assertTrue(driver.contains("boolean able = !player.isDead() && player.getGameMode() != GameMode.SPECTATOR;"));

        String service = flat("summon/SummonService.java");
        assertEquals(1, count(service, ".getWorld().spawn("), "ONE World.spawn: the one spawn path");
        assertTrue(service.contains(" void spawn(Player owner, String weaponId, SummonDefinition def, int score, String element, "
                + "io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast enchants, boolean canBeHurt) {"),
                "the one path, opened package-private");
        assertFalse(service.contains("public void spawn("), "never public");
        assertFalse(service.contains("private void spawn("), "control: no second, private copy");
        // SUMMON COPIES (2026-12-20): a weapon's cast now passes its item's id and the body its cap ruled replaced, through
        // the longer form the set's form delegates to (with "" and nothing to evict); the World.spawn is still ONE.
        assertTrue(service.contains("spawn(player, weapon.id(), itemId, decision.replaces(), def.get(), score,"
                + " weapon.element(), enchants, true);"), "a weapon's cast: hurtable, as before");
        assertTrue(service.contains("spawn(owner, weaponId, \"\", Optional.empty(), def, score, element, enchants, canBeHurt);"),
                "the set's form: no item, nothing evicted");
        assertTrue(service.contains("SummonStore.Summon.cast(owner.getUniqueId(), weaponId, mob.getUniqueId(), def, score, "
                + "element, enchants, canBeHurt).withItem(itemId);"), "the flag reaches the record");
    }

    @Test
    void noChargeCooldownManaCastOrNoticeIsReachableFromTheDriver() throws IOException {
        String driver = flat("summon/ArmorSummonDriver.java").toLowerCase(java.util.Locale.ROOT);
        for (String banned : List.of("charge", "cooldown", "mana", "castresult", "sendmessage", "actionbar", "notice",
                "notices()", "summoncap", "scheduler", "async")) {
            assertFalse(driver.contains(banned), banned);
        }
        assertTrue(driver.contains("summons.spawn("), "control: the needle reads the driver's code");
    }

    @Test
    void theCannotBeHurtRuleIsAskedAtEveryDoor() throws IOException {
        String listeners = flat("listener/RpgListeners.java");
        assertTrue(listeners.contains("carriesPlayer, adapters.stats().tracks(body.getUniqueId()), "
                + "!io.github.butterflysmp.rpg.core.summon.SetSummon.refusesHurt(adapters.summons().of(body.getUniqueId())))) {"),
                "the vanilla damage handler (LOWEST) asks the five-argument rule");
        String combatant = flat("adapter/BukkitCombatant.java");
        assertEquals(1, count(combatant, "if (unhurtable()) return null;"), "the one custom-damage door");
        assertEquals(3, count(combatant, "if (unhurtable()) return;"), "the status, knockback and pull doors");
        int sides = combatant.indexOf("if (refusedBySides(sourceId, attackerSide, \"damage\")) return null;");
        int door = combatant.indexOf("if (unhurtable()) return null;");
        int store = combatant.indexOf("outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,");
        assertTrue(sides > 0 && door > sides && store > door, "after the sides guard, before the store");
        assertTrue(flat("RpgPlugin.java").contains("TargetGuard.all(blinkTomes, oneOfUs, "
                // RESTATED 2026-12-21 (Levitate, update 7 piece o): a fourth rule, decoys, follows it; was "...summons()))".
                + "io.github.butterflysmp.rpg.paper.adapter.TargetGuard.unhurtableSummons(adapters.summons()), decoys)"),
                "the third named rule of the one target guard");
    }

    // ---- amendment 1, A1 (the seat, 2026-12-19): a mob's blast, pounce and drag ----

    /** Every file under paper/src/main whose code holds {@code needle}, by relative path, sorted. */
    private static List<String> filesHolding(String needle) throws IOException {
        try (var walk = Files.walk(PAPER)) {
            return walk.filter(p -> p.toString().endsWith(".java")).filter(p -> {
                try {
                    return flat(PAPER.relativize(p).toString()).contains(needle);
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).map(p -> PAPER.relativize(p).toString().replace('\\', '/')).sorted().toList();
        }
    }

    /**
     * THE DOORS, COUNTED. A mob's area act builds its victims in one of two shapes: a {@code MobBlast.Bystander} list
     * (the blast, the pounce's landing) or an {@code ImplosionDrags.start} predicate (the drag). Every file building one
     * is listed here, so a fourth door added later turns this red until it is guarded or ruled out. Each mob door asks
     * the one predicate, {@code adapters.unhurtable}, BEFORE the body can become a bystander; the ability drag
     * ({@code PaperCombatWorld}) goes through {@code DragVictims.dragged}, which never names a summon.
     */
    @Test
    void everyMobAreaActAsksTheOnePredicateWhereItBuildsItsVictims() throws IOException {
        assertEquals(List.of("health/MobBlaster.java", "health/MobPouncer.java"), filesHolding("new MobBlast.Bystander("),
                "the files that build a bystander list");
        assertEquals(List.of("adapter/PaperCombatWorld.java", "health/MobBlaster.java"), filesHolding("ImplosionDrags.start("),
                "the files that start a drag");

        String blaster = flat("health/MobBlaster.java");
        assertEquals(2, count(blaster, "adapters.unhurtable("), "the blast's bystanders and its drag");
        int loop = blaster.indexOf("for (Entity e : world.getNearbyEntities(at, r, r, r)) {");
        int guard = blaster.indexOf("if (adapters.unhurtable(e)) continue;");
        int bystander = blaster.indexOf("bystanders.add(new MobBlast.Bystander(");
        assertTrue(loop > 0 && guard > loop && bystander > guard, "the blast: in the loop, before the bystander");
        int drag = blaster.indexOf("ImplosionDrags.start(adapters, world, vec(at), shape, l -> !l.getUniqueId().equals(phageId)"
                + " && !adapters.unhurtable(l) && MobHostility.hostileTo(");
        assertTrue(drag > 0, "the drag's predicate asks it");

        String pouncer = flat("health/MobPouncer.java");
        assertEquals(1, count(pouncer, "adapters.unhurtable("), "the landing's bystanders");
        int land = pouncer.indexOf("private void land(Pair p, Vec3 feet, String how) {");
        int pGuard = pouncer.indexOf("if (adapters.unhurtable(l)) continue;");
        int pBystander = pouncer.indexOf("bystanders.add(new MobBlast.Bystander(", land);
        assertTrue(land > 0 && pGuard > land && pBystander > pGuard, "the landing: in the loop, before the bystander");

        assertTrue(flat("adapter/PaperCombatWorld.java").contains("io.github.butterflysmp.rpg.core.ability.effect.DragVictims.dragged("),
                "the ability drag decides by DragVictims (never a summon)");
        assertTrue(flat("adapter/AdapterContext.java").contains("return e != null && "
                + "io.github.butterflysmp.rpg.core.summon.SetSummon.refusesHurt(summons.of(e.getUniqueId()));"),
                "the one predicate is the record's flag (SetSummonTest.theUnhurtableRule pins it by value)");
    }

    /**
     * A WEAPON'S SUMMON IS STILL STRUCK: the sides table is unchanged (MOB -> SUMMON is yes, exempt or not), and a
     * SUMMON bystander in reach is a VICTIM of the blast. Only the predicate above removes a body, and it reads false for
     * a weapon's summon.
     */
    @Test
    void aWeaponsSummonIsStillAVictim() {
        assertTrue(io.github.butterflysmp.rpg.core.mob.MobHostility.hostileTo(
                io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON, false));
        assertTrue(io.github.butterflysmp.rpg.core.mob.MobHostility.hostileTo(
                io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON, true));
        java.util.UUID wolf = java.util.UUID.randomUUID();
        var reach = io.github.butterflysmp.rpg.core.mob.MobBlast.reach(java.util.UUID.randomUUID(), "w",
                new io.github.butterflysmp.rpg.core.Vec3(0, 64, 0), 6.0, List.of(new io.github.butterflysmp.rpg.core.mob.MobBlast.Bystander(
                        wolf, io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON, false, "w",
                        new io.github.butterflysmp.rpg.core.Vec3(2, 64, 0))));
        assertEquals(List.of(wolf), reach.victims().stream().map(h -> h.who().id()).toList(), "the wolf is a victim");
    }

    // ---- amendment 1, A2: a failure in the set's pass does not end his health loop ----

    @Test
    void theSetsPassCatchesItsOwnFailure_atThePass_andTheCastPathIsUntouched() throws IOException {
        String driver = flat("summon/ArmorSummonDriver.java");
        int pass = driver.indexOf("public void pass(Player player, List<ArmorSetDecision.ActiveSet> active) {");
        int keep = driver.indexOf("private void keep(Player player, SummonStore store, boolean able, String setId, ArmorSummon terms) {");
        int guarded = driver.indexOf("private void guarded(Player player, String setId, Runnable work) {");
        assertTrue(pass > 0 && keep > pass && guarded > keep, "pass, keep, guarded");
        String passBody = driver.substring(pass, keep);
        assertEquals(1, count(passBody, "guarded(player, setId, () -> {"), "the removal runs guarded");
        assertEquals(1, count(passBody, "guarded(player, e.getKey(), () -> keep(player, store, able, e.getKey(), e.getValue()));"),
                "the spawn's work runs guarded");
        assertEquals(0, count(passBody, "summons.spawn("), "no spawn outside keep");
        assertEquals(1, count(passBody, "SummonRemovals.remove("), "one removal in pass, inside its guarded block");
        assertEquals(1, count(driver.substring(keep, guarded), "summons.spawn("), "keep holds the one spawn");
        assertEquals(1, count(driver, "keep(player, store, able,"), "keep is called only from the guarded block");
        String guard = driver.substring(guarded);
        assertTrue(guard.startsWith("private void guarded(Player player, String setId, Runnable work) { try { work.run(); } catch (RuntimeException failure) {"),
                "the catch, at the pass: the work runs only inside it");
        assertTrue(guard.contains("if (failed.add(player.getUniqueId() + \" \" + setId)) { ctx.warnOnce("),
                "once per player and set, through the warn-once door");
        assertTrue(guard.contains("failure.getClass().getName() + \": \" + failure.getMessage()"), "its class and message");
        assertTrue(guard.contains("if (e == null || !e.isValid()) SummonRemovals.remove(ctx, id, SummonRemoval.BACKSTOP);"),
                "a record left without a body is removed now");
        assertFalse(guard.contains("throw"), "nothing is rethrown");
        assertEquals(1, count(driver, "catch ("), "one catch in the driver");

        assertEquals(0, count(flat("summon/SummonService.java"), "catch ("), "the cast path catches nothing, as before");
        String health = flat("health/PlayerHealthSystem.java");
        assertTrue(health.indexOf("if (armorSummons != null) armorSummons.pass(player, activeSets);")
                > health.indexOf("if (armorStrikes != null) armorStrikes.pass(player, activeSets);"), "not moved");
    }
}
