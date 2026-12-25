package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.Locale;
import java.util.UUID;

/**
 * THE SUMMON TRACE LINES (the seat, 2026-11-24): spawn, target, hit, teleport, removed, and D1(a)'s goals restored. Each
 * carries its owner, its weapon id, its body's UUID and its position. {@code hit} carries EVERY damage term: the authored
 * damage, the score it was cast at, what was sent, and the terms D3 rules out (no crit, class or level bonus), written as
 * their neutral values so the line says they were absent rather than forgotten. In 3b only spawn, removed and goals
 * restored are emitted; target, hit and teleport are PR 4's.
 */
public final class SummonTrace {

    private SummonTrace() {}

    /** O2 (the seat, 2026-11-24): a body that is already gone has no position: {@code at=unknown}, never 0 0 0. */
    private static String where(SummonStore.Summon s, Vec3 at) {
        String head = "owner=" + s.owner() + " weapon=" + s.weaponId() + " body=" + s.body();
        return at == null ? head + " at=unknown"
                : head + String.format(Locale.ROOT, " at=%.2f %.2f %.2f", at.x(), at.y(), at.z());
    }

    /**
     * SUMMON COPIES' C5 (2026-12-20): which copy cast it, {@code item=<the id's first 8 characters>}, or {@code item=-}
     * when no item did (a set's summon). Public, so the refused line (which has no summon) prints the same token.
     */
    public static String itemToken(String itemId) {
        return "item=" + (itemId == null || itemId.isEmpty() ? "-" : itemId.substring(0, Math.min(8, itemId.length())));
    }

    /** C5: the token, LAST on every line that prints {@code weapon=}, so no older token moves. */
    private static String item(SummonStore.Summon s) {
        return " " + itemToken(s.itemId());
    }

    public static String spawn(SummonStore.Summon s, Vec3 at) {
        return String.format(Locale.ROOT, "SUMMON spawn %s summon=%s score=%d health=%.3f damage=%.3f", where(s, at),
                s.summonId(), s.score(), s.health(), s.damage()) + item(s);
    }

    /**
     * A change of target: the target now held (or none), the TIER it is held at, why one was dropped, and G7's reason
     * ({@code acquired:<tier>}, {@code switched:<from>-><to>}, {@code kept}, {@code dropped:<reason>}; the seat, 2026-11-26).
     * And the server tick it was decided on (the seat's V7 (d), 2026-11-27): GATE-held-target's "within N ticks" of a
     * DRIVE or a BLINK line was not readable, because this line carried none. Last, so every older field reads as before.
     */
    public static String target(SummonStore.Summon s, Vec3 at, SummonGuard.Decision d, long tick) {
        return "SUMMON target " + where(s, at) + " target=" + d.target().map(UUID::toString).orElse("none")
                + " why=" + d.why().name().toLowerCase(Locale.ROOT)
                + d.dropped().map(x -> " dropped=" + x.name().toLowerCase(Locale.ROOT)).orElse("")
                + " reason=" + d.reason() + " tick=" + tick + item(s);
    }

    /**
     * THE SENTRY'S CHANGE OF TARGET (the Blaze Lantern brief's M3): one line per change, every field always present, in
     * this order: the target held now (or none), whether it is his order, the Blaze-to-target distance (or {@code -}),
     * why a held target was let go ({@code -} when none was), why his order was refused ({@code -}), the reason
     * ({@link SummonSentry.Decision#reason}), and the tick it was decided on.
     */
    public static String sentry(SummonStore.Summon s, Vec3 at, SummonSentry.Decision d, java.util.OptionalDouble dist,
                                long tick) {
        return "SUMMON sentry " + where(s, at) + " target=" + d.target().map(UUID::toString).orElse("none")
                + " directed=" + d.held().map(SummonSentry.Held::directed).orElse(false)
                + " dist=" + (dist.isPresent() ? String.format(Locale.ROOT, "%.3f", dist.getAsDouble()) : "-")
                + " dropped=" + d.dropped().map(SummonSentry.Reason::token).orElse("-")
                + " order_dropped=" + d.orderDropped().map(SummonSentry.Reason::token).orElse("-")
                + " last_seen=" + d.held().map(h -> Long.toString(h.lastSeen())).orElse("-")
                + " dropped_seen=" + (d.droppedSeen().isPresent() ? Long.toString(d.droppedSeen().getAsLong()) : "-")
                + " reason=" + d.reason() + " tick=" + tick + item(s);
    }

