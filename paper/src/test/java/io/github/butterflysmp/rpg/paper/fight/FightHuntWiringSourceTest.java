package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UPDATE 7, THE WIRING THAT NEEDS A SERVER, PINNED ON THE SOURCE (the seat's brief W1 to W6 and its rulings R1 and R2,
 * 2026-12-21), in the house style of {@code FightWavesWiringSourceTest}: lines, not behaviour. Comments are stripped and
 * whitespace collapsed first, so a javadoc cannot satisfy a needle and a re-wrap cannot break one. The rules themselves
 * are core's ({@code WaveHuntTest}, {@code SpawnStageTest}, {@code PounceHuntTest}); these pin that the paper side calls
 * them where it must.
 */
class FightHuntWiringSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(Path file) throws IOException {
        String src = Files.readString(file).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        src = src.replaceAll("(?m)^\\s*//[^\\n]*", "").replaceAll(" // [^\\n]*", "");
        return src.replaceAll("\\s+", " ");
    }

    private static String code(String file) throws IOException {
        return code(PAPER.resolve(file));
    }

    /** The method {@code signature} names (exactly once), from it to the brace that closes its body. */
    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        assertEquals(-1, code.indexOf(signature, from + 1), "exactly once: " + signature);
        int depth = 0;
        for (int k = code.indexOf('{', from); k < code.length(); k++) {
            char c = code.charAt(k);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return code.substring(from, k + 1);
        }
        throw new AssertionError("unclosed: " + signature);
    }

    private static int count(String code, String needle) {
        int n = 0;
        for (int i = code.indexOf(needle); i >= 0; i = code.indexOf(needle, i + 1)) n++;
        return n;
    }

    private static String waves() throws IOException { return code("fight/FightWaves.java"); }

    private static String pouncer() throws IOException { return code("health/MobPouncer.java"); }

    // --- W5: the spawn stage ------------------------------------------------------------------------------------------

    /** {@code stage_at_spawn} reaches the seam's stage argument: no wave spawn is made with a null stage any more. */
    @Test
    void theSpawnStageReachesTheSpawnCall() throws IOException {
        String w = waves();
        String spawn = body(w, "private void spawn(WaveDirector.SpawnOrder o, long t, List<double[]> players)");
        assertEquals(1, count(spawn, "MobSpawner.spawn(at, o.mobId(), mobs, keys(), content.gearScore(),"
                + " stageAtSpawn(o.mobId()), this::mark);"), spawn);
        assertEquals(1, count(w, "MobSpawner.spawn("), "the one spawn call");
        String stage = body(w, "Integer stageAtSpawn(String mobId)");
        assertTrue(stage.contains("content.stageAtSpawn().stageFor(def == null || def.stages() == null ? null"
                + " : def.stages().count())"), stage);
    }

    // --- W1, W3: the hunt runs, on its beat ---------------------------------------------------------------------------

    @Test
    void theHuntRunsEachLoopTickAfterTheChannelAndBeforeTheSweep() throws IOException {
        String tick = body(waves(), "void tick(long t, List<RingFixture.Participant> participants, Ring ring)");
        int channel = tick.indexOf("channel(t, participants, ring);");
        int hunt = tick.indexOf("hunt(t, participants);");
        int sweep = tick.indexOf("if (t % SWEEP_PERIOD_TICKS == 0) sweep(t);");
        assertTrue(channel >= 0 && hunt > channel && sweep > hunt, tick);
        String h = body(waves(), "private void hunt(long t, List<RingFixture.Participant> participants)");
        assertTrue(h.contains("boolean beat = WaveHunt.beat(t, content.huntRecheckTicks());"), h);
        assertTrue(h.contains("if (!beat && fresh.isEmpty()) return;"), h);
        assertTrue(h.contains("if (!WaveHunt.hunts(e, fodderMob)) continue;"), h);
        assertTrue(h.contains("if (!WaveHunt.wants(e, fodderMob, has)) continue;"), h);
        assertTrue(h.contains("WaveHunt.choose(at.getX(), at.getY(), at.getZ(), participants, living)"), h);
        assertTrue(h.contains("if (WaveHunt.logs(targeted, alive, WaveHunt.eligibleCount(participants, living))) {"
                + " log(WaveLines.hunt(t, alive, targeted, noneEligible)); }"), h);
    }

    /** R1: a body riding our mount NEVER takes a vanilla target; its choice goes to the pouncer. */
    @Test
    void aPairedRiderIsHandedToThePouncerAndNeverGivenAVanillaTarget() throws IOException {
        String h = body(waves(), "private void hunt(long t, List<RingFixture.Participant> participants)");
        assertTrue(h.contains("boolean has = riding ? pouncer.choseSomeone(mob) : hasLivingTarget(mob);"), h);
        int riding = h.indexOf("if (riding) { if (adapters.targetGuard().refuses(mob, p)) continue;"
                + " if (pouncer.hunt(mob, p)) targeted++; } else if (MobTargets.set(mob, p, adapters.targetGuard())");
        assertTrue(riding >= 0, h);
        assertEquals(1, count(h, "MobTargets.set("), "the seam once, on the non-riding arm");
        assertTrue(h.contains("if (riding) pouncer.hunt(mob, null);"), "nobody eligible clears a pair's hunt: " + h);
    }

    /** R4: a living target is a valid one, and if a player, alive and in survival or adventure. */
    @Test
    void aLivingTargetIsValidAndAPlayerMustBeInPlay() throws IOException {
        String h = body(waves(), "static boolean hasLivingTarget(Mob mob)");
        assertTrue(h.contains("if (t == null || !t.isValid()) return false;"), h);
        assertTrue(h.contains("if (!(t instanceof Player p)) return true;"), h);
        assertTrue(h.contains("return !p.isDead() && (p.getGameMode() == org.bukkit.GameMode.SURVIVAL"
                + " || p.getGameMode() == org.bukkit.GameMode.ADVENTURE);"), h);
    }

    // --- R2: the held follow range ------------------------------------------------------------------------------------

    /** Raised only for a group body and its mount at spawn, and a split child at adopt: never the fodder. */
    @Test
    void theFollowRangeIsHeldOnlyForGroupBodies() throws IOException {
        String w = waves();
        assertEquals(4, count(w, "hold("), "the definition and three calls");
        String spawn = body(w, "private void spawn(WaveDirector.SpawnOrder o, long t, List<double[]> players)");
        int guard = spawn.indexOf("if (!o.mobId().equals(content.settings().fodderMobId())) {");
        assertTrue(guard >= 0 && spawn.indexOf("hold(body);") > guard
                && spawn.indexOf("s.mount().ifPresent(m -> hold(m.entity()));") > guard, spawn);
        String adopt = body(w, "Adoption adopt(LivingEntity parent, LivingEntity child, long t)");
        int g2 = adopt.indexOf("if (mob == null || !mob.equals(content.settings().fodderMobId())) {");
        assertTrue(g2 >= 0 && adopt.indexOf("hold(child);") > g2, adopt);
        String hold = body(w, "private void hold(LivingEntity e)");
        assertTrue(hold.contains("range.setBaseValue(content.followRangeBlocks());"), hold);
        assertTrue(hold.contains("range.getBaseValue() < content.followRangeBlocks()"), "only ever raised: " + hold);
    }

    // --- R1: the pouncer ----------------------------------------------------------------------------------------------

    /** Only STAND, after the cycle's own tick, and the cycle is told nothing of the hunt. */
    @Test
    void thePouncerReplacesOnlyAStandAfterTheCyclesOwnTick() throws IOException {
        String step = body(pouncer(), "private boolean step(Pair p)");
        int tick = step.indexOf("PounceCycle.Step s = p.cycle.tick(mount.hasAI(), d, mount.isOnGround());");
        int chose = step.indexOf("p.chose = target != null;");
        int walk = step.indexOf("if (io.github.butterflysmp.rpg.core.mob.PounceHunt.walks(s, p.chose, mount.hasAI(),"
                + " huntLive(mount, hunt))) { mount.getPathfinder().moveTo(hunt.getLocation(), p.pounce.pathSpeed());"
                + " return true; }");
        int sw = step.indexOf("switch (s) {");
        assertTrue(tick >= 0 && chose > tick && walk > chose && sw > walk, step);
        assertEquals(1, count(step, "p.cycle.tick("), "the cycle ticks once, with no hunt in its arguments");
    }

    /**
     * A pair outside any fight never has a hunt target: the one writer of the map is {@code hunt}, and its only caller in
     * main code is a fight's waves. No PDC key is written for a hunt (R1: in memory only).
     */
    @Test
    void onlyAFightsWavesEverGiveAHuntTarget() throws IOException {
        String p = pouncer();
        assertEquals(1, count(p, "huntTargets.put("), "one writer");
        List<String> callers = new ArrayList<>();
        try (Stream<Path> files = Files.walk(PAPER)) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                String c = code(f);
                if (c.contains("pouncer.hunt(") || c.contains("pounces.hunt(") || c.contains("pouncer().hunt(")) {
                    callers.add(PAPER.relativize(f).toString().replace('\\', '/'));
                }
            }
        }
        assertEquals(List.of("fight/FightWaves.java"), callers);
        String hunt = body(p, "public boolean hunt(LivingEntity rider, LivingEntity target)");
        assertTrue(!hunt.contains("getPersistentDataContainer") && !hunt.contains("setTarget("), hunt);
    }

    /**
     * Update 7's tidy (T1): every way a body leaves this fight forgets its hunt. A body that dies ({@code onDeath}), is
     * swept as invalid ({@code sweep}) or is removed at the end ({@code end}) is passed to {@code forgetHunt}, which
     * clears it from {@code fresh} and from the pouncer's hunt map. A missing call would leave the pouncer holding a
     * live target entity for a body the fight no longer owns, and nothing else would notice. Each method's body is
     * bounded by its own closing brace (the {@code body} helper), never by a line count.
     */
    @Test
    void everyWayABodyLeavesTheFightForgetsItsHunt() throws IOException {
        String w = waves();
        String wrapper = body(w, "private void forgetHunt(UUID body)");
        assertTrue(wrapper.contains("fresh.remove(body);"), wrapper);
        assertEquals(1, count(wrapper, "pouncer.forgetHunt(body);"), wrapper);
        String death = body(w, "boolean onDeath(EntityDeathEvent event, long t)");
        String sweep = body(w, "private void sweep(long t)");
        String end = body(w, "int end(String why, long t)");
        // Control: each bound stops at its own method. The next member's signature is outside it, and the three
        // bodies are three different spans.
        assertTrue(!death.contains("Adoption adopt(") && !sweep.contains("int end(")
                && !end.contains("private Keys keys()"), "each body ends at its own closing brace");
        int gone = death.indexOf("if (gone.isEmpty()) return false;");
        int dforget = death.indexOf("forgetHunt(dead.getUniqueId());");
        assertTrue(gone >= 0 && dforget > gone, "a death of this fight's body forgets it: " + death);
        assertEquals(1, count(death, "forgetHunt("), death);
        int sgone = sweep.indexOf("roster.gone(e.body());");
        int sforget = sweep.indexOf("forgetHunt(e.body());");
        assertTrue(sgone >= 0 && sforget > sgone, "an invalid body swept is forgotten: " + sweep);
        assertEquals(1, count(sweep, "forgetHunt("), sweep);
        int loop = end.indexOf("for (UUID id : roster.removeAll()) {");
        int eforget = end.indexOf("forgetHunt(id);");
        assertTrue(loop >= 0 && eforget > loop, "every body removed at the end is forgotten: " + end);
        assertEquals(1, count(end, "forgetHunt("), end);
        // The definition, its one pouncer call, and the three callers above: no other site.
        assertEquals(5, count(w, "forgetHunt("), "the wrapper, its pouncer call and the three leaving paths");
    }

    /** The pouncer reaches the waves through the one constructor chain, from the plugin's one pouncer. */
    @Test
    void thePouncerIsThreadedFromThePlugin() throws IOException {
        String fixtures = code("fight/FightFixtures.java");
        assertEquals(2, count(fixtures, "pouncer, this::forget);"), "both fight starts");
        assertTrue(fixtures.contains("this.pouncer = pouncer;"));
        String plugin = code("RpgPlugin.java");
        assertTrue(plugin.contains("new File(getDataFolder(), \"arenas\").toPath(), pouncer);"), "the plugin's pouncer");
    }
}
