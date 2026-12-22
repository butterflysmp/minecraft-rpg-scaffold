package io.github.butterflysmp.rpg.paper.keyitem;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE EYE'S PROMPT, CHECK AND PULL, WIRED (the seat's Eye brief, piece 2, R2 to R12, and its amendment 2, 2026-12-21). The
 * decisions are pure and executed in core ({@code ReadyCheckTest}, {@code EyePromptTest}, {@code WaypointBookTest}); each
 * joint here needs a {@code Player}, and there is no MockBukkit, so they are held by SOURCE SCANS, comments stripped
 * first. Each ordering scan also asserts the {@code return} (or the branch) that makes its order mean something.
 */
class EyeWiringTest {

    private static final Path P = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(String file) throws IOException {
        return Files.readString(P.resolve(file), StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String header) {
        int at = code.indexOf(header);
        assertTrue(at >= 0, "not found: " + header);
        int open = code.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(open, i + 1);
        }
        throw new AssertionError("unbalanced: " + header);
    }

    private static String service() throws IOException {
        return code("keyitem/EyeService.java");
    }

    private static String waypoints() throws IOException {
        return code("waypoint/WaypointService.java");
    }

    /** Every index is found, and each is after the one before it. */
    private static void inOrder(String where, String... needles) {
        int last = -1;
        for (String n : needles) {
            int at = where.indexOf(n);
            assertTrue(at >= 0, "not found: " + n + "\n" + where);
            assertTrue(at > last, "out of order at: " + n + "\n" + where);
            last = at;
        }
    }

    /** body()'s ONE control (amendment 2, P2-7): on a known method it returns that method whole and stops before the next. */
    @Test
    void bodyStopsAtItsOwnMethodsEnd() throws IOException {
        String s = service();
        String cancel = body(s, "public void cancel(Player holder)");
        assertEquals("{\n        log(\"EYE cancel player=\" + holder.getName());\n    }", cancel);
        assertTrue(s.indexOf("public void confirmSoon(Player holder, String eyeId)") > s.indexOf(cancel),
                "the next member's text follows the body, outside it");
    }

    /**
     * R2 and amendment 2's P2-2: the cancelled right click opens the prompt once per click, the off hand only with an empty
     * main hand, and only for a key item that opens the dragon's fight.
     */
    @Test
    void theRightClickOpensTheHoldersPromptOnce() throws IOException {
        String use = body(code("listener/RpgListeners.java"), "public void onKeyItemUse(PlayerInteractEvent event)");
        inOrder(use, "event.setCancelled(true);", "eye.onRightClick(event.getPlayer(), event.getItem());");
        assertTrue(use.contains("EyePrompt.opensFrom(\n                    event.getHand() == org.bukkit.inventory.EquipmentSlot.HAND,\n"
                + "                    event.getPlayer().getInventory().getItemInMainHand().isEmpty(),\n                    true)) {"),
                "the hand rule, asked with the main hand's emptiness");
        String click = body(service(), "public void onRightClick(Player p, ItemStack used)");
        assertTrue(click.contains("if (def.isEmpty() || !def.get().opensFight().equals(FightFixtures.FIGHT_ID)) return;"),
                "the dragon's key only");
        inOrder(click, "if (refused(p, \"prompt\")) return;", "ctx.scheduler().onEntity(p, () -> new EyeMenu(p, EyeMenu.Mode.PROMPT, this, id).open());");
    }

    /** R2: the three questions are the book's Rift, the running check, the arena's busy test, and his world. */
    @Test
    void theRefusalAsksTheBriefsQuestions() throws IOException {
        String r = body(service(), "private boolean refused(Player p, String at)");
        assertTrue(r.contains("EyePrompt.refusal(fightLoaded.getAsBoolean(),\n                waypoints.book().rift().isPresent() || check.holder().isPresent(), arenaBusy.getAsBoolean(),\n                FightWorlds.isFightWorld(p.getWorld()));"));
        inOrder(r, "if (no.isEmpty()) return false;", "WaypointService.tell(p, no.get());", "return true;");
        assertTrue(code("RpgPlugin.java").contains("fightFixtures::loaded, fightFixtures::arenaBusy);"), "openRift's own two tests");
    }

