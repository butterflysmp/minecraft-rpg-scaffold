package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F11 (the seat's brief, 2026-12-18): THE REWARD'S WIRING, which sits behind a real server, pinned from the source with
 * comments stripped and each method bounded structurally, as {@code FightEndSourceTest} pins the fight's end. The pure
 * half (who, one roll each, the lines) is core's {@code FightRewardsTest}; the loader's half is
 * {@code FightRewardLoaderTest}.
 */
class FightRewardWiringSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String strip(String src) {
        src = src.replace("\r\n", "\n").replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String code(String file) throws IOException {
        return strip(Files.readString(PAPER.resolve(file)));
    }

    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int to = code.length();
        for (String next : new String[] {"@Override", "@EventHandler", "\n    public ", "\n    private ", "\n    void ",
                "\n    static ", "\n    String "}) {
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

    /**
     * PAID IN onDragonDeath, ONCE, BEFORE THE RETURN IS SCHEDULED: the won guard first (it makes the death single), then
     * the pay, then the return's onRegionLater. payRewards has exactly one caller, this one.
     */
    @Test
    void paidInOnDragonDeath_once_afterTheWonGuard_beforeTheReturnIsScheduled() throws IOException {
        String c = code("fight/FightInstance.java");
        String death = body(c, "private void onDragonDeath(EntityDeathEvent event)");
        int guard = death.indexOf("if (won) return;");
        int set = death.indexOf("won = true;");
        int pay = death.indexOf("payRewards();");
        int ret = death.indexOf("adapters.scheduler().onRegionLater(centre,");
        assertTrue(guard >= 0 && set > guard && pay > set && ret > pay, "guard, won, pay, then the return: " + death);
        assertEquals(1, count(death, "payRewards();"), "paid once in the death");
        assertEquals(2, count(c, "payRewards()"), "one call and the declaration, nowhere else");
        assertTrue(death.contains("try { payRewards(); } catch (RuntimeException e) {"), "a throw cannot stop the return");
    }

    /** Who and the roll are core's: the site's entrants and downed, gathered into candidates, one roll per payee. */
    @Test
    void whoAndTheRollAreCores() throws IOException {
        String pay = body(code("fight/FightInstance.java"), "private void payRewards()");
        assertTrue(pay.contains("java.util.Set<UUID> entrants = site.entrants();"), pay);
        assertTrue(pay.contains("java.util.Set<UUID> downed = site.downed();"), pay);
        assertTrue(pay.contains("FightRewards.payees(candidates)"), pay);
        assertTrue(pay.contains("FightRewards.roll("), pay);
        assertTrue(pay.contains("for (Player p : world.getPlayers()) {")
                && pay.contains("if (entrants.contains(p.getUniqueId())) continue;"), "an onlooker is a non-entrant candidate");
        assertTrue(pay.contains("FightRewards.summaryLine(t, entrants.size(), paid, held)"), pay);
        assertEquals(1, count(pay, "deliverReward("), "one delivery per roll");
    }

    /**
     * MINTED BY WorldDropMint.mintFor, AND NEVER DROPPED IN THE ARENA WORLD: in the fight's world what fits goes in and
     * the rest is HELD; MenuSafety (whose give drops at his feet) is reached only outside it.
     */
    @Test
    void mintedByMintFor_andTheOverflowInTheArenaIsHeldNeverDropped() throws IOException {
        String d = body(code("fight/FightInstance.java"), "private io.github.butterflysmp.rpg.core.fight.FightRewards.Delivery deliverReward(");
        assertTrue(d.contains("io.github.butterflysmp.rpg.paper.loot.WorldDropMint.mintFor(def.get(), p, adapters)"), d);
        assertEquals(1, count(d, "mintFor("), "one mint per payee");
        // RESTATED 2026-12-18 (amendment 1, D2): ANY fight world holds, not only this one. Was "if (p.getWorld() == world) {".
        assertFalse(d.contains("p.getWorld() == world"), "this world alone no longer decides: " + d);
        int in = d.indexOf("if (FightWorlds.isFightWorld(p.getWorld())) {");
        int out = d.indexOf("} else {", in);
        assertTrue(in >= 0 && out > in, d);
        String arena = d.substring(in, out);
        assertTrue(arena.contains("p.getInventory().addItem(item)"), arena);
        assertTrue(arena.contains("rewardHook.hold(p, rest, def.get());"), arena);
        assertFalse(arena.contains("MenuSafety") || arena.contains("dropItem"), "nothing dropped in the arena: " + arena);
        assertTrue(d.substring(out).contains("MenuSafety.give(p, item)"), "outside it, as anywhere else");
        assertFalse(d.contains("dropItem"), d);
    }

    /** THE HELD REWARD HANDED OVER ON EVERY RETURN: returnPlayer after its teleport, the disable's, and a respawn's. */
    @Test
    void theHeldRewardIsHandedOverOnReturn() throws IOException {
        String c = code("fight/FightFixtures.java");
        String ret = body(c, "private void returnPlayer(Player p, String why)");
        // RESTATED 2026-12-18 (amendment 1, D1): the why now carries the teleport's outcome. Was "... handOverHeld(p, why)));".
        assertTrue(ret.contains("p.teleportAsync(to).whenComplete((moved, error) -> adapters.scheduler().onEntity(p, ()"
                + " -> handOverHeld(p,"), ret);
        assertTrue(ret.contains("FightRewards.afterTeleport(why, Boolean.TRUE.equals(moved),"), ret);
        assertTrue(body(c, "private void endArena(ArenaFight a, boolean now)").contains("handOverHeld(p, \"end-disable\");"));
        assertTrue(body(c, "public void onPlayerRespawn(PlayerRespawnEvent event)")
                .contains("adapters.scheduler().onEntityLater(p, () -> handOverHeld(p, \"died\"), 1);"));
        String hand = body(c, "private void handOverHeld(Player p, String why)");
        // RESTATED 2026-12-18 (amendment 1, D1): the hand/keep decision is core's. Was an inline "!p.isOnline()" test.
        assertTrue(hand.contains("FightRewards.handOver(p.isOnline(),")
                && hand.contains("FightWorlds.isFightWorld(p.getWorld())"), "never handed over inside a fight world: " + hand);
        assertTrue(hand.contains("io.github.butterflysmp.rpg.paper.menu.MenuSafety.give(p, h.item());"), hand);
        // startArena holds two anonymous hooks, whose @Override lines would end body(): bounded by its own statements.
        int start = c.indexOf("private ArenaFight startArena(");
        String arena = c.substring(start, c.indexOf("return a;", start));
        assertTrue(arena.contains("started.rewardHook(new FightInstance.RewardHook() {"), arena);
        assertTrue(c.contains("heldRewards.computeIfAbsent(who.getUniqueId(), k -> new ArrayList<>())"), "held by the holder");
        // RESTATED 2026-12-18 (amendment 1, D1): was 4, "the declaration and three returns". Now the declaration, the
        // return's completion, the disable, the respawn, the settled join and the world change.
        assertEquals(6, count(c, "handOverHeld("), "the declaration and five triggers");
    }

    /**
     * AMENDMENT 1, D1 (the seat, 2026-12-18): A HELD REWARD IS HANDED OVER AT THE FIRST MOMENT ITS OWNER IS ONLINE AND
     * NOT IN A FIGHT WORLD. The three triggers beyond the return, each on its existing handler, each unconditional of a
     * saved fight return, and each reached from the one registration point (RpgListeners) with no condition in front.
     */
    @Test
    void aHeldRewardHasASecondChance_join_worldChange_respawn() throws IOException {
        String c = code("fight/FightFixtures.java");
        String join = body(c, "public void onJoinSettled(Player p)");
        int noReturn = join.indexOf("if (back.isEmpty()) {");
        int login = join.indexOf("handOverHeld(p, \"login\");");
        assertTrue(noReturn >= 0 && login > noReturn && join.indexOf("return;", noReturn) > login,
                "a settled join with no return hands over: " + join);
        String world = body(c, "public void onWorldChange(Player p, World from)");
        int spectator = world.indexOf("returnPlayer(p, \"spectator-left\");");
        int change = world.indexOf("handOverHeld(p, \"world-change\");");
        assertTrue(spectator >= 0 && change > spectator, "every world change, after the down-spectator loop: " + world);
        assertEquals(1, count(world, "handOverHeld("), world);
        String respawn = body(c, "public void onPlayerRespawn(PlayerRespawnEvent event)");
        int held = respawn.indexOf("if (heldRewards.containsKey(p.getUniqueId())) {");
        int arena = respawn.indexOf("if (arenaHolding(p.getUniqueId()) != null) return;");
        int noBack = respawn.indexOf("if (back.isEmpty()) return;");
        assertTrue(held >= 0 && held < arena && held < noBack, "every respawn, before either early return: " + respawn);
        String l = strip(Files.readString(PAPER.resolve("listener/RpgListeners.java")));
        assertTrue(body(l, "public void onFightWorldLeft(org.bukkit.event.player.PlayerChangedWorldEvent event)")
                .contains("fights.onWorldChange(event.getPlayer(), event.getFrom());"), "the world change's handler");
        assertTrue(body(l, "public void onJoin(PlayerJoinEvent event)")
                .contains("() -> fights.onJoinSettled(fightJoiner)));"), "the join's handler");
        assertTrue(body(l, "public void onPlayerRespawn(PlayerRespawnEvent event)").contains("fights.onPlayerRespawn(event);"),
                "the respawn's handler");
    }

    /** AMENDMENT 1, D3: item by item, by core's handOverEach; a throw leaves the remainder held and logs one warning. */
    @Test
    void theHandOverIsItemByItem() throws IOException {
        String hand = body(code("fight/FightFixtures.java"), "private void handOverHeld(Player p, String why)");
        assertTrue(hand.contains("FightRewards.handOverEach(list,"), hand);
        assertFalse(hand.contains("heldRewards.remove(p.getUniqueId());\n        for"), "the list is not removed before the loop");
        int each = hand.indexOf("FightRewards.handOverEach(list,");
        int remove = hand.indexOf("heldRewards.remove(p.getUniqueId());");
        assertTrue(remove > each && hand.contains("if (list.isEmpty()) heldRewards.remove(p.getUniqueId());"),
                "only an emptied list leaves the map, after the hand-over: " + hand);
        assertEquals(1, count(hand, "heldRewards.remove("), hand);
        assertTrue(hand.contains("} catch (RuntimeException e) {") && hand.contains("FIGHT reward-handover failed"), hand);
    }

    /** AMENDMENT 1, D4: a named reward with no arena says so; an absent key stays silent. */
    @Test
    void aRewardWithNoArenaIsNeverSilent() throws IOException {
        String pay = body(code("fight/FightInstance.java"), "private void payRewards()");
        int absent = pay.indexOf("if (reward.isEmpty()) return;");
        int none = pay.indexOf("FightRewards.noneLine(t, \"no-arena\")");
        assertTrue(absent >= 0 && none > absent, pay);
        assertFalse(pay.contains("rewardHook == null) return;"), "never a silent return on a missing hook: " + pay);
    }

    /** The plugin passes the cascade to the fight loader and the gear to the fixtures: no second registry. */
    @Test
    void thePluginWiresTheCascadeAndTheGear() throws IOException {
        String p = strip(Files.readString(PAPER.resolve("RpgPlugin.java")));
        assertTrue(p.contains("id -> mobs.find(id).isPresent(), RpgPlugin::soundKnown, mobs::find, this::lootSource)"), "the"
                + " fight loader asks the loaded cascade");
        assertTrue(p.indexOf("this.loot = new io.github.butterflysmp.rpg.paper.content.LootLoader(")
                < p.indexOf("this.fights = new io.github.butterflysmp.rpg.paper.content.FightLoader("), "loot loads first");
        assertTrue(p.contains("fightFixtures.bindRewardGear(this::gearDefinition);"), p.length() + "");
        assertTrue(body(p, "private java.util.Optional<io.github.butterflysmp.rpg.paper.content.LootContent.Source> lootSource(")
                .contains("for (io.github.butterflysmp.rpg.paper.content.LootContent c : loot.values())"), "the one loot map");
        assertTrue(code("fight/ArenaSite.java").contains("@Override public Set<UUID> entrants()"), "the site's entrants");
    }
}
