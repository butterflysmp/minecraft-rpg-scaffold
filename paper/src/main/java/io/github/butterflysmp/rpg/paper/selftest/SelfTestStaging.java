package io.github.butterflysmp.rpg.paper.selftest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * THE FOUR STAGING DECISIONS THE RUN MAKES BETWEEN ROWS, kept pure so each has a unit test. Every one of them answers
 * a leak the {@code 61e722f2} boot's readings found (seat, 2026-11-10; GATE-selftest.md ST8-ST11 are their live rows).
 *
 * <ol>
 *   <li><b>Row start removes every selftest-tagged entity</b> ({@link #removedAtRowStart}). WS3's tag-{@code n}
 *       neighbour was never removed, so it took a hit in SU2.</li>
 *   <li><b>After a kill, the run waits until no dying body is left</b> ({@link #dying}, {@link #isKill}).
 *       {@code /kill} leaves a mob in its death animation for about a second. WS2c's control zombie's apply hit the
 *       dying wither skeleton killed a moment before ("Refused: wither_skeleton is immune").</li>
 *   <li><b>Placed blocks are put back at the next unchained row, not at the end of the run</b> ({@link RowBlocks}).
 *       Run 2 drowned its player because each Sunder row staged from the floor the last one left him on.</li>
 *   <li><b>The inventory is put back at every gate boundary</b> ({@link #gateChanged}). In run 3, DH1 found "no
 *       hotbar slot holds boltor" after eight gates' gives.</li>
 * </ol>
 *
 * <p>A CHAINED row (its first step is {@code after: <row>}) reads the state the row before it left: its blocks, its
 * mobs, its held item. So {@link #chained} rows get none of the row-start work. Only three rows chain: DH3, DH6, WB3.
 */
final class SelfTestStaging {

    private SelfTestStaging() {}

    /** RELEASE's ceiling (N6, 2026-12-05): past the Plume's last charge step (52) with room; a run never holds longer. */
    static final int MAX_RELEASE_TICKS = 200;

    /** RELEASE's argument: a whole number of ticks held, 0 to {@link #MAX_RELEASE_TICKS}. */
    static java.util.OptionalInt releaseTicks(String arg) {
        try {
            int t = Integer.parseInt(arg.trim());
            return t >= 0 && t <= MAX_RELEASE_TICKS ? java.util.OptionalInt.of(t) : java.util.OptionalInt.empty();
        } catch (NumberFormatException e) {
            return java.util.OptionalInt.empty();
        }
    }

    /**
     * PROBE_ITEMS's line. {@code nexus} (S12, 2026-12-06) is APPENDED after {@code slots=}, so every field a frozen gate
     * binds ({@code material=}, {@code count=}, {@code gear=}, {@code slots=}) reads exactly as it did, and {@code count}
     * still includes the Nexus slot.
     */
    static String itemsLine(String material, int count, int gear, java.util.List<String> slots, int nexus) {
        return "ITEMS material=" + material + " count=" + count + " gear=" + gear + " slots=" + slots + " nexus=" + nexus;
    }

    /** RELEASE's DRIVE line: the weapon and the ticks, read by named field. */
    static String releaseLine(String weaponId, int ticks) {
        return "DRIVE release weapon=" + weaponId + " ticks=" + ticks;
    }

    /**
     * WHERE {@code hold:} STAGES A WEAPON THAT IS NOT IN THE HOTBAR (2026-11-21, the seat's brief, PR B item 3).
     *
     * <p>A {@code record} is a small immutable value class: its fields, {@code equals} and {@code toString} come free.
     * {@code from} is the weapon's slot (9-35), {@code to} the hotbar slot (0-8); both are -1 for {@link Kind#NONE}.
     */
    record HotbarPlan(Kind kind, int from, int to) {
        /** MOVE into an empty hotbar slot; SWAP with an occupied one that is not the stone; NONE, nothing to do. */
        enum Kind { MOVE, SWAP, NONE }
    }

    /**
     * The hotbar slot a weapon at {@code from} is staged into. An EMPTY slot first, as before, so nothing is displaced
     * when it need not be. With none empty, the first slot that does NOT hold the Ability Stone is SWAPPED: the stone's
     * slot is the player's choice and is never given up. NONE when the weapon is not in the inventory ({@code from < 0})
     * or every hotbar slot holds a stone.
     *
     * @param hotbarEmpty  the nine hotbar slots, true where empty
     * @param hotbarStone  the nine hotbar slots, true where the Ability Stone is
     */
    static HotbarPlan hotbarPlan(int from, boolean[] hotbarEmpty, boolean[] hotbarStone) {
        if (from < 0) return new HotbarPlan(HotbarPlan.Kind.NONE, -1, -1);
        for (int i = 0; i < 9; i++) if (hotbarEmpty[i]) return new HotbarPlan(HotbarPlan.Kind.MOVE, from, i);
        for (int i = 0; i < 9; i++) if (!hotbarStone[i]) return new HotbarPlan(HotbarPlan.Kind.SWAP, from, i);
        return new HotbarPlan(HotbarPlan.Kind.NONE, -1, -1);
    }

    /**
     * {@code HOLD_ONLY}'s plan (2026-11-22, the seat's brief, PR 1): where each hotbar item that is NOT the kept weapon
     * goes, so the weapon is the only thing left in the hotbar. Pure, so it is a unit row.
     *
     * @param hotbarOccupied which of hotbar slots 0-8 hold anything
     * @param keep           the hotbar slot holding the weapon, which stays; {@code -1} when the weapon is in the main
     *                       inventory (it is then moved into slot 0 by the caller, after this plan has emptied slot 0)
     * @param mainEmpty      which of the 27 main-inventory slots (index 0 is inventory slot 9) are empty. The weapon's own
     *                       main slot, if it is there, is NOT empty and is not used
     * @return {@code dest[i]}, the inventory slot (9-35) hotbar slot {@code i} moves to, or {@code -1} when it stays
     *         (empty, or the weapon); EMPTY when there are fewer empty main slots than items to move, so nothing at all is
     *         moved and nothing is ever dropped
     */
    static java.util.Optional<int[]> hotbarOnlyPlan(boolean[] hotbarOccupied, int keep, boolean[] mainEmpty) {
        int[] dest = new int[9];
        java.util.Arrays.fill(dest, -1);
        int next = 0;
        for (int i = 0; i < 9; i++) {
            if (!hotbarOccupied[i] || i == keep) continue;
            while (next < mainEmpty.length && !mainEmpty[next]) next++;
            if (next >= mainEmpty.length) return java.util.Optional.empty();
            dest[i] = 9 + next;
            next++;
        }
        return java.util.Optional.of(dest);
    }

    /** The reach a {@code probe:} with no number reads, as every row before 2026-11-23 did. */
    static final int PROBE_DEFAULT_REACH = 16;

    /** The furthest a {@code probe:} may be told to read: the row-start clean's own 48 is not the limit, 64 is. */
    static final int PROBE_MAX_REACH = 64;

    /** A probe's tag and the reach it reads within. */
    record ProbeArg(String tag, int reach) {}

    /**
     * {@code "<tag>"} or {@code "<tag> <reach>"} (the seat's rule 4, 2026-11-23); empty for anything else, which the
     * loader refuses by name. A whole number 1 to {@value #PROBE_MAX_REACH}.
     */
    static java.util.Optional<ProbeArg> probeArg(String arg) {
        String[] f = arg.trim().split("\\s+");
        if (f.length == 0 || f[0].isEmpty() || f.length > 2) return java.util.Optional.empty();
        if (f.length == 1) return java.util.Optional.of(new ProbeArg(f[0], PROBE_DEFAULT_REACH));
        if (!f[1].matches("\\d{1,2}")) return java.util.Optional.empty();
        int reach = Integer.parseInt(f[1]);
        if (reach < 1 || reach > PROBE_MAX_REACH) return java.util.Optional.empty();
        return java.util.Optional.of(new ProbeArg(f[0], reach));
    }

    /**
     * {@code CLEAR_INVENTORY}'s plan (the seat's rule 1, 2026-11-23): the storage slots (0-35) to empty, ascending. Every
     * occupied one but the Nexus item's: a row's gives then land in his hotbar, whatever he carried. Pure, so it is a
     * unit row.
     */
    static int[] clearPlan(boolean[] occupied, boolean[] nexus) {
        int n = 0;
        int[] out = new int[occupied.length];
        for (int i = 0; i < occupied.length; i++) if (occupied[i] && !nexus[i]) out[n++] = i;
        return java.util.Arrays.copyOf(out, n);
    }

    /** The ticks after a row's last step before its first drain (unchanged since before P-R2). */
    static final int ROW_END_TICKS = 2;

    /** P-R2 (2026-11-25): the ONE tick between a row's first drain and its second, after which DONE is logged. */
    static final int ROW_END_REDRAIN_TICKS = 1;

    /**
     * THE SAVED-BLOCKS READ-BACK (2026-11-26): after a restore, how many of the restored states the world now holds again,
     * by {@code matches} (paper: the block's data equals the saved state's). Logged against the count restored, so a gate that
     * places blocks PROVES they went back; GATE-broken-bottle BB8's "no water or glass left" could only infer it.
     */
    static <T> int readBack(java.util.List<T> restored, java.util.function.Predicate<T> matches) {
        int n = 0;
        for (T t : restored) if (matches.test(t)) n++;
        return n;
    }

    /** {@code blocksBack=<matched>/<restored>}, the read-back's field on the CLEAN and RESTORED lines. */
    static String readBackField(int matched, int restored) {
        return "blocksBack=" + matched + "/" + restored;
    }

    /** The longest the run waits for a killed body to leave; vanilla's death animation is 20 ticks. */
    static final int SETTLE_CAP_TICKS = 40;

    /** A row whose first step is {@code after:} continues the row before it, so its staging is left alone. */
    static boolean chained(Scenario scenario) {
        return !scenario.steps().isEmpty() && scenario.steps().get(0).verb() == Scenario.Verb.AFTER;
    }

    /** Row start removes this entity: anything the instrument tagged, never a player. */
    static boolean removedAtRowStart(boolean isPlayer, boolean taggedBySelftest) {
        return !isPlayer && taggedBySelftest;
    }

    /**
     * A body in its death animation: a living entity that is dead and still near the player. The run waits for these
     * to leave.
     *
     * <p><b>"Still in the world" is the CALLER's job, not a term here</b> (the ST9 fix, 2026-11-14): the run asks only
     * about entities {@code getNearbyEntities} returns, and a body removed from its level is no longer in the level's
     * entity lookup, so it is never presented. What a dying mob reports between death and removal, read from the
     * pinned server jar (Paper 26.1.2 build 74, {@code javap -c -p}): {@code CraftEntity#isDead} is
     * {@code !entity.isAlive()}, true from the moment health reaches 0 ({@code LivingEntity#isAlive} is
     * {@code !isRemoved() && getHealth() > 0 && !dead}); {@code LivingEntity#baseTick} calls {@code tickDeath} while
     * {@code isDeadOrDying()}, and {@code tickDeath} removes the body (KILLED) on the tick {@code ++deathTime} reaches
     * 20. The old third term was {@code CraftEntity#isValid}, which is {@code entity.isAlive() && entity.valid}: false
     * for EVERY dead body, so {@code dead && valid} could never hold and every wait returned at {@code ticks=0}.
     */
    static boolean dying(boolean living, boolean dead) {
        return living && dead;
    }

    /** A step that can leave a dying body behind it. */
    static boolean isKill(Scenario.Step step) {
        return step.verb() == Scenario.Verb.CMD && step.arg().trim().startsWith("kill ");
    }

    /**
     * THE PROBE LAG (dragon-mobs step R8; found by DB6R3 at the boot of 45bc33ce). PROBE_PAIR and PROBE_SHOT read their
     * mob on ITS OWN scheduler ({@code Scheduler.onEntity}: never another thread's state, the Folia rule), which runs the
     * read on the mob's next tick. A kill in the step after it runs first, in the same tick, and the read is of a dead
     * mob: DB6R3's PAIR lines read {@code stage=none} for a live pair. The reads stay where they are, so every reading
     * already taken keeps its tick; a row must WAIT {@link #PROBE_LAG_TICKS} between such a probe and a kill instead,
     * and the loader refuses one that does not.
     */
    static final int PROBE_LAG_TICKS = 2;

    /** Why a row's steps are refused for the probe lag, or empty. Only {@code wait:} steps count toward the 2 ticks. */
    static java.util.Optional<String> probeLag(List<Scenario.Step> steps) {
        Scenario.Verb pending = null;
        long waited = 0;
        for (Scenario.Step step : steps) {
            Scenario.Verb v = step.verb();
            if (v == Scenario.Verb.PROBE_PAIR || v == Scenario.Verb.PROBE_SHOT) {
                pending = v;
                waited = 0;
            } else if (pending != null && v == Scenario.Verb.WAIT) {
                waited += Long.parseLong(step.arg().trim());
                if (waited >= PROBE_LAG_TICKS) pending = null;
            } else if (pending != null && isKill(step)) {
                return java.util.Optional.of("'" + step.arg().trim() + "' comes " + waited + " tick(s) after "
                        + pending.name().toLowerCase(java.util.Locale.ROOT) + ", which reads on the mob's own scheduler a tick"
                        + " later; wait " + PROBE_LAG_TICKS + " before the kill (the probe lag)");
            }
        }
        return java.util.Optional.empty();
    }

    /** The next scenario belongs to a different gate than the last one, so the inventory goes back first. */
    static boolean gateChanged(String previousGate, String nextGate) {
        return previousGate != null && !previousGate.equals(nextGate);
    }

    /**
     * How long after the row-start clean the LEFTOVER count is taken. The clean's removals are not immediate: each is
     * scheduled on the mob's OWN scheduler ({@code PaperScheduler.onEntity} -> {@code FoliaEntityScheduler#run} ->
     * {@code runDelayed(…, 1L)} -> {@code EntityScheduler#schedule}, keyed {@code tickCount + 1}, run by that entity's
     * next {@code executeTick}; read from the server jar of build 74). So a count in the same tick would count the mobs
     * the clean has just removed. Two ticks covers the entity's next tick whichever order the server ticks the player
     * and the mob in.
     */
    static final int LEFTOVER_WAIT_TICKS = 2;

    /** The radius the LEFTOVER count covers: PROBE_ENTITIES' and PROBE_BODY's 16. */
    static final int LEFTOVER_RADIUS = 16;

    /**
     * A body the row-start clean should have left no trace of (GATE-dragon-fix.md, C3): living, not the player, not an
     * armour stand (scenery, never staged), and not already dead. Anything else a row did not spawn and finds beside
     * it is named, so a row never starts dirty without saying so.
     */
    static boolean leftover(boolean living, boolean player, boolean armourStand, boolean dead) {
        return living && !player && !armourStand && !dead;
    }

    /** One line, logged after every row-start clean. The gate predicts {@code LEFTOVER living=0 radius=16}. */
    static String leftoverLine(int radius, List<String> found) {
        return "LEFTOVER living=" + found.size() + " radius=" + radius
                + (found.isEmpty() ? "" : " [" + String.join(", ", found) + "]");
    }

    /**
     * WHAT CAN OUTLIVE A ROW, besides its mobs (measured from the code, step R7b): a point-scheduled chain of core work
     * (an area field's pulses, a projectile's flight, a ray's steps, an ember's tracking, an Ignite fuse:
     * {@code PendingWork}), and the ENTITIES those chains move: a vanilla or ability projectile (an arrow, a fireball
     * body), an area-effect cloud, and a marker of ours (an Item or a fireball carrying {@code marker_entity}). The clean
     * ends the work FIRST (so no chain re-spawns what it removes) and then each such entity. Never a player.
     * Entity-bound work (a status's ticks, {@code scheduleOn}) dies with its mob, which the tagged-mob clean removes.
     */
    static boolean lingering(boolean projectile, boolean cloud, boolean marker, boolean player) {
        return !player && (projectile || cloud || marker);
    }

    /**
     * R4 (the seat, 2026-11-26): a DROPPED item, which a gate's setup clears: an Item entity that is not one of ours. A
     * marker body ({@code marker_entity}) is the linger pass's; a fused chunk's body ({@code fused}) is the fused store's.
     */
    static boolean droppedItem(boolean item, boolean marker, boolean fused) {
        return item && !marker && !fused;
    }

    /**
     * K2 (the seat, 2026-11-29): what the ROW-START CLEAN removes as a drop: a dropped item ({@link #droppedItem}) or an
     * experience orb, AND only inside the pad's region ({@link SelfTestPadShape#inRegion}), checked here in code, never by
     * a vanilla selector. An item one block outside it is untouched. A marker or fused body is never a drop.
     */
    static boolean rowDrop(SelfTestPadShape.Stand pad, boolean item, boolean orb, boolean marker, boolean fused,
                           double x, double y, double z) {
        boolean drop = droppedItem(item, marker, fused) || (orb && !marker && !fused);
        return drop && SelfTestPadShape.inRegion(pad, x, y, z);
    }

    /** K2: the row-start clean's drop line, beside CLEAN: {@code DROPS cleared=2 pad [experience_orb x1, rotten_flesh x1]}. */
    static String dropsClearedLine(List<String> types) {
        return "DROPS cleared=" + types.size() + " pad " + itemTypes(types);
    }

    /** R4: item types counted, sorted by name: {@code [bone x1, rotten_flesh x3]}, the same whatever the scan order. */
    static String itemTypes(List<String> types) {
        java.util.TreeMap<String, Integer> counts = new java.util.TreeMap<>();
        for (String t : types) counts.merge(t, 1, Integer::sum);
        List<String> out = new java.util.ArrayList<>();
        counts.forEach((t, n) -> out.add(t + " x" + n));
        return "[" + String.join(", ", out) + "]";
    }

    /**
     * R4, BOUNDED (the seat's F2, 2026-11-27): the line a successful PAD step writes once he stands on it, naming what
     * it cleared from the pad's own region. A gate predicts {@code ITEMS cleared=0 pad []}.
     */
    static String itemsClearedLine(List<String> types) {
        return "ITEMS cleared=" + types.size() + " pad " + itemTypes(types);
    }

    /**
     * THE SEAT'S V7 (a), 2026-11-27: the pad step's accessory clear, beside ITEMS. {@code before} is each of his four slots as
     * it stood when he reached the pad, its accessory id (the snapshot's own naming, so this line and CAPTURED read alike)
     * or null when empty: {@code ACCESSORIES cleared=1 pad [healing_tome,-,-,-]}. The run's restore puts them back (H15).
     */
    static String accessoriesClearedLine(List<String> before) {
        long cleared = before.stream().filter(java.util.Objects::nonNull).count();
        return "ACCESSORIES cleared=" + cleared + " pad " + SelfTestAccessorySlots.summary(before, name -> name);
    }

    /** V7 (a): his store is not loaded or unusable, so nothing was read or written; the restore says the same (H15). */
    static final String ACCESSORIES_NOT_LOADED = "ACCESSORIES cleared=0 pad not-loaded";

    /** VANILLA_USE's argument: the lapis uses (N2) and the raw-gold uses (G5, 2026-11-30), and the netherite upgrade (GATE-tools, 2026-12-02). Offsets are whole blocks, within 16. */
    static boolean vanillaUseArg(String arg) {
        String a = arg.trim();
        String off = "-?(1[0-6]|[0-9])";
        return a.matches("(blue_dye|lapis_block|trim|raw_gold_block|netherite) (held|plain)")
                || a.matches("furnace_load (held|plain) " + off + " " + off + " " + off)
                || a.matches("furnace_read " + off + " " + off + " " + off)
                || a.matches("pickup (held|plain) [A-Za-z0-9_]+")
                || a.matches("pickup_read [A-Za-z0-9_]+");
    }

    /** PROBE_FIRE_RESISTANCE's line (the Clump of Gold (2026-12-12: now the Piglin Belt, id still clump_of_gold)'s gate). {@code ticks} is the remaining duration, -1 infinite, 0 none. */
    static String fireResistanceLine(boolean present, int ticks, boolean ambient, boolean particles) {
        return "FIRERES present=" + present + " ticks=" + ticks + " ambient=" + ambient + " particles=" + particles;
    }

    /** PROBE_INVISIBILITY's line (the Blink Tome's gate). {@code ticks} is the remaining duration, -1 infinite, 0 none. */
    static String invisibilityLine(boolean present, int ticks, int amplifier, boolean particles, boolean blinked) {
        return "INVIS present=" + present + " ticks=" + ticks + " amp=" + amplifier + " particles=" + particles
                + " blinked=" + blinked;
    }

    /**
     * One line after the clean's linger pass, beside LEFTOVER, its bound the pad's region (P2, 2026-11-27; C2 of
     * dragon-mobs R7b measured it as a 48-block sphere round the stand until then). A row predicts
     * {@code LINGER work=0 entities=0 pad}.
     */
    static String lingerLine(int work, List<String> ended) {
        return "LINGER work=" + work + " entities=" + ended.size() + " pad"
                + (ended.isEmpty() ? "" : " [" + String.join(", ", ended) + "]");
    }

    /** P1 (the seat, 2026-11-27): the linger pass's line when no pad step has placed him: nothing in the world is touched. */
    static final String LINGER_SKIPPED = "LINGER skipped";

    /** The DIFFICULTY step's argument; empty for anything but the four (the loader refuses it by name). */
    static java.util.Optional<org.bukkit.Difficulty> difficulty(String arg) {
        try {
            return java.util.Optional.of(org.bukkit.Difficulty.valueOf(arg.trim().toUpperCase(java.util.Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return java.util.Optional.empty();
        }
    }

    /** The SATURATION step's argument: a number in vanilla's range, 0 to 20. */
    static boolean saturationArg(String arg) {
        try {
            float f = Float.parseFloat(arg.trim());
            return f >= 0 && f <= 20;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Why a step's argument is refused at load, or empty. Only the verbs with a grammar of their own are checked. */
    static java.util.Optional<String> refusal(Scenario.Verb verb, String arg) {
        return switch (verb) {
            case SPAWN -> SelfTestSpawn.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("spawn takes '<tag> <frozen|live> <mob> [stage <n>] [<gs>]', got '" + arg + "'");
            case ASK -> SelfTestAsk.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("ask takes '<n> <timeout ticks> <question>', got '" + arg + "'");
            case DIFFICULTY -> difficulty(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("difficulty takes peaceful, easy, normal or hard, got '" + arg + "'");
            case TELEPORT_DRAW -> SelfTestBeam.parseDraw(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("teleport_draw takes '<tag> <right|left> <degrees>', got '" + arg + "'");
            case AWAIT_FUSE -> SelfTestBlast.parseAwait(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("await_fuse takes '<tag> <min fuse> <timeout ticks>', got '" + arg + "'");
            case STRIKE_AT_AGE -> SelfTestStrike.parseAtAge(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("strike_at_age takes '<tag> <age> <timeout ticks>', got '" + arg + "'");
            case BLINK -> SelfTestBlink.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("blink takes '<tag> <angle> <distance>', got '" + arg + "'");
            case WATCH_SWINGS -> arg.trim().equals("on") || arg.trim().equals("off") ? java.util.Optional.empty()
                    : java.util.Optional.of("watch_swings takes on or off, got '" + arg + "'");
            case TELL -> arg.isBlank() ? java.util.Optional.of("tell takes the text to show, got nothing")
                    : java.util.Optional.empty();
            case AWAIT_FIGHT -> SelfTestAwaitFight.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("await_fight takes '<ceiling ticks>', a whole number of at least 1, got '"
                            + arg + "'");
            case PROBE -> probeArg(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("probe takes '<tag>' or '<tag> <reach 1-" + PROBE_MAX_REACH + ">', got '"
                            + arg + "'");
            case CLASS -> java.util.List.of("melee", "ranger", "mage", "none").contains(arg.trim()) ? java.util.Optional.empty()
                    : java.util.Optional.of("class takes melee, ranger, mage or none, got '" + arg + "'");
            case ACCESSORY -> arg.trim().matches("clear|equip [0-3]") ? java.util.Optional.empty()
                    : java.util.Optional.of("accessory takes 'equip <0-3>' or 'clear', got '" + arg + "'");
            case VANILLA_USE -> vanillaUseArg(arg) ? java.util.Optional.empty()
                    : java.util.Optional.of("vanilla_use takes '<blue_dye|lapis_block|trim|raw_gold_block|netherite> <held|plain>',"
                            + " 'furnace_load <held|plain> <dx> <dy> <dz>', 'furnace_read <dx> <dy> <dz>', 'pickup <held|plain>"
                            + " <tag>' or 'pickup_read <tag>', got '" + arg + "'");
            case MOUNT, PROBE_RIDE -> SelfTestRide.weaponArg(arg) ? java.util.Optional.empty()
                    : java.util.Optional.of(verb.name().toLowerCase(java.util.Locale.ROOT) + " takes a weapon id, got '" + arg + "'");
            case PROBE_BITE_SWEEP -> SelfTestRide.parseSweep(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("probe_bite_sweep takes '<weapon id> <cadence ticks, 1 or more>', got '" + arg + "'");
            case RIDE_INPUT -> SelfTestRide.parseKeys(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("ride_input takes '<forward> <backward> <left> <right> <jump>', each 0 or 1, got '"
                            + arg + "'");
            case SNEAK -> SelfTestRide.parseSneak(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("sneak takes on or off, got '" + arg + "'");
            case PROBE_ENCHANTS -> SelfTestEnchantProbe.parseSlot(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("probe_enchants takes held or an inventory slot, 0 to "
                            + SelfTestEnchantProbe.MAX_SLOT + ", got '" + arg + "'");
            case BREAK_BLOCK -> SelfTestBreakBlock.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("break_block takes '<dx> <dy> <dz>', whole blocks within "
                            + SelfTestBreakBlock.MAX_OFFSET + ", got '" + arg + "'");
            case SHIFT_CLICK_MATERIAL -> SelfTestShiftMaterial.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("shift_click_material takes one vanilla material key (iron_ingot), got '"
                            + arg + "'");
            case SATURATION -> saturationArg(arg) ? java.util.Optional.empty()
                    : java.util.Optional.of("saturation takes a number from 0 to 20, got '" + arg + "'");
            case CLEAR_INVENTORY, CLEAR_STATE, PAD, PROBE_REGEN, PROBE_INVISIBILITY, PROBE_FIRE_RESISTANCE, STONE, OLD_FORM, PROBE_ACCESSORIES -> arg.isBlank() ? java.util.Optional.empty()
                    : java.util.Optional.of(verb.name().toLowerCase(java.util.Locale.ROOT) + " takes nothing, got '"
                            + arg + "'");
            case STAR_FIELD -> java.util.List.of("off", "restore").contains(arg.trim()) ? java.util.Optional.empty()
                    : java.util.Optional.of("star_field takes off or restore, got '" + arg + "'");
            case RELEASE -> releaseTicks(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("release takes a whole number of ticks held, 0 to " + MAX_RELEASE_TICKS + ", got '"
                            + arg + "'");
            case PREFLIGHT_VOID -> SelfTestVoid.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("preflight_void takes '<east from> <south from> <east to> <south to> <dy from> <dy to>',"
                            + " whole blocks within 64 (dy within 8), from <= to, got '" + arg + "'");
            case PREFLIGHT -> SelfTestPreflight.parse(arg).isPresent() ? java.util.Optional.empty()
                    : java.util.Optional.of("preflight takes '<east from> <south from> <east to> <south to>', whole"
                            + " blocks within 64, from <= to, got '" + arg + "'");
            case DETONATE, IGNITE, PROBE_FUSE, THAW, PROBE_MOTION, BEAM, PROBE_AT, SHOT, PROBE_SHOT, AIM_SHAPE, STRIKE_LOOK,
                    SHOOT_ARROW, PROBE_SHIELD, POUNCE, PROBE_PAIR, LIGHT -> SelfTestBlast.oneTag(arg) ? java.util.Optional.empty()
                    : java.util.Optional.of(verb.name().toLowerCase(java.util.Locale.ROOT) + " takes one tag, got '"
                            + arg + "'");
            default -> java.util.Optional.empty();
        };
    }

    /**
     * Why the run may not go on, or empty ({@code SelfTestRun.invalidated}, asked before every pass).
     *
     * <p><b>A FIGHT'S OWN WORLD COUNTS AS THE RUN'S</b> (GATE-fight-arena.md; the seat's ruling 2a, 2026-11-18). The
     * arena run aborted inside AE1 three times ("the player left the dev world"), because every arena row takes him
     * into the fight's world. A run a row took there must not abort; any OTHER world still does.
     */
    static java.util.Optional<String> invalid(boolean online, boolean dead, boolean inRunWorld, boolean inFightWorld,
                                              int onlinePlayers) {
        if (!online) return java.util.Optional.of("the player left");
        if (dead) return java.util.Optional.of("the player died");
        if (!inRunWorld && !inFightWorld) return java.util.Optional.of("the player left the dev world");
        if (onlinePlayers != 1) return java.util.Optional.of(onlinePlayers + " players are online");
        return java.util.Optional.empty();
    }

    /** The longest a {@code death_rules} row waits for its player to respawn before the run aborts. */
    static final int RESPAWN_CAP_TICKS = 200;

    /**
     * Whether the run waits instead of aborting: only a row that declared {@code death_rules} may lose its player,
     * and only for as long as the player is actually dead. Every other death still aborts the run, as it did before
     * (runs 1 and 2 of the {@code 61e722f2} boot).
     */
    static boolean waitForRespawn(boolean deathExpected, boolean dead) {
        return deathExpected && dead;
    }

    /**
     * The game rules ONE ROW changed, each with the value the row found. The FIRST value recorded is the one restored,
     * so setting a rule twice in a row cannot overwrite what the world had. Drained at the row's end.
     */
    static final class RowRules<R> {
        private final Map<R, Boolean> before = new LinkedHashMap<>();

        void record(R rule, Boolean found) {
            if (!before.containsKey(rule)) before.put(rule, found);   // not putIfAbsent: a null found value is real
        }

        /** The rules to put back, each with its found value, and the store empties. */
        Map<R, Boolean> drain() {
            Map<R, Boolean> out = new LinkedHashMap<>(before);
            before.clear();
            return out;
        }

        boolean active() { return !before.isEmpty(); }
    }

    /**
     * The blocks a chain of rows has saved, first save wins. The run drains them, newest first, at the next unchained
     * row, so the restore undoes the saves in the reverse order they were taken.
     */
    static final class RowBlocks<K, S> {
        private final Map<K, S> saved = new LinkedHashMap<>();
        private int total;

        /** The FIRST state saved at a position is the one restored: a later save of the same block is ignored. */
        void save(K position, S state) {
            if (saved.putIfAbsent(position, state) == null) total++;
        }

        /** Every state saved since the last drain, newest first, and the store empties. */
        List<S> drainNewestFirst() {
            List<S> out = new ArrayList<>(saved.values());
            Collections.reverse(out);
            saved.clear();
            return out;
        }

        int pending() { return saved.size(); }

        /** Every block ever saved in this run: the RESTORED line's {@code blocks=}, unchanged in meaning. */
        int total() { return total; }
    }
}
