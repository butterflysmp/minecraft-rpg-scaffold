package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.build.Touchdown;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * The world, as far as core cares. This is the seam between game logic and
 * the server. In production it is backed by Paper. In tests it is a HashMap.
 *
 * schedule() is the ONLY way core defers work. It never touches a scheduler
 * directly, which is what lets the Paper adapter route the callback onto the
 * correct region thread (or, one day, a Folia region thread) without core
 * knowing threads exist.
 */
public interface CombatWorld {

    /**
     * Every combatant within {@code radius} of {@code center}, each paired with a snapshot
     * read here, on this thread. Only legal on the thread owning {@code center}'s region.
     */
    Collection<Combatant> combatantsNear(Vec3 center, double radius);

    /**
     * The combatant with this id, if it is here.
     *
     * Exists for Self casts: CastResult.Success carries only an immutable snapshot of the
     * caster, so acting on the caster needs its handle fetched again on the thread that
     * owns it. The alternative -- carrying a live handle across the region hop -- is the
     * bug this port was split to prevent.
     *
     * Only legal on the thread owning that combatant.
     */
    Optional<Combatant> combatant(UUID id);

    /**
     * The first combatant or block struck by the segment from {@code from} to
     * {@code to}, ignoring {@code ignoreId} (the caster, who is standing at the
     * origin of their own ray).
     *
     * One method serves both shapes that need it: a Ray cast walks the whole
     * range at once, and a Projectile casts the short segment it travelled this
     * tick. Empty means the segment reached {@code to} unobstructed.
     *
     * (2026-12-20, INSTANT BEAMS: a Ray does not trace its whole range in one call. It
     * traces one chunk column per call and hands the next column on with
     * {@link #continueAt}, which on Paper runs it in the same tick.)
     *
     * Like combatantsNear, this reads the world and is only legal on the thread
     * that owns the region containing the segment.
     */
    Optional<RayHit> castRay(Vec3 from, Vec3 to, UUID ignoreId, io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker);

    /**
     * {@link #castRay} ignoring EVERY body in {@code ignoreIds} (the caster among them), with every other filter the
     * same: live bodies only, and a body the sides table refuses to this attacker passed through. A PIERCING bolt
     * (P2 to P7, 2026-12-12) asks it again along the same segment with each body it has struck or passed added, so the
     * bodies on one segment come back nearest first. A bolt with no pierce never calls it.
     */
    Optional<RayHit> castRay(Vec3 from, Vec3 to, java.util.Set<UUID> ignoreIds,
                             io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker);
    // Q3 (the seat, 2026-11-24): THE PICK PASSES THROUGH a body exactly when MobHostility.refusedSummonCell(attacker,
    // body) is true, so a PLAYER's ray and projectile pass through any player's summon, and the swing, cone, swept ray,
    // ray and projectile agree. The skip lives HERE, in the one place a ray picks, in every implementation.

    /**
     * Every live body near the segment from {@code from} to {@code to} (any whose box, grown by {@code reach}, could
     * meet it), the {@code ignoreId} body excluded, each with its box; and where the segment first meets a block with a
     * collision box. NOT judged: {@link RaySweep#struck} decides who is struck, in core, on the Knell mob's geometry.
     *
     * <p>Only a PIERCING or TOLERANT ray asks this (the seat's brief of 2026-11-21, the Knell Beam); every other ray
     * stays on {@link #castRay}. The same body filter as {@code castRay}: live living bodies, the caster excluded.
     *
     * <p>Like {@code castRay}, only legal on the thread that owns the region containing the segment. Abstract rather than
     * {@code default}, so an implementor that has not answered it does not compile.
     */
    RaySweep sweepRay(Vec3 from, Vec3 to, UUID ignoreId, double reach);

    /**
     * Whether the segment from {@code from} to {@code to} is clear of BLOCKS. Nothing else
     * stops it: an entity standing in the way does not.
     *
     * That is the whole reason this is not {@link #castRay}. castRay reports the first
     * block OR combatant it meets, so asking it for a sight line reads a mob standing
     * behind another mob as blocked. Melee wants block line of sight, the way vanilla
     * does -- you may hit a mob through a mob, but not through a wall.
     *
     * Like combatantsNear and castRay this reads the world, and is only legal on the
     * thread that owns the region containing the segment. Unlike castRay it can honour
     * that today: its callers trace at most a melee reach -- 3 to 3.5 blocks in shipped
     * content -- so the segment straddles at most one chunk plane and stays inside the
     * region the caster's eye already put us on. A Ray's 30 blocks do not, which is the
     * Folia defect the adapter documents on combatantsNear.
     *
     * A zero-length segment is clear: there is nothing between a point and itself.
     */
    boolean lineOfSightClear(Vec3 from, Vec3 to);

    /**
     * Defer {@code task} by at least {@code delayTicks}, on the thread owning
     * {@code near}'s region.
     *
     * {@code delayTicks} must be >= 1. There is no "schedule this for the current
     * frame": the Paper adapter clamps a delay of 0 up to 1 tick, so asking for 0
     * would quietly get you 1. To act on the current frame, act inline.
     */
    void schedule(Vec3 near, int delayTicks, Runnable task);

