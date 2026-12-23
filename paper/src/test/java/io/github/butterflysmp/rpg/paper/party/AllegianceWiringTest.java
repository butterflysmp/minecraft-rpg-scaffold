package io.github.butterflysmp.rpg.paper.party;

import io.github.butterflysmp.rpg.core.party.Allegiance;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A3, A6, A7 (the seat, 2026-12-02): the vanilla ally guard's rule; the one summon candidate builder and its two widened
 * facts; and that souls, XP, One of Us, ability-hit anger and the summon cap never reach the party code. The paper halves
 * need a server, so they are pinned by source scans anchored on whole statements.
 */
class AllegianceWiringTest {

    private static final UUID BEN = new UUID(0, 1), ANN = new UUID(0, 2), CY = new UUID(0, 3);
    private static final Allegiance BEN_AND_ANN = (a, b) -> a.equals(b) || (a.equals(BEN) && b.equals(ANN))
            || (a.equals(ANN) && b.equals(BEN));

    // ---- A3

    /** 2026-12-21, Friends piece 2: the guard also takes the friend port; NOBODY here, so these rows read the party alone. */
    private static final io.github.butterflysmp.rpg.core.friend.Friendship NO_FRIENDS =
            io.github.butterflysmp.rpg.core.friend.Friendship.NOBODY;

    @Test
    void theAllyGuardRefusesTwoDifferentAlliedPlayersOnly() {
        assertTrue(AllyGuard.refuses(BEN, true, ANN, true, BEN_AND_ANN, NO_FRIENDS), "an ally's vanilla hit");
        assertFalse(AllyGuard.refuses(BEN, true, CY, true, BEN_AND_ANN, NO_FRIENDS), "a stranger's: as today (2. A)");
        assertFalse(AllyGuard.refuses(BEN, true, BEN, true, BEN_AND_ANN, NO_FRIENDS), "his own firework or potion: as today (CC'S CALL)");
        assertFalse(AllyGuard.refuses(BEN, false, ANN, true, BEN_AND_ANN, NO_FRIENDS), "a non-player cause is not this guard's");
        assertFalse(AllyGuard.refuses(null, false, ANN, true, BEN_AND_ANN, NO_FRIENDS), "no causing entity (lava, TNT): unseen");
        assertFalse(AllyGuard.refuses(BEN, true, ANN, false, (a, b) -> true, NO_FRIENDS), "a non-player victim");
    }

    @Test
    void theAllyGuardsTraceLine() {
        assertEquals("ALLY refused attacker=Ben victim=Ann cause=ENTITY_ATTACK tick=77",
                AllyGuard.traceLine("Ben", "Ann", "ENTITY_ATTACK", 77));
    }

    private static List<String> src(String... path) throws IOException {
        return Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper")
                .resolve(Path.of("", path)), StandardCharsets.UTF_8);
    }

    private static boolean has(List<String> lines, String exact) {
        return lines.stream().map(String::trim).anyMatch(l -> l.equals(exact));
    }

    @Test
    void theGuardRunsAtLowestBeforeEveryRiderOnTheCausingEntity() throws IOException {
        List<String> l = src("listener", "RpgListeners.java");
        int at = -1;
        for (int i = 0; i < l.size(); i++) if (l.get(i).contains("public void onAlliedVanillaHit(EntityDamageByEntityEvent")) at = i;
        assertTrue(at > 0, "the handler exists (the scan is not blind)");
        assertEquals("@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)", l.get(at - 1).trim());
        assertTrue(has(l, "Entity causing = event.getDamageSource().getCausingEntity();"));
        // 2026-12-21, Friends piece 2: the guard's call also passes the friend port (FriendSpareWiringTest pins it too).
        assertTrue(has(l, "causing instanceof Player, victim.getUniqueId(), true, adapters.allegiance(), adapters.friendship())) {"));
    }

    // ---- A6

    @Test
    void bothGuardingSummonsUseTheOneBuilderAndItsTwoWidenedFacts() throws IOException {
        for (String goal : List.of("SummonGoal.java", "SummonVanguardGoal.java")) {
            List<String> g = src("summon", goal);
            assertTrue(g.stream().map(String::trim).anyMatch(s -> s.startsWith("return SummonCandidates.guard(ctx, feeds, body, owner, ")),
                    goal + " builds its candidates in the one place");
            assertFalse(g.stream().anyMatch(s -> s.contains("feeds.damagedAt(")), goal + " reads no fact of its own");
        }
        List<String> b = src("summon", "SummonCandidates.java");
        // RESTATED 2026-12-22 (the Beehive amendment 1, A7): the builder is SummonCandidates.around, which guard calls over HIS
        // surroundings with no guarded body and no extra reason; the three facts are the same, read where they now are.
        assertTrue(has(b, "feeds.damagedAnyAt(defended, l.getUniqueId()), targets || alsoReason.test(l)));"), "damaged ANY of the defended");
        assertTrue(has(b, "boolean targets = target != null && (defended.contains(target.getUniqueId())"),
                "targets ANY of the defended");
        assertTrue(has(b, "return around(ctx, feeds, body, owner, null, owner.getNearbyEntities(range, range, range), directed, held, l -> false);"),
                "every radius still measured from the OWNER");
        assertTrue(has(b, "if (ctx.allegiance().allied(owner.getUniqueId(), p.getUniqueId())) out.add(p.getUniqueId());"),
                "the defended are read through the one port");
        assertTrue(has(b, "for (Player p : body.getWorld().getPlayers()) {"), "members IN THE SUMMON'S WORLD");
    }

    @Test
    void theSentryIsUntouched() throws IOException {
        List<String> s = src("summon", "SummonSentryGoal.java");
        assertFalse(s.stream().anyMatch(l -> l.contains("allegiance") || l.contains("SummonCandidates")));
    }

    // ---- A7

    /**
     * UNCHANGED, PROVEN: souls go to the killer alone (Ben: "No for souls"), XP as today (NOT STATED: not shared), One of
     * Us, ability-hit anger, and the cap of summons per player. None of their classes names the party book or the port, so
     * no party state can reach them. A control: the scan finds the port in a class that DOES read it.
     */
    @Test
    void soulsXpOneOfUsAngerAndTheCapNeverReachThePartyCode() throws IOException {
        Path core = Path.of("..", "core", "src", "main", "java", "io", "github", "butterflysmp", "rpg", "core");
        List<Path> files = List.of(
                core.resolve(Path.of("souls", "SoulGain.java")), core.resolve(Path.of("souls", "SoulKillRule.java")),
                core.resolve(Path.of("souls", "Souls.java")), core.resolve(Path.of("souls", "SoulsTransition.java")),
                core.resolve(Path.of("xp", "XpCurve.java")), core.resolve(Path.of("summon", "SummonCap.java")),
                core.resolve(Path.of("summon", "MaxSummons.java")),
                Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "souls", "SoulKills.java"),
                Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "souls", "SoulsService.java"),
                Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "adapter", "SoulSink.java"),
                Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "accessory", "OneOfUsGuard.java"),
                Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "adapter", "AbilityAnger.java"));
        for (Path f : files) {
            String text = Files.readString(f, StandardCharsets.UTF_8);
            assertFalse(text.contains("core.party") || text.contains("allegiance()") || text.contains("PartyBook"),
                    f.getFileName() + " reaches the party code");
        }
        String control = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "summon", "SummonCandidates.java"), StandardCharsets.UTF_8);
        assertTrue(control.contains("allegiance()"), "CONTROL: the scan sees the port where it is read");
    }
}