    /**
     * THE VANGUARD'S STANCE CHANGE (the Mini Golem Seeds brief's G4): one line per change, every field always present, in
     * this order: the stance now, the one it left, the target held (or none), whether it is his order, the target's
     * distance from HIM (or {@code -}), and the tick it was decided on.
     */
    public static String stance(SummonStore.Summon s, Vec3 at, SummonVanguard.Stance from, SummonVanguard.Stance to,
                                java.util.Optional<UUID> target, boolean directed, java.util.OptionalDouble distHim,
                                long tick) {
        return "SUMMON stance " + where(s, at) + " stance=" + to.token() + " from=" + from.token()
                + " target=" + target.map(UUID::toString).orElse("none") + " directed=" + directed
                + " dist_him=" + (distHim.isPresent() ? String.format(Locale.ROOT, "%.3f", distHim.getAsDouble()) : "-")
                + " tick=" + tick + item(s);
    }

    /** One vanguard bolt leaving it (G5): from where ({@code at}), at whom, aimed where, the distance from it, the tick. */
    public static String bolt(SummonStore.Summon s, Vec3 at, UUID victim, Vec3 aim, double dist, long tick) {
        return String.format(Locale.ROOT, "SUMMON bolt %s victim=%s aim=%.2f %.2f %.2f dist=%.3f tick=%d", where(s, at),
                victim, aim.x(), aim.y(), aim.z(), dist, tick) + item(s);
    }

    /** One knock-up (G6): its melee hit's victim and the declared strength sent to the knockback call. */
    public static String knockUp(SummonStore.Summon s, Vec3 at, UUID victim, double strength, long tick) {
        return String.format(Locale.ROOT, "SUMMON knockup %s victim=%s strength=%.3f tick=%d", where(s, at), victim,
                strength, tick) + item(s);
    }

    /**
     * One push away (the Overgrown Totem's brief, 2026-12-23, K2), after its hit's knock-up line: the victim, the declared
     * strength sent to the knockback call, and the level direction it was sent in ({@code away=x z}). Only a vanguard whose
     * file authors {@code knock_back} writes one.
     */
    public static String knockBack(SummonStore.Summon s, Vec3 at, UUID victim, double strength, Vec3 away, long tick) {
        return String.format(Locale.ROOT, "SUMMON knockback %s victim=%s strength=%.3f away=%.3f %.3f tick=%d", where(s, at),
                victim, strength, away.x(), away.z(), tick) + item(s);
    }

    /**
     * ONE BEAM OF THE WATCHER (the seat's brief R2, part C, 2026-12-18): written as it fires, BEFORE its hit line. The
     * identity fields ({@code at=} its feet), the victim, WHY it was eligible ({@code targeting} or {@code damaged},
     * {@link SummonWatcher.Why}), the victim's distance from HIM, and the tick. Its damage follows as an ordinary
     * {@link #hit} line, format unchanged.
     */
    public static String beam(SummonStore.Summon s, Vec3 at, UUID victim, SummonWatcher.Why why, double distHim,
                              long tick) {
        return String.format(Locale.ROOT, "SUMMON beam %s victim=%s why=%s dist_him=%.3f tick=%d", where(s, at), victim,
                why.token(), distHim, tick) + item(s);
    }

    /**
     * THE WATCHER'S PUSH (R2, part C): the velocity ADDED to the victim ({@code push=x y z}, blocks a tick), or
     * {@code push=none reason=immovable} for a mob that is never pushed.
     */
    public static String push(SummonStore.Summon s, Vec3 at, UUID victim, java.util.Optional<Vec3> push, long tick) {
        String what = push.map(p -> String.format(Locale.ROOT, "push=%.3f %.3f %.3f", p.x(), p.y(), p.z()))
                .orElse("push=none reason=immovable");
        return String.format(Locale.ROOT, "SUMMON push %s victim=%s %s tick=%d", where(s, at), victim, what, tick) + item(s);
    }