    /**
     * Run {@code task} NOW, on this thread, when this thread may touch the world at {@code near}; otherwise defer it
     * there exactly as {@code schedule(near, 1, task)} does (INSTANT BEAMS, Ben, 2026-12-20: "yes", to "Do you want
     * beams to hit instantly at any range, as described?").
     *
     * <p><b>Only the ray walk calls it</b> ({@code CastExecutor.stepRay} and {@code stepSweep}), to hand the next chunk
     * column's segment on. {@code near} must lie INSIDE the column the task will read, never on a chunk plane: a plane
     * coordinate belongs to the column on its positive side ({@link ChunkTraversal#columnOf}), which for a ray
     * travelling {@code -x} or {@code -z} is the column behind it, not the one ahead.
     *
     * <p><b>Why this does not reintroduce the region problem the walk exists to prevent.</b> Each segment is still
     * bounded by chunk planes and still traced on its own; only the hand-off between segments changed. The answer is
     * asked per segment, of the column that segment lies in, so a task runs inline only on a thread that owns that
     * column. On Paper every column is owned by the main thread, so a whole ray resolves in the tick it is fired; on
     * Folia it would hop a tick only where a real region border lies across the ray.
     *
     * <p><b>Two ways the not-owned and the owned path differ from the walk before 2026-12-20</b> (Update 6 tidy, T8;
     * the seat's review of #642). Neither is guarded, and neither changes anything on Paper today:
     * <ul>
     *   <li><b>The not-owned hand-off is scheduled at {@code near}, the MIDPOINT of the next segment, not at the
     *       chunk plane.</b> Before, it was {@code schedule(to, 1, ...)} with {@code to} on the plane. For a ray
     *       travelling {@code -x} or {@code -z} that is a correction on the Folia path: the plane belongs to the
     *       column being left, so the old hand-off was scheduled into the region behind the ray.</li>
     *   <li><b>A throw in a later segment now unwinds into the caller.</b> An inline task runs on the caller's stack,
     *       so an exception from segment 2 onward would cut what the caller had left to do: a volley's remaining
     *       shots, a fan's remaining rays. Before, each later segment was its own scheduled task, and the scheduler
     *       caught its throw. Segment 0 always ran on the caller's stack, and no shipped effect throws.</li>
     * </ul>
     *
     * <p>Abstract, so a world that has not answered does not compile.
     */
    void continueAt(Vec3 near, Runnable task);

    /**
     * {@link #schedule}, returning a HANDLE that {@link #cancelScheduled} ends it by (2026-11-23, the seat's item 6: the
     * orb's expiry, which every removal must leave nothing behind of). The same rules: {@code delayTicks >= 1}, the thread
     * owning {@code near}'s region.
     */
    long scheduleCancellable(Vec3 near, int delayTicks, Runnable task);

    /** End a task {@link #scheduleCancellable} returned, if it has not run. Unknown or spent handles are a no-op. */
    void cancelScheduled(long handle);

    /**
     * Defer {@code task} by at least {@code delayTicks}, on the thread that owns this COMBATANT --
     * the entity twin of {@link #schedule}. A no-op if the combatant is not here, and if it goes
     * before the delay elapses the task simply never runs.
     *
     * <p>Both exist because the two questions are different. {@link #schedule} defers work at a
     * PLACE, which is right for a ray walking chunk columns or a fuse burning where it was lit.
     * This defers work AT A BODY, which is the only correct choice when the task's first act is to
     * READ that body: a location-based hop lands on whichever region owns the point you guessed,
     * and a caster who walked out of it is then read from a thread that does not own them.
     *
     * <p>{@code delayTicks} must be >= 1, exactly as {@link #schedule} requires and for the same
     * reason: the Paper adapter clamps 0 up to 1, so asking for 0 would quietly get you 1.
     */
    void scheduleOn(UUID combatantId, int delayTicks, Runnable task);

    /**
     * {@link #scheduleOn}, CANCELLABLE, and registered with a POINT so a clean can end it there (Smolder, the seat's Z6,
     * 2026-11-27; CC'S CALL). The task runs on the thread that owns the COMBATANT, which is what lets it read where he
     * stands; the point ({@code lastKnown}, where he was when this was asked) is what the selftest's pad clean finds it by,
     * as {@link #scheduleCancellable} is found. Returns the handle {@link #cancelScheduled} takes, or {@code -1} when the
     * combatant is not here (nothing is scheduled). The same rules: {@code delayTicks >= 1}; a combatant gone when the
     * delay ends does not run it.
     *
     * <p>Abstract, so an implementor that has not answered does not compile.
     */
    long scheduleOnCancellable(UUID combatantId, Vec3 lastKnown, int delayTicks, Runnable task);

    /** The server's one {@link PulseRuns} (Smolder, Z5): every caster's pulses still to fire. */
    PulseRuns pulseRuns();

    /** The server's one {@link OrbitRuns} (Inferno, I9): every caster's live ring. Abstract, as {@link #pulseRuns} is. */
    OrbitRuns orbitRuns();

