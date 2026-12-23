package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 3b's WIRING, read from the source (the body, the cast and the hooks need a server): the cap is decided BEFORE the
 * charge; the body's set-up runs inside the spawn's pre-add consumer with the tag AFTER the add; every removal cause has
 * its hook; the backstop, the enable sweep and the stop are wired; and no Java in the summon code names a wolf.
 * Each scan is bounded by its method's own body (the next member), never by a line count.
 */
class SummonWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path file) throws IOException {
        return Files.readAllLines(MAIN.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .toList();
    }

    private static int at(List<String> c, String needle, int from) {
        for (int i = Math.max(0, from); i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    /** The end of the member that starts at {@code from}: the next line at member indent that opens one. */
    private static int end(List<String> c, int from) {
        for (int i = from + 1; i < c.size(); i++) {
            String l = c.get(i);
            if (l.startsWith("    @") || (l.startsWith("    ") && !l.startsWith("     ") && l.trim().matches(
                    "(public|private|static|protected|boolean|void|int|String).*\\(.*"))) {
                return i;
            }
        }
        return c.size();
    }

    /** THE CONTROL on {@link #end}: it stops at the NEXT member, or every "inside its method" bound above is vacuous. */
    @Test
    void theMemberBoundStopsAtTheNextMember() throws IOException {
        List<String> s = code(Path.of("summon", "SummonService.java"));
        int cast = at(s, "public CastResult cast(Player player,", 0);
        // RESTATED 2026-12-19 (the Voidren set, V4): the one spawn path is package-private, no longer private ("private void spawn(Player owner,").
        assertTrue(end(s, cast) <= at(s, "void spawn(Player owner,", cast), "cast ends before spawn begins");
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        int death = at(l, "public void onSummonOwnerDeath(PlayerDeathEvent event) {", 0);
        assertTrue(end(l, death) < at(l, "public void onSummonOwnerChangedWorld(", death),
                "the owner-death hook ends before the world-change hook");
    }

    @Test
    void theCapIsDecidedBeforeTheCharge() throws IOException {
        List<String> c = code(Path.of("summon", "SummonService.java"));
        int cast = at(c, "public CastResult cast(Player player,", 0);
        // RESTATED 2026-12-20 (summon copies): the cap decides over the held copy's id and his live summons in order,
        // and the stamp (C1) comes after the charge's success and before the spawn, never on a refusal.
        int decide = at(c, "SummonCap.Decision decision = SummonCap.decide(weapon.id(), heldItem, store().live(", cast);
        int gate = at(c, "if (!verdict.charges()) {", decide);
        int refused = at(c, "return new CastResult.SummonRefused(notice(verdict, max));", gate);
        int charge = at(c, "CastResult charged = charge.get();", refused);
        int success = at(c, "if (charged instanceof CastResult.Success) {", charge);
        int stamp = at(c, "String itemId = SummonItemIds.stamp(player, ctx.keys());", success);
        int spawn = at(c, "spawn(player, weapon.id(), itemId, decision.replaces(),", stamp);
        assertTrue(cast > 0 && decide > cast && gate > decide && refused > gate && charge > refused && success > charge
                && stamp == success + 1 && spawn == stamp + 1 && spawn < end(c, cast),
                "decide, refuse uncharged, then charge, then on success the stamp and the spawn: " + List.of(decide, gate,
                        refused, charge, success, stamp, spawn));
        assertEquals(stamp, at(c, "SummonItemIds.stamp(", 0), "C1: no stamp before it (none at the cap, none on a refusal)");
        assertEquals(-1, at(c, "SummonItemIds.stamp(", stamp + 1), "C1: and none after it: the one stamp in the service");
    }

    @Test
    void theBodyIsSetUpBeforeItIsAddedAndTaggedAfter() throws IOException {
        List<String> c = code(Path.of("summon", "SummonService.java"));
        // RESTATED 2026-12-19 (V4): package-private, was "private void spawn(Player owner,".
        // RESTATED 2026-12-20 (summon copies): the body of the one spawn path is the LONG form (item and evict); the short
        // form, a set's, only delegates to it. And the place hands the store the cap's evicted body.
        int spawn = at(c, "void spawn(Player owner, String weaponId, String itemId, Optional<UUID> evict,", 0);
        int open = at(c, "Mob body = (Mob) at.getWorld().spawn(at, type.getEntityClass(), e -> {", spawn);
        int close = at(c, "});", open);
        for (String step : List.of("mob.setPersistent(false);", "Bukkit.getMobGoals().removeAllGoals(mob);",
                "t.setTamed(false);", "t.setOwner(null);", "if (attack != null) attack.setBaseValue(0.0);",
                "replaced[0] = store().place(placed[0], evict);",
                "ctx.stats().bootstrapIfAbsent(mob.getUniqueId(), placed[0].health(), 0.0, false);")) {
            int s = at(c, step, open);
            assertTrue(s > open && s < close, "inside the pre-add consumer: " + step);
        }
        int tag = at(c, "body.getPersistentDataContainer().set(ctx.keys().summonOwner,", close);
        assertTrue(tag > close && tag < end(c, spawn), "the tag goes on AFTER the add, once the store owns it");
    }

    @Test
    void theWeaponPathHandsASummonCastOverBeforeItIsCharged() throws IOException {
        List<String> c = code(Path.of("weapon", "WeaponFire.java"));
        int intercept = at(c, "if (binding.get().ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon summonCast) {", 0);
        // RESTATED 2026-12-12 (the cooldown-lines brief, L3): WeaponFire's charge now passes the cooldown-line seam, so the
        // engine line "Optional<CastResult> result = Optional.of(weaponService.fire(...));" became "Optional<CastResult> result =
        // told(player, binding.get()," (CooldownLineWiringTest holds the charge inside the seam). The order is unchanged.
        // And the hand-over "return Optional.of(summons.cast(" became "return told(player, binding.get(), Optional.of(summons.cast(".
        int handed = at(c, "return told(player, binding.get(), Optional.of(summons.cast(player, weapon, summonCast, score,", intercept);
        int engine = at(c, "Optional<CastResult> result = told(player, binding.get(),", handed);
        assertTrue(intercept > 0 && handed > intercept && engine > handed, "handed over before the engine's charge");
    }

    @Test
    void everyRemovalCauseHasItsHook() throws IOException {
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        String[][] hooks = {
                {"public void onSummonOwnerDeath(PlayerDeathEvent event) {", "SummonRemoval.OWNER_DEATH"},
                {"public void onSummonOwnerChangedWorld(", "SummonRemoval.WORLD_CHANGE"},
                {"public void onSummonBodyDeath(", "SummonRemoval.DEATH"},
                {"public void onQuit(PlayerQuitEvent event) {", "SummonRemoval.QUIT"},
                {"public void onSummonDamaged(EntityDamageEvent event) {", "SummonRemoval.VOID"},
                {"public void onSummonDamaged(EntityDamageEvent event) {", "SummonRemoval.KILLED"},
                {"public void onSummonBodyAppear(EntityAddToWorldEvent event) {", "SummonRemovals.sweepAppeared(adapters,"},
        };
        for (String[] h : hooks) {
            int m = at(l, h[0], 0);
            int cause = at(l, h[1], m);
            assertTrue(m > 0 && cause > m && cause < end(l, m), h[1] + " inside " + h[0]);
        }
        int damaged = at(l, "public void onSummonDamaged(EntityDamageEvent event) {", 0);
        assertTrue(l.get(damaged - 1).contains("@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)"),
                "Q4 is decided FIRST, before every other damage handler meets a summon");
        List<String> d = code(Path.of("selftest", "SelfTestDrivers.java"));
        assertTrue(at(d, "SummonRemoval.CLEAR);", 0) > 0, "clear_state");
        List<String> p = code(Path.of("RpgPlugin.java"));
        assertTrue(at(p, "scheduler.onGlobalLater(summonBackstop[0], io.github.butterflysmp.rpg.core.summon.SummonBackstop.PERIOD_TICKS);", 0) > 0,
                "the backstop, every 20 ticks");
        assertTrue(at(p, "SummonRemovals.sweep(adapters, e));", 0) > 0, "the enable sweep");
        int disable = at(p, "public void onDisable() {", 0);
        assertTrue(at(p, "SummonRemovals.removeAll(adapters);", disable) > disable, "stop");
    }

    /**
     * O1, AS FAR AS A TEST REACHES: its customHP is bootstrapped as a NON-player, so MobDeathSystem.shouldKill
     * (reachedZero && !targetIsPlayer) kills it by setHealth(0), which (READ) raises EntityDeathEvent and no damage event;
     * the hook lets the store go only for a death that stands (MONITOR, ignoreCancelled). What is left: the boot.
     */
    @Test
    void aSummonCanDieAndOnlyAStandingDeathRemovesIt() throws IOException {
        List<String> s = code(Path.of("summon", "SummonService.java"));
        assertTrue(at(s, "ctx.stats().bootstrapIfAbsent(mob.getUniqueId(), placed[0].health(), 0.0, false);", 0) > 0,
                "bootstrapped as a non-player");
        List<String> d = code(Path.of("health", "MobDeathSystem.java"));
        assertTrue(at(d, "return change.reachedZero() && !change.targetIsPlayer();", 0) > 0, "shouldKill");
        assertTrue(at(d, "mob.setHealth(0);", 0) > 0, "the kill");
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        int hook = at(l, "public void onSummonBodyDeath(", 0);
        assertTrue(l.get(hook - 1).contains("@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)"),
                "only a death that stands");
    }

    /** O4: both weapon listeners show a refusal through the ONE throttle (the cooldown tracker's reserved key). */
    @Test
    void aRefusedSummonsNoticeIsThrottledByTheExistingMechanism() throws IOException {
        assertTrue(at(code(Path.of("listener", "RpgListeners.java")),
                "SummonNotice.notify(event.getPlayer(), cooldowns, refused.notice());", 0) > 0);
        assertTrue(at(code(Path.of("listener", "WeaponLeftClickListener.java")),
                "SummonNotice.notify(player, cooldowns, refused.notice());", 0) > 0);
        List<String> n = code(Path.of("summon", "SummonNotice.java"));
        int ready = at(n, "if (!cooldowns.isReady(player.getUniqueId(), KEY)) return;", 0);
        assertTrue(ready > 0 && at(n, "cooldowns.trigger(player.getUniqueId(), KEY, THROTTLE_TICKS);", ready) > ready);
    }

    /**
     * 4b, THE GOAL'S HIT (D3, Q1): our damage by applyDamageAs with the side SUMMON given explicitly, the owner credited,
     * no crit (NORMAL), defence applying, the weapon's element; the swing a visual; never the engine's primaryHit (B4).
     */
    @Test
    void theGoalsHitIsOursWithEveryTermFixed() throws IOException {
        List<String> g = code(Path.of("summon", "SummonGoal.java"));
        int tick = at(g, "@Override public void tick() {", 0);
        int swing = at(g, "body.swingMainHand();", tick);
        int hit = at(g, "BukkitCombatant.of(victim, ctx).handle().applyDamageAs(MobHostility.Side.SUMMON, sent,", swing);   // RESTATED 2026-12-21 (Mark): sent, Mark's price of summon.damage()
        int terms = at(g, "summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());", hit);
        int trace = at(g, "ctx.log().info(SummonTrace.hit(summon, vec(body), victim.getUniqueId(), summon.authoredDamage(),", terms);
        assertTrue(tick > 0 && swing > tick && hit > swing && terms == hit + 1 && trace > terms && trace < end(g, tick),
                "swing, then OUR hit with every term, then its line, inside tick()");
        assertTrue(g.stream().noneMatch(l -> l.contains("primaryHit(")), "never an engine hit an enchant could count");
        assertTrue(at(g, "if (d.clearDirected()) ctx.summons().clearDirected(body.getUniqueId());", tick) > tick, "F1");
    }

    /** 4b: its goal is added once the store owns it and it is tagged, keyed in OUR namespace; a restrip spares it (O3). */
    @Test
    void theGoalIsOursAndTheRestripSparesIt() throws IOException {
        List<String> s = code(Path.of("summon", "SummonService.java"));
        int tag = at(s, "body.getPersistentDataContainer().set(ctx.keys().summonOwner,", 0);
        int goal = at(s, "Bukkit.getMobGoals().addGoal(body, 0, new SummonGoal(ctx, feeds, placed[0], def, body, scaledEye[0]));", tag);
        assertTrue(tag > 0 && goal > tag, "after the tag");
        int judge = at(s, "private void judge(", 0);
        int strip = at(s, "if (!g.getKey().getNamespacedKey().getNamespace().equals(ctx.keys().summonOwner.getNamespace())) {", judge);
        assertTrue(strip > judge && at(s, "Bukkit.getMobGoals().removeGoal(mob, g);", strip) == strip + 1,
                "only a goal NOT in our namespace is removed");
        assertEquals(0, s.stream().filter(l -> l.contains("removeAllGoals(mob)") && !l.contains("Bukkit.getMobGoals().removeAllGoals(mob);")).count());
        List<String> goalFile = code(Path.of("summon", "SummonGoal.java"));
        assertTrue(at(goalFile, "return NamespacedKey.fromString(ctx.keys().summonOwner.getNamespace() + \":summon_guard\");", 0) > 0);
        List<String> p = code(Path.of("RpgPlugin.java"));
        assertTrue(at(p, "selfTestDamage, fightHits, mobDeath, summonFeeds,", 0) > 0, "the feed is in the store's composite");   // 2026-11-25: the armor wear listener follows it
        assertTrue(at(code(Path.of("listener", "RpgListeners.java")), "summons.feeds().forget(event.getPlayer().getUniqueId());", 0) > 0,
                "forgotten on his quit");
    }

    /**
     * X4(a): the ray's filter logs SIDES pass only for a refused body ON the line (the same box test vanilla runs next,
     * READ: CraftWorld.rayTraceEntities filters before testing boxes), only under trace, and still lets the ray through.
     */
    @Test
    void theRayLogsTheBodyItPassesThrough() throws IOException {
        List<String> l = code(Path.of("adapter", "PaperCombatWorld.java"));
        // RESTATED 2026-12-12 (P2, piercing): the trace both castRays run is now ONE private method, trace(), whose body is
        // castRay's old body word for word. The two public castRays only choose its body filter, so the anchor moves to it.
        int m = at(l, "private Optional<RayHit> trace(Vec3 from, Vec3 to, java.util.function.Predicate<org.bukkit.entity.Entity> live,", 0);
        int refused = at(l, "CombatSides.of(body, ctx.keys()))) return true;", m);
        int gate = at(l, "if (ctx.mobTrace().getAsBoolean() && e.getBoundingBox().expand(RAY_SIZE)", refused);
        int box = at(l, ".rayTrace(toLocation(from).toVector(), direction, distance) != null) {", gate);
        int log = at(l, "ctx.log().info(sidesPassLine(attacker, body.getUniqueId()));", box);
        int pass = at(l, "return false;", log);
        int stop = end(l, m);
        assertTrue(m > 0 && refused > m && gate > refused && box == gate + 1 && log == box + 1 && pass > log && pass < stop,
                "refused -> trace and on-the-line -> one line -> passed through, in castRay");
    }

    /**
     * R3 (the seat, 2026-11-25): the goal publishes the guard's current target into the store each tick, and the probe
     * prints OURS as target= and the body's vanilla target as vanilla_target= (SM7 read the vanilla one as ours).
     */
    @Test
    void theProbeReadsOurTargetAndKeepsTheVanillaOne() throws IOException {
        List<String> g = code(Path.of("summon", "SummonGoal.java"));
        int set = at(g, "current = d.held();", 0);
        int pub = at(g, "ctx.summons().setCurrent(body.getUniqueId(), current);", set);
        assertTrue(set > 0 && pub == set + 1, "published in the tick it is decided");
        List<String> d = code(Path.of("selftest", "SelfTestDrivers.java"));
        int probe = at(d, "private Optional<String> probeSummon(Player p, String arg) {", 0);
        int ours = at(d, "+ \" target=\" + adapters.summons().current(s.body()).map(java.util.UUID::toString).orElse(\"none\")", probe);
        int vanilla = at(d, "+ \" vanilla_target=\" + (target == null ? \"none\" : target.getUniqueId())", ours);
        assertTrue(probe > 0 && ours > probe && vanilla == ours + 2 && vanilla < end(d, probe), "ours, then the vanilla one");
    }

    /** X8: no summon outlives a run: end() removes his summons, cause CLEAR, after the restore, on every exit. */
    @Test
    void theRunsEndRemovesHisSummons() throws IOException {
        List<String> l = code(Path.of("selftest", "SelfTestRun.java"));
        int m = at(l, "private void end(String why, io.github.butterflysmp.rpg.paper.scheduler.Scheduler scheduler, boolean now,", 0);
        int restore = at(l, "String restored = snapshot.restore(", m);
        int remove = at(l, "restored += \" summons=\" + io.github.butterflysmp.rpg.paper.summon.SummonRemovals.removeAllOf(service.adapters(),", restore);
        int cause = at(l, "player.getUniqueId(), io.github.butterflysmp.rpg.core.summon.SummonRemoval.CLEAR);", remove);
        int ended = at(l, "service.ended(this);", cause);
        assertTrue(m > 0 && restore > m && remove > restore && cause == remove + 1 && ended > cause && ended < end(l, m),
                "end(): restore, then every summon of his removed (CLEAR), before ended");
        // CONTROL: every exit reaches that end (END, ABORTED, quit, server-stop all call it).
        assertTrue(at(l, "end(\"ABORTED the player left\", service.scheduler(), true, \"quit\");", 0) > 0
                && at(l, "end(\"ABORTED reason=server-stop\", inline, true, \"disable\");", 0) > 0);
    }

    /**
     * PR 5, now the ONE guard of the Bone Club's M2 (2026-11-26): a minted SUMMONER weapon, and any minted bone, is never
     * used on an entity by vanilla (READ: a bone tames a wild wolf). The decision's table is MintedBoneUseTest.
     */
    @Test
    void aSummonerWeaponTamesNothing() throws IOException {
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        int m = at(l, "public void onMintedItemEntityInteract(", 0);
        int cls = at(l, ".map(w -> w.weaponClass() == io.github.butterflysmp.rpg.core.weapon.WeaponClass.SUMMONER)", m);
        int ask = at(l, "if (held != null && io.github.butterflysmp.rpg.paper.weapon.MintedBoneUse.refuseEntityUse(", cls);
        int args = at(l, "weapon.isPresent(), held.getType().getKey().getKey(), summonerWeapon)) {", ask);
        int cancel = at(l, "event.setCancelled(true);", args);
        assertTrue(m > 0 && cls > m && ask > cls && args == ask + 1 && cancel == args + 1 && cancel < end(l, m),
                "a summoner weapon's, or a minted bone's, entity click is cancelled");
        assertEquals(-1, at(l, "public void onSummonerWeaponEntityInteract(", 0), "the old guard is gone: ONE guard");
    }

    /** The seat: "no Java names a wolf except what D1 must switch off, each behind a check of the entity's type". */
    @Test
    void noSummonCodeNamesAWolf() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN.resolve("summon"))) {
            List<String> named = files.filter(f -> f.toString().endsWith(".java")).flatMap(f -> {
                try {
                    return code(MAIN.relativize(f)).stream().filter(x -> x.contains("Wolf") || x.contains("WOLF"))
                            .map(x -> f.getFileName() + ": " + x.trim());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }).toList();
            assertEquals(List.of(), named);
        }
    }
}
