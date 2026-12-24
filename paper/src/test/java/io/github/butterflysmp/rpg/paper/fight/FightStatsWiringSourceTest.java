package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE DRAGON FIGHT'S STATS, WIRED (update 8, 2026-12-23). A SOURCE SCAN: the wiring sits behind a real server, so this can
 * pin only what the source says and in what ORDER, comments stripped, as {@code FightRewardWiringSourceTest} does. What
 * the tally counts and what the lines say are EXECUTED in core ({@code FightStatsTest}, {@code FightStatLinesTest}).
 */
class FightStatsWiringSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n").replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int to = code.length();
        for (String next : new String[] {"@Override", "\n    public ", "\n    private ", "\n    void ", "\n    static ",
                "\n    String ", "\n    boolean "}) {
            int i = code.indexOf(next, from + signature.length());
            if (i >= 0 && i < to) to = i;
        }
        return code.substring(from, to);
    }

    private static int count(String hay, String needle) {
        int n = 0;
        for (int i = hay.indexOf(needle); i >= 0; i = hay.indexOf(needle, i + 1)) n++;
        return n;
    }

    private static String instance() throws IOException { return code("fight/FightInstance.java"); }

    /** Each needle found once in {@code in}, each after the one before it. */
    private static void inOrder(String in, String... needles) {
        int last = -1;
        for (String n : needles) {
            assertEquals(1, count(in, n), "once: " + n + " in: " + in);
            int at = in.indexOf(n);
            assertTrue(at > last, "in this order: " + String.join(" | ", needles) + " in: " + in);
            last = at;
        }
    }

    /** S2: this fight's dragon, its Mage, its waves' bodies, and nothing else; every change of theirs reaches the tally. */
    @Test
    void theEnemiesAreTheDragonTheMageAndTheWavesBodies() throws IOException {
        String i = instance();
        String e = body(i, "private boolean enemy(UUID id)");
        // AMENDMENT 1, A1.3 (the seat, 2026-12-23): the WHOLE body, so a fourth alternative cannot be added unseen.
        assertEquals("private boolean enemy(UUID id) { return dragon != null && id.equals(dragon.getUniqueId())"
                + " || mage != null && id.equals(mage.getUniqueId()) || waves != null && waves.owns(id); }",
                e.replaceAll("\\s+", " ").trim());
        assertTrue(body(code("fight/FightWaves.java"), "boolean owns(UUID body)")
                .contains("return roster.entry(body).isPresent();"));
        String h = body(i, "public void onHealthChange(");
        inOrder(h, "if (!finished) noteStats(change);", "HealthChange.Kind.DAMAGE) return;", "FIGHTHIT t=%d target=%s");
        String n = body(i, "private void noteStats(");
        inOrder(n, "if (stats.closed() || !enemy(change.target())) return;", "stats.health(change.target(), change.newCurrent());",
                "stats.hit(change.target(),");
        assertTrue(n.contains("change.amount(), change.newCurrent(), change.max(), change.reachedZero()"), n);
    }

    /** S2: a summon's hit is its owner's, by the summon store's own owner, the lookup Allegiance is bound to. */
    @Test
    void aSummonsHitIsItsOwners() throws IOException {
        String n = body(instance(), "private void noteStats(");
        assertTrue(n.contains("adapters.summons().of(change.dealer())")
                && n.contains("SummonStore.Summon::owner).orElse(change.dealer())"), n);
        assertTrue(n.contains("stats.knows(by)") && n.contains("org.bukkit.Bukkit.getPlayer(by)"), n);
    }

    /** S3: a death is noted before the win is told, before a play ending finishes, and before the waves forget the body. */
    @Test
    void aKillIsCountedBeforeAnythingThatEndsTheFightOrForgetsTheBody() throws IOException {
        String d = body(instance(), "public void onDeath(EntityDeathEvent event)");
        inOrder(d, "if (enemy(dead.getUniqueId())) noteKill(dead);", "onDragonDeath(event);", "fixture.mageDie();",
                "finish(\"play-mage-died\");", "waves.onDeath(event, fixture.fightTick());", "fixture.kill(");
        String k = body(instance(), "private void noteKill(LivingEntity dead)");
        assertTrue(k.contains("Player k = dead.getKiller();") && k.contains("k.getWorld() == world && site.takesPart(k)"),
                "the fallback is the ring's rule: " + k);
    }

    /** S1, S4 and S5: each where its own log line is written, after the refusals. */
    @Test
    void enteringGoingDownAndRevivingAreNotedWhereTheyHappen() throws IOException {
        String f = code("fight/FightFixtures.java");
        inOrder(body(f, "private String join(Player p, ArenaFight a,"), "if (!profiles.setFightReturn(",
                "FIGHTWORLD entered player=%s", "a.fight().noteEntered(p);");
        inOrder(body(f, "public boolean onPlayerDeath(PlayerDeathEvent event)"),
                "if (!a.site().markDown(p.getUniqueId())) return true;", "FIGHT down player=%s", "a.fight().noteDown(p);");
        inOrder(body(f, "private boolean revive(ArenaFight a,"), "return false;", "FIGHT revived player=%s",
                "a.fight().noteRevived(by);", "return true;");
        for (String call : new String[] {"noteEntered(", "noteDown(", "noteRevived("}) {
            assertEquals(1, count(f, call), "one caller: " + call);
        }
        assertEquals(1, count(instance(), "noteRevived("), "the declaration only: a practice revive is not counted");
    }

    /** S7: told at exactly two endings, the win after the rewards are paid or have thrown, and the all-down failure. */
    @Test
    void theMessageIsToldAtTheWinAfterTheRewardsAndAtTheAllDownFailure() throws IOException {
        String i = instance();
        inOrder(body(i, "private void onDragonDeath(EntityDeathEvent event)"), "port.tell(\"The Ender Dragon is dead. You win.\");",
                "payRewards();", "\"FIGHT rewards failed t=\"", "endStats(\"win\", true);",
                "adapters.scheduler().onRegionLater(centre,");
        int told = i.indexOf("port.tell(\"Everyone is down. The fight has failed; you go home in \"");
        int stats = i.indexOf("endStats(\"all-down-FAILED\", true);");
        int due = i.indexOf("DownRoster.Check.RETURN_DUE");
        assertTrue(told > 0 && stats > told && due > stats, "told, then the stats, in the FAILED branch");
        assertEquals(1, count(i, "endStats(\"all-down-FAILED\", true);"), "the failure, once");
        assertEquals(4, count(i, "endStats("), "the declaration, the win, the failure, and finish: no other ending");
        assertTrue(body(i, "private void finish(String why)").contains("endStats(why, false);"), "every other ending is untold");
    }

    /**
     * S7 and A1.1: the ending is core's ({@code FightStatsEndTest} EXECUTES it, a throw included); here, only that the fight
     * hands it port.tell for the message, and the log and the warning for the rest.
     */
    @Test
    void theEndingIsCoresAndTheMessageGoesThroughPortTell() throws IOException {
        String e = body(instance(), "private void endStats(String why, boolean tell)");
        inOrder(e, "FightStatsEnd.end(stats, fixture.fightTick(), why, tell ? this::tellStats : null,",
                "adapters.log().info(line)", "adapters.log().warning(line)");
        String t = body(instance(), "private int tellStats(List<String> message)");
        inOrder(t, "port.downWatchers()", "port.participants()", "for (String line : message) port.tell(line);",
                "return reached.size();");
    }

    /** S8: every ending writes the log, in finish, before the fight is dropped by its holder. */
    @Test
    void everyEndingWritesTheLogBeforeTheFightIsDropped() throws IOException {
        inOrder(body(instance(), "private void finish(String why)"), "finished = true;", "endStats(why, false);",
                "removeDragon(why);", "onFinished.accept(this);");
    }

    /** S9: the dev command writes the log for the running fight and neither closes the tally nor tells anyone. */
    @Test
    void theDevCommandOnlyWritesTheLog() throws IOException {
        assertTrue(code("fight/FightCommand.java").contains(
                ".then(Commands.literal(\"stats\").executes(ctx -> reply(ctx, devServer, p -> fixtures.stats())))"));
        assertTrue(body(code("fight/FightFixtures.java"), "public String stats()")
                .contains("return running() ? current.statsNow() : \"No fight fixture is running.\";"));
        String n = body(instance(), "public String statsNow()");
        assertTrue(n.contains("FightStatLines.log(stats.rows(), t, \"command\", 0, stats.ticks(t))")
                && !n.contains("close(") && !n.contains("endStats(") && !n.contains("port.tell("), n);
    }
}
