package io.github.butterflysmp.rpg.paper.weapon;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * The two pieces of timing state a vanilla-driven basic melee hit needs, and nothing else.
 *
 * <p>Both exist because the hit is split across TWO vanilla events. {@code PrePlayerAttackEntityEvent}
 * fires at the top of {@code Player#attack} and is the only place the swing's charge can still be
 * read; {@code EntityDamageByEntityEvent} fires from inside {@code hurt()} and is the only place we
 * know the hit actually landed. This carries what the first knows to the second.
 *
 * <h2>1. The pending swing (per attacker)</h2>
 * One entry per attacker, overwritten each attack. The two events are the same tick, the same
 * thread, and the damage event fires nested inside {@code attack()}, so an entry can only go stale
 * when a swing never landed -- an i-framed re-hit, an unattackable target, a cancelled event. That
 * bounds it at one entry per online player; {@link #forgetAttacker} drops it on quit.
 *
 * <h2>2. The window, per ATTACKER AND VICTIM (the seat's W1, 2026-12-11)</h2>
 * Ben: <i>"I've known about this issue and recommend making I frames per player per mob, not per mob."</i> A player's
 * claim on a mob is refused only by HIS OWN claim on that mob in the last {@link #WINDOW_TICKS} ticks; another
 * player's claim never refuses his. Until 2026-12-11 the key was the victim alone, so a second player's swing inside
 * the first's window dealt nothing (READ, {@code docs/accounts/playtest-reads.md} M1). One player alone is unchanged:
 * his claims are refused by his own, exactly as before. <b>Never observed with two players</b>: Ben's one account
 * cannot stage it, so {@code MeleeHitsTest}'s two-attacker tests are what hold it.
 *
 * <h2>Why the window does not read noDamageTicks</h2>
 * Vanilla lets a re-hit through inside the i-frame window when {@code amount > lastHurt}, dealing
 * only the DIFFERENCE. We do not deal a difference -- we deal the weapon's full custom damage -- so
 * riding that rule directly would let a player click through a rising charge and land roughly five
 * full-damage hits inside one 10-tick window. Spam would beat timing, which inverts the entire
 * charge model.
 *
 * <p>The obvious guard is to ask the victim whether it is inside its i-frames
 * ({@code getNoDamageTicks() > 10}, vanilla's own test). <b>The 2026-08-28 Step 0 boot disproved
 * it.</b> The instrumentation logged 20 {@code FIRE_TICK} events plus {@code FALL} and {@code LAVA},
 * every one of them driving the same counter:
 *
 * <pre>
 * [STEP0] OTHER victim=ZOMBIE cause=FIRE_TICK rawDamage=1.0000 victimIFrames=0
 * [STEP0] OTHER victim=BAT    cause=LAVA      rawDamage=4.0000 victimIFrames=10
 * </pre>
 *
 * A burning mob takes a fire tick every second, so a noDamageTicks-based guard would read "not
 * fresh" for about ten of every twenty ticks and our melee would deal ZERO for half of every second
 * -- strictly worse than the vanilla it imitates. And that is not an edge case here: this project
 * ships a fire element and a Scorch DoT, so setting mobs alight is a designed interaction.
 *
 * <p>So the window keys on OUR OWN hit history instead. Environmental damage cannot suppress a
 * swing, and "one custom hit per victim per {@link #WINDOW_TICKS} ticks" still holds however fast
 * the player clicks. We inherit vanilla's i-frames for WHEN THE EVENT FIRES -- a re-hit vanilla
 * refuses outright never reaches us -- and own only WHEN WE APPLY DAMAGE.
 *
 * <p>The window has a second reader now: {@link #landedThisTick} derives "a real hit landed on this
 * victim this tick" from the stamp the claim already writes, and the knockback gate uses it to let
 * vanilla's melee push through on exactly the hits that dealt damage. Derived rather than stored, so
 * the two cannot drift and there is no second map to bound.
 *
 * <h2>Threading and bounds</h2>
 * A map of victims, each holding a map of attackers to the tick their window reopens. Both are
 * {@code ConcurrentHashMap}s, and every write to one victim's pairs goes through {@code compute} on
 * that victim's key, so a claim (on the victim's thread) and an attacker's quit (on his own thread,
 * which under Folia need not be the victim's) cannot lose each other's writes. On Paper today all of
 * them are the main thread.
 *
 * <p>Its own map, not the shared ability-cooldown tracker, for the reason it always had: {@link #forget}
 * drops a whole victim, and on the shared instance that would also wipe that entity's ability
 * cooldowns. (Until 2026-12-11 it was a private {@code CooldownTracker}; that class keys one id, and a
 * pair needs two.)
 *
 * <p><b>Bounds (W5).</b> A victim's {@link #forget} (death, despawn, chunk-unload) drops ALL his pairs.
 * An attacker's {@link #forgetAttacker} (quit) drops his pairs on every victim, and a victim left with
 * none leaves with them. A LAPSED pair (its ten ticks run out) leaves at the next claim on that victim,
 * by anyone, which prunes every lapsed pair on it first; until then it is held, and inert: it refuses
 * nothing and signals nothing. So a victim holds at most one pair per online attacker, and
 * {@link #trackedVictims} and {@link #trackedPairs} are the leak checks.
 */
public final class MeleeHits {

    /**
     * How long one victim is closed to further custom melee damage FROM ONE ATTACKER. Matches
     * vanilla's own i-frame window (invulnerableTime counts down from 20 and re-hits are refused
     * above 10), so the cadence a player feels is the cadence vanilla would have given them.
     */
    public static final int WINDOW_TICKS = 10;

    /** Victim to (attacker to the tick his window on that victim reopens). See the class javadoc's bounds. */
    private final Map<UUID, Map<UUID, Long>> windows = new ConcurrentHashMap<>();

    private final Map<UUID, Swing> pending = new ConcurrentHashMap<>();

    /**
     * The damage the PRIMARY target took, per attacker, stamped with the tick it was dealt on. What
     * the sweep rider takes its fraction of.
     */
    private final Map<UUID, PrimaryHit> primaries = new ConcurrentHashMap<>();
    private final LongSupplier currentTick;

    public MeleeHits(LongSupplier currentTick) {
        this.currentTick = currentTick;
    }

    /** What the pre-attack event knew and the damage event needs. */
    public record Swing(UUID victim, double charge) {}

    /** What the primary hit dealt, and the tick it dealt it on. */
    /** One swing's primary hit: what it dealt, the element it wore, and the tick it landed on. */
    public record PrimaryHit(double damage, String element, long tick) {}

    /** Remember this attacker's swing. Overwrites any previous one, which by then never landed. */
    public void record(UUID attacker, UUID victim, double charge) {
        pending.put(attacker, new Swing(victim, charge));
    }

    /**
     * Take this attacker's pending swing, if it is the one that just landed on {@code victim}.
     *
     * <p>Removes unconditionally: a swing is consumed by the attempt, not by the success, so a
     * mismatch cannot leave a stale entry to be misread by the next hit. The victim check is what
     * makes a mismatch fail CLOSED -- an absent or mismatched swing yields empty, and the caller
     * deals no custom damage rather than guessing at a charge.
     */
    public Optional<Swing> consume(UUID attacker, UUID victim) {
        Swing swing = pending.remove(attacker);
        if (swing == null || !swing.victim().equals(victim)) return Optional.empty();
        return Optional.of(swing);
    }

    /**
     * Claim the right for {@code attacker} to deal custom melee damage to {@code victim} now.
     *
     * <p>True at most once per {@link #WINDOW_TICKS} for one attacker on one victim (W1); another
     * attacker's claim on the same victim never refuses this one. Claiming is a mutation, not a
     * question: the caller must act on a true and must not call it twice for one hit.
     *
     * <p>Every lapsed pair on this victim is pruned first (W5: this is how a lapsed pair leaves). The
     * refusal reads the attacker's own reopening tick, not the presence of his pair, so the prune is a
     * bound on the map and nothing more.
     */
    public boolean claimWindow(UUID attacker, UUID victim) {
        long now = currentTick.getAsLong();
        boolean[] claimed = {false};
        windows.compute(victim, (v, held) -> {
            Map<UUID, Long> pairs = held == null ? new ConcurrentHashMap<>() : held;
            pairs.values().removeIf(reopensAt -> reopensAt <= now);   // W5: lapsed pairs leave here
            Long hisReopensAt = pairs.get(attacker);
            if (hisReopensAt != null && now < hisReopensAt) return pairs;   // W1: refused by HIS OWN claim only
            pairs.put(attacker, now + WINDOW_TICKS);
            claimed[0] = true;
            return pairs;
        });
        return claimed[0];
    }

    /**
     * Did {@code attacker}'s real melee hit land on {@code victim} on THIS tick? (W3: the push a
     * knockback event naming him may keep.) Everything below about {@link #anyLandedThisTick} holds
     * for the pair.
     */
    public boolean landedThisTick(UUID attacker, UUID victim) {
        Map<UUID, Long> pairs = windows.get(victim);
        Long reopensAt = pairs == null ? null : pairs.get(attacker);
        return reopensAt != null && reopensAt - currentTick.getAsLong() == WINDOW_TICKS;
    }

    /**
     * THE KNOCKBACK VERDICT (W3): may a vanilla melee push on {@code victim} stand? When the event
     * names a player, only if THAT player landed on that victim this tick. When it names none, exactly
     * the verdict before the window was per attacker: if anyone landed on that victim this tick
     * ({@code MeleeHitsTest.aPushNamingNoPlayerStandsExactlyOnTheTickAClaimLandedOnThatVictim}, written
     * and run green before the change).
     */
    public boolean pushStands(Optional<UUID> namedPlayer, UUID victim) {
        return namedPlayer.map(player -> landedThisTick(player, victim)).orElseGet(() -> anyLandedThisTick(victim));
    }

    /**
     * Is a hit inside vanilla's own damage window, by vanilla's own test (W4)? READ in the pinned
     * server, {@code LivingEntity.hurtServer} offsets 136-149: {@code (float) damageCooldownTime >
     * (float) invulnerableDuration / 2.0f}. The API reads those two fields as
     * {@code LivingEntity.getNoDamageTicks()} ({@code CraftLivingEntity}: {@code getfield
     * damageCooldownTime}) and {@code getMaximumNoDamageTicks()} ({@code getfield
     * invulnerableDuration}). Asked inside the damage event it answers what vanilla just tested: the
     * event fires (offsets 188 and 260) before either field is written. Pure, for the unit test.
     */
    public static boolean insideVanillaWindow(int noDamageTicks, int maximumNoDamageTicks) {
        return (float) noDamageTicks > (float) maximumNoDamageTicks / 2.0f;
    }

    /**
     * Did ANY real melee hit land on {@code victim} on THIS tick? The verdict for a knockback event
     * that names no player.
     *
     * <p>The knockback gate reads this. It is deliberately NOT "is the window active": a mob hit
     * three ticks ago still has an active window, so a windowed-out click now would read as active
     * and release a push it did not earn. Tick-exact is the whole point of it.
     *
     * <p>For a SINGLE attacker that release turns out to be unreachable -- the 2026-08-28 boot showed
     * vanilla suppressing a windowed-out re-hit's knockback upstream, before the gate is consulted
     * (tick 12170: a re-hit reached the rider, claimed nothing, and raised no knockback event). The
     * tick-exactness earns its keep in the cases that boot did not cover -- co-op, and any desync
     * between our window and the victim's real state -- not in single-attacker spam.
     *
     * <p>DERIVED from the window rather than stored beside it. {@link #claimWindow} already stamps
     * the pair with {@code reopensAt = now + WINDOW_TICKS}, so a FULL window remaining means that
     * claim happened on this very tick; nine means last tick; none means never. That leaves no
     * second map to leak, nothing for {@link #forget} to miss, and no way for the two to disagree
     * about what counts as a hit -- the claim IS the hit.
     *
     * <p>A pure query, and unlike {@link #claimWindow} it may be asked any number of times for one
     * hit -- which it MUST be. Paper's {@code EntityPushedByEntityAttackEvent} warns that "some
     * entities might trigger this multiple times on the same entity as multiple acceleration
     * calculations are done", and the 2026-08-28 knockback boot MEASURED exactly that:
     *
     * <pre>
     * tick  sprinting  knockbackEvents
     * 534   false      1
     * 568   true       2      &lt;-- two ENTITY_ATTACK events for ONE hit
     * 647   true       2
     * 721   true       2
     * </pre>
     *
     * Eleven non-sprint hits raised one event each; three of four SPRINT hits raised two. So a
     * consume-on-read signal would have cancelled the second event on a sprint hit and eaten the
     * sprint bonus -- the exact feel this pass exists to deliver, lost to a guard meant to protect
     * it. The tick stamp is the bound instead, and it expires on its own.
     */
    public boolean anyLandedThisTick(UUID victim) {
        Map<UUID, Long> pairs = windows.get(victim);
        if (pairs == null) return false;
        long now = currentTick.getAsLong();
        for (long reopensAt : pairs.values()) if (reopensAt - now == WINDOW_TICKS) return true;
        return false;
    }

    /**
     * Remember what the PRIMARY target was just hit for AND with what element, so the sweep rider can
     * take a fraction of the one and carry the other.
     *
     * <p>Stamped with the current tick rather than given a lifecycle, exactly as {@link #landedThisTick}
     * derives its answer from the window's stamp: there is nothing to expire, nothing for
     * {@link #forget} to miss, and no way for a stale number from an earlier swing to be read as this
     * swing's. Overwrites, like {@link #record} -- one attacker has one primary hit per swing.
     *
     * <p><b>THE TWO FACTS ARRIVE AS ONE VALUE AND ARE STORED AS ONE, NEVER SOURCED SEPARATELY.</b>
     * That is the property worth protecting here, and it is not the one the types protect: a
     * {@code double} and a {@code String} cannot be transposed -- that is a compile error, so no row
     * is written for it -- but a stash that took the amount from one report and the element from
     * another would type-check perfectly and put one swing's element on another swing's number.
     * {@code WeaponFire.landVanillaMelee}'s one-slot sink therefore captures the PAIR, not two
     * fields, so there is no arrangement of calls that can separate them.
     *
     * <p><b>Two damage effects in one melee payload are resolved BEFORE this, and the rule is
     * FIRST-WINS.</b> That sink keeps the first report and drops the rest, matching
     * {@code DamagePayload.of} so the tooltip and the sweep cannot disagree about one weapon. So this
     * method is called exactly once per swing and has no ambiguity to detect -- a guard here would be
     * unreachable. The overwrite above is about a LATER swing replacing an earlier one, which the tick
     * stamp already makes safe.
     *
     * <p>Only ever called with a number {@code EffectApplier} actually dealt. That is what makes the
     * absence in {@link #primaryHitThisTick} meaningful rather than merely unset.
     */
    public void recordPrimaryHit(UUID attacker, double damage, String element) {
        primaries.put(attacker, new PrimaryHit(damage, element, currentTick.getAsLong()));
    }

    /**
     * What this attacker's primary hit dealt THIS TICK and with what element, or empty.
     *
     * <p><b>A pure query, and it MUST NOT consume.</b> One sweeping swing raises one damage event per
     * swept mob, and every one of them needs this same value: a consume-on-read would serve the
     * first bystander and silently leave the rest untouched. This is the same lesson
     * {@link #landedThisTick} learned from the 2026-08-28 knockback boot, where a consuming signal
     * would have eaten the second of a sprint hit's two knockback events -- and it is why both
     * readers are bounded by a tick stamp instead of by removal.
     *
     * <p>TICK-EXACT, not "the most recent hit". Vanilla raises every sweep event inside the same
     * synchronous {@code Player#attack} as the primary, so a stamp from any earlier tick belongs to a
     * different swing and must not be read as this one's. Empty is the FAIL-CLOSED answer the sweep
     * rider deals nothing on: a windowed-out primary, an untagged or broken weapon, a swing that
     * connected with nothing -- none of them stash, so none of them sweep.
     *
     * <p><b>PRESENCE MEANS BOTH FACTS ARE KNOWN.</b> One Optional over the pair, never an Optional
     * amount beside a separately-nullable element: a value that were present with an unknown element
     * would let the sweep deal damage and accrue nothing, which is exactly the
     * primary-burns-bystanders-do-not asymmetry that carrying the element exists to remove.
     */
    public Optional<PrimaryHit> primaryHitThisTick(UUID attacker) {
        PrimaryHit hit = primaries.get(attacker);
        if (hit == null || hit.tick() != currentTick.getAsLong()) return Optional.empty();
        return Optional.of(hit);
    }

    /**
     * Drop ALL of a victim's pairs, every attacker's (W5). Call on death, despawn and chunk-unload,
     * or the map grows forever.
     */
    public void forget(UUID victim) {
        windows.remove(victim);
    }

    /**
     * Drop an attacker's un-landed swing, their stashed primary hit, AND their window on every victim
     * (W5). Call on quit. A victim left holding no pair leaves the map with it.
     *
     * <p>The primary stash would expire on its own at the next tick boundary, so this is a bound on
     * the MAP rather than on the value: without it an entry per player who ever swung would sit there
     * until restart, correct but unbounded. His pairs are the same: a returning player is not refused
     * by them (they lapse in ten ticks), but each would sit on its victim until that victim's next claim.
     */
    public void forgetAttacker(UUID attacker) {
        pending.remove(attacker);
        primaries.remove(attacker);
        for (UUID victim : windows.keySet()) {
            windows.computeIfPresent(victim, (v, pairs) -> {
                pairs.remove(attacker);
                return pairs.isEmpty() ? null : pairs;
            });
        }
    }

    /** Victims holding any pair. The leak check. */
    public int trackedVictims() {
        return windows.size();
    }

    /** Attacker-and-victim pairs held, lapsed ones included until they leave (W5). The leak check. */
    public int trackedPairs() {
        int n = 0;
        for (Map<UUID, Long> pairs : windows.values()) n += pairs.size();
        return n;
    }

    /** Attackers holding an un-landed swing. Bounded by the online player count. */
    public int pendingSwings() {
        return pending.size();
    }

    /** Attackers holding a stashed primary hit. Bounded by the online player count. The leak check. */
    public int stashedPrimaries() {
        return primaries.size();
    }
}