    /** One bolt leaving the Blaze (M5): shot n of the burst that began at {@code burst}, and where it was aimed. */
    public static String shot(SummonStore.Summon s, Vec3 at, UUID victim, int n, int shots, long burst, Vec3 aim,
                              long tick) {
        return String.format(Locale.ROOT, "SUMMON shot %s victim=%s n=%d/%d burst=%d aim=%.2f %.2f %.2f tick=%d",
                where(s, at), victim, n, shots, burst, aim.x(), aim.y(), aim.z(), tick) + item(s);
    }

    /** A burst cut short (M5): its target dead, gone, dropped or switched; the unfired shots are fired at nobody. */
    public static String burstEnd(SummonStore.Summon s, Vec3 at, SummonSentry.Burst b, int shots, long tick) {
        return String.format(Locale.ROOT, "SUMMON burst_end %s victim=%s fired=%d/%d burst=%d tick=%d", where(s, at),
                b.target(), b.fired(), shots, b.start(), tick) + item(s);
    }

    /**
     * ONE BITE (the seat's B6, 2026-12-08): written once per bite, BEFORE its hit lines, with the identity fields every
     * SUMMON line carries; whether he was riding it, the aim's yaw (degrees, Minecraft's), how many bodies it bit (0 is
     * still written), and the tick. Its hits follow as ordinary {@link #hit} lines, format unchanged.
     */
    public static String bite(SummonStore.Summon s, Vec3 at, boolean ridden, double yaw, int hits, long tick) {
        return String.format(Locale.ROOT, "SUMMON bite %s ridden=%b yaw=%.2f hits=%d tick=%d", where(s, at), ridden, yaw,
                hits, tick) + item(s);
    }

    /**
     * ONE LAUNCH (the seat's L7, 2026-12-08): the identity fields, whose {@code at=} is where it launched FROM; whether he
     * was riding it; the line's yaw (degrees, Minecraft's); the horizontal travel it was given; its flight ticks; the held
     * horizontal speed (blocks a tick); and the tick.
     */
    public static String leap(SummonStore.Summon s, Vec3 from, boolean ridden, double yaw, double travel, int ticks,
                              double speed, long tick) {
        return String.format(Locale.ROOT, "SUMMON leap %s ridden=%b yaw=%.2f travel=%.3f ticks=%d speed=%.4f tick=%d",
                where(s, from), ridden, yaw, travel, ticks, speed, tick) + item(s);
    }

    /**
     * ITS END (L7): the identity fields, whose {@code at=} is where it ended; how far it went horizontally from the launch;
     * why it ended ({@link SummonLeap.End#token}); and the tick.
     */
    public static String leapEnd(SummonStore.Summon s, Vec3 at, double travelled, SummonLeap.End reason, long tick) {
        return String.format(Locale.ROOT, "SUMMON leap-end %s travelled=%.3f reason=%s tick=%d", where(s, at), travelled,
                reason.token(), tick) + item(s);
    }

    /**
     * A SADDLE JUMP THAT DID NOT LEAP (the seat's R9, 2026-12-08): the identity fields; the first refusal (the saddle's
     * order in {@link SummonLeap#mayLaunch}: flying, then airborne; since W1, 2026-12-17, a saddle's line never reads
     * {@code reason=cooldown}); and the ticks left on its leap clock, written for reading only.
     */
    public static String leapRefused(SummonStore.Summon s, Vec3 at, SummonLeap.Refusal reason, long remaining, long tick) {
        return String.format(Locale.ROOT, "SUMMON leap-refused %s reason=%s remaining=%d tick=%d", where(s, at),
                reason.token(), remaining, tick) + item(s);
    }

    /** A SADDLE BITE ON ITS CLOCK (the seat's R10, 2026-12-08): the identity fields and the ticks left before it may bite. */
    public static String biteRefused(SummonStore.Summon s, Vec3 at, long remaining, long tick) {
        return String.format(Locale.ROOT, "SUMMON bite-refused %s remaining=%d tick=%d", where(s, at), remaining, tick)
                + item(s);
    }