    /**
     * Amendment 2's P2-1 a and P2-4: the Confirm asks R2 again and checks the Eye, then starts the check and opens NO Rift.
     * Nobody to ask ends the check at once (and returns); otherwise the countdown is armed BEFORE any screen opens.
     */
    @Test
    void theConfirmStartsTheCheckAndOpensNoRift() throws IOException {
        String c = body(service(), "void confirm(Player holder, String eyeId)");
        assertFalse(c.contains("openEyeRift"), "no Rift at Confirm");
        inOrder(c, "if (!holder.isOnline() || refused(holder, \"confirm\")) return;", "if (!holds(holder, eyeId)) {",
                "check.start(h, asked);", "if (asked.isEmpty()) {", "check.poll().ifPresent(this::ended);\n            return;\n        }",
                "int mine = ++run;", "ctx.scheduler().onGlobalLater(() -> second(mine), SECOND_TICKS);",
                "show(mp, EyeMenu.Mode.MEMBER);", "show(holder, EyeMenu.Mode.WAITING);");
        assertTrue(c.contains("if (!holds(holder, eyeId)) {\n            WaypointService.tell(holder, EyeWords.RIFT_NOT_OPENED);\n"
                + "            log(\"EYE refused player=\" + holder.getName() + \" at=confirm why=no-eye\");\n            return;"),
                "no Eye: told R4's line (amendment 3, Q3), logged, and nothing starts");
        assertTrue(c.contains("EyePrompt.asked(members, h, id -> Bukkit.getPlayer(id) != null, EyeService::deadNow);"),
                "the online, living others (P2-3)");
        assertTrue(body(waypoints(), "public Optional<Waypoint> openEyeRift(Player holder)")
                .contains("book.openRift(holder.getUniqueId(), true);"), "the dev command's book call, with the dragon");
    }

    /** R9: every screen opens by Menu.open (openInventory: the old screen closes by Esc's own path). */
    @Test
    void theScreensOpenByTheHousesOpen() throws IOException {
        assertTrue(body(service(), "private void show(Player p, EyeMenu.Mode mode)").contains("menu.open();"));
        String menu = code("menu/EyeMenu.java");
        assertTrue(menu.contains("protected Set<Integer> inputSlots() {\n        return Set.of();"), "no slot takes an item");
        assertTrue(menu.contains("protected boolean acceptsInput(ItemStack cursor) {\n        return false;"));
        String close = body(menu, "protected void onClose(InventoryCloseEvent.Reason reason)");
        assertEquals("{\n        \n        \n        if (mode == Mode.MEMBER) service.choose(viewer, Choice.OPT_OUT, \"closed\");\n    }",
                close, "a member's close is his opt out; the holder's screens do nothing on close");
    }

    /**
     * Amendment 2's P2-1 b: during the check the holder is looked at each second and at each choice; lost (offline, dead,
     * no Eye) ends it, RETURNING before any member is read or the end polled. Quit and death end it at once.
     */
    @Test
    void theHoldersLossEndsTheCheckWithNobodyPulled() throws IOException {
        String s = service();
        String step = body(s, "private void step()");
        inOrder(step, "Optional<EyePrompt.Lost> lost = lostNow(Bukkit.getPlayer(h.get()), checkEye);",
                "if (lost.isPresent()) {\n            abandon(lost.get());\n            return;\n        }",
                "EyePrompt.memberGone(", "check.poll().ifPresent(this::ended);");
        assertTrue(body(s, "private void record(UUID who, Choice choice, String how)")
                .contains("ctx.scheduler().onGlobal(() -> { if (mine == run) step(); });"), "at each choice");
        assertTrue(body(s, "private void second(int mine)").contains("step();"), "each second");
        assertTrue(body(s, "private Optional<EyePrompt.Lost> lostNow(Player holder, String id)")
                .contains("return EyePrompt.lost(online, online && holder.isDead(), online && holds(holder, id));"));
        String lose = body(s, "private void lose(UUID h, List<UUID> asked, EyePrompt.Lost why, String at)");
        assertTrue(lose.contains("WaypointService.tell(p, EyeWords.RIFT_NOT_OPENED);"), "each told R4's line");
        assertFalse(lose.contains("pull("), "nobody is pulled");
        String listeners = code("listener/RpgListeners.java");
        assertTrue(body(listeners, "public void onEyeQuit(PlayerQuitEvent event)").contains("eye.onQuit(event.getPlayer());"));
        assertTrue(body(listeners, "public void onEyeDeath(PlayerDeathEvent event)").contains("eye.onDeath(event.getPlayer());"));
    }