    /**
     * A RING BODY (Inferno, I7, 2026-12-22): a floating block display of {@code block} at {@code at}, {@code size} on an edge
     * and centred on its point, at full brightness, NOT glowing, never saved, tagged as a marker (so {@link #placeOrbBody}
     * moves it, eased over one tick, and {@link #removeMarker} removes it) and as a ring body (so a body no live ring owns
     * is swept where it appears). It touches nothing. Returns its id; a block id that names no block spawns nothing and
     * returns a fresh id every later call finds absent. Only legal on the thread owning {@code at}'s region.
     */
    UUID spawnOrbitBody(Vec3 at, String block, double size);

    /**
     * THE RING'S TIMER BAR (Inferno, I8): shown at the top of {@code who}'s screen by the same boss-bar sink Solar
     * Divergence's window draws with (its overlay, the bar in {@code barColor}, the text in {@code element}'s colour), but
     * through no window: no hold of a window's is opened. {@code title} is the ability's display name; the port renders it
     * plain and writes {@link OrbitRing#barText}. Shown again for a player who has one replaces it.
     */
    void showTimer(UUID who, String title, int ticksLeft, int durationTicks, String element, String barColor);

    /** The bar's text and fill, {@code ticksLeft} of {@code durationTicks} left. A player with no bar: a no-op. */
    void updateTimer(UUID who, String title, int ticksLeft, int durationTicks);

    /** The bar hidden. A player with no bar: a no-op. */
    void hideTimer(UUID who);

    /**
     * THE ALLEGIANCE PORT (the seat's A1, 2026-12-02): every harms caller in the engine asks it for (attacker, victim) and
     * passes the answer to {@code MobHostility.harms}. ABSTRACT, not {@code default}: an implementor that does not answer
     * cannot compile (the {@code triggerScoreOf} precedent), so no fixture can stay silent about it.
     */
    io.github.butterflysmp.rpg.core.party.Allegiance allegiance();

    /**
     * THE FRIENDSHIP PORT (Friends piece 2, 2026-12-21; the owner: "Friends can't hurt each other"): every harms caller in the
     * engine asks it for (attacker, victim) beside {@link #allegiance}, and passes the answer to {@code MobHostility.harms}.
     * Nothing that helps asks it. Abstract, as {@link #allegiance} is: an implementor that does not answer cannot compile.
     */
    io.github.butterflysmp.rpg.core.friend.Friendship friendship();

    /**
     * WHETHER A HIT ON THIS BODY WOULD BE REFUSED RIGHT NOW (update 7, 2026-12-21; Ben: "Homing weapons should not target
     * the mage while it is immortal", and "skip both": the dragon too while it cannot be hurt). The answer is the
     * server's one damage gate's ({@code core.fight.DamageGate#refusesNow}), the SAME decision the gate makes at a hit,
     * so a homing pick and the gate cannot disagree. Asking reports nothing and spends nothing. False for a body no
     * fight guards.
     *
     * <p>Abstract, as {@link #allegiance} is: an implementor that does not answer cannot compile. It is a method here
     * rather than the gate itself because {@code core.combat} imports nothing from {@code core.fight} (which imports
     * {@code core.combat}), and a port method keeps it so.
     */
    boolean hitRefusedNow(UUID combatantId);

    /**
     * WHICH PURIFY HEAL CHAIN IS CURRENT ON EACH BODY (Update 6, 2026-12-20): one store per server, so a second Purify,
     * from anyone, restarts a body's heals rather than stacking them. Abstract, as {@link #allegiance} is.
     */
    io.github.butterflysmp.rpg.core.ability.effect.Purification.Regimens purifyRegimens();

    /**
     * A LINK EVERY {@code intervalTicks} ON A BODY'S OWN THREAD, WHEREVER THE BODY GOES (the seat's P-A1 and P-A2,
     * 2026-12-20, for Purify's heal chain). Unlike {@link #scheduleOn}, which this world resolves and which drops a body
     * that has left it, the chain follows the BODY: into another world, through a portal, across a teleport. Each link is
     * handed the body as it is found where it now is, read on its own thread, and returns {@code true} to run again one
     * interval later. {@code gone} runs, once, instead of a link the body can no longer receive: it was removed (a quit,
     * a summon's death or despawn) before the link, or it is not in this world now, at the first. After {@code gone},
     * nothing more runs. {@link #scheduleOn} and {@link #combatant} are unchanged for every other caller.
     *
     * <p>Abstract, as {@link #allegiance} is: a fixture that does not decide how its bodies are followed cannot compile.
     */
    void followBody(UUID bodyId, int intervalTicks, java.util.function.Predicate<Combatant> link, Runnable gone);

    /**
     * A pulse trace line (Z10), written while trace is on. The adapter adds the target's type and the tick
     * ({@link PulseLine#format}).
     */
    void tracePulse(PulseLine line);

    /**
     * Where this combatant's eye is and which way it is LOOKING, right now. Empty if it is not here.
     *
     * <p>A READ, like {@link #combatantsNear} and {@link #castRay}: only legal on the thread that
     * owns this combatant. Pair it with {@link #scheduleOn}, which is what puts you there.
     *
     * <p><b>It is not on {@link CombatantSnapshot}, and that is a decision.</b> A snapshot carries
     * what stays TRUE about a combatant once frozen; a facing is the one thing a caster changes
     * every tick, and it is read precisely because it must NOT be frozen. Putting it on the record
     * would hand every effect that outlives its cast frame -- a projectile, a lingering area -- a
     * stale direction that reads as current, which is the failure the snapshot/handle split exists
     * to prevent.
     */
    Optional<Aim> aimOf(UUID combatantId);

