package io.github.butterflysmp.rpg.paper.keyitem;

import io.github.butterflysmp.rpg.core.keyitem.EyePrompt;
import io.github.butterflysmp.rpg.core.keyitem.EyeWords;
import io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition;
import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.core.waypoint.ReadyCheck;
import io.github.butterflysmp.rpg.core.waypoint.ReadyCheck.Choice;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.fight.FightFixtures;
import io.github.butterflysmp.rpg.paper.fight.FightWorlds;
import io.github.butterflysmp.rpg.paper.menu.EyeMenu;
import io.github.butterflysmp.rpg.paper.party.PartyService;
import io.github.butterflysmp.rpg.paper.waypoint.WaypointService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * THE EYE OF ENDERMAN'S PROMPT, READY CHECK AND PULL (the seat's Eye brief, piece 2, R2 to R12, and its amendment 2,
 * 2026-12-21). Ben: "Holder opens, members can accept or opt out. There will be a 30 second timer to allow all players to
 * have time to accept or opt out. IF all party memebrs choose before the timer runs out, all party members that accept
 * are pulled into the arena at the same time."
 *
 * <ol>
 *   <li>R2: his right click with our Eye opens HIS prompt, unless no fight is loaded, a Rift is open (or a check runs), an
 *       arena fight runs or is prepared, or he stands in a fight world: then one chat line, and the Eye stays.</li>
 *   <li>R3, amendment 2's P2-1 a: his Confirm asks R2 again, checks he holds the Eye, and starts the check. NO Rift opens
 *       then. Every OTHER member of his party online and alive then is asked; he waits on his own screen. Nobody to ask:
 *       the check ends at once.</li>
 *   <li>R4, P2-1 b: choices are final; a close, the deadline, a quit or leaving the party is an opt out. The holder lost
 *       (quit, death, no Eye), looked at each second and at each choice, ends it with nobody pulled; all are told one
 *       line.</li>
 *   <li>P2-1 c: at the check's END, on one tick: the holder verified, then R2 asked again, then the Rift opened WITH THE
 *       DRAGON ({@link WaypointService#openEyeRift}), then the pull ({@link WaypointService#pull}) of the holder and each
 *       accepter who on that tick is online, alive and still in his party (amendment 3, Q2).</li>
 *   <li>P2-1 d to f: no door call that can become the Rift's first arrival is made unless the holder is online, alive and
 *       holds the Eye on that tick ({@link #mayCallFirst}), and the fight asks it again on the tick it STARTS the arena
 *       ({@link #mayStart}, amendment 3, Q1); a pull nobody arrived by removes the Rift and keeps the Eye
 *       ({@link #nobodyArrived}); while it is pending he cannot drop an Eye ({@link #refusesDrop}).</li>
 *   <li>R6: ONE Eye is taken from the holder when the Rift's FIRST player arrives, whoever it is, on the tick the arena
 *       started; never before. None found can only be a bug: a WARNING, {@code EYE unpaid}.</li>
 * </ol>
 *
 * <p><b>THREADS (R11).</b> Every method runs on the main thread: events, a menu's click and close, and the countdown, which
 * is ONE task through {@code Scheduler.onGlobalLater}, re-armed each second while its check runs and dropped when it ends
 * (a stale re-arm sees a newer run number and stops). In memory only: nothing is stored against a party, and nothing here
 * is static.
 */
public final class EyeService implements WaypointService.PullWatch {

    /** The countdown's period: once a second (R3). */
    static final long SECOND_TICKS = 20;

    private final AdapterContext ctx;
    private final WaypointService waypoints;
    private final Supplier<PartyBook> parties;
    private final Function<String, Optional<KeyItemDefinition>> keyItems;
    private final BooleanSupplier fightLoaded;
    private final BooleanSupplier arenaBusy;
    private final ReadyCheck check = new ReadyCheck(() -> Bukkit.getCurrentTick());

    /** The running check's Eye: the key item id its holder must still hold (R4). */
    private String checkEye;

    // THE EYE'S RIFT, opened at the check's end: whose Eye pays, and whether it has (R6). Kept past the check, since the
    // first arrival comes 4 ticks after the pull's first door call. Cleared by a pull nobody arrived by, a pull that found
    // no Rift, or a loss.
    private long riftId = -1;
    private UUID eyeHolder;
    private String eyeId;
    private boolean eyeTaken;
    /** From the pull's start until its first arrival or its end (P2-1 f): his Eye cannot be dropped. */
    private boolean pullPending;
    /** Everyone the check asked, told R4's line if the pull's gate finds him lost (P2-1 d). */
    private List<UUID> pullAsked = List.of();

    /** The running check's open screens, by viewer. Emptied when the check ends. */
    private final Map<UUID, EyeMenu> screens = new HashMap<>();
    /** The countdown's run number: a re-arm whose number is not this one stops (R11, one task that ends with the check). */
    private int run;

    public EyeService(AdapterContext ctx, WaypointService waypoints, Supplier<PartyBook> parties,
                      Function<String, Optional<KeyItemDefinition>> keyItems, BooleanSupplier fightLoaded,
                      BooleanSupplier arenaBusy) {
        this.ctx = ctx;
        this.waypoints = waypoints;
        this.parties = parties;
        this.keyItems = keyItems;
        this.fightLoaded = fightLoaded;
        this.arenaBusy = arenaBusy;
    }

    // ------------------------------------------------------------------------------------------------ R2, the prompt

    /** E5 then R2: a right click with a key item of ours, in the hand that opens (EyePrompt.opensFrom decided). */
    public void onRightClick(Player p, ItemStack used) {
        Optional<KeyItemDefinition> def = KeyItems.keyItemId(used, ctx.keys()).flatMap(keyItems);
        if (def.isEmpty() || !def.get().opensFight().equals(FightFixtures.FIGHT_ID)) return;
        if (refused(p, "prompt")) return;
        log("EYE prompt player=" + p.getName() + " eye=" + def.get().id());
        String id = def.get().id();
        ctx.scheduler().onEntity(p, () -> new EyeMenu(p, EyeMenu.Mode.PROMPT, this, id).open());
    }

    /** R2's three questions, asked at the click and again at Confirm; a refusal is told in one line and logged. */
    private boolean refused(Player p, String at) {
        Optional<Msg> no = EyePrompt.refusal(fightLoaded.getAsBoolean(),
                waypoints.book().rift().isPresent() || check.holder().isPresent(), arenaBusy.getAsBoolean(),
                FightWorlds.isFightWorld(p.getWorld()));
        if (no.isEmpty()) return false;
        WaypointService.tell(p, no.get());
        log("EYE refused player=" + p.getName() + " at=" + at + " why=\"" + no.get().text() + "\"");
        return true;
    }

    // ------------------------------------------------------------------------------------------------ R3, the Confirm

    /** R2: the prompt's Cancel does nothing and keeps the Eye; logged. */
    public void cancel(Player holder) {
        log("EYE cancel player=" + holder.getName());
    }

    /** The prompt's Confirm, from inside its click: hops a tick first (never open a screen from inside a click). */
    public void confirmSoon(Player holder, String eyeId) {
        ctx.scheduler().onEntity(holder, () -> confirm(holder, eyeId));
    }

    /** P2-1 a: R2 again, the Eye, then the check. No Rift: it opens at the check's end ({@link #ended}). */
    void confirm(Player holder, String eyeId) {
        if (!holder.isOnline() || refused(holder, "confirm")) return;
        // Amendment 3, Q3: no Eye at Confirm is told R4's line, where before he was told nothing.
        if (!holds(holder, eyeId)) {
            WaypointService.tell(holder, EyeWords.RIFT_NOT_OPENED);
            log("EYE refused player=" + holder.getName() + " at=confirm why=no-eye");
            return;
        }
        UUID h = holder.getUniqueId();
        List<UUID> members = parties.get().partyOf(h).map(PartyBook.Party::members).orElse(List.of());
        List<UUID> asked = EyePrompt.asked(members, h, id -> Bukkit.getPlayer(id) != null, EyeService::deadNow);
        this.checkEye = eyeId;
        check.start(h, asked);
        log("EYE check start holder=" + holder.getName() + " asked=" + names(asked) + " deadline_ticks="
                + ReadyCheck.DEADLINE_TICKS);
        if (asked.isEmpty()) {   // no party, or nobody else online and alive: the check ends at once (R3)
            check.poll().ifPresent(this::ended);
            return;
        }
        // P2-4: the countdown is armed (and the run numbered) BEFORE any screen opens, so the check always ends by its
        // deadline whatever an opening screen's close does.
        int mine = ++run;
        ctx.scheduler().onGlobalLater(() -> second(mine), SECOND_TICKS);
        for (UUID m : asked) {
            Player mp = Bukkit.getPlayer(m);
            if (mp != null) show(mp, EyeMenu.Mode.MEMBER);
        }
        show(holder, EyeMenu.Mode.WAITING);
    }

    /** P2-3: is this member dead now (an offline one is not asked anyway)? */
    private static boolean deadNow(UUID id) {
        Player p = Bukkit.getPlayer(id);
        return p != null && p.isDead();
    }

    /**
     * R9: the screen opens by {@link EyeMenu#open}, whose {@code openInventory} closes whatever he had open by the SAME
     * path Esc takes (READ, paper-26.3.jar: {@code CraftEventFactory.callInventoryOpenEventWithTitle} calls
     * {@code handleContainerClose(packet, OPEN_NEW)}, the method Esc's packet reaches with {@code PLAYER}).
     */
    private void show(Player p, EyeMenu.Mode mode) {
        EyeMenu menu = new EyeMenu(p, mode, this, null);
        menu.render(check.secondsLeft(), answers());
        screens.put(p.getUniqueId(), menu);
        menu.open();
    }

    // ------------------------------------------------------------------------------------------------ R4, the choices

    /** A member's choice: a click, his screen closed ("closed"), a quit or leaving the party. Final; logged once. */
    public void choose(Player p, Choice choice, String how) {
        record(p.getUniqueId(), choice, how);
    }

    private void record(UUID who, Choice choice, String how) {
        if (check.choose(who, choice) != ReadyCheck.Answer.RECORDED) return;
        log("EYE choice player=" + PartyService.name(who) + " choice=" + choice + " how=" + how);
        int mine = run;
        ctx.scheduler().onGlobal(() -> { if (mine == run) step(); });   // its end, if it was the last, off the click
    }

    /**
     * Once a second while the check runs (R3's countdown): RE-ARM FIRST, then step, then redraw (amendment 3, Q4). READ,
     * paper-26.3.jar, {@code FoliaGlobalRegionScheduler$GlobalScheduledTask.run}: a task that throws is caught
     * ({@code Throwable}), logged at WARNING with the plugin's name, and, being one-shot, never run again. Armed after the
     * work, one throw in {@code step} or {@code refresh} would leave a check that never ends; armed first, the next second
     * still comes. Its run number guards it: an ended check's next second returns at its first line.
     */
    private void second(int mine) {
        if (mine != run || check.holder().isEmpty()) return;
        ctx.scheduler().onGlobalLater(() -> second(mine), SECOND_TICKS);
        step();
        if (mine != run || check.holder().isEmpty()) return;
        refresh();
    }

    /** P2-1 b: the holder first (lost ends it with nobody pulled), then each member's state, then the check's end. */
    private void step() {
        Optional<UUID> h = check.holder();
        if (h.isEmpty()) return;
        Optional<EyePrompt.Lost> lost = lostNow(Bukkit.getPlayer(h.get()), checkEye);
        if (lost.isPresent()) {
            abandon(lost.get());
            return;
        }
        for (UUID m : check.asked()) {
            if (check.choiceOf(m).isPresent()) continue;
            Player mp = Bukkit.getPlayer(m);
            EyePrompt.memberGone(mp != null && mp.isOnline(), parties.get().sameParty(h.get(), m))
                    .ifPresent(why -> record(m, Choice.OPT_OUT, why));
        }
        check.poll().ifPresent(this::ended);
    }

    /** R4: is the holder lost now (offline, dead, or not holding Eye {@code id})? */
    private Optional<EyePrompt.Lost> lostNow(Player holder, String id) {
        boolean online = holder != null && holder.isOnline();
        return EyePrompt.lost(online, online && holder.isDead(), online && holds(holder, id));
    }

    /** R4: the holder quit. An asked member who quits is an opt out at once. */
    public void onQuit(Player p) {
        if (check.holder().filter(p.getUniqueId()::equals).isPresent()) abandon(EyePrompt.Lost.QUIT);
        else if (check.asked().contains(p.getUniqueId())) record(p.getUniqueId(), Choice.OPT_OUT, "quit");
    }

    /** R4: the holder died. */
    public void onDeath(Player p) {
        if (check.holder().filter(p.getUniqueId()::equals).isPresent()) abandon(EyePrompt.Lost.DIED);
    }

    /** R4's holder rule during the check: it ends, nobody is pulled, the holder and the asked are told. */
    private void abandon(EyePrompt.Lost why) {
        UUID h = check.holder().orElse(null);
        List<UUID> asked = check.asked();
        check.abandon();
        lose(h, asked, why, "check");
    }

    /**
     * R4's line to the holder and {@code asked}, logged. Only the pull's gate finds a Rift to remove ({@code at} "pull");
     * during the check and at its end none is open yet.
     */
    private void lose(UUID h, List<UUID> asked, EyePrompt.Lost why, String at) {
        run++;
        closeScreens();
        boolean removed = riftId >= 0 && waypoints.book().find(riftId).isPresent() && waypoints.book().removeRift();
        log("EYE lost holder=" + (h == null ? "none" : PartyService.name(h)) + " why=" + why + " at=" + at
                + " rift_removed=" + removed + " told=" + names(asked));
        riftId = -1;
        pullPending = false;
        List<UUID> told = new ArrayList<>(asked);
        if (h != null) told.add(0, h);
        for (UUID id : told) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) WaypointService.tell(p, EyeWords.RIFT_NOT_OPENED);
        }
    }

    // ------------------------------------------------------------------------------------------------ the end, R5, R6

    /**
     * P2-1 c, the check's end, on one tick: logged; the holder verified and R2's questions asked once more (a stop is
     * told to the holder and every asked member); then the Rift opened with the dragon; then the pull, all together.
     */
    private void ended(ReadyCheck.Ended e) {
        run++;
        closeScreens();
        log("EYE end how=" + e.end() + " pulled=" + names(e.pulled()) + " opted_out=" + names(e.optedOut()));
        // Everyone asked: the accepters (the pull list after the holder), then the rest.
        List<UUID> asked = concat(e.pulled().subList(1, e.pulled().size()), e.optedOut());
        Player holder = Bukkit.getPlayer(e.holder());
        boolean online = holder != null && holder.isOnline();
        Optional<EyePrompt.Stop> stop = EyePrompt.atCheckEnd(online, online && holder.isDead(),
                online && holds(holder, checkEye),
                fightLoaded.getAsBoolean(), waypoints.book().rift().isPresent(), arenaBusy.getAsBoolean(),
                online && FightWorlds.isFightWorld(holder.getWorld()));
        if (stop.isPresent()) {
            stopAtEnd(e.holder(), asked, stop.get());
            return;
        }
        Optional<Waypoint> rift = waypoints.openEyeRift(holder);
        if (rift.isEmpty()) {
            stopAtEnd(e.holder(), asked, new EyePrompt.Stop("REFUSED", EyeWords.BUSY));
            return;
        }
        this.riftId = rift.get().id();
        this.eyeHolder = e.holder();
        this.eyeId = checkEye;
        this.eyeTaken = false;
        this.pullAsked = asked;
        // Amendment 3, Q2 (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): the holder (verified just above), then each accepter
        // who ON THIS TICK is online, alive and still in his party; any other is logged and told nothing.
        List<Player> group = new ArrayList<>();
        group.add(holder);
        for (UUID id : e.pulled().subList(1, e.pulled().size())) {
            Player p = Bukkit.getPlayer(id);
            boolean here = p != null && p.isOnline();
            Optional<String> skip = EyePrompt.notPulled(here, here && p.isDead(), parties.get().sameParty(e.holder(), id));
            if (skip.isPresent()) log("EYE pull skipped player=" + PartyService.name(id) + " why=" + skip.get());
            else group.add(p);
        }
        pullPending = true;
        waypoints.pull(group, this);
    }

    /** The end opens no Rift: R4's rule for a lost holder; else R2's own line to him and every asked member, logged. */
    private void stopAtEnd(UUID h, List<UUID> asked, EyePrompt.Stop s) {
        if (!s.why().equals("REFUSED")) {
            lose(h, asked, EyePrompt.Lost.valueOf(s.why()), "end");
            return;
        }
        List<UUID> told = new ArrayList<>(asked);
        told.add(0, h);
        log("EYE refused player=" + PartyService.name(h) + " at=end why=\"" + s.line().text() + "\" told=" + names(asked));
        for (UUID id : told) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) WaypointService.tell(p, s.line());
        }
    }

    /**
     * P2-1 d: asked by the pull before every door call that can become the Rift's first arrival. The holder lost: the Rift
     * is removed, nobody else is sent, he and the asked are told R4's line, logged.
     */
    @Override
    public boolean mayCallFirst() {
        Optional<EyePrompt.Lost> lost = lostNow(Bukkit.getPlayer(eyeHolder), eyeId);
        if (lost.isEmpty()) return true;
        lose(eyeHolder, pullAsked, lost.get(), "pull");
        return false;
    }

    /** P2-1 e: the pull ended with nobody arrived (the waypoint service removed the Rift): the Eye is kept. */
    @Override
    public void nobodyArrived(long rift) {
        if (rift != riftId) return;
        pullPending = false;
        riftId = -1;
        log("EYE kept player=" + PartyService.name(eyeHolder) + " eye=" + eyeId + " rift=" + rift);
    }

    /** Amendment 3, Q5: the pull found no Rift at all; it ends here too, so the pending pull is cleared and the Eye kept. */
    @Override
    public void noRift() {
        pullPending = false;
        riftId = -1;
        log("EYE kept player=" + PartyService.name(eyeHolder) + " eye=" + eyeId + " rift=none");
    }

    /**
     * Amendment 4, R1 (RULED): the pull's arrival found its Rift removed (only an op's own command or the selftest's clear
     * reaches this, and he could start a fight free already). The pull ends as a finished one does; ONE WARNING; no Eye is
     * taken and nobody is told anything.
     */
    @Override
    public void riftGone(long rift, String arrived) {
        if (rift != riftId) return;
        pullPending = false;
        riftId = -1;
        warn("EYE unpaid player=" + PartyService.name(eyeHolder) + " arrived=" + arrived + " eye=" + eyeId + " rift=" + rift
                + " why=rift-removed: the fight began without its Eye");
    }

    /**
     * Amendment 3, Q1: asked by the fight on the tick it would START the arena from the pull's first-capable call: is the
     * holder online, alive and holding the Eye (core's {@link EyePrompt#lost}, read now)? False refuses the start; the pull's
     * gate ({@link #mayCallFirst}) then finds him lost and ends it.
     */
    @Override
    public boolean mayStart() {
        return eyeHolder != null && lostNow(Bukkit.getPlayer(eyeHolder), eyeId).isEmpty();
    }

    /** P2-1 f: his drop of a key item of ours, while his pull is pending, is refused (the caller cancels it); logged. */
    public boolean refusesDrop(Player p, ItemStack item) {
        if (!EyePrompt.refusesDrop(pullPending && p.getUniqueId().equals(eyeHolder), KeyItems.isKeyItem(item, ctx.keys()))) return false;
        log("EYE drop refused player=" + p.getName() + " eye=" + eyeId);
        return true;
    }

    /**
     * R6: the Rift's FIRST arrival (the waypoint service tells every Rift's): ONE Eye is taken from its holder, once, on
     * the tick the arena started, which asked {@link #mayStart} with nothing scheduled between (amendment 3, Q1). A first
     * arrival into a Rift removed meanwhile never reaches here: the waypoint service tells no first arrival for it, and
     * the pull tells {@link #riftGone} instead (amendment 4, R1). So here none found can only be a bug: a WARNING,
     * {@code EYE unpaid} (Q6); {@code EYE taken} is logged only when one was taken.
     */
    public void firstArrival(long rift) {
        if (rift != riftId || eyeTaken) return;
        eyeTaken = true;
        pullPending = false;
        Player holder = eyeHolder == null ? null : Bukkit.getPlayer(eyeHolder);
        String who = eyeHolder == null ? "none" : PartyService.name(eyeHolder);
        boolean took = holder != null && holder.isOnline() && takeOne(holder, eyeId);
        if (took) log("EYE taken player=" + who + " eye=" + eyeId + " rift=" + rift);
        else warn("EYE unpaid player=" + who + " eye=" + eyeId + " rift=" + rift + ": the fight began without its Eye");
    }

    // ------------------------------------------------------------------------------------------------ his inventory

    /** Does he hold one key item {@code id} anywhere in his inventory (hands, armour slots and storage)? */
    private boolean holds(Player p, String id) {
        return slotOf(p, id) >= 0;
    }

    private int slotOf(Player p, String id) {
        if (id == null) return -1;
        ItemStack[] contents = p.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (KeyItems.keyItemId(contents[i], ctx.keys()).filter(id::equals).isPresent()) return i;
        }
        return -1;
    }

    /** Exactly one taken: the first slot holding it (a stack is never above 1; the amount is still respected). */
    private boolean takeOne(Player p, String id) {
        int slot = slotOf(p, id);
        if (slot < 0) return false;
        ItemStack it = p.getInventory().getItem(slot);
        if (it.getAmount() <= 1) p.getInventory().setItem(slot, null);
        else it.setAmount(it.getAmount() - 1);
        return true;
    }

    // ------------------------------------------------------------------------------------------------ the screens

    private void refresh() {
        int seconds = check.secondsLeft();
        List<String> answers = answers();
        for (EyeMenu m : screens.values()) if (m.isOpen()) m.render(seconds, answers);
    }

    /** The waiting screen's list: each asked member and his answer so far, in the order asked. */
    private List<String> answers() {
        List<String> out = new ArrayList<>();
        for (UUID m : check.asked()) {
            EyeWords.Answer a = check.choiceOf(m).map(c -> c == Choice.ACCEPT ? EyeWords.Answer.ACCEPTED
                    : EyeWords.Answer.OPTED_OUT).orElse(EyeWords.Answer.NONE);
            out.add(EyeWords.answer(PartyService.name(m), a));
        }
        return out;
    }

    /** The check is over: each of its screens still open is closed, an ordinary close (its onClose runs as on Esc). */
    private void closeScreens() {
        Map<UUID, EyeMenu> open = new HashMap<>(screens);
        screens.clear();
        open.forEach((id, m) -> {
            Player p = Bukkit.getPlayer(id);
            if (p != null && m.isOpen()) p.closeInventory();
        });
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static String names(List<UUID> ids) {
        return ids.stream().map(PartyService::name).toList().toString().replace(" ", "");
    }

    private static List<UUID> concat(List<UUID> a, List<UUID> b) {
        List<UUID> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }

    /** R12: always on, with the tick. */
    private void log(String line) {
        ctx.log().info(line + " tick=" + Bukkit.getCurrentTick());
    }

    /** R12 at WARNING: the fight began unpaid (P2-1 g). */
    private void warn(String line) {
        ctx.log().warning(line + " tick=" + Bukkit.getCurrentTick());
    }
}