    /**
     * Amendment 2's P2-1 c: at the check's end, on one tick: logged, then the holder and R2 asked again (core's atCheckEnd),
     * whose stop RETURNS; then the Rift opens with the dragon (a refusal by the book also returns); then the pull.
     */
    @Test
    void theEndVerifiesTheHolderAsksAgainThenOpensTheRiftThenPulls() throws IOException {
        String e = body(service(), "private void ended(ReadyCheck.Ended e)");
        inOrder(e, "log(\"EYE end how=\"", "Optional<EyePrompt.Stop> stop = EyePrompt.atCheckEnd(",
                "if (stop.isPresent()) {\n            stopAtEnd(e.holder(), asked, stop.get());\n            return;\n        }",
                "Optional<Waypoint> rift = waypoints.openEyeRift(holder);",
                "if (rift.isEmpty()) {\n            stopAtEnd(e.holder(), asked, new EyePrompt.Stop(\"REFUSED\", EyeWords.BUSY));\n            return;\n        }",
                "group.add(holder);", "for (UUID id : e.pulled().subList(1, e.pulled().size())) {",
                "Optional<String> skip = EyePrompt.notPulled(here, here && p.isDead(), parties.get().sameParty(e.holder(), id));",
                "if (skip.isPresent()) log(\"EYE pull skipped player=\" + PartyService.name(id) + \" why=\" + skip.get());\n"
                        + "            else group.add(p);",
                "pullPending = true;", "waypoints.pull(group, this);");
        assertTrue(e.contains("fightLoaded.getAsBoolean(), waypoints.book().rift().isPresent(), arenaBusy.getAsBoolean(),"),
                "R2's questions, with the Rift's presence");
        assertEquals(2, e.split("group\\.add\\(", -1).length - 1, "control: the holder and an accepter who passed, nobody else");
        String stop = body(service(), "private void stopAtEnd(UUID h, List<UUID> asked, EyePrompt.Stop s)");
        inOrder(stop, "if (!s.why().equals(\"REFUSED\")) {\n            lose(h, asked, EyePrompt.Lost.valueOf(s.why()), \"end\");\n            return;\n        }",
                "WaypointService.tell(p, s.line());");
    }

