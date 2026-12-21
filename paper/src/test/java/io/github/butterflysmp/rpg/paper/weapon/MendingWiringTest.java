package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.Mending;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MENDING'S WIRING (the seat's brief of 2026-12-20, update 6, E3, E4, E7). The log line is pure and executed here. The rest
 * is read off the SOURCE with comments filtered, because {@code MendingItems.mendOnPickup} needs a live {@code Player} and
 * {@code new ItemStack} throws without a server (no MockBukkit). A SOURCE-TEXT PIN CANNOT SEE A GUARD PLACED IN FRONT OF THE
 * PINNED CALL (an early {@code return} above it, an {@code if} around it): it holds the order and the arguments of the
 * lines it names, never that they run. What runs is a boot's to read (the {@code MENDING} line under {@code /rpg mobtrace}).
 */
class MendingWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path p) throws IOException {
        return Files.readAllLines(MAIN.resolve(p), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    private static long count(List<String> c, String needle) {
        return c.stream().filter(l -> l.contains(needle)).count();
    }

    /**
     * E4: in the orb pickup's handler, the WHOLE pickup counts toward the player's level FIRST (the event's own amount,
     * before anything takes from it), then Mending takes its points, then only what is left goes to the XP bar.
     */
    @Test
    void theWholePickupCountsTowardTheLevel_thenMendingTakesItsPoints_thenTheRestReachesTheBar() throws IOException {
        List<String> c = code(Path.of("listener", "RpgListeners.java"));
        int handler = at(c, "public void onPlayerExpChange(PlayerExpChangeEvent event) {");
        int lifetime = at(c, "profiles.addLifetimeXp(event.getPlayer().getUniqueId(), event.getAmount());");
        int read = at(c, "int pickedUp = event.getAmount();");
        int mend = at(c, "MendingItems.mendOnPickup(event.getPlayer(), pickedUp,");
        int set = at(c, "if (left != pickedUp) event.setAmount(left);");
        assertTrue(handler > 0 && handler < lifetime && lifetime < read && read < mend && mend < set && set < handler + 12,
                "order: handler " + handler + ", lifetime " + lifetime + ", read " + read + ", mend " + mend + ", set " + set);
        assertEquals(1, count(c, "MendingItems.mendOnPickup("), "one caller: the orb pickup alone");
        assertEquals(1, count(c, "event.setAmount("), "the one write to the amount the bar receives");
    }

    /** E3: the order main hand, off hand, then the chest slot only when it is a glide piece of ours (the elytra). */
    @Test
    void theOrderIsMainHandOffHandThenAWornElytra() throws IOException {
        List<String> c = code(Path.of("weapon", "MendingItems.java"));
        int main = at(c, "inventory.getItemInMainHand(),");
        int off = at(c, "inventory.getItemInOffHand(),");
        int chest = at(c, "chest != null && ArmorDurability.floorsVanillaWear(chest, keys, armor) ? chest : null};");
        assertTrue(main > 0 && main < off && off < chest, "main " + main + ", off " + off + ", chest " + chest);
        int split = at(c, "Mending.Split split = Mending.split(pickedUp, targets);");
        int repair = at(c, "int after = WeaponDurability.repair(item, repair.restored());");
        int ret = at(c, "return split.left();");
        assertTrue(chest < split && split < repair && repair < ret, "split " + split + ", repair " + repair + ", return " + ret);
        assertTrue(at(c, "if (trace.getAsBoolean()) {") > repair, "the line is written under the trace switch, after the repair");
    }

    /** E7: the line, pure. */
    @Test
    void theLogLine() {
        assertEquals("MENDING player=Ben slot=main item=iron_pickaxe level=2 picked=7 reached=7 used=4 restored=10 left=3"
                        + " damage=10->0 max=596 tick=4021",
                MendingItems.line("Ben", "main", "iron_pickaxe", 2, 7, 7, Mending.repair(7, 10, 3), 10, 0, 596, 4021));
    }
}
