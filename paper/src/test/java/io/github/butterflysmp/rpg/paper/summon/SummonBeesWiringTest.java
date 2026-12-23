package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BEES' WIRING (u7/be-bees, the seat's brief of 2026-12-22), read off the source, each joint once: what no unit test
 * can run without a server. The decisions they call are core's, executed in {@code SummonBeesTest}.
 */
class SummonBeesWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "summon");

    private static List<String> lines(String file) throws IOException {
        return Files.readAllLines(MAIN.resolve(file)).stream().map(String::strip).toList();
    }

    private static int once(List<String> s, String needle) {
        int at = -1;
        for (int i = 0; i < s.size(); i++) {
            if (s.get(i).contains(needle)) {
                assertEquals(-1, at, "once: " + needle);
                at = i;
            }
        }
        assertTrue(at >= 0, "present: " + needle);
        return at;
    }

    /** B1: the first bee at the cast, after the hive is marked; then one each due tick, after the end and the lure. */
    @Test
    void b1_theHiveMakesItsBees_atTheCastAndEachDueTick() throws IOException {
        List<String> s = lines("SummonHives.java");
        // RESTATED 2026-12-22 (the Beehive amendment 1, A3): the hive is marked before its task is made, and the first lure
        // and the first bee run as guarded steps after it, in that order; the task's own step is unchanged.
        int marked = once(s, "boolean marked = bee != null && hive.bees().isPresent() && ctx.summons().markHive(id, hive.bees().get().lingerTicks(), release);");   // RESTATED 2026-12-22 (u7/bg-territorial): + release
        int expired = once(s, "if (SummonHive.expired(elapsed, life)) {");   // RESTATED 2026-12-22 (u7/bf-swarm)
        int due = once(s, "&& SummonHive.beeDue(elapsed, hive.bees().get().everyTicks(), life)) bee.run();   // B1");   // RESTATED 2026-12-22 (u7/bf-swarm): life, with Swarm
        int lure = once(s, "for (SummonEnd.Failure f : SummonEnd.runEach(List.of(new SummonEnd.Step(\"first-lure\", () -> lure(ctx, summon, hive, body, refused, cast))))) {");
        int first = once(s, "for (SummonEnd.Failure f : SummonEnd.runEach(List.of(new SummonEnd.Step(\"first-bee\", () -> { if (marked) bee.run(); })))) {   // B1, A3");
        assertTrue(marked < expired && expired < due && due < lure && lure < first,
                marked + " " + expired + " " + due + " " + lure + " " + first);
        assertEquals("if (bee != null && elapsed > 0 && hive.bees().isPresent()", s.get(due - 1), "the cast's bee is not made twice");
    }

    /** B4: a bee is placed FREE (never through place, which fills a slot), before it is added, and only then tagged. */
    @Test
    void b4_aBeeIsPlacedFree_beforeItIsAdded() throws IOException {
        List<String> s = lines("SummonBees.java");
        // RESTATED 2026-12-22 (u7/bg-territorial): one hatch path, the store's placing handed in (free under a hive, or lingering)
        int placed = once(s, "owned[0] = own.test(placed[0]);   // THE STORE OWNS IT before it is added");
        once(s, "bee -> ctx.summons().placeFree(bee, hive.body()));   // THE STORE OWNS IT before it is added (B4: free)");
        once(s, "for (int i = 0; i < count; i++) hatch(ctx, feeds, mana, hive, bees, at, scan, bee -> ctx.summons().placeLingering(bee, until, order));");   // RESTATED 2026-12-22 (A4, A7): + scan, + the hive's order
        int tag = once(s, "body.getPersistentDataContainer().set(ctx.keys().summonOwner, PersistentDataType.STRING, hive.owner().toString());");
        int goal = once(s, "Bukkit.getMobGoals().addGoal(body, 0, new SummonBeeGoal(ctx, feeds, placed[0], bees, body, scan));");   // RESTATED 2026-12-22 (A7): + its hive's scan
        assertTrue(placed < tag && tag < goal);
        assertEquals(-1, String.join("\n", s).indexOf("summons().place("), "never the slot's place");
        // B2, B8: the hive's score, element and enchants, and its copy's id
        once(s, "placed[0] = SummonStore.Summon.cast(hive.owner(), hive.weaponId(), mob.getUniqueId(), def, hive.score(),");
        once(s, "hive.element(), hive.enchants(), true).withItem(hive.itemId());");
    }

    /** B6, B7: every removal asks what the hive's bees do, before the hive's own body goes. */
    @Test
    void b6_everyRemovalEndsAHivesBees() throws IOException {
        List<String> s = lines("SummonRemovals.java");
        // RESTATED 2026-12-22 (the Beehive amendment 1, A2): each is a step of discard's one list, and the bees read the
        // hive's end cause (A6), not the removal's raw one.
        int look = once(s, "new SummonEnd.Step(\"hive\", () -> SummonHives.removed(ctx, s, body)),   // the Beehive (2026-12-22): a hive's look goes with it, every cause");
        int bees = once(s, "new SummonEnd.Step(\"bees\", () -> SummonBees.hiveEnded(ctx, s, why)),   // B6, B7 (u7/be-bees): a hive's bees linger or leave, by why it ended");
        int gone = once(s, "new SummonEnd.Step(\"body\", () -> { if (body != null && body.isValid()) body.remove(); })));");
        assertTrue(look < bees && bees < gone);
        List<String> b = lines("SummonBees.java");
        once(b, "boolean linger = SummonHive.fate(cause) == SummonHive.BeeFate.LINGER;");
        once(b, "for (UUID bee : leave) SummonRemovals.remove(ctx, bee, cause);");
        List<String> g = lines("SummonBeeGoal.java");
        int ended = once(g, "if (until.isPresent() && SummonHive.lingerEnded(until.getAsLong(), now)) {");
        assertEquals("SummonRemovals.remove(ctx, id, SummonRemoval.EXPIRED);   // B6: its 30 s are up", g.get(ended + 1));
    }

    /**
     * T2 (u7/bg-territorial): the hive's release is read BEFORE the store forgets it, and run with core's count after the
     * hive's own bees are settled; the cast hands it in, made as a bee is, and the hive's step marks it with the hive.
     */
    @Test
    void t2_aHivesEndReleasesTerritorialsBees() throws IOException {
        List<String> b = lines("SummonBees.java");
        int read = once(b, "java.util.function.IntConsumer release = ctx.summons().releaseOf(s.body()).orElse(null);   // T2: before it is forgotten");
        int ended = once(b, "List<UUID> leave = ctx.summons().hiveEnded(s.body(), linger, Bukkit.getCurrentTick());");
        int count = once(b, "int released = SummonHive.releases(cause, s.enchants());   // T2: Territorial's bees, on a time-out or destruction only");
        int run = once(b, "if (release != null && released > 0) release.accept(released);");
        // A4 (the Beehive amendment 1, 2026-12-22): the hive's order is forgotten after the release, whatever it does.
        assertEquals("} finally {", b.get(run + 1));
        assertEquals("ctx.summons().forgetEndedOrder(s.body());   // A4: the release has taken the hive's order, or there was none to take", b.get(run + 2));
        once(b, ".filter(o -> Bukkit.getEntity(o) instanceof LivingEntity l && LiveTargets.isLive(l)).orElse(null);");
        assertTrue(read < ended && ended < count && count < run);
        once(b, "long until = Bukkit.getCurrentTick() + bees.lingerTicks();");
        List<String> svc = lines("SummonService.java");
        once(svc, "h.bees().map(b -> (java.util.function.IntConsumer) n -> SummonBees.release(ctx, feeds, mana, placed[0], b, body, n))");
        once(lines("SummonHives.java"), "boolean marked = bee != null && hive.bees().isPresent() && ctx.summons().markHive(id, hive.bees().get().lingerTicks(), release);");   // RESTATED 2026-12-22 (A3)
    }

    /** L1: a Beehive's left click is asked before the one-body order, and orders every bee only after the charge. */
    @Test
    void l1_theLeftClickOrdersEveryBee_afterTheCharge() throws IOException {
        List<String> s = lines("SummonService.java");
        int direct = once(s, "public Optional<CastResult> direct(Player player, WeaponDefinition weapon, CastSpec.DirectSummon spec,");
        int bee = once(s, "if (beeClick(player, weapon)) return directBees(player, weapon, spec, charge);");
        int body = once(s, "Optional<UUID> body = store().bodyOf(player.getUniqueId(), weapon.id(),");
        assertTrue(direct < bee && bee < body);
        int head = once(s, "private Optional<CastResult> directBees(Player player, WeaponDefinition weapon, CastSpec.DirectSummon spec,");
        int none = once(s, "if (store().bees(player.getUniqueId(), weapon.id(), item).isEmpty()) return Optional.empty();");
        int notMob = -1;
        for (int i = head; i < s.size(); i++) if (s.get(i).startsWith("if (target == null || !directable(")) { notMob = i; break; }
        int charge = -1;
        for (int i = notMob; i < s.size(); i++) if (s.get(i).equals("CastResult charged = charge.get();")) { charge = i; break; }
        int order = once(s, "store().directBees(player.getUniqueId(), weapon.id(), item,");
        assertTrue(head < none && none < notMob && notMob < charge && charge < order, head + " " + none + " " + notMob + " " + charge + " " + order);
    }
}