    /**
     * Amendment 2's P2-1 d and e: every door call that can become the Rift's first arrival is asked first (a refusal
     * RETURNS, sending nobody); a pull nobody arrived by removes the Rift and tells the Eye, which keeps it.
     */
    @Test
    void theFirstDoorCallIsGatedAndAnEmptyPullRemovesTheRift() throws IOException {
        String first = body(waypoints(), "private void pullFirst(java.util.Deque<Player> waiting, Waypoint w, RiftDoor door, PullWatch watch)");
        // Amendment 3, Q1: the gate comes FIRST, so a Refused first arrival (the fight's start refused because the holder
        // was lost) reaches it again before anything else; the door's question is the holder's, read on the start's tick.
        assertTrue(first.startsWith("{\n        if (!watch.mayCallFirst()) return;\n        Player p = waiting.poll();\n"), first);
        inOrder(first, "if (p == null) {", "book.removeRift()", "watch.nobodyArrived(w.id());\n            return;\n        }",
                "Reserve.Held held = reserveForPull(p, w);", "door.enter(p, w.withDragon(), watch::mayStart,");
        assertTrue(body(service(), "public boolean mayStart()")
                .contains("return eyeHolder != null && lostNow(Bukkit.getPlayer(eyeHolder), eyeId).isEmpty();"), "EyePrompt.lost, on that tick");
        String pull = body(waypoints(), "public void pull(List<Player> group, PullWatch watch)");
        assertTrue(pull.contains("if (r.isPresent()) watch.nobodyArrived(r.get().id());\n            else watch.noRift();\n            return;"),
                "Q5: the no-rift road ends the pull too");
        String none = body(service(), "public void noRift()");
        inOrder(none, "pullPending = false;", "riftId = -1;", "log(\"EYE kept player=\"");
        String gate = body(service(), "public boolean mayCallFirst()");
        inOrder(gate, "Optional<EyePrompt.Lost> lost = lostNow(Bukkit.getPlayer(eyeHolder), eyeId);",
                "if (lost.isEmpty()) return true;", "lose(eyeHolder, pullAsked, lost.get(), \"pull\");\n        return false;");
        String lose = body(service(), "private void lose(UUID h, List<UUID> asked, EyePrompt.Lost why, String at)");
        assertTrue(lose.contains("boolean removed = riftId >= 0 && waypoints.book().find(riftId).isPresent() && waypoints.book().removeRift();"),
                "the pull's Rift is removed");
        String kept = body(service(), "public void nobodyArrived(long rift)");
        inOrder(kept, "if (rift != riftId) return;", "pullPending = false;", "riftId = -1;", "log(\"EYE kept player=\"");
        assertFalse(kept.contains("takeOne"), "the Eye is kept");
    }

    /**
     * R5: the first of the group goes alone; the rest from INSIDE its arrival, on that tick, each holding a use: confirmed
     * on arrival, released on a refusal. A refused first hands "first" to the next (asked at the gate again).
     */
    @Test
    void theGroupArrivesTogetherThroughTheDoor() throws IOException {
        String first = body(waypoints(), "private void pullFirst(java.util.Deque<Player> waiting, Waypoint w, RiftDoor door, PullWatch watch)");
        inOrder(first, "case Arrival.Entered e -> {", "arrivedByPull(p, w, held, e);", "for (Player q : rest) pullOne(q, w, door);",
                "case Arrival.Refused f -> {", "refusedByPull(p, held, f);", "pullFirst(new java.util.ArrayDeque<>(rest), w, door, watch);");
        assertTrue(first.contains("if (held == null) {\n            pullFirst(waiting, w, door, watch);\n            return;\n        }"),
                "a refused reserve hands first to the next, through the gate");
        String w = waypoints();
        assertTrue(body(w, "private void arrivedByPull(Player p, Waypoint w, Reserve.Held held, Arrival.Entered e)")
                .contains("book.confirm(held);"));
        assertTrue(body(w, "private void refusedByPull(Player p, Reserve.Held held, Arrival.Refused f)")
                .contains("book.release(held);"));
        assertTrue(body(w, "private Reserve.Held reserveForPull(Player p, Waypoint w)")
                .contains("book.reserve(w.id(), p.getUniqueId(), ctx.allegiance());"));
        assertFalse(body(w, "private void refusedByPull(Player p, Reserve.Held held, Arrival.Refused f)").contains("tell("),
                "the door already told him its own line");
    }

