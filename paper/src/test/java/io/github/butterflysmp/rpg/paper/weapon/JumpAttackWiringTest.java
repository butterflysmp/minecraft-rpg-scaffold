package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE JUMP ATTACK'S WIRING (the seat's JA2, JA3, JA4 and JA6, 2026-12-08), read from the source, as the repo's other
 * wiring tests are: there is no Bukkit server in a unit test. The decision itself is held by core's JumpAttackTest.
 *
 * <p>Mutations, each run and reverted: {@code event.isCritical()} replaced by {@code false} in RpgListeners reds
 * {@link #theVerdictIsVanillasOwnPassedFromTheDamageEvent}; the {@code trigger = Optional.of(cast.trigger())} line removed
 * reds {@link #aCastReplacesThePayloadBeforeTheSnapshotAndTheLanding}.
 */
class JumpAttackWiringTest {

    private static String read(String relative) throws IOException {
        return Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper").resolve(relative),
                StandardCharsets.UTF_8);
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    /** JA2: the melee rider hands landVanillaMelee the damage event's own isCritical(), once, and nothing else. */
    @Test
    void theVerdictIsVanillasOwnPassedFromTheDamageEvent() throws IOException {
        String l = read("listener/RpgListeners.java");
        assertEquals(1, count(l, "WeaponFire.landVanillaMelee("), "one melee landing site");
        assertEquals(1, count(l, "WeaponFire.landVanillaMelee(attacker, victim, swing.get().charge(), event.isCritical(),"
                + " strength,"));
    }

    /**
     * JA3: the outcome is decided BEFORE the snapshot (where OUR crit is rolled, JA4: unchanged, on either payload) and
     * before the one landing, which lands {@code trigger.get()}, so a cast replaces the payload and never adds a hit.
     */
    @Test
    void aCastReplacesThePayloadBeforeTheSnapshotAndTheLanding() throws IOException {
        String f = read("weapon/WeaponFire.java");
        int method = f.indexOf("boolean critical, StrengthStamps strength");
        int decide = f.indexOf("JumpAttack.decide(critical,", method);
        int replace = f.indexOf("trigger = Optional.of(cast.trigger());", method);
        int snapshot = f.indexOf("BukkitCombatant.snapshot(attacker,", method);
        int land = f.indexOf(".landBasicMelee(trigger.get(), caster, target, chargeScale);", method);
        assertTrue(method > 0 && decide > method && replace > decide && snapshot > replace && land > snapshot,
                "method=" + method + " decide=" + decide + " replace=" + replace + " snapshot=" + snapshot + " land=" + land);
        assertEquals(1, count(f, ".landBasicMelee("), "ONE landing: a cast is never a second hit");
        assertEquals(1, count(f, "public static Optional<Landed> landVanillaMelee("), "one entry, no path around the verdict");
    }

    /** JA6: the cast and refused lines are written always; the stamp line alone is under the trace switch (str/a). */
    @Test
    void theCastAndRefusedLinesAreNotUnderTheTraceSwitch() throws IOException {
        String f = read("weapon/WeaponFire.java");
        int method = f.indexOf("boolean critical, StrengthStamps strength");
        int snapshot = f.indexOf("BukkitCombatant.snapshot(attacker,", method);
        String block = f.substring(method, snapshot);
        assertTrue(block.contains("adapters.log().info(JumpAttack.castLine("), block);
        assertTrue(block.contains("adapters.log().info(JumpAttack.refusedLine("), block);
        assertEquals(0, count(block, "mobTrace()"), "no trace gate around either line");
        String s = read("weapon/StrengthStamps.java");
        assertTrue(s.indexOf("adapters.mobTrace().getAsBoolean()") < s.indexOf("MeleeStrength.stampLine("));
    }

    /** JA3: short of Strength he is told nothing. The landing block sends him no message. */
    @Test
    void aRefusalSendsHimNothing() throws IOException {
        String f = read("weapon/WeaponFire.java");
        int method = f.indexOf("boolean critical, StrengthStamps strength");
        int snapshot = f.indexOf("BukkitCombatant.snapshot(attacker,", method);
        String block = f.substring(method, snapshot);
        assertEquals(0, count(block, "sendMessage") + count(block, "sendActionBar"), block);
    }

    /** JA3: the spend is the pool's one atomic tryConsume, on Strength. */
    @Test
    void theSpendIsTheAtomicTryConsume() throws IOException {
        String s = read("weapon/StrengthStamps.java");
        assertTrue(s.contains("return pool.tryConsume(id, MeleeStrength.RESOURCE, amount);"));
    }
}