    // REMOVED 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5): the saddle burst's three lines,
    // SUMMON burst-refused (K4), SUMMON saddle-shot (K8) and SUMMON bolt-spared (K6). The saddle burst is replaced by the
    // ridden fireball, whose three lines follow.

    /**
     * ONE RIDDEN FIREBALL THROWN (B5, 2026-12-19): the identity fields, whose {@code at=} is where it leaves (the blaze's
     * eye); his {@code yaw} and {@code pitch} at the click's tick; the point it is aimed at, its range out; the tick.
     */
    public static String fireball(SummonStore.Summon s, Vec3 from, float yaw, float pitch, Vec3 aim, long tick) {
        return String.format(Locale.ROOT, "SUMMON fireball %s yaw=%.2f pitch=%.2f aim=%.2f %.2f %.2f tick=%d",
                where(s, from), yaw, pitch, aim.x(), aim.y(), aim.z(), tick) + item(s);
    }

    /**
     * ONE FIREBALL'S BURST (B5): the identity fields, whose {@code at=} is the point it burst at; how many bodies it hit
     * (0 is still written); the amount each was sent; the tick. Each hit follows as an ordinary {@link #hit} line.
     */
    public static String fireballBurst(SummonStore.Summon s, Vec3 point, int victims, double amount, long tick) {
        return String.format(Locale.ROOT, "SUMMON fireball-burst %s victims=%d amount=%.3f tick=%d", where(s, point),
                victims, amount, tick) + item(s);
    }

    /**
     * A RIDDEN CLICK ON THE FIREBALL'S CLOCK (B5), in the shape of {@link #biteRefused}: the identity fields and the ticks
     * left on the body's fireball clock. The click is consumed; no Mark; the player is shown nothing.
     */
    public static String fireballRefused(SummonStore.Summon s, Vec3 at, long remaining, long tick) {
        return String.format(Locale.ROOT, "SUMMON fireball-refused %s remaining=%d tick=%d", where(s, at), remaining, tick)
                + item(s);
    }

    /**
     * X10 (the seat's brief of 2026-12-22): THE BLAZE TRAIN'S LINES, in the fireball's shape. The charge began at the click
     * (with its two lengths), the dash began, one touch (the mob, Mark's {@code before=} and {@code sent=} as
     * {@code SUMMON mark} prints them), the end with its cause, and a refused click with the ticks its clock has left and
     * where the run is ({@code idle}, {@code charge} or {@code dash}).
     */
    public static String trainCharge(SummonStore.Summon s, Vec3 at, int chargeTicks, int dashTicks, long tick) {
        return String.format(Locale.ROOT, "SUMMON train-charge %s charge=%d dash=%d tick=%d", where(s, at), chargeTicks,
                dashTicks, tick) + item(s);
    }

    public static String trainDash(SummonStore.Summon s, Vec3 at, long tick) {
        return String.format(Locale.ROOT, "SUMMON train-dash %s tick=%d", where(s, at), tick) + item(s);
    }

    public static String trainHit(SummonStore.Summon s, Vec3 at, UUID victim, double before, double sent, long tick) {
        return String.format(Locale.ROOT, "SUMMON train-hit %s victim=%s before=%.3f sent=%.3f tick=%d", where(s, at), victim,
                before, sent, tick) + item(s);
    }

    public static String trainEnd(SummonStore.Summon s, Vec3 at, String cause, int struck, long tick) {
        return String.format(Locale.ROOT, "SUMMON train-end %s cause=%s struck=%d tick=%d", where(s, at), cause, struck, tick)
                + item(s);
    }

    public static String trainRefused(SummonStore.Summon s, Vec3 at, long remaining, String phase, long tick) {
        return String.format(Locale.ROOT, "SUMMON train-refused %s remaining=%d phase=%s tick=%d", where(s, at), remaining,
                phase, tick) + item(s);
    }