    /**
     * The GEAR SCORE of the weapon this combatant is holding RIGHT NOW, as a whole number where
     * {@link io.github.butterflysmp.rpg.core.weapon.GearScore#BASELINE} scales nothing.
     *
     * <p>A READ, like {@link #aimOf} above: only legal on the thread that owns this combatant.
     *
     * <p><b>It is not on {@link CombatantSnapshot}, and that is a decision -- the same one
     * {@link #aimOf} records, reached by a different route.</b> A held item's score is a property of
     * the ITEM, not of the combatant, and that record is shared with every mob in the game; a
     * component meaningless for half its users acquires a meaning by accident. A score resolved as a
     * {@code Stat} would be worse still: a stat is {@code base + SIGMA(modifiers)}, so the day anything
     * adds a gear-score modifier it would move the TRIGGER path and not the ATTACK path, at the same
     * score, on the same weapon.
     *
     * <h2>*** TOTAL. EVERY ID THIS PORT CAN RESOLVE HAS AN ANSWER, AND THE ANSWER IS WRITTEN DOWN ***</h2>
     *
     * <p><b>{@code GearScore.BASELINE} is the defined answer for a caster with no held gear</b> -- a
     * mob, an empty hand, a vanilla item, an item minted before the score existed. It is stated here
     * in the PORT rather than discovered in an implementation, so the two implementors cannot answer
     * differently and so the decision has somewhere to be revisited the day mob gear arrives. It
     * returns an {@code int} rather than an {@code OptionalInt} for exactly that reason: there is no
     * absent case, only a baseline one.
     *
     * <p><b>Abstract rather than {@code default}.</b> A default returning the baseline would let a
     * test fixture stay silent and still compile -- the blind-fixture shape, where a scan that
     * discovers nothing is indistinguishable from one that found everything in order. Both
     * implementors answer on purpose.
     *
     * <p><b>Re-read per shot, which is a property of the CALLER and not of this method.</b>
     * {@code CastExecutor.volley} calls it once per shot because it rebuilds the whole {@code Caster}
     * each time; a projectile calls it once, at the muzzle. See {@code Caster.withTriggerScore} for
     * why the value is frozen once it is in hand.
     */
    int triggerScoreOf(UUID combatantId);

    /**
     * THE COMBATANT'S OWN GEAR SCORE (Update 6, 2026-12-20): for a player the best-five figure a weapon and four armour
     * seats give ({@code GearScoreItems.averageOf}), the score his sidebar shows; {@code GearScore.BASELINE} for anything
     * else. A READ, legal only on the thread that owns this combatant, read where {@link #triggerScoreOf} is read and
     * frozen onto the {@code Caster} the same way. Abstract, for {@link #triggerScoreOf}'s reason.
     */
    int ownScoreOf(UUID combatantId);

    /**
     * THE GROUND UNDER A POINT (Update 6, 2026-12-20, for the Ember Step trail's look, "at the ground"): the top of the
     * first solid block at or below {@code at}, no more than {@code maxDrop} blocks down, as a point with {@code at}'s x
     * and z; {@code at} itself when there is none in reach. A READ of blocks: legal only on the region that owns
     * {@code at}, so a caller asks it from a task scheduled there.
     */
    Vec3 groundBelow(Vec3 at, double maxDrop);

    /**
     * THE BEHAVIOURAL ENCHANTS ACTIVE ON THE WEAPON {@code combatantId} HOLDS NOW (the seat's B2, 2026-11-23): each
     * enchant that is the active candidate of its slot at level 1 or more and whose file declares a behaviour. Empty for
     * an empty hand, a non-weapon, a mob, and an id this world does not know. Read where {@link #triggerScoreOf} is read,
     * and frozen onto the {@code Caster} the same way, so a slow body lands with the behaviours it was MADE with.
     *
     * <p><b>Abstract</b>, for {@link #triggerScoreOf}'s reason: a default empty list would let a fixture compile while
     * never presenting a behaviour, and no row could see the stamp.
     */
    java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behavioursOf(UUID combatantId);

    /**
     * PIERCING (the seat's P2, 2026-12-12): how many MORE bodies a bolt fired now by the weapon in this combatant's main
     * hand may strike after its first, read on his own thread at the shot, as {@link #behavioursOf} is. 0 for anything
     * that carries no Piercing (every weapon but the two crossbows, by the enchant's own {@code weapon:} list).
     *
     * <p><b>Abstract</b>, for {@link #behavioursOf}'s reason: a default 0 would let a fixture compile while never
     * presenting a pierce.
     */
    int piercesOf(UUID combatantId);

    /**
     * ONE PRIMARY HIT LANDED (B2-B4, 2026-11-23): {@code EffectApplier}'s two damage arms report every damage they
     * actually apply, inside the same gate as {@link #traceHit}. The adapter hands it to the server's one long-lived
     * {@code BehaviourHits}, which ignores a caster that is not a hit ({@code Caster.countsAsHit}) or carries no
     * behaviour, and decides the rest. Called on the thread that owns the TARGET.
     *
     * <p><b>Abstract</b>, so the fixture must say what it does with a hit.
     */
    void primaryHit(Caster caster, Combatant target);

