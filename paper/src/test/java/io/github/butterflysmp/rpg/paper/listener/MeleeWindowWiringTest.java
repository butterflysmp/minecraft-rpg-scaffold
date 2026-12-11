package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE MELEE WINDOW'S READERS FOLLOW THE PAIR (the seat's W2 to W5, 2026-12-11), read from {@code RpgListeners}' source.
 * Nothing offline raises an {@code EntityDamageByEntityEvent} or a knockback event through a server, and the two-player
 * case cannot be staged on one account, so what each handler passes to {@code MeleeHits} is held here as text, comments
 * removed so a comment naming a call never stands in for the call. The window's own rules are {@code MeleeHitsTest}'s.
 */
class MeleeWindowWiringTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code() throws IOException {
        String src = Files.readString(PAPER.resolve("listener/RpgListeners.java")).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    /** One handler's body: from its signature to the next {@code @EventHandler}. */
    private static String handler(String code, String signature) {
        int start = code.indexOf(signature);
        assertTrue(start > 0, "the handler " + signature);
        int end = code.indexOf("@EventHandler", start);
        return code.substring(start, end > 0 ? end : code.length());
    }

    /** W2: the primary hit claims HIS pair, and W4: a true claim then shows, before the damage is landed. */
    @Test
    void thePrimaryHitClaimsTheAttackersPairThenFlashesThenLands() throws IOException {
        String body = handler(code(), "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event)");
        int claim = body.indexOf("if (!meleeHits.claimWindow(attacker.getUniqueId(), victim.getUniqueId())) return;");
        int flash = body.indexOf("MeleeFlash.showInsideVanillaWindow(victim);");
        int land = body.indexOf("WeaponFire.landVanillaMelee(");
        assertTrue(claim > 0 && flash > claim && land > flash, "claim, flash, land: " + claim + " " + flash + " " + land);
        assertEquals(1, count(body, "meleeHits.claimWindow("), "one claim per hit: a claim is a mutation");
        assertTrue(body.indexOf("meleeHits.consume(attacker.getUniqueId(), victim.getUniqueId())") < claim,
                "the refused click still consumes its token first");
    }

    /** W2: the sweep reads the sweeper's own stash and claims HIS pair on the swept mob; W4 shows it the same way. */
    @Test
    void theSweepClaimsTheSweepersPairOnTheSweptMobThenFlashes() throws IOException {
        String body = handler(code(), "public void onPlayerSweepAttack(EntityDamageByEntityEvent event)");
        int stash = body.indexOf("meleeHits.primaryHitThisTick(attacker.getUniqueId())");
        int claim = body.indexOf("if (!meleeHits.claimWindow(attacker.getUniqueId(), swept.getUniqueId())) {");
        int flash = body.indexOf("MeleeFlash.showInsideVanillaWindow(swept);");
        int damage = body.indexOf(".applyDamage(");
        assertTrue(stash > 0 && claim > stash && flash > claim && damage > flash,
                "stash, claim, flash, damage: " + stash + " " + claim + " " + flash + " " + damage);
        assertEquals(1, count(body, "meleeHits.claimWindow("), "one claim per swept mob");
    }

    /** W3: the push reads the player the ByEntity event names (getHitBy), and asks the pair verdict for him. */
    @Test
    void theKnockbackReadsTheNamedPlayerAndAsksThePairVerdict() throws IOException {
        String body = handler(code(), "public void onCombatKnockback(EntityKnockbackEvent event)");
        assertTrue(body.contains("event instanceof com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent byEntity"),
                "the ByEntity subclass M1 found");
        assertTrue(body.contains("byEntity.getHitBy() instanceof Player hitter"), "the player it names, by getHitBy");
        assertTrue(body.contains("if (meleeHits.pushStands(named, event.getEntity().getUniqueId())) return;"),
                "the pair verdict, empty when no player is named");
        assertEquals(0, count(body, "landedThisTick("), "no reading around the verdict");
    }

    /** W5: a victim's removal drops all his pairs; an attacker's quit drops his. */
    @Test
    void theRemovalAndTheQuitBothForget() throws IOException {
        String code = code();
        assertTrue(handler(code, "public void onEntityRemove(EntityRemoveFromWorldEvent event)")
                .contains("meleeHits.forget(mob.getUniqueId());"), "the victim's forget");
        assertTrue(handler(code, "public void onQuit(PlayerQuitEvent event)")
                .contains("meleeHits.forgetAttacker(playerId);"), "the attacker's forget");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
