package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 3, THE WIRING THAT NEEDS A SERVER, PINNED ON THE SOURCE (the seat's brief W3, 2026-12-18), as the fight's
 * other wiring is ({@code FightDragonSourceTest}, {@code DragonSkreelWiringTest}). These read lines, not behaviour: the
 * gate's rows are their first server reading. Comments are stripped first, so a javadoc that quotes a line cannot
 * satisfy a needle.
 */
class FightWavesWiringSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("(?m)^\\s*//[^\\n]*", "").replaceAll(" // [^\\n]*", "");
    }

    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int to = code.length();
        for (String next : new String[] {"@Override", "@EventHandler", "\n    public ", "\n    private ", "\n    void ",
                "\n    static ", "\n    FightInstance(", "\n    int ", "\n    boolean ", "\n    String ",
                "\n    Adoption ", "\n    FightWaves.Adoption "}) {
            int i = code.indexOf(next, from + signature.length());
            if (i >= 0 && i < to) to = i;
        }
        return code.substring(from, to);
    }

    private static int once(String code, String needle) {
        int i = code.indexOf(needle);
        assertTrue(i >= 0, "found: " + needle);
        assertEquals(-1, code.indexOf(needle, i + 1), "exactly once: " + needle);
        return i;
    }

    private static String instance() throws IOException { return code("fight/FightInstance.java"); }

    private static String waves() throws IOException { return code("fight/FightWaves.java"); }

    // --- part A: where waves run --------------------------------------------------------------------------------------

    /** Built only when asked, and the two older constructors ask for none. */
    @Test
    void theWavesAreBuiltOnlyWhenTheFightAsks() throws IOException {
        String i = instance();
        // RESTATED 2026-12-21 (update 7, the seat's R1): the waves are also handed the pouncer; the older constructor
        // passes none, and builds no waves.
        once(i, "this.waves = withWaves ? new FightWaves(adapters, fight.waves(), mobs, site, id, random, pouncer)"
                + " : null;");
        assertEquals(1, i.split("new FightWaves\\(", -1).length - 1, "one construction");
        once(i, "this(adapters, fight, mobs, site, startedBy, withDragon, false, null, onFinished);");
        once(i, "this(adapters, fight, mobs, site, startedBy, false, onFinished);");
    }

    /**
     * WITH WAVES OFF NO DIRECTOR CALL IS REACHABLE: the director is made in FightWaves alone, FightWaves only under
     * {@code withWaves}, and every call on {@code waves} in FightInstance is guarded by {@code waves != null} on its own
     * line, but the adoption's, whose method returns first when {@code waves == null}.
     */
    @Test
    void withWavesOffNoDirectorCallIsReachable() throws IOException {
        List<String> makers = new ArrayList<>();
        try (Stream<Path> files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                if (code(PAPER.relativize(p).toString()).contains("new WaveDirector(")) makers.add(p.getFileName().toString());
            }
        }
        assertEquals(List.of("FightWaves.java"), makers, "the director is made in one place");
        String i = instance();
        Matcher m = Pattern.compile("(?<![\\w.])waves\\.(\\w+)\\(").matcher(i);
        int calls = 0;
        while (m.find()) {
            calls++;
            int lineStart = i.lastIndexOf('\n', m.start()) + 1;
            String line = i.substring(lineStart, i.indexOf('\n', m.start()));
            if (m.group(1).equals("adopt")) {
                String adopt = body(i, "FightWaves.Adoption adoptSplitChild(LivingEntity parent, LivingEntity child)");
                assertTrue(adopt.indexOf("if (waves == null || finished) return FightWaves.Adoption.NOT_OURS;")
                        < adopt.indexOf("return waves.adopt("), adopt);
                continue;
            }
            assertTrue(line.contains("waves != null") || line.contains("waves == null ?"), "guarded: " + line.trim());
        }
        // RESTATED 2026-12-23 (update 8, the fight's stats): one more, owns, which only asks whose a body is; guarded above.
        assertEquals(9, calls, "fightStarted, tick, phaseChanged, adopt, onDeath, end x2, probeClause, owns");
    }

    /**
     * THE SEAT'S AMENDMENT A1, 2026-12-18: only the real way in runs waves by default, a Rift with the dragon. Every dev
     * command, plain enter included, runs without them unless it carries {@code waves}.
     */
    @Test
    void onlyTheRealWayInRunsWavesUnlessTheCommandAsks() throws IOException {
        String f = code("fight/FightFixtures.java");
        assertTrue(body(f, "public String start(Player caller, Location at) {").contains("return start(caller, at, false);"),
                "plain start: no waves");
        assertTrue(body(f, "public String enter(Player p, boolean withDragon) {")
                .contains("return enterPath(p, withDragon, NO_ONE);"), "plain enter takes the three-argument path");
        assertTrue(body(f, "private String enterPath(Player p, boolean withDragon, java.util.function.Consumer<Entry> done)")
                .contains("return enterPath(p, withDragon, false, done);"), "plain enter and enter nodragon: no waves");
        assertTrue(body(f, "public void enterByRift(Player p, boolean withDragon,")
                .contains("enterPath(p, withDragon, withDragon, mayStart, e -> {"),   // RESTATED 2026-12-21: + amendment 3's Q1 question
                        "a Rift: the waves follow the dragon");
        assertTrue(body(f, "public String enter(Player p, boolean withDragon, boolean withWaves)")
                .contains("return enterPath(p, withDragon, withWaves, NO_ONE);"), "enter ... waves asks");
        assertTrue(body(f, "private ArenaFight startArena(").contains(
                "new FightInstance(adapters, f, mobs.get(), site, p.getName(), withDragon, withWaves,"));
        String start = body(f, "public String start(Player caller, Location at, boolean withWaves)");
        assertTrue(start.contains("new FightInstance(adapters, f, mobs.get(), site, caller.getName(), false, withWaves,"));
        String cmd = code("fight/FightCommand.java");
        once(cmd, "p -> fixtures.start(p, ctx.getSource().getLocation())))");
        once(cmd, "Commands.literal(\"waves\").executes(ctx -> reply(ctx, devServer,\n"
                + "                                p -> fixtures.start(p, ctx.getSource().getLocation(), true)))");
        once(cmd, "Commands.literal(\"enter\").executes(ctx -> reply(ctx, devServer, p -> fixtures.enter(p, true)))");
        once(cmd, "Commands.literal(\"waves\").executes(ctx -> reply(ctx, devServer,\n"
                + "                                p -> fixtures.enter(p, true, true))))");
        once(cmd, "p -> fixtures.enter(p, false)))");
        once(cmd, "p -> fixtures.enter(p, false, true))))))");
        assertFalse(cmd.contains("nowaves"), "no nowaves literal: nothing needs it now");
        assertEquals(2, cmd.split("fixtures\\.enter\\(p, [a-z]+, true\\)", -1).length - 1,
                "exactly two enter forms ask for waves");
    }

    // --- amendment A2: a throw from the waves ends the waves, never the fight ----------------------------------------

    /** Each of the four calls into the waves from the fight's own thread is contained, and nothing else is wrapped. */
    @Test
    void eachCallIntoTheWavesIsContained() throws IOException {
        String i = instance();
        for (String[] c : new String[][] {
                {"waves.fightStarted(fixture.fightTick());", "start"},
                {"waves.tick(ring.fightTick(), port.participants(), ringNow());", "tick"},
                {"waves.phaseChanged(now, ring.fightTick());", "phase"},
                {"waves.onDeath(event, fixture.fightTick());", "death"}}) {
            once(i, "if (waves != null) try { " + c[0] + " } catch (RuntimeException e) { wavesFailed(\"" + c[1]
                    + "\", e); }");
        }
        assertEquals(4, i.split("catch \\(RuntimeException e\\) \\{ wavesFailed\\(", -1).length - 1, "four, no more");
        String loop = i.substring(once(i, "loop = RepeatingTask.start("), once(i, "if (site.failureKills()) {"));
        assertEquals(1, loop.split("try \\{", -1).length - 1, "only the waves' call is wrapped in the loop: " + loop);
        String failed = body(i, "private void wavesFailed(String where, RuntimeException e)");
        int warn = failed.indexOf("adapters.log().warning(WaveLines.failed(t, where, String.valueOf(e)));");
        int off = failed.indexOf("waves = null;");
        int end = failed.indexOf("gone.end(\"error\", t);");
        assertTrue(warn > 0 && off > warn && end > off, "one warning, waves off, every body removed: " + failed);
        assertEquals(1, failed.split("warning\\(WaveLines\\.failed\\(t, where", -1).length - 1, "ONE warning line");
        assertTrue(failed.indexOf("throw") < 0, "the fight goes on: nothing is rethrown: " + failed);
    }

    /** The fight-start line is WaveLines.armed, executed in WaveLinesTest (amendment A4). */
    @Test
    void theFightStartLineIsWaveLinesArmed() throws IOException {
        once(instance(), "adapters.log().info(WaveLines.armed(fixture.fightTick(), withWaves,");
    }

    // --- part B: the loop, the start, the deaths, the end -------------------------------------------------------------

    @Test
    void theLoopTicksTheWavesAfterTheRingAndBeforeTheEndChecks() throws IOException {
        String i = instance();
        int won = once(i, "if (won) return true;");
        int ring = once(i, "            ring.tick();\n            tickCopies();");
        int phase = once(i, "            notePhaseForMage(ring);\n            pinMage();");
        int tick = once(i, "if (waves != null) try { waves.tick(ring.fightTick(), port.participants(), ringNow()); }");
        int ends = once(i, "if (site.failureKills()) {");
        assertTrue(won < ring && ring < phase && phase < tick && tick < ends,
                won + " " + ring + " " + phase + " " + tick + " " + ends);
        int started = once(i, "if (waves != null) try { waves.fightStarted(fixture.fightTick()); }");
        assertTrue(started < once(i, "loop = RepeatingTask.start("), "the trickle's clock starts before the loop");
    }

    /** first_slow_close: where the loop sees a phase change, after the guard that returns on no change. */
    @Test
    void wavesStartWhereThePhaseChangeIsSeen() throws IOException {
        String note = body(instance(), "private void notePhaseForMage(RingFixture ring)");
        int same = note.indexOf("if (now == lastPhase) return;");
        int set = note.indexOf("lastPhase = now;");
        int call = note.indexOf("if (waves != null) try { waves.phaseChanged(now, ring.fightTick()); }");
        assertTrue(same > 0 && set > same && call > set, note);
        String w = waves();
        assertTrue(body(w, "void phaseChanged(MageCycle.Phase now, long t)")
                .contains("if (startRule.phaseChanged(now)) startWaves(t);"));
        assertTrue(body(w, "private void startWaves(long t)").contains("director.wavesStart(t);"));
    }

    /** A wave body's death is told to the director BEFORE the ring's kill rule, which is unchanged. */
    @Test
    void aWaveBodysDeathIsToldBeforeTheUnchangedKillRule() throws IOException {
        String d = body(instance(), "public void onDeath(EntityDeathEvent event)");
        int mage = d.indexOf("fixture.mageDie();");
        int waves = d.indexOf("if (waves != null) try { waves.onDeath(event, fixture.fightTick()); }");
        int killer = d.indexOf("Player killer = dead.getKiller();");
        int rule = d.indexOf("if (killer == null || killer.getWorld() != world || !site.takesPart(killer)) return;");
        int kill = d.indexOf("fixture.kill(killer.getUniqueId(), feet.getX(), feet.getZ());");
        assertTrue(mage > 0 && waves > mage && killer > waves && rule > killer && kill > rule, d);
        String on = body(waves(), "boolean onDeath(EntityDeathEvent event, long t)");
        int gone = on.indexOf("roster.gone(dead.getUniqueId());");
        int drops = on.indexOf("event.getDrops().clear();");
        int xp = on.indexOf("event.setDroppedExp(0);");
        int mount = on.indexOf("if (e.mount()) {");
        int died = on.indexOf("director.died(e.token());");
        assertTrue(gone > 0 && drops > gone && xp > drops && mount > xp && died > mount, on);
    }

    /** The end and the win: the director stopped and every owned body removed, both times. */
    @Test
    void theEndAndTheWinRemoveEveryBody() throws IOException {
        String i = instance();
        String finish = body(i, "private void finish(String why)");
        int end = finish.indexOf("if (waves != null) waves.end(why, fixture.fightTick());");
        assertTrue(end > 0 && end < finish.indexOf("onFinished.accept(this);"), finish);
        String win = body(i, "private void onDragonDeath(EntityDeathEvent event)");
        int w = win.indexOf("if (waves != null) waves.end(\"win\", fixture.fightTick());");
        assertTrue(w > 0 && w < win.indexOf("adapters.scheduler().onRegionLater("), "at the death, not its return: " + win);
        String e = body(waves(), "int end(String why, long t)");
        int stop = e.indexOf("director.stop();");
        int told = e.indexOf("if (!e.mount()) director.removed(e.token());");
        int all = e.indexOf("for (UUID id : roster.removeAll()) {");
        int remove = e.indexOf("ent.remove();");
        assertTrue(stop > 0 && told > stop && all > told && remove > all, e);
    }

    /** A Skreel's mount: owned (marked by the same pre-add, in the roster) with NO token, and no director call. */
    @Test
    void theMountIsOwnedWithNoTokenAndCountsTowardNothing() throws IOException {
        String s = body(waves(), "private void spawn(WaveDirector.SpawnOrder o, long t, List<double[]> players)");
        int token = s.indexOf("body.getPersistentDataContainer().set(keys().fightWaveToken, PersistentDataType.LONG, token.value());");
        int from = s.indexOf("if (s.mount().isPresent()) {");
        int to = s.indexOf("log(WaveLines.spawn(");
        assertTrue(token > 0 && from > token && to > from, s);
        String block = s.substring(from, to);
        assertTrue(block.contains("roster.mount(m.getUniqueId(),"), block);
        assertFalse(block.contains("director."), "no director call for a mount: " + block);
        assertFalse(block.contains("fightWaveToken"), "no token on a mount: " + block);
        assertFalse(block.contains("roster.owned("), "not a tokened body: " + block);
        // RESTATED 2026-12-21 (update 7, W5; Ben: "Phages should spawn at their largest size"): the stage is no longer
        // null but stage_at_spawn's (FightHuntWiringSourceTest pins it); the gear score and the mark are unchanged.
        assertTrue(s.contains("MobSpawner.spawn(at, o.mobId(), mobs, keys(), content.gearScore(),\n"
                        + "                stageAtSpawn(o.mobId()), this::mark);"),
                "the seam, at the waves' gear score, at stage_at_spawn, marked before the add event: " + s);
        assertTrue(s.contains("WaveGround.MIN_PLAYER_DISTANCE_BLOCKS,")
                && s.contains("(dx, dz) -> site.mageFloorAt(centre.getX() + dx, centre.getZ() + dz));"), s);
    }

    /** The pre-add mark: this fight's id, the tag, not persisted, never despawned for distance. */
    @Test
    void everyOwnedBodyIsMarkedAndNotPersisted() throws IOException {
        String m = body(waves(), "private void mark(LivingEntity e)");
        for (String n : new String[] {"e.getPersistentDataContainer().set(keys().fightBody, PersistentDataType.STRING, fightId);",
                "e.addScoreboardTag(TAG);", "e.setPersistent(false);", "e.setRemoveWhenFarAway(false);"}) {
            assertTrue(m.contains(n), n);
        }
    }

    /** A split child of this fight's parent: marked as the fight's, then adopted, or handed back for removal. */
    @Test
    void anAdoptedChildIsMarkedAndOwnedByTheFight() throws IOException {
        String a = body(waves(), "Adoption adopt(LivingEntity parent, LivingEntity child, long t)");
        int ours = a.indexOf("if (!fightId.equals(pdc.get(keys().fightBody, PersistentDataType.STRING))) return Adoption.NOT_OURS;");
        int mark = a.indexOf("mark(child);");
        int adopt = a.indexOf("director.adopt(new WaveDirector.Token(parentToken));");
        int remove = a.indexOf("return Adoption.REMOVE;");
        int owned = a.indexOf("roster.owned(child.getUniqueId(), token.get(), mob, null);");
        assertTrue(ours > 0 && mark > ours && adopt > mark && remove > adopt && owned > remove, a);
        String l = code("listener/RpgListeners.java");
        // Amendment A3: the removal runs in a finally around exactly the growth and the split, whatever they throw.
        int tryAt = once(l, "try { MobGrower.onDeath(event.getEntity(),");
        int split = once(l, "MobSplitter.onDeath(event.getEntity(), nameplates.mobs(), adapters.keys(), nameplates, adapters.log(),\n"
                + "                    this::adoptSplitChild);");
        int fin = once(l, "        } finally {\n            fights.afterSplit();\n        }\n    }");
        int after = once(l, "fights.afterSplit();");
        assertTrue(tryAt < split && split < fin && fin < after, "try < split < finally < afterSplit: " + tryAt + " "
                + split + " " + fin + " " + after);
        String handler = body(l, "public void onMobDeath(EntityDeathEvent event)");
        assertFalse(handler.contains("catch"), "nothing is swallowed: the throw still propagates");
        String hook = body(l, "private void adoptSplitChild(LivingEntity parent, LivingEntity child)");
        assertTrue(hook.indexOf("selfTest.adoptSplitChild(parent, child);") > 0
                && hook.indexOf("fights.adoptSplitChild(parent, child);") > hook.indexOf("selfTest.adoptSplitChild("), hook);
        String fx = body(code("fight/FightFixtures.java"),
                "public void adoptSplitChild(org.bukkit.entity.LivingEntity parent, org.bukkit.entity.LivingEntity child)");
        assertTrue(fx.indexOf("org.bukkit.persistence.PersistentDataType.STRING)) return;")
                < fx.indexOf("for (FightInstance f :"), "a parent no fight marked: untouched, outside a fight: " + fx);
    }

    /** No world drop: before the roll, so no draw is taken. */
    @Test
    void aWaveBodyRollsNoWorldDrop() throws IOException {
        String d = body(code("loot/WorldDropService.java"), "public void onDeath(EntityDeathEvent event)");
        int skip = d.indexOf("if (mob.getPersistentDataContainer().has(adapters.keys().fightBody, PersistentDataType.STRING)) return;");
        assertTrue(skip > 0 && skip < d.indexOf("draw()"), d);
    }

    /** The sweep every 20 fight ticks, the stall after 200 on the cap. */
    @Test
    void theSweepAndTheStallHaveTheirPeriods() throws IOException {
        String w = waves();
        once(w, "static final int SWEEP_PERIOD_TICKS = 20;");
        once(w, "static final long STALL_TICKS = 200;");
        once(w, "if (t % SWEEP_PERIOD_TICKS == 0) sweep(t);");
        String s = body(w, "private void sweep(long t)");
        assertTrue(s.contains("if (ent != null && ent.isValid()) continue;") && s.contains("director.removed(e.token());"), s);
    }

    // --- F10 part 4: the channel (the seat's brief W4 and its ruling, 2026-12-18) -------------------------------------

    /**
     * The phase change is noted where the waves already see it: entering SLOW_CLOSE marks the channel's start, leaving it
     * marks its end, and the waves' own start rule is unchanged after them.
     */
    @Test
    void theChannelIsNotedWhereThePhaseChangeIsSeen() throws IOException {
        String p = body(waves(), "void phaseChanged(MageCycle.Phase now, long t)");
        int start = p.indexOf("if (ChannelAggro.applies(now)) channelStarted = true;");
        int end = p.indexOf("else if (ChannelAggro.applies(phase)) channelEnded = true;");
        int set = p.indexOf("phase = now;");
        int rule = p.indexOf("if (startRule.phaseChanged(now)) startWaves(t);");
        assertTrue(start > 0 && end > start && set > end && rule > set, p);
    }

    /**
     * The channel runs from the contained tick only (so behind the waves-on guard and inside the containment), after the
     * orders are spawned (a trickle Enderman of this tick is seen) and before the sweep.
     */
    @Test
    void theChannelRunsInsideTheContainedTick() throws IOException {
        String w = waves();
        String t = body(w, "void tick(long t, List<RingFixture.Participant> participants, Ring ring)");
        int spawn = t.indexOf("for (WaveDirector.SpawnOrder o : orders) spawn(o, t, players);");
        int channel = t.indexOf("channel(t, participants, ring);");
        int sweep = t.indexOf("if (t % SWEEP_PERIOD_TICKS == 0) sweep(t);");
        assertTrue(spawn > 0 && channel > spawn && sweep > channel, t);
        assertEquals(2, w.split("(?<![\\w.])channel\\(", -1).length - 1, "one definition and one call: the tick's");
        once(w, "private void channel(long t, List<RingFixture.Participant> participants, Ring ring) {");
        once(w, "channel(t, participants, ring);");
    }

    /**
     * APPLIED ON ENTERING SLOW_CLOSE, RE-APPLIED ON THE 20-TICK BEAT ONLY WHILE IN IT: the phase guard returns before
     * anything is targeted; the beat is asked only when the start is not due; only a body {@code ChannelAggro.wants}
     * (fodder, no target) is chosen for, and the target goes through the seam.
     */
    @Test
    void theTargetIsGivenOnlyWhileChannellingAndOnlyThroughTheSeam() throws IOException {
        String c = body(waves(), "private void channel(long t, List<RingFixture.Participant> participants, Ring ring)");
        int endLine = c.indexOf("log(WaveLines.channelEnd(t, alive, onParticipant));");
        int phase = c.indexOf("if (!ChannelAggro.applies(phase)) return;");
        int start = c.indexOf("boolean start = channelStarted;");
        int beat = c.indexOf("if (!start && !ChannelAggro.beat(t)) return;");
        int wants = c.indexOf("if (!ChannelAggro.wants(e, fodderMob, mob.getTarget() != null)) continue;");
        int choose = c.indexOf("ChannelAggro.choose(at.getX(), at.getZ(), ring, participants);");
        int seam = c.indexOf("if (MobTargets.set(mob, p, adapters.targetGuard()) && p.equals(mob.getTarget())) {");
        int count = c.indexOf("roster.angered(e.body());");
        assertTrue(endLine > 0 && phase > endLine && start > phase && beat > start && wants > beat && choose > wants
                && seam > choose && count > seam, c);
        assertTrue(c.indexOf("log(WaveLines.channelStart(t, alive, targeted,") > count, c);
        assertTrue(c.indexOf("} else if (targeted > 0) {") > count, "a quiet beat logs nothing: " + c);
    }

    /**
     * THE RULING (2026-12-18): nothing is ever calmed and no target event is cancelled, and the only targeting is the
     * seam's. No bare {@code setTarget(} anywhere in FightWaves, one {@code MobTargets.set(}.
     */
    @Test
    void theChannelNeverClearsATargetAndNeverBypassesTheSeam() throws IOException {
        String w = waves();
        assertFalse(w.contains("setTarget("), "no bare setTarget in FightWaves");
        assertFalse(w.contains("setCancelled("), "no target event is cancelled");
        // RESTATED 2026-12-21 (update 7, W1; Ben: "They hunt the nearest player"): the hunt is the second targeting, and
        // it too goes through the seam (FightHuntWiringSourceTest pins it to the non-riding arm). Still no bare setTarget.
        assertEquals(2, w.split("MobTargets\\.set\\(", -1).length - 1, "the channel's and the hunt's, through the seam");
    }

    /** The probe carries the count, which lives in the roster and dies with it. */
    @Test
    void theProbeCarriesTheAngeredCount() throws IOException {
        assertTrue(body(waves(), "String probeClause()").contains(
                "WaveLines.probe(director.snapshot(), roster.size(), roster.mounts(), roster.angeredCount());"));
    }
}