    /**
     * W5 (the seat's brief of 2026-12-22): A RIDDEN CLICK ON A BODY WHOSE CAST CARRIED NO RIDE ABILITY (no Fireball enchant
     * active at the cast), in the shape of {@link #fireballRefused}: the identity fields and the tick. The click is consumed;
     * no fireball, no order; the player is shown nothing.
     */
    public static String rideClickNone(SummonStore.Summon s, Vec3 at, long tick) {
        return String.format(Locale.ROOT, "SUMMON ride-click-none %s tick=%d", where(s, at), tick) + item(s);
    }

    /**
     * A MOUNT (the seat's R15, 2026-12-08), one line per click on a rideable summon: the rider, the body, the summon's id,
     * {@code result=mounted} or {@code result=refused:<reason>} ({@link SummonRide.Mount#result}), and the tick.
     */
    public static String rideMount(UUID rider, UUID body, String summonId, SummonRide.Mount result, long tick) {
        return String.format(Locale.ROOT, "RIDE mount rider=%s body=%s summon=%s result=%s tick=%d", rider, body, summonId,
                result.result(), tick);
    }

    /** HIS KEYS CHANGED WHILE RIDING (R15): the five the ride reads, and the tick. Written only under the trace switch. */
    public static String rideInput(UUID rider, UUID body, SummonRide.Input in, long tick) {
        return String.format(Locale.ROOT, "RIDE input rider=%s body=%s forward=%b backward=%b left=%b right=%b jump=%b tick=%d",
                rider, body, in.forward(), in.backward(), in.left(), in.right(), in.jump(), tick);
    }

    /**
     * A REFUSED DISMOUNT (summon/a-no-knock-off, K4), written only under the trace switch: the rider, the body, the summon's
     * id and the tick. No cause: R1 found none the event can name (a spear's knock-off, a plugin's eject and a command's
     * look the same), so the line says only that a dismount nobody of K1's list asked for was refused.
     */
    public static String rideRefused(UUID rider, UUID body, String summonId, long tick) {
        return String.format(Locale.ROOT, "RIDE dismount-refused rider=%s body=%s summon=%s tick=%d", rider, body, summonId,
                tick);
    }

    /** A DISMOUNT (R15): the rider, the body, why ({@link SummonRide.Dismount#token}), and the tick. */
    public static String rideDismount(UUID rider, UUID body, SummonRide.Dismount reason, long tick) {
        return String.format(Locale.ROOT, "RIDE dismount rider=%s body=%s reason=%s tick=%d", rider, body, reason.token(),
                tick);
    }

    /**
     * L6 (the seat's brief "L", 2026-12-17): THE HEADROOM GUARD STARTED OR STOPPED OVERRIDING a flown ride's velocity
     * ({@link RideHeadroom#edge}), written only under the trace switch and never once a tick. {@code took=} is the candidate
     * written on this tick ({@code given} or {@code escape} on a stop); {@code eye=} is his eye BEFORE the move.
     */
    public static String rideHeadroom(UUID rider, UUID body, RideHeadroom.Edge edge, RideHeadroom.Pick took, Vec3 eye,
                                      long tick) {
        return String.format(Locale.ROOT, "RIDE headroom %s rider=%s body=%s took=%s eye=%.3f,%.3f,%.3f tick=%d",
                edge == RideHeadroom.Edge.START ? "start" : "stop", rider, body, took.token(), eye.x(), eye.y(), eye.z(),
                tick);
    }

    /**
     * S8 (Soul Bond, 2026-12-08): ONE PER HIT ON HIM THAT HIS SUMMON TOOK. {@code in} is the hit as it reached him, priced;
     * {@code took} is what left the summon's health (after the bond and its defence; the rest of its health on the hit that
     * empties it, S6). His own health does not move for it.
     */
    public static String rideBond(UUID rider, UUID body, double in, double took, SoulBond.Source source, long tick) {
        return String.format(Locale.ROOT, "RIDE bond rider=%s body=%s in=%.3f took=%.3f source=%s tick=%d", rider, body, in,
                took, source.token(), tick);
    }