    /** The server's tick now: the clock a behaviour's window and cooldown are counted on. */
    long currentTick();

    /**
     * A dev trace (2026-11-23, Airburst Flames): a projectile SPLIT at {@code at} into {@code bursts}, by
     * {@code casterId}'s cast of {@code source}. The adapter logs it as {@code SPLIT} while {@code /rpg mobtrace} is on,
     * beside PLAYERHIT. It must not throw and must not change anything. Abstract, so the fixture records it.
     */
    void traceSplit(UUID casterId, String source, io.github.butterflysmp.rpg.core.Vec3 at, int bursts);

    /**
     * A dev trace (2026-11-24, Focused Beam): {@code casterId}'s cast of {@code source}, PRESSED at {@code pressedTick},
     * fired its one focused ray from {@code from} with {@code range}, on this tick. The adapter logs it as {@code FOCUSED}
     * while {@code /rpg mobtrace} is on, beside PLAYERHIT: the one line that carries both the press's tick and the beam's,
     * since PLAYERHIT carries none. It must not throw and must not change anything. Abstract, so the fixture records it.
     */
    void traceFocusedBeam(UUID casterId, String source, io.github.butterflysmp.rpg.core.Vec3 from, double range,
                          long pressedTick);

    /**
     * A dev trace (2026-11-24, Early Toll): {@code casterId}'s volley of {@code source}, PRESSED at {@code pressedTick},
     * fires its shot {@code shotIndex} (0 is the first, the wind-up's end) on this tick. Logged as {@code VOLLEYSHOT} while
     * {@code /rpg mobtrace} is on: the shot's tick beside the press's, which PLAYERHIT does not carry. It must not throw and
     * must not change anything. Abstract, so the fixture records it.
     */
    void traceVolleyShot(UUID casterId, String source, int shotIndex, long pressedTick);

    /**
     * WILDFIRE (2026-11-24): the factor a primary hit about to land is multiplied by, recorded on its chain. Asked by the
     * damage arms inside their gate, before {@code applyDamage}. The server's one {@code BehaviourHits} answers
     * ({@code chainFactor}); abstract, so the fixture answers too.
     */
    double hitChainFactor(Caster caster, Combatant target);

    /** The server's one {@link Orbs} (Lapis Crystal's D2, 2026-11-23): every standing orb, one per player. */
    Orbs orbs();

    /** The server's one {@link FusedChunks} (the seat's F2, 2026-11-26, the Blast Fungus): every live fused chunk. */
    FusedChunks fusedChunks();

    /**
     * The server's one {@link io.github.butterflysmp.rpg.core.enchant.ShotCounts} (the Whisper of the Void, brief R1,
     * 2026-12-18): each player's arrows toward the next void pull. Held by its {@code BehaviourHits}. Abstract, so the
     * fixture keeps its own.
     */
    io.github.butterflysmp.rpg.core.enchant.ShotCounts shotCounts();

    /**
     * Tag a fused chunk's body (an item marker from {@link #spawnMarker}) as a fused chunk's, so a sweep can find it once
     * no live chunk owns it. Called AFTER {@link FusedChunks#add} owns its id (the orb's order: the seat's fix of #265).
     */
    void claimFusedBody(UUID bodyId);

    /**
     * The {@code FUSED} trace: {@code FUSED <event> owner=<uuid> id=<n> at=<x>,<y>,<z> [cause=<cause>] tick=<n>}, for
     * {@code throw}, {@code rest}, {@code detonate} (cause {@code fuse} or {@code touch}) and {@code removed}. Always on:
     * one line per event, as the orb's.
     */
    void traceFused(UUID ownerId, long chunkId, String event, io.github.butterflysmp.rpg.core.Vec3 at, String cause);

    /**
     * An orb's body: a marker exactly as {@link #spawnMarker} spawns one (never saved, never picked up, gravity off, an
     * armed despawn after {@code expectedLifetimeTicks}). NOT tagged as an orb: {@link #claimOrbBody} does that once the
     * store owns it (the seat's fix of #265, 2026-11-23). Returns its id.
     */
    UUID spawnOrbMarker(io.github.butterflysmp.rpg.core.Vec3 at, String itemId, int expectedLifetimeTicks);

    /**
     * A BLOCK-DISPLAY ORB BODY at {@code at} (Ben's item 3, 2026-11-23): the block {@code look} names, scaled and centred
     * on its position, glowing in its colour; never saved; TAGGED as a marker (after its add), so {@link #removeMarker}
     * removes it, and NOT as an orb ({@link #claimOrbBody} does that once the store owns it; the seat's fix of #265,
     * 2026-11-23). It has no physics: {@link #placeOrbBody} moves it. Prints one
     * {@code ORBBODY} line read back off the body itself. Returns its id.
     */
    UUID spawnOrbBlock(UUID ownerId, io.github.butterflysmp.rpg.core.Vec3 at,
                       io.github.butterflysmp.rpg.core.ability.CastSpec.OrbBlock look);

    /**
     * Put an orb body spawned by {@link #spawnOrbBlock} at {@code at} (a teleport, smoothed by the client over one tick).
     * A body that is gone is a no-op.
     */
    void placeOrbBody(UUID bodyId, io.github.butterflysmp.rpg.core.Vec3 at);

