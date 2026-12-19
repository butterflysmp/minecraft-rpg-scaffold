package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SPEAR'S WIRING (the seat's brief of 2026-12-14, K4 and T1; RESTATED the same day for C1 to C8, when the charge was
 * priced), held by a SCAN because no test here can raise an {@code EntityDamageByEntityEvent}:
 * {@code RpgListeners.onPlayerMeleeAttack} needs a server, and {@code SpearHits}' reads need an {@code ItemStack} and a
 * {@code Player}. The decision is executed in core ({@code SpearChargeTest}); this holds the joints, which stay UNREAD
 * until a boot. The amount's one read is held by {@code FightDragonSourceTest}.
 *
 * <p>What it holds, in order inside {@code onPlayerMeleeAttack}: the kind is told by {@code SpearHits.kind} alone, BEFORE
 * the token, and the one read sits between it and the token; then, past the claim and the punch, a charge stamps
 * Strength (C8), is priced by {@code SpearHits.price} from the authored rule, lands through {@code landSpearCharge} with
 * that factor and RETURNS before the jab's landing; a jab lands through the one {@code landVanillaMelee} and, landed,
 * stamps Strength when the main hand stabs. And {@code landSpearCharge} is the jab's own landing with the factor in place
 * of the bar's scale: nothing in the shared landing treats a spear differently, so OUR CRIT applies (the seat's RULING 1).
 */
class SpearWiringSignatureTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static int first(List<String> lines, String contains, int from) {
        for (int i = from; i < lines.size(); i++) if (lines.get(i).contains(contains)) return i;
        throw new AssertionError("not found after line " + from + ": " + contains);
    }

    private static long count(List<String> lines, String contains) {
        return lines.stream().filter(l -> l.contains(contains)).count();
    }

    @Test
    void aChargeIsToldByVanillasTestStampsAndReturnsBeforeTheOneLanding() throws IOException {
        List<String> l = Files.readAllLines(PAPER.resolve("listener/RpgListeners.java"), StandardCharsets.UTF_8);
        int method = first(l, "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event) {", 0);
        int kindRead = first(l, "io.github.butterflysmp.rpg.paper.weapon.SpearHits.kind(attacker);", method);
        int read = first(l, "double chargeAmount = io.github.butterflysmp.rpg.paper.weapon.SpearHits.chargeAmount(event, spearKind, multiPart);", kindRead);
        int token = first(l, "event.setDamage(TOKEN_DAMAGE);", read);
        int claim = first(l, "if (!meleeHits.claimWindow(attacker.getUniqueId(), victim.getUniqueId())) return;", token);
        int punch = first(l, "if (punch.isPresent()) {", claim);
        int stabs = first(l, "boolean stabs = io.github.butterflysmp.rpg.paper.weapon.SpearHits.stabs(attacker.getInventory().getItemInMainHand());", punch);
        int kind = first(l, "if (spearKind == io.github.butterflysmp.rpg.core.combat.SpearCharge.Kind.CHARGE) {", stabs);
        int price = first(l, "var priced = spearCharge.flatMap(rule -> io.github.butterflysmp.rpg.paper.weapon.SpearHits.price(", kind);
        int charge = first(l, "WeaponFire.landSpearCharge(attacker, victim, priced.get().factor(), strength, weapons, adapters, cooldowns,", price);
        int chargeReturn = first(l, "return;", charge);
        int land = first(l, "WeaponFire.landVanillaMelee(", chargeReturn);
        int hitStamp = first(l, "if (stabs && stamps != null) stamps.onSwing(attacker);", land);
        assertEquals("if (stabs && stamps != null) stamps.onSwing(attacker);", l.get(kind + 1).trim(), "a charge stamps, first (C8)");
        assertEquals("if (priced.isEmpty()) return;", l.get(price + 2).trim(), "no rule or no kinetic weapon: nothing of ours");
        assertTrue(l.get(charge + 1).contains("() -> hitWear.open(attacker.getUniqueId()))"), "H1: a charge charged by ours opens its hit window");
        assertTrue(l.get(charge + 2).contains("meleeHits.recordPrimaryHit(attacker.getUniqueId(), hit.amount(), hit.element())"),
                "a landed charge is stashed as a jab is");
        assertTrue(l.subList(charge, chargeReturn).stream().anyMatch(x -> x.contains("SpearCharge.chargeLine(")),
                "its trace line names it a charge (C5)");
        assertTrue(method < kindRead && kindRead < read && read < token && token < claim && claim < punch && punch < stabs
                        && stabs < kind && kind < price && price < charge && charge < chargeReturn && chargeReturn < land
                        && land < hitStamp,
                "read " + read + " token " + token + " claim " + claim + " punch " + punch + " kind " + kind + " charge "
                        + charge + " land " + land + " stamp " + hitStamp);
        assertTrue(l.get(hitStamp - 1).contains("meleeHits.recordPrimaryHit(attacker.getUniqueId(), hit.amount(), hit.element());"),
                "the jab's stamp is inside the LANDED branch");
        assertEquals(1, count(l, "SpearHits.kind("), "one place tells a charge from a jab");
        assertEquals(2, count(l, "stamps.onSwing(attacker)"), "a charge's stamp and a landed jab's stamp, nothing else");
        assertEquals(1, count(l, "WeaponFire.landSpearCharge("), "one charge landing");
        assertTrue(l.get(price + 1).contains("attacker, multiPart, chargeAmount, rule));"),
                "the price reads the SAME multi-part verdict the read was gated by");
        // C1 and C2: the multi-part verdict is the server's own type for the body a part hands its hit to.
        List<String> s = Files.readAllLines(PAPER.resolve("weapon/SpearHits.java"), StandardCharsets.UTF_8);
        int multi = first(s, "public static boolean multiPart(Entity victim) {", 0);
        assertEquals("return victim instanceof ComplexLivingEntity;", s.get(multi + 1).trim());
        assertEquals("boolean multiPart = io.github.butterflysmp.rpg.paper.weapon.SpearHits.multiPart(victim);",
                l.get(kindRead + 1).trim(), "asked of the event's victim, beside the kind");
    }

    /**
     * C4 and the seat's RULING 1: a charge lands through the jab's OWN seam, so our crit applies exactly as to a sword's
     * swing. {@code landSpearCharge} is one call of the shared {@code land} with the factor; {@code landVanillaMelee} is one
     * call of it with the bar's scale; and the shared landing names no spear and builds its snapshot (where the crit is
     * rolled) exactly as it always has.
     */
    @Test
    void aChargeLandsThroughTheJabsOwnSeamWithOurCrit() throws IOException {
        List<String> f = Files.readAllLines(PAPER.resolve("weapon/WeaponFire.java"), StandardCharsets.UTF_8);
        int spear = first(f, "public static Optional<Landed> landSpearCharge(", 0);
        int shared = first(f, "private static Optional<Landed> land(", spear);
        assertEquals("return land(attacker, victim, factor, true, false, strength, weapons, adapters, cooldowns, oursCharged);",
                f.get(first(f, "return land(attacker, victim, factor,", spear)).trim(), "the factor, a full bar, no vanilla crit");
        int end = first(f, "return Optional.ofNullable(landed[0]);", shared);
        List<String> body = f.subList(shared, end);
        assertTrue(body.stream().noneMatch(x -> x.contains("Spear") || x.contains("stabs(") || x.contains("PIERCING")
                        || x.contains("KINETIC")),
                "the shared landing never treats a spear differently");
        assertEquals(1, body.stream().filter(x -> x.contains(
                        "CombatantSnapshot caster = BukkitCombatant.snapshot(attacker, adapters.stats(), adapters.keys(), critBonus);")).count(),
                "the one snapshot, where our crit is rolled");
        assertEquals(1, body.stream().filter(x -> x.contains("double critBonus = drum == null ? 0.0 : drum.bonus();")).count(),
                "and its crit bonus is the drum's alone");
        assertEquals(1, body.stream().filter(x -> x.contains(".landBasicMelee(trigger.get(), caster, target, chargeScale);")).count());
    }
}