    /**
     * S8 (Soul Bond, 2026-12-08): the bond's reduction, ONE PER HIT THAT REACHES A BONDED SUMMON'S HEALTH, ridden or not,
     * redirected or not: {@code in} before, {@code out} after the x (1 - percent/100), before the store.
     */
    public static String bondReduced(SummonStore.Summon s, Vec3 at, double in, double out, long tick) {
        return String.format(Locale.ROOT, "SUMMON bond-reduced %s percent=%.0f in=%.3f out=%.3f tick=%d", where(s, at),
                s.enchants().bond(), in, out, tick) + item(s);
    }

    /**
     * MARK (the seat's brief of 2026-12-21, C10): ONE PER HIT THAT MARK ADDED TO, written BEFORE its hit line, which then
     * reads the marked amount as its {@code sent=}. The identity fields, the victim (the ordered mob), Mark's percent and
     * Empower's as fixed at the cast, what the hit would have sent unmarked ({@code before}), what it sends, and the tick.
     * A hit Mark did not touch writes no line.
     */
    public static String mark(SummonStore.Summon s, Vec3 at, UUID victim, double before, double sent, long tick) {
        return String.format(Locale.ROOT, "SUMMON mark %s victim=%s percent=%.0f empower=%.0f before=%.3f sent=%.3f tick=%d",
                where(s, at), victim, s.enchants().mark(), s.enchants().empower(), before, sent, tick) + item(s);
    }

    /**
     * ARCANE BATTERY (2026-12-21, C10): one step that healed a summon, on its own thread. {@code discarded} is the mana his
     * pool's ceiling threw away in the step, {@code perMana} the HP per mana at the summon's cast score, {@code heal} what
     * the step sent (capped at the summon's missing health), then the summon's health before it and its max (the port applies it a tick later, capped there). Always written; a
     * step that heals nothing writes nothing.
     */
    public static String battery(SummonStore.Summon s, Vec3 at, double discarded, double perMana, double heal,
                                 double before, double max, long tick) {
        return String.format(Locale.ROOT,
                "SUMMON battery %s discarded=%.3f per_mana=%.3f heal=%.3f before=%.3f max=%.3f tick=%d",
                where(s, at), discarded, perMana, heal, before, max, tick) + item(s);
    }

    public static String hit(SummonStore.Summon s, Vec3 at, UUID victim, double authored, String element, long tick) {
        return hit(s, at, victim, authored, s.damage(), element, tick);
    }

    /**
     * A hit whose sent amount is not the summon's own {@code damage} (the Mini Golem Seeds brief's G6: a bolt sends
     * damage x its fraction). {@code authored} is the term before the score, {@code sent} what reached the call. The same
     * fields, in the same order, as every hit line before.
     */
    public static String hit(SummonStore.Summon s, Vec3 at, UUID victim, double authored, double sent, String element,
                             long tick) {
        return String.format(Locale.ROOT, "SUMMON hit %s victim=%s authored=%.3f score=%d sent=%.3f crit=none class=0"
                + " level=0 element=%s tick=%d", where(s, at), victim, authored, s.score(), sent, element, tick)   // X2: the server tick
                + item(s);
    }

    public static String teleport(SummonStore.Summon s, Vec3 to, Vec3 from) {
        return String.format(Locale.ROOT, "SUMMON teleport %s from=%.2f %.2f %.2f", where(s, to), from.x(), from.y(),
                from.z()) + item(s);
    }

    /**
     * RULING D: a summon's death, its drops cleared. Keyed on the body's summon MARKER, not the store (the store may
     * already have let it go), so the owner is the marker's text ({@code -} when it names none). By named fields: how
     * many stacks and how much XP were cleared, and the tick.
     */
    public static String dropsCleared(String owner, UUID body, String entity, SummonDrops.Cleared c, long tick) {
        return String.format(Locale.ROOT, "SUMMON drops_cleared owner=%s body=%s entity=%s stacks=%d xp=%d tick=%d", owner,
                body, entity, c.stacks(), c.xp(), tick);
    }

    public static String removed(SummonStore.Summon s, Vec3 at, SummonRemoval cause) {
        return "SUMMON removed " + where(s, at) + " cause=" + cause.token() + item(s);
    }

    public static String goalsRestored(SummonStore.Summon s, Vec3 at, int foreign) {
        return "SUMMON goals restored " + where(s, at) + " foreign=" + foreign + item(s);
    }
}