    /**
     * CLAIM an orb body: tag it as an orb's, so the orphan sweep can find it once no orb owns it (the seat's fix of #265,
     * 2026-11-23). {@code throwOrb} calls it AFTER {@code Orbs.place} owns the body's id, and neither spawn tags a body
     * itself: a spawned body is ADDED to the world, and swept there, before the spawn returns (READ), so a body tagged in
     * the spawn is seen unowned. A body that is gone is a no-op.
     */
    void claimOrbBody(UUID bodyId);

    /**
     * Set a block body's TRANSFORMATION to {@code pose} (its translation, and its turn about the vertical), interpolated by
     * the client over {@code interpolationTicks} from now (Ben's changes to the crystal, 2026-11-23). The body's position,
     * the rest point, does not change. A body that is gone is a no-op.
     */
    void poseOrbBody(UUID bodyId, io.github.butterflysmp.rpg.core.ability.CastSpec.OrbBlock.Pose pose, int interpolationTicks);

    /**
     * {@code ORB} trace lines (D2): {@code event} is {@code rest} (it came to rest at {@code at}) or {@code removed} (with
     * {@code cause}: expired, replaced, quit, death, world_change, stop, orphan). Logged always, not only under mobtrace:
     * one line per throw and per removal, and the boot's after-stop check reads them.
     */
    void traceOrb(UUID ownerId, String event, io.github.butterflysmp.rpg.core.Vec3 at, String cause);

    /**
     * {@code ORBSHOT} trace line (Ben, 2026-11-23: "Draw a line with particles from the crystal to the target"): one per
     * line DRAWN from an orb to a mob it struck, {@code from} the orb's rest point, {@code to} the mob's sight point, in
     * the beam's {@code visual}. Under mobtrace only, as {@code SPLIT} is, so a gate row can read it.
     */
    void traceOrbShot(UUID ownerId, io.github.butterflysmp.rpg.core.Vec3 from, io.github.butterflysmp.rpg.core.Vec3 to,
                      String visual);

    /**
     * A dev trace: {@code EffectApplier} reports every direct ability or weapon hit it lands on a
     * non-player target, and the adapter logs it as {@code PLAYERHIT} while {@code /rpg mobtrace} is on.
     * See {@link TracedHit} for what is and is not reported, and why its amount is the pre-Defense one.
     *
     * <p>Called on the thread that entered the applier, which owns the TARGET (the same thread
     * {@code applyDamage} is called from). It must not throw and must not change anything.
     *
     * <p><b>Abstract rather than {@code default}</b>, for {@link #triggerScoreOf}'s reason: a default
     * no-op would let the test fixture compile without recording, and then no row could see whether
     * the applier reports at all.
     */
    void traceHit(TracedHit hit);

    /**
     * Report how a slamming leap's mark ended, under the same switch as {@link #traceHit} ({@code /rpg mobtrace}):
     * one line per ending, slam or not, so a "no slam" reading is a line that says so rather than an absent
     * PLAYERHIT. {@code feet} is null for an ending that does not slam. Abstract for {@link #traceHit}'s reason.
     */
    void traceLanding(UUID casterId, String source, Touchdown how, Vec3 feet);

    /**
     * Report ONE line about a cast by {@code casterId}, under the same switch as {@link #traceHit}, with his NAME and the
     * server's tick supplied by the port (core knows neither): {@code line} is handed the two and returns the text (the
     * seat's U3 and U4, 2026-11-29: {@code HARVESTER cast player=...}, {@code HUNGER cast player=...}). An unknown
     * caster's name is his id. Abstract for {@link #traceHit}'s reason.
     */
    void traceNamed(UUID casterId, java.util.function.BiFunction<String, Long, String> line);

    /** A line about a caster and one body: his name, the body's kind (as PLAYERHIT names it), the server tick. */
    @FunctionalInterface
    interface NamedPair {
        String line(String caster, String victim, long tick);
    }

    /** {@link #traceNamed}'s two-party form (U4's {@code HUNGER soul} and {@code HUNGER take}). Abstract, as it is. */
    void traceNamed(UUID casterId, UUID victimId, NamedPair line);

    /**
     * The two-party form for a body the caller was HANDED (Update 6 tidy, T10, 2026-12-20): the body is named from that
     * {@link Combatant}, never looked up by id in this world. Purify's heal chain follows its body into another world
     * ({@link #followBody}); there the id form's lookup finds nobody, and it printed {@code target=gone} beside a heal
     * that had just landed. Log text only. Abstract, as the id form is.
     */
    void traceNamed(UUID casterId, Combatant body, NamedPair line);

    /**
     * GRANT SOULS (the seat's U4, 2026-11-29; Hunger: "Gain 1 soul for every mob..."): {@code amount} souls to this
     * player, capped at his max, by the souls service's own gain and store, with no harvesting check. Returns his souls
     * before and after ({@code after == before} at his max, or when he is not yet seeded). Abstract, so a fake answers.
     */
    ResourcePool.Change grantSouls(UUID playerId, int amount);

    /** Fire-and-forget presentation hook. Particles, sounds, damage numbers. */
    void present(Vec3 at, String visualId);