    /**
     * Amendment 4, R1: an arrival by the pull whose Rift was removed meanwhile (an op's {@code /rpg fight rift remove}, or
     * the selftest's clearFor, in an End world's 4 ticks) is told to the watch, and the rest are not sent. The watch ends
     * the pull, warns {@code EYE unpaid ... why=rift-removed}, takes no Eye and tells nobody. A SOURCE SCAN: the pull and
     * the watch both need a live server (no MockBukkit here), as every other scan in this class.
     */
    @Test
    void anArrivalWhoseRiftWasRemovedEndsThePullUnpaid() throws IOException {
        String first = body(waypoints(), "private void pullFirst(java.util.Deque<Player> waiting, Waypoint w, RiftDoor door, PullWatch watch)");
        String entered = body(first, "case Arrival.Entered e -> {");
        inOrder(entered, "boolean gone = book.find(w.id()).isEmpty();", "arrivedByPull(p, w, held, e);",
                "if (gone) watch.riftGone(w.id(), p.getName());\n                    else for (Player q : rest) pullOne(q, w, door);");
        String gone = body(service(), "public void riftGone(long rift, String arrived)");
        inOrder(gone, "if (rift != riftId) return;", "pullPending = false;", "riftId = -1;",
                "warn(\"EYE unpaid player=\" + PartyService.name(eyeHolder) + \" arrived=\" + arrived + \" eye=\" + eyeId + \" rift=\" + rift\n"
                        + "                + \" why=rift-removed: the fight began without its Eye\");");
        assertFalse(gone.contains("takeOne") || gone.contains("tell("), "no Eye taken, nobody told");
    }

    /** Amendment 3, Q7: pullOne is called once, from INSIDE the first's Entered arrival. Control: the counter, on a known name. */
    @Test
    void pullOneIsCalledOnlyFromInsideAnArrival() throws IOException {
        String w = waypoints();
        assertEquals(3, w.split("reserveForPull\\(", -1).length - 1, "control: its definition, pullFirst's call and pullOne's");
        assertEquals(2, w.split("pullOne\\(", -1).length - 1, "its definition and one call");
        String first = body(w, "private void pullFirst(java.util.Deque<Player> waiting, Waypoint w, RiftDoor door, PullWatch watch)");
        String entered = body(first, "case Arrival.Entered e -> {");
        assertTrue(entered.contains("for (Player q : rest) pullOne(q, w, door);"), "the one call is in the Entered case");
    }

    /** Amendment 3, Q7: takeOne has exactly one caller, firstArrival. Control: the counter, on a known name. */
    @Test
    void takeOneHasOneCallerFirstArrival() throws IOException {
        String s = service();
        assertEquals(3, s.split("slotOf\\(", -1).length - 1, "control: its definition, holds' call and takeOne's");
        assertEquals(2, s.split("takeOne\\(", -1).length - 1, "its definition and one call");
        assertTrue(body(s, "public void firstArrival(long rift)").contains("takeOne(holder, eyeId)"), "the one call");
    }

    /**
     * Amendment 2's P2-1 f: while his pull is pending, a drop of his key item is cancelled (the drop key, and a drag out of
     * the window: both raise PlayerDropItemEvent, READ in the 26.3 server jar) and logged.
     */
    @Test
    void hisEyeCannotBeDroppedWhileHisPullIsPending() throws IOException {
        String drop = body(code("listener/RpgListeners.java"), "public void onEyeDrop(PlayerDropItemEvent event)");
        inOrder(drop, "if (eye != null && eye.refusesDrop(event.getPlayer(), event.getItemDrop().getItemStack())) {",
                "event.setCancelled(true);", "event.getPlayer().updateInventory();");
        String s = service();
        String refuses = body(s, "public boolean refusesDrop(Player p, ItemStack item)");
        inOrder(refuses, "if (!EyePrompt.refusesDrop(pullPending && p.getUniqueId().equals(eyeHolder), KeyItems.isKeyItem(item, ctx.keys()))) return false;",
                "log(\"EYE drop refused player=\"", "return true;");
        assertTrue(body(s, "public void firstArrival(long rift)").contains("pullPending = false;"), "until the first arrival");
        assertTrue(body(s, "private void lose(UUID h, List<UUID> asked, EyePrompt.Lost why, String at)").contains("pullPending = false;"));
    }

