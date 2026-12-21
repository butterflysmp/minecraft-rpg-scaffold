package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.paper.listener.RpgListeners;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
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
 * BEN, 2026-12-19: <i>"Left click the summon with its summon weapon to despawn it. Nothing more."</i> The rule is
 * {@code SummonDismissTest}'s (core); this reads its joints from the source:
 * <ul>
 *   <li>the dismiss is asked at the attack ({@code PrePlayerAttackEntityEvent}) at LOWEST, and a dismissing attack is
 *       CANCELLED there, so the melee swing record ({@code onPrePlayerAttack}, NORMAL and ignoreCancelled) never runs for
 *       it and {@code Player.attack} returns before any damage (READ, javap, 26.3);</li>
 *   <li>the rule is asked with his MAIN hand's weapon id only, and the removal is {@code SummonRemoval.DISMISS} through
 *       {@code SummonRemovals.remove}; the dismiss charges nothing (no cooldown, mana, fire or wear call in its body);</li>
 *   <li>the same click's punch fires no {@code left_click}: the swing asks {@code takeDismissedSwing} after the Strength
 *       stamp and before the reload and the weapon's fire;</li>
 *   <li>the swing mark is set only after a dismiss stood, and dropped at his quit.</li>
 * </ul>
 * UNGUARDABLE, NOT UNGUARDED, here: that a real client's attack packet and its punch reach these two handlers in that
 * order on a running server (READ from the client and server jars; owed as a gate row by hand, since the selftest's
 * {@code attack} step drives no punch).
 */
class SummonDismissWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's CODE, flattened: comment lines dropped, a trailing {@code //} cut, whitespace runs to one space. */
    private static String flat(String relative) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(relative), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    /** One method's body, from its signature to the next method's {@code public }/{@code private } or the file's end. */
    private static String body(String s, String signature) {
        int at = s.indexOf(signature);
        assertTrue(at >= 0, "CONTROL: found " + signature);
        assertEquals(-1, s.indexOf(signature, at + 1), "CONTROL: one " + signature);
        int end = s.length();
        for (String next : new String[] {" public ", " private ", " static ", " @EventHandler"}) {
            int n = s.indexOf(next, at + signature.length());
            if (n > 0 && n < end) end = n;
        }
        return s.substring(at, end);
    }

    private static EventHandler handler(String name) throws NoSuchMethodException {
        EventHandler h = RpgListeners.class.getMethod(name, PrePlayerAttackEntityEvent.class).getAnnotation(EventHandler.class);
        assertTrue(h != null, "CONTROL: " + name + " is an @EventHandler");
        return h;
    }

    @Test
    void theDismissIsAskedAtTheAttack_atLowest_andCancelsIt() throws Exception {
        EventHandler dismiss = handler("onSummonDismiss");
        assertEquals(EventPriority.LOWEST, dismiss.priority());
        assertTrue(dismiss.ignoreCancelled(), "a refused attack dismisses nothing");
        String b = body(flat("listener/RpgListeners.java"), "public void onSummonDismiss(PrePlayerAttackEntityEvent event) {");
        assertEquals("public void onSummonDismiss(PrePlayerAttackEntityEvent event) {"
                + " if (summons.dismiss(event.getPlayer(), event.getAttacked())) event.setCancelled(true); }", b.trim());
    }

    /** The melee swing record runs AFTER the dismiss and never for a cancelled attack, so a dismiss stamps no swing. */
    @Test
    void theSwingRecordComesLaterAndSkipsACancelledAttack() throws Exception {
        EventHandler record = handler("onPrePlayerAttack");
        assertEquals(EventPriority.NORMAL, record.priority());
        assertTrue(record.ignoreCancelled());
        assertTrue(body(flat("listener/RpgListeners.java"), "public void onPrePlayerAttack(PrePlayerAttackEntityEvent event) {")
                .contains("meleeHits.record("), "CONTROL: the handler that records the swing");
    }

    @Test
    void theRuleReadsTheMainHand_andTheRemovalIsADismiss_andNothingIsCharged() throws IOException {
        String b = body(flat("summon/SummonService.java"), "public boolean dismiss(Player clicker, Entity attacked) {");
        // SUMMON COPIES (2026-12-20, C4): and the MAIN hand's hidden id beside its weapon id.
        int rule = b.indexOf("SummonDismiss.dismisses(store().of(body), clicker.getUniqueId(),"
                + " io.github.butterflysmp.rpg.paper.weapon.WeaponItems.heldWeaponId(clicker, ctx.keys()),"
                + " SummonItemIds.read(clicker.getInventory().getItemInMainHand(), ctx.keys()))");
        int remove = b.indexOf("if (!SummonRemovals.remove(ctx, body, SummonRemoval.DISMISS)) return false;");
        int mark = b.indexOf("dismissedAt.put(clicker.getUniqueId(), (long) Bukkit.getCurrentTick());");
        assertTrue(rule > 0 && remove > rule && mark > remove, "the rule, then the removal, then the mark: " + rule + " "
                + remove + " " + mark);
        assertEquals(1, b.split("SummonRemoval\\.", -1).length - 1, "one removal cause, the dismiss");
        for (String hand : new String[] {"OffHand", "OFF_HAND", "getEquipment"}) {
            assertFalse(b.contains(hand), "main hand only: " + hand);
        }
        for (String charge : new String[] {"charge", "fire(", "cooldown", "Cooldown", "resources", "Durability", "wear"}) {
            assertFalse(b.contains(charge), "nothing charged: " + charge);
        }
    }

    @Test
    void theSameClicksSwingFiresNoLeftClick() throws IOException {
        String l = flat("listener/WeaponLeftClickListener.java");
        String b = body(l, "private void onSwing(Player player) {");
        int stamp = b.indexOf("if (stamps != null) stamps.onSwing(player);");
        int swallow = b.indexOf("if (summons != null && summons.takeDismissedSwing(player)) return;");
        int reload = b.indexOf("if (Quivers.tryReloadHeldWeapon(");
        int fire = b.indexOf("WeaponFire.attempt(");
        assertTrue(stamp > 0 && swallow > stamp && reload > swallow && fire > reload,
                "the stamp, the dismissed swing, the reload, the fire: " + stamp + " " + swallow + " " + reload + " " + fire);
        assertEquals(1, l.split("takeDismissedSwing", -1).length - 1, "asked once");
    }

    @Test
    void theSwingMarkIsTakenInItsWindow_andDroppedAtQuit() throws IOException {
        String s = flat("summon/SummonService.java");
        assertTrue(body(s, "public boolean takeDismissedSwing(Player player) {").contains(
                "Long at = dismissedAt.remove(player.getUniqueId()); return at != null &&"
                        + " io.github.butterflysmp.rpg.core.summon.SummonDismiss.swallowsSwing(at, Bukkit.getCurrentTick());"),
                "taken, and only in its window");
        assertTrue(s.contains("private final java.util.Map<UUID, Long> dismissedAt = new java.util.concurrent.ConcurrentHashMap<>();"),
                "an instance map, not a static");
        String r = flat("listener/RpgListeners.java");
        assertEquals(1, r.split("summons\\.forgetDismissed\\(event\\.getPlayer\\(\\)\\.getUniqueId\\(\\)\\);", -1).length - 1,
                "dropped at his quit");
        assertTrue(body(r, "public void onQuit(PlayerQuitEvent event) {").contains("summons.forgetDismissed("),
                "in onQuit");
    }
}