    /**
     * {@link #present} SCALED TO A RADIUS (the void implosion, 2026-11-17): a visual step that is drawn over an area, the
     * implosion's inward spiral, is drawn at {@code radius} blocks rather than at its authored default, so a stage-1
     * Phage's swirl is its own reach wide. Every other step is presented exactly as {@link #present} does. The default
     * ignores the radius, so a port that draws no areas need not answer it.
     */
    default void present(Vec3 at, String visualId, double radius) {
        present(at, visualId);
    }

    /**
     * A SLINGSHOT AMMUNITION'S IMPACT (S6, 2026-12-06): {@code effect} where the shot landed, {@code at}, on {@code target}
     * when it struck a body (null on a block or at the end of its flight). Called on the thread that owns the impact. The
     * decisions are {@code AmmoImpacts}'; the port performs them. The default does nothing, so a port that hosts no
     * slingshot (every test world) need not answer.
     */
    default void ammoImpact(Caster caster, Combatant target, io.github.butterflysmp.rpg.core.weapon.AmmoEffect effect,
                            String item, Vec3 at) {
    }

    /**
     * START AN IMPLOSION'S DRAG at {@code origin} (2026-11-18; {@code shape.drags()}): for the shape's duration the world
     * finds, each tick, every combatant {@code affects} names near the origin (never {@code casterId}; never a creative
     * or spectator player, a shot's carrier, or anything else our hostility rules exempt), reads each one's footing on
     * the thread that owns it, and runs core's {@link io.github.butterflysmp.rpg.core.shape.ImplosionDrag} over them,
     * setting each push's velocity. The drag is point work at the origin: the world's clean ends it. Abstract on
     * purpose, like {@link CombatantHandle#applyPull}: a new port must decide.
     */
    void startDrag(Vec3 origin, io.github.butterflysmp.rpg.core.shape.Implosion shape,
                   io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Affects affects, UUID casterId);

    /**
     * Draw a named visual ALONG the segment from {@code from} to {@code to}, rather than at a
     * point. A beam.
     *
     * <p><b>ONE REGION HOP FOR THE WHOLE SEGMENT, AND THE CHUNK-COLUMN WALK IS WHAT MAKES THAT
     * LEGAL.</b> {@link #present} does its own hop per call, so core walking a segment and calling
     * it N times would be N region hops per tick -- roughly a hundred, for a 26-block beam at four
     * samples per block. This is one. It is sound precisely because the only caller hands it a
     * segment bounded by chunk planes ({@link ChunkTraversal}), so the segment lies inside one
     * chunk column by construction, and a column belongs to exactly one region. <b>The architecture
     * that made the beam awkward to draw is the same one that makes drawing it this way safe.</b>
     *
     * <p>So the contract is narrower than the signature: DO NOT call this with an arbitrary
     * segment. A caller that has not confined its segment to a column must walk columns first.
     *
     * <p>Fire-and-forget like {@link #present}, and an unknown id is a content mistake rather than
     * a programming error.
     */
    void presentAlong(Vec3 from, Vec3 to, String visualId);

    /**
     * Throw a real item of material {@code itemId} from {@code origin} moving at {@code velocity},
     * and return its id. The item flies and lands under ordinary physics -- it IS the marker for
     * a thrown detonator, so no separate display entity is planted. The id, never the entity, is
     * what core keeps -- the same discipline as a caster's UUID: it outlives the frame that threw
     * it, and holding the entity would pin it.
     *
     * Only legal on the thread owning {@code origin}'s region, like every other world write.
     */
    UUID throwMarker(Vec3 origin, Vec3 velocity, String itemId);

    /**
     * Plant a marker of material {@code itemId} AT {@code at} and return its id -- inert, going
     * nowhere on its own. The caller owns its motion from here and supplies it with
     * {@link #driveMarker}.
     *
     * <p>The opposite of {@link #throwMarker} in the one way that matters: that one hands the item
     * to physics and reads back where physics took it, this one is a body rendered at a position
     * something else computed. A projectile that resolves on a traced segment cannot let physics
     * own the position, or the thing you see and the thing you hit are two different objects.
     *
     * <p><b>{@code expectedLifetimeTicks} is not decoration.</b> It is how long the caller expects
     * to need the marker, and the adapter uses it to arm a death that does NOT depend on the caller
     * ever coming back. That matters because the caller is a chain of scheduled callbacks with no
     * {@code finally}: a task scheduled into a region that unloads, or a server that stops, simply
     * does not fire, and what is left behind is a real entity that only our code removes. Every
     * other exit is the caller's job; this parameter covers the exit where there is no caller left.
     *
     * <p>Only legal on the thread owning {@code at}'s region, like every other world write.
     */
    UUID spawnMarker(Vec3 at, String itemId, int expectedLifetimeTicks);

    /**
     * A SCALED ITEM BODY (Solar Flare, the seat's F9, 2026-11-27): the item {@code itemId} drawn at {@code scale} at
     * {@code at}, as {@link #spawnMarker}'s body is, and driven, read and removed by the same {@link #driveMarker},
     * {@link #markerLocation} and {@link #removeMarker}. In production a display entity: it cannot be picked up, is
     * never saved, and carries the marker tag a clean finds. Abstract, so no world can compile without answering.
     *
     * <p>Only legal on the thread owning {@code at}'s region, like every other world write.
     */
    UUID spawnDisplayMarker(Vec3 at, String itemId, double scale, int expectedLifetimeTicks);

