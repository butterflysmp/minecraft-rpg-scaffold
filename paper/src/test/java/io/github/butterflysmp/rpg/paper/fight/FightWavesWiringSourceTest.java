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
        once(i, "this.waves = withWaves ? new FightWaves(adapters, fight.waves(), mobs, site, id, random) : null;");
        assertEquals(1, i.split("new FightWaves\\(", -1).length - 1, "one construction");
        once(i, "this(adapters, fight, mobs, site, startedBy, withDragon, false, onFinished);");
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
        assertEquals(8, calls, "fightStarted, tick, phaseChanged, adopt, onDeath, end x2, probeClause");
    }

    /** Only the real way in runs waves: plain enter (the dragon), and a Rift with the dragon; the rest ask for them. */
    @Test
    void onlyTheRealWayInRunsWavesUnlessTheCommandAsks() throws IOException {
        String f = code("fight/FightFixtures.java");
        assertTrue(body(f, "public String start(Player caller, Location at) {").contains("return start(caller, at, false);"),
                "plain start: no waves");
        assertTrue(body(f, "private String enterPath(Player p, boolean withDragon, java.util.function.Consumer<Entry> done)")
                .contains("return enterPath(p, withDragon, withDragon, done);"), "plain enter: the waves follow the dragon");
        assertTrue(body(f, "public void enterByRift(Player p, boolean withDragon,")
                .contains("enterPath(p, withDragon, withDragon, e -> {"), "a Rift: the waves follow the dragon");
        assertTrue(body(f, "private ArenaFight startArena(").contains(
                "new FightInstance(adapters, f, mobs.get(), site, p.getName(), withDragon, withWaves,"));
        String start = body(f, "public String start(Player caller, Location at, boolean withWaves)");
        assertTrue(start.contains("new FightInstance(adapters, f, mobs.get(), site, caller.getName(), false, withWaves,"));
        String cmd = code("fight/FightCommand.java");
        once(cmd, "p -> fixtures.start(p, ctx.getSource().getLocation())))");
        once(cmd, "Commands.literal(\"waves\").executes(ctx -> reply(ctx, devServer,\n"
                + "                                p -> fixtures.start(p, ctx.getSource().getLocation(), true)))");
        once(cmd, "Commands.literal(\"enter\").executes(ctx -> reply(ctx, devServer, p -> fixtures.enter(p, true)))");
        once(cmd, "Commands.literal(\"nowaves\").executes(ctx -> reply(ctx, devServer,\n"
                + "                                p -> fixtures.enter(p, true, false))))");
        once(cmd, "p -> fixtures.enter(p, false)))");
        once(cmd, "p -> fixtures.enter(p, false, true))))))");
    }

    // --- part B: the loop, the start, the deaths, the end -------------------------------------------------------------

    @Test
    void theLoopTicksTheWavesAfterTheRingAndBeforeTheEndChecks() throws IOException {
        String i = instance();
        int won = once(i, "if (won) return true;");
        int ring = once(i, "            ring.tick();\n            tickCopies();");
        int phase = once(i, "            notePhaseForMage(ring);\n            pinMage();");
        int tick = once(i, "if (waves != null) waves.tick(ring.fightTick(), participantOffsets());");
        int ends = once(i, "if (site.failureKills()) {");
        assertTrue(won < ring && ring < phase && phase < tick && tick < ends,
                won + " " + ring + " " + phase + " " + tick + " " + ends);
        int started = once(i, "if (waves != null) waves.fightStarted(fixture.fightTick());");
        assertTrue(started < once(i, "loop = RepeatingTask.start("), "the trickle's clock starts before the loop");
    }

    /** first_slow_close: where the loop sees a phase change, after the guard that returns on no change. */
    @Test
    void wavesStartWhereThePhaseChangeIsSeen() throws IOException {
        String note = body(instance(), "private void notePhaseForMage(RingFixture ring)");
        int same = note.indexOf("if (now == lastPhase) return;");
        int set = note.indexOf("lastPhase = now;");
        int call = note.indexOf("if (waves != null) waves.phaseChanged(now, ring.fightTick());");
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
        int waves = d.indexOf("if (waves != null) waves.onDeath(event, fixture.fightTick());");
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
        assertTrue(s.contains("MobSpawner.spawn(at, o.mobId(), mobs, keys(), content.gearScore(), null, this::mark);"),
                "the seam, at the waves' gear score, no stage, marked before the add event: " + s);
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
        int split = once(l, "MobSplitter.onDeath(event.getEntity(), nameplates.mobs(), adapters.keys(), nameplates, adapters.log(),\n"
                + "                this::adoptSplitChild);");
        int after = once(l, "fights.afterSplit();");
        assertTrue(after > split, "the unadopted are removed once the split returns");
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
}
