package io.github.butterflysmp.rpg.paper.listener;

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
 * THE SPEAR'S WIRING (the seat's brief of 2026-12-14, K4 and T1), held by a SCAN because no test here can raise an
 * {@code EntityDamageByEntityEvent}: {@code RpgListeners.onPlayerMeleeAttack} needs a server, and {@code SpearHits}' reads
 * need an {@code ItemStack} and a {@code Player}. The decision is executed in core ({@code SpearChargeTest}); this holds
 * the joints, which stay UNREAD until a boot.
 *
 * <p>What it holds, in order inside {@code onPlayerMeleeAttack}, past the claim and the punch: a charge is told from a jab
 * by {@code SpearHits.kind} alone; a charge stamps Strength and RETURNS before the one landing (K3 is STOPPED, so it deals
 * nothing of ours); a jab lands through the one {@code landVanillaMelee} and, landed, stamps Strength when the main hand
 * stabs. The rider still never reads vanilla's amount ({@code FightDragonSourceTest}'s rule, which K3's STOP keeps).
 */
class SpearWiringSignatureTest {

    private static final Path LISTENERS = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "listener", "RpgListeners.java");

    private static int first(List<String> lines, String contains, int from) {
        for (int i = from; i < lines.size(); i++) if (lines.get(i).contains(contains)) return i;
        throw new AssertionError("not found after line " + from + ": " + contains);
    }

    private static long count(List<String> lines, String contains) {
        return lines.stream().filter(l -> l.contains(contains)).count();
    }

    @Test
    void aChargeIsToldByVanillasTestStampsAndReturnsBeforeTheOneLanding() throws IOException {
        List<String> l = Files.readAllLines(LISTENERS, StandardCharsets.UTF_8);
        int method = first(l, "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event) {", 0);
        int claim = first(l, "if (!meleeHits.claimWindow(attacker.getUniqueId(), victim.getUniqueId())) return;", method);
        int punch = first(l, "if (punch.isPresent()) {", claim);
        int stabs = first(l, "boolean stabs = io.github.butterflysmp.rpg.paper.weapon.SpearHits.stabs(attacker.getInventory().getItemInMainHand());", punch);
        int kind = first(l, "if (io.github.butterflysmp.rpg.paper.weapon.SpearHits.kind(attacker) == io.github.butterflysmp.rpg.core.combat.SpearCharge.Kind.CHARGE) {", stabs);
        int land = first(l, "WeaponFire.landVanillaMelee(", kind);
        int hitStamp = first(l, "if (stabs && stamps != null) stamps.onSwing(attacker);", land);
        assertEquals("if (stabs && stamps != null) stamps.onSwing(attacker);", l.get(kind + 1).trim(), "a charge stamps");
        assertEquals("return;", l.get(kind + 2).trim(), "then returns: K3 is STOPPED, so it deals nothing of ours");
        assertEquals("}", l.get(kind + 3).trim());
        assertTrue(claim > method && punch > claim && stabs > punch && kind > stabs && land > kind && hitStamp > land,
                "claim " + claim + " punch " + punch + " stabs " + stabs + " kind " + kind + " land " + land + " stamp " + hitStamp);
        assertTrue(l.get(hitStamp - 1).contains("meleeHits.recordPrimaryHit(attacker.getUniqueId(), hit.amount(), hit.element());"),
                "the jab's stamp is inside the LANDED branch");
        assertEquals(1, count(l, "SpearHits.kind("), "one place tells a charge from a jab");
        assertEquals(2, count(l, "stamps.onSwing(attacker)"), "a charge's stamp and a landed jab's stamp, nothing else");
        assertFalse(l.subList(method, land).stream().anyMatch(x -> x.contains("event.getDamage()")),
                "vanilla's amount is never read: FightDragonSourceTest's rule stands");
    }
}