    /**
     * Plant a BOLT BODY of kind {@code body} -- an arrow or a fireball -- at {@code at}, already
     * moving at {@code velocity}, and return its id.
     * The sibling of {@link #spawnMarker}, and everything that method's contract says about
     * ownership, {@code expectedLifetimeTicks} and {@link #driveMarker} applies here unchanged.
     *
     * <p><b>WHY A SIBLING AND NOT A MATERIAL ID ON THE EXISTING METHOD.</b> {@code spawnMarker}
     * takes an ITEM id and renders a dropped item. An arrow body is not an item and has no item id;
     * passing a magic string like {@code "arrow"} through {@code itemId} would put a value in that
     * parameter which is not the thing the parameter is named for, and which the next reader
     * resolves as a {@code Material}. <b>Two shapes, two methods.</b>
     *
     * <p><b>WHY {@code velocity} IS A PARAMETER, AND IT IS THE OPPOSITE OF THE ITEM MARKER'S
     * RULE.</b> {@code spawnMarker}'s shared configuration ZEROES the velocity, and argues at
     * length that <i>a marker must SAY it moves rather than forget to say it does not</i> -- correct,
     * because a fresh item entity has a random pop and a still body is the safe default.
     *
     * <p><b>An arrow derives its ROTATION from its own velocity, so for this body the safe default
     * is inverted.</b> Spawned still, it has no direction to point in on its launch frame, and the
     * platform smooths rotation across ticks, so it would visibly SNAP into line one tick later.
     * The launch velocity is therefore part of creating the body, not something done to it
     * afterwards -- which is why it is a constructor argument here and a forbidden one there.
     *
     * <p><b>{@code body} NAMES THE KIND, AND CORE DOES NOT KNOW WHAT EITHER KIND IS.</b> It is the
     * authored {@code body:} id ({@code arrow}, {@code fireball}), passed through as a string the
     * way {@code itemId} is. It grew here on the day a second body existed (LEGACY-B, the Blaze
     * King's Staff's fireball), as {@code AbilitySchema.parseBody}'s javadoc said it would; the
     * schema refuses any id the adapter cannot build, so an unknown one never reaches this call.
     * <b>The velocity rule above is the arrow's reason, and it does no harm to a fireball</b>: a
     * fireball has no rotation to take from it, and the drive overwrites it on the launch frame.
     *
     * <p>Only legal on the thread owning {@code at}'s region, like every other world write.
     */
    UUID spawnBoltMarker(Vec3 at, Vec3 velocity, int expectedLifetimeTicks, String body);

    /**
     * Drive a marker: give it {@code stepVelocity} as this tick's motion and let the platform carry
     * it. Named for what it does -- it does NOT set a position.
     *
     * <p><b>This is the only marker movement mechanism that has been WITNESSED reaching a player.</b>
     * Its predecessor repositioned the entity outright, which was verified to work server-side (23
     * repositions, zero target/actual mismatches) and verified NOT to reach the client's entity
     * tracker (a straight-up shot, where the body hangs nearly still around 20 blocks, showed
     * nothing there at all). Driving hands the movement to the platform's own mover, which is the
     * path every ordinary thrown item already uses and which is observed to render.
     *
     * <p><b>The caller must apply gravity itself, per tick.</b> The velocity is one tick's motion,
     * not a launch impulse: a value set once at spawn would fly straight while the computed path
     * arcs. {@code ProjectileFlight} already integrates the ability's own gravity each step and
     * hands the resulting step vector here, and the adapter suppresses the platform's own gravity so
     * the two do not both apply.
     *
     * <p><b>Only legal on the thread owning WHERE THE MARKER IS -- not where it is heading.</b> It
     * is an entity write, exactly like {@link #removeMarker}, and carries the identical unhopped
     * contract. A caller stepping a projectile is scheduled onto the region of the point it has
     * flown TO, while the marker still sits at the point it flew FROM, so the call belongs at the
     * END of a step, while still on the region the marker is actually in.
     *
     * <p>Contrast {@link #present}, which the adapter hops onto the right region by itself. This one
     * cannot: an entity write has to happen where the entity is, and only the caller knows that.
     *
     * <p>A no-op if the marker is already gone -- which is a reachable state rather than a
     * defensive one, because the platform may destroy a marker mid-flight (see the adapter).
     */
    void driveMarker(UUID markerId, Vec3 stepVelocity);

    /**
     * Remove a marker from {@link #throwMarker} or {@link #spawnMarker}. A no-op if it is already
     * gone, so the fuse task can call it unconditionally. Only legal on the thread owning the marker.
     */
    void removeMarker(UUID markerId);

    /**
     * Where the marker with this id currently is, or empty if it is gone (removed, or unloaded
     * with its chunk). A read, like {@link #combatantsNear} -- only legal on the thread owning
     * the marker.
     *
     * Lets a fuse detonate where the thrown item actually IS at fuse-end, wherever physics has
     * carried it, rather than where it was thrown.
     */
    Optional<Vec3> markerLocation(UUID markerId);
}