    /** R6, R7 and P2-1 g: every Rift's first arrival shrinks the window, logged, then ONE Eye is taken; none found WARNS. */
    @Test
    void theFirstArrivalShrinksTheWindowAndTakesOneEye() throws IOException {
        String bind = body(waypoints(), "private void bindArrival(Waypoint w, Arrival.Entered e, String player, String via)");
        inOrder(bind, "if (book.riftStarted(e.instance(), placeOf(e.at()))) {", "logAlways(\"RIFT window id=\"", "firstArrival.accept(w.id());");
        assertTrue(code("RpgPlugin.java").contains("waypoints.bindFirstArrival(eye::firstArrival);"));
        String taken = body(service(), "public void firstArrival(long rift)");
        inOrder(taken, "if (rift != riftId || eyeTaken) return;", "takeOne(holder, eyeId)",
                "if (took) log(\"EYE taken player=\" + who + \" eye=\" + eyeId + \" rift=\" + rift);\n"
                        + "        else warn(\"EYE unpaid player=\" + who + \" eye=\" + eyeId + \" rift=\" + rift + \": the fight began without its Eye\");");
        assertFalse(service().contains("took="), "Q6: no EYE taken line says took=");
        assertTrue(body(service(), "private void warn(String line)").contains("ctx.log().warning(line + \" tick=\" + Bukkit.getCurrentTick());"));
        String one = body(service(), "private boolean takeOne(Player p, String id)");
        assertTrue(one.contains("if (it.getAmount() <= 1) p.getInventory().setItem(slot, null);"));
        assertTrue(one.contains("else it.setAmount(it.getAmount() - 1);"), "exactly one");
    }

    /** R11: one countdown task through the Scheduler that ends with the check; nothing static and mutable. */
    @Test
    void theCountdownIsOneSchedulerTaskThatEndsWithTheCheck() throws IOException {
        String s = service();
        assertFalse(s.contains("Bukkit.getScheduler") || s.contains("BukkitRunnable"));
        // Amendment 3, Q4: the next second is armed BEFORE the work, so a throw in step or refresh (the global scheduler
        // catches it, logs it and drops the one-shot task: READ, FoliaGlobalRegionScheduler$GlobalScheduledTask.run) can
        // never leave a check that does not end. The whole body, so nothing sits between.
        assertEquals("{\n        if (mine != run || check.holder().isEmpty()) return;\n"
                + "        ctx.scheduler().onGlobalLater(() -> second(mine), SECOND_TICKS);\n"
                + "        step();\n        if (mine != run || check.holder().isEmpty()) return;\n        refresh();\n    }",
                body(s, "private void second(int mine)"));
        assertEquals(20, EyeService.SECOND_TICKS, "once a second");
        for (String line : s.split("\n")) {
            if (line.contains(" static ") && !line.contains("(")) assertTrue(line.contains(" final "), line);
        }
    }

    /** R12: the always-on lines, each written by the code that does the thing. */
    @Test
    void everyStepIsLogged() throws IOException {
        String s = service();
        for (String l : new String[]{"\"EYE prompt player=\"", "\"EYE refused player=\"", "\"EYE check start holder=\"",
                "\"EYE choice player=\"", "\"EYE end how=\"", "\"EYE lost holder=\"", "\"EYE taken player=\"",
                "\"EYE cancel player=\"", "\"EYE kept player=\"", "\"EYE drop refused player=\"", "\"EYE unpaid player=\"",
                "\"EYE pull skipped player=\""}) {
            assertTrue(s.contains(l), l);
        }
        assertTrue(body(s, "private void log(String line)").contains("ctx.log().info(line + \" tick=\" + Bukkit.getCurrentTick());"),
                "always on, never behind the trace switch");
        String w = waypoints();
        for (String l : new String[]{"\"RIFT open by=eye player=\"", "\"RIFT window id=\"", "\"EYE arrived player=%s",
                "\"EYE refused player=\"", "\"EYE pull refused", "\"EYE pull nobody-arrived rift=\""}) {
            assertTrue(w.contains(l), l);
        }
    }
}
