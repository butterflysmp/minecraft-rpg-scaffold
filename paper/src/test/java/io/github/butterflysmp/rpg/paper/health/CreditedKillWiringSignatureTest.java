package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A CREDITED KILL DIES BY ITS PLAYER (the seat's Looting brief of 2026-12-20, amendments 1 and 2; Ben: "Both, as the normal
 * game (Recommended)"), read off {@code MobDeathSystem}'s source with comments removed, where no unit row can reach (the
 * death needs a running server). The death's place inside the credit and FireKill is {@code FireKillWiringSignatureTest}'s.
 */
class CreditedKillWiringSignatureTest {

    private static final Path FILE = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "health", "MobDeathSystem.java");

    private static String code() throws IOException {
        return Files.readString(FILE, StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    /** M2: the source is PLAYER_ATTACK with the player as causing AND direct entity (Paper refuses causing alone). */
    @Test
    void theSourceNamesThePlayerTwice() throws IOException {
        String c = code();
        assertEquals(1, count(c, "DamageSource.builder(DamageType.PLAYER_ATTACK).withCausingEntity(killer).withDirectEntity(killer).build()"));
        assertEquals(1, count(c, "mob.kill(byPlayer(killer))"));
        assertEquals(1, count(c, "if (killer != null) mob.setKiller(killer);"),
                "setKiller still runs first: killed_by_player and the XP drop read last-hurt-by-player");
    }

    /**
     * N3: MobDeathSystem awards NEITHER kill statistic. READ in the 26.3 server jar: vanilla awards MOB_KILLS through
     * last-hurt-by-player ({@code LivingEntity.die} -> {@code ServerPlayer.awardKillScore}), which setKiller has always
     * set, and KILL_ENTITY through the source's player ({@code Player.killedEntity}), which kill(source) now names. A hand
     * award beside them counts each kill twice.
     */
    @Test
    void neitherKillStatisticIsAwardedByHand() throws IOException {
        String c = code();
        assertEquals(0, count(c, "incrementStatistic"));
        assertEquals(0, count(c, "Statistic."));
        assertEquals(0, count(c, "import org.bukkit.Statistic;"));
        assertTrue(count(c, "mob.kill(") == 1, "CONTROL: the needle reads this file");
    }

    /** L7: one line per player-credited kill whose main hand carries vanilla's Looting, naming player, mob and level. */
    @Test
    void theLootingLine() throws IOException {
        assertEquals("LOOTING kill player=Steve mob=zombie level=2", MobDeathSystem.lootingLine("Steve", "zombie", 2));
        String c = code();
        assertEquals(1, count(c, "int looting = killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.LOOTING);"));
        assertEquals(1, count(c, "if (looting > 0) log.info(lootingLine(killer.getName(), mob.getType().getKey().getKey(), looting));"));
        int guard = c.indexOf("if (killer != null) {\n            ");
        int read = c.indexOf("int looting = ");
        assertTrue(guard >= 0 && guard < read && c.indexOf("credit.during(") > read,
                "read for a credited kill only, before the death");
        assertFalse(c.contains("scheduler"), "the constructor takes the logger; the statistics' hop went with them");
    }
}
