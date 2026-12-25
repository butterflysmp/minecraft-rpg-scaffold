package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.ability.effect.EffectApplier;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.LandingHook;
import io.github.butterflysmp.rpg.core.build.Touchdown;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.ChunkTraversal;
import io.github.butterflysmp.rpg.core.combat.ConeShell;
import io.github.butterflysmp.rpg.core.combat.CombatWorld;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.combat.RayHit;
import io.github.butterflysmp.rpg.core.combat.RaySweep;
import io.github.butterflysmp.rpg.core.mob.BeamLine;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.combat.SpreadPattern;
import io.github.butterflysmp.rpg.core.combat.SweptLine;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import io.github.butterflysmp.rpg.core.ability.effect.DirectDamage;

/**
 * Turns an aim into an impact, then applies the ability's effects there.
 *
 * This is the half of a cast that reads the world, so every entry point MUST
 * already be on the thread that owns the region containing the aim's origin.
 * On Paper that means inside Scheduler.onRegion(...). AbilityService.cast()
 * deliberately does none of this.
 *
 * The caster arrives as a snapshot and is immediately projected to a {@link Caster} -- an id plus
 * the stats frozen on the caster's own thread -- which is what every arm carries from there. Nothing
 * here holds a live handle across a tick, nor the full snapshot: a projectile's fuse and a lingering
 * area both outlive the frame that started them, so a position or a liveness flag would be stale by
 * the time they land, while a frozen stat stays true.
 */
public final class CastExecutor {

    private final CombatWorld world;
    private final EffectApplier effects;

    /**
     * Notified each time a BASIC ATTACK is USED. Default no-op, so a caster with nothing to charge
     * -- an ability cast from a command, every existing test -- needs no listener and no change.
     */
    private final Runnable onBasicAttackUse;

    /** The direct-damage listener this executor's applier reports to; a pulse's hit reports to it too (Z10's sent=). */
    private final DirectDamage onDirectDamage;

    /**
     * WHERE A BURSTING SHOT WENT OFF, REPORTED (the seat's build brief, Solar Divergence part 3, F3, 2026-12-15): the point
     * and its cause ({@code mob}, {@code block} or {@code range}), on the burst's own tick and thread, after its ring's
     * tick 0. Null, and nothing reported, for every cast but the one that sets it ({@link #onBurst}): Solar Flare's
     * executor never does, so its shot bursts as it always has.
     */
    private BurstReport burstReport;

    /** F3: the report out of a bursting shot's burst. Called on the burst's own thread; it must not block. */
    @FunctionalInterface
    public interface BurstReport {
        void burst(Vec3 point, String cause);
    }

    /** F3: this executor reports each bursting shot's burst to {@code report}. Returns this, for a chained execute. */
    public CastExecutor onBurst(BurstReport report) {
        this.burstReport = report;
        return this;
    }

    /**
     * EACH BODY A PULSE FRONT STRUCK, REPORTED (the Skreel Spear's landing, K2, 2026-12-18): the body and the front's fixed
     * origin, on the ring's own tick and thread, AFTER the front's on_hit landed on it. Null, and nothing reported, for every
     * executor but the one that sets it ({@link #onPulseHit}): Smolder's and the crash's never do, so they strike as before.
     * It exists because a {@code knockback} in a pulse's on_hit is handed the victim's own position as its origin
     * ({@link #ringPass}) and so pushes nowhere; the pounce's push is the Skreel's, away from the landing point and up.
     */
    private PulseHitReport pulseHitReport;

    /** K2: the report out of each pulse strike. Called on the ring's thread; it must not block. */
    @FunctionalInterface
    public interface PulseHitReport {
        void struck(Combatant body, Vec3 origin);
    }

    /** K2: this executor reports each body a pulse front strikes to {@code report}. Returns this, for a chained blastAt. */
    public CastExecutor onPulseHit(PulseHitReport report) {
        this.pulseHitReport = report;
        return this;
    }

    public CastExecutor(CombatWorld world) {
        this(world, () -> {});
    }

    /**
     * With a listener for basic-attack use. WHEN it fires is decided in {@link #execute}, beside
     * the connect/commit logic, so the whole "what costs a use and when" rule reads in one place.
     * WHAT a use costs is the caller's business -- in production a durability charge against the
     * caster's held item, which core neither has nor should.
     *
     * <p><b>THREADING -- do not move either call site.</b> This may only ever be run
     * SYNCHRONOUSLY within {@code execute}, and both calls are. {@code execute} is entered on the
     * thread owning the aim's origin, which for a weapon is the caster's own eye, so anything
     * synchronous there is on the caster's thread. A scheduled continuation is NOT: a projectile
     * impact resolves on the TARGET'S region, a ray's later segments on whatever regions they
     * cross, an area's pulse a second later. Running this from one of those would write the
     * caster's inventory from a foreign thread -- the exact bug the snapshot/handle split exists
     * to prevent.
     */
    public CastExecutor(CombatWorld world, Runnable onBasicAttackUse) {
        this(world, onBasicAttackUse, (amount, element) -> {});
    }

    /**
     * With a listener for DIRECT DAMAGE DEALT as well, which only the vanilla-driven basic melee
     * hit passes. The sweep rider needs the number the primary target was hit for, and
     * {@link EffectApplier} is the one place that number is built; this carries it out rather than
     * letting a second site re-derive it from the caster and drift.
     *
     * <p>The same THREADING rule as {@code onBasicAttackUse} above applies, for the same reason and
     * with the same force -- see {@link EffectApplier} for where it is reported from.
     */
    public CastExecutor(CombatWorld world, Runnable onBasicAttackUse, DirectDamage onDirectDamage) {
        this.world = world;
        this.effects = new EffectApplier(world, onDirectDamage);
        this.onBasicAttackUse = onBasicAttackUse;
        this.onDirectDamage = onDirectDamage;
    }

    /** A cast whose press is THIS tick: every caller with no hop between the press and the cast (a test, a dev cast). */
    public void execute(AbilityService.CastResult.Success success) {
        execute(success, world.currentTick());
    }

    /**
     * A cast PRESSED at {@code pressTick} (PLAN-enchant-columns.md section 19, the seat's ruling (c), 2026-11-24). READ:
     * {@code WeaponFire} charges at the press on tick T and hops the cast to the region scheduler, which runs it at T + 1,
     * so a tick read here is the CAST's, one after the press. The press's tick is stamped before the hop and carried in.
     * It reaches only the volley's trace ({@code FOCUSED pressed=}); nothing decides on it.
     */
    public void execute(AbilityService.CastResult.Success success, long pressTick) {
        AbilityDefinition ability = success.ability();
        boolean charges = charges(ability);
        Caster source = commit(ability, success.caster(), success.aim(), charges, success.weaponTrigger());
        AbilityDefinition tuned = tuned(ability, success.caster(), source);
        dispatch(ability, tuned, success.caster(), tunedSource(ability, tuned, success.caster(), source), success.aim(),
                charges, pressTick, success.consumed());
    }

    /**
     * THE WEAPON'S OWN CAST WITH ITS ACTIVE TUNES APPLIED (the seat's G4, 2026-11-24): {@link CastTunes}, over the
     * behaviours the commit just froze. A cast no tune touches comes back the same instance.
     */
    private static AbilityDefinition tuned(AbilityDefinition ability, CombatantSnapshot caster, Caster source) {
        return CastTunes.tune(ability, source.behaviours());
    }

    /**
     * The Caster for a tuned cast: its headline damage re-read off the TUNED on_hit, so a status capped by the hit (scorch's
     * cap is half of it) is capped by the damage the cast now deals, Large Sparks' +12 included. Unchanged when no tune
     * applied.
     */
    private static Caster tunedSource(AbilityDefinition ability, AbilityDefinition tuned, CombatantSnapshot caster,
                                      Caster source) {
        return tuned == ability ? source
                : source.withPayloadDamage(DamagePayload.headlineDamage(tuned.onHit(), caster.attackDamage()));
    }

    /**
     * ONE CAST, FIRED ALONG SEVERAL DIRECTIONS AT ONCE -- the Dragon's Plume's release.
     *
     * <p>Each offset in {@code yawOffsets} is a horizontal rotation of the aim, in degrees, applied
     * with {@link io.github.butterflysmp.rpg.core.Vec3#rotateAboutY}. {@code DrawFan.offsetsFor}
     * produces them; the same geometry {@code EffectSpec.ThrowEmbers.fan} already uses one layer
     * down.
     *
     * <h2>IT COMMITS ONCE AND DISPATCHES N TIMES, AND THAT SPLIT IS THE WHOLE POINT OF THE METHOD</h2>
     *
     * <p><b>Calling {@link #execute} five times would have been the obvious wiring and it is wrong
     * twice over</b>, because {@code execute} does two things per call that belong to the PRESS
     * rather than to the arrow:
     *
     * <pre>
     * on_cast effects     the sound you hear when you let go -- FIVE sounds for one release
     * onBasicAttackUse    durability -- FIVE uses billed for one release
     * </pre>
     *
     * <p>Both are already documented in {@code execute} as per-press: the cast hook <i>"lands on the
     * frame the cast was committed"</i>, and the wear comment reasons from vanilla, where <i>an arrow
     * costs the bow</i> -- one bow, one arrow, one use. <b>A five-arrow release is one press, so it
     * is one sound and one use.</b> The melee arm's own note makes the same argument from the other
     * side: a payload that splashes across five bodies is still ONE use.
     *
     * <p><b>THE FAN ROTATES THE AIM, so it means something only for a cast shape that READS the
     * aim's direction</b> -- {@link CastSpec.Ray} and {@link CastSpec.Projectile}. A {@code Self} or
     * a {@code Dash} fanned would be N identical casts, because neither consults the direction.
     * That is not guarded here: it is <b>loud rather than silent</b> -- five dashes is visible on the
     * first press -- and a runtime throw mid-release would be worse than the thing it prevents.
     *
     * <p><b>An empty array fires nothing AND COMMITS NOTHING</b> -- no sound, no wear. A release of
     * zero arrows is not a press that happened quietly; it is a press that produced no shot, and
     * billing the bow for it would be charging for an arrow nobody got.
     */
    public void executeFan(AbilityService.CastResult.Success success, double[] yawOffsets) {
        executeFan(success, yawOffsets, world.currentTick());
    }

    /** {@link #executeFan(AbilityService.CastResult.Success, double[])} PRESSED at {@code pressTick}: see {@link #execute(AbilityService.CastResult.Success, long)}. */
    public void executeFan(AbilityService.CastResult.Success success, double[] yawOffsets, long pressTick) {
        executeFan(success, yawOffsets, pressTick, FULL_FORCE);
    }

    /** A release at full force: every press but a bow's partial draw. */
    public static final double FULL_FORCE = 1.0;

    /**
     * THE BOW ENGINE'S RELEASE (the Ranger rework, T4; the seat's F4 (c), 2026-12-05): the fan at a FORCE. Damage AND
     * arrow speed follow vanilla's force curve: the hit's {@code chargeScale} is the force ({@link Caster#withChargeScale},
     * the term vanilla's own shot force rides), and a projectile's launch speed is its authored speed x the force
     * ({@link #atForce}). At {@link #FULL_FORCE} nothing is touched, so every other caller's path is byte-for-byte the
     * one it was.
     *
     * @param force {@code BowForce.force} of the hold, in (0, 1]
     */
    public void executeFan(AbilityService.CastResult.Success success, double[] yawOffsets, long pressTick, double force) {
        if (yawOffsets.length == 0) return;

        AbilityDefinition ability = success.ability();
        CombatantSnapshot caster = success.caster();
        Aim aim = success.aim();
        boolean charges = charges(ability);

        Caster committed = commit(ability, caster, aim, charges, success.weaponTrigger());
        AbilityDefinition tuned = tuned(ability, caster, committed);
        Caster source = tunedSource(ability, tuned, caster, committed);
        if (force < FULL_FORCE) {
            tuned = atForce(tuned, force);
            source = source.withChargeScale(force);
        }
        for (double yaw : yawOffsets) {
            // `pointing` rather than `new Aim(origin, rotated)`: the two-argument constructor would
            // RE-DERIVE the shooter's right from the rotated direction and discard the real one,
            // which is a silent loss for any inner cast that reads the view plane. The fan itself
            // does not care -- a yaw rotation needs no basis -- so this is carrying a field
            // across rather than fixing a live bug, and it is what stops a fanned SPREAD from
            // inheriting a basis that was quietly rebuilt from the wrong vector.
            dispatch(ability, tuned, caster, source, aim.pointing(aim.direction().rotateAboutY(yaw)), charges, pressTick,
                    success.consumed());
        }
    }

    /**
     * A projectile cast at {@code force}: its launch speed x the force, everything else kept. Any other cast is returned
     * unchanged (a ray has no speed to scale). Public so the engine's arithmetic is a unit row.
     */
    public static AbilityDefinition atForce(AbilityDefinition ability, double force) {
        if (ability.cast() instanceof CastSpec.Projectile projectile) {
            return ability.withCast(projectile.withSpeed(projectile.speed() * force));
        }
        return ability;
    }

    /**
     * WHAT COSTS A USE -- the whole rule, in one expression, rather than left to each caller to
     * remember.
     *
     * <p>Only a BASIC ATTACK charges: an ability already spends mana, and charging it as well would
     * bill one press twice. The gate is structural for the same reason {@code Durability}'s
     * {@code maxDurability <= 0} guard is -- it is the ONLY thing separating the two shipped
     * projectiles from each other. {@code hunters_bow}'s (deleted 2026-11) shot and {@code emberblade}'s (deleted 2026-11) Fireball are
     * both {@code type: projectile}; nothing about the cast shape tells them apart, so a check left
     * to the wiring is a check a future call site can forget.
     *
     * <p>A method rather than a local, now that {@link #execute} and {@link #executeFan} both need
     * it: two copies of this expression is two places for the rule to drift.
     *
     * <p><b>OR THE TRIGGER SAYS IT WEARS</b> (Ben, 2026-12-19: "Yes, the Breacher should wear one a shot"; the seat's
     * mechanism): a weapon trigger that authors {@code wears: true} ({@link AbilityDefinition#wears}) is charged exactly
     * as a basic attack is, at the same three sites and the same moment (at commit for a shot, so ONE use a press
     * however many pellets land). Its damage stays a literal: it is NOT made a basic attack, so the tooltip, the cooldown
     * scaler and every other reader of {@code isBasicAttack} see it as before. Only the Breacher's {@code right_click}
     * authors it. Public so the content test can name every shipped trigger that wears.
     */
    public static boolean charges(AbilityDefinition ability) {
        return DamagePayload.isBasicAttack(ability.onHit()) || ability.wears();
    }

    /**
     * THE CASTER'S OWN GEAR SCORE, READ ONLY WHEN THIS ABILITY'S EFFECTS USE IT (the seat's S-A3, 2026-12-20). The read
     * walks his whole inventory, and only a {@code gear_score: own} damage reads the value, so every other cast, swing and
     * shot keeps {@link io.github.butterflysmp.rpg.core.weapon.GearScore#BASELINE} and reads nothing. {@code ability} is the DERIVED definition (its aspects and
     * fragments already appended by {@code AspectApplication}), so an Ember Step trail added by its fragment is seen.
     *
     * <p><b>THE LISTS IT ASKS ABOUT</b> (the seat's ruling on T10 (a), 2026-12-20): {@code on_hit}, and for a dash its
     * {@code on_land}, which the landing applies with the Caster frozen at this cast ({@link #slam}); an aspect's
     * {@code add_on_land} is already in it. There are no others: an ability carries three effect lists, and the third,
     * {@code on_cast}, is visuals only. Until this ruling a dash's {@code on_land} was not asked about, so an own damage
     * authored there would have been priced at the baseline score. No shipped file authors one.
     */
    private int ownScoreFor(AbilityDefinition ability, UUID casterId) {
        // `instanceof CastSpec.Dash dash` is a pattern match: it tests the type and names the cast value `dash` in one step.
        boolean own = io.github.butterflysmp.rpg.core.ability.effect.OwnScoreUse.anyOwn(ability.onHit())
                || (ability.cast() instanceof CastSpec.Dash dash
                        && io.github.butterflysmp.rpg.core.ability.effect.OwnScoreUse.anyOwn(dash.onLand()));
        return own ? world.ownScoreOf(casterId) : io.github.butterflysmp.rpg.core.weapon.GearScore.BASELINE;
    }

    /**
     * EVERYTHING A PRESS PAYS FOR, ONCE, WHATEVER IT GOES ON TO FIRE: the cast-frame projection of
     * the caster, the {@code on_cast} effects, and the durability use.
     *
     * <p>Split out of {@link #execute} when {@link #executeFan} arrived. <b>The split is what makes
     * a five-arrow release one sound and one use</b>; before it there was no seam between the press
     * and the shot, because nothing had ever needed one.
     *
     * @return the cast-frame {@link Caster} projection, shared by every shot the press produces
     */
    private Caster commit(AbilityDefinition ability, CombatantSnapshot caster, Aim aim,
                          boolean charges, boolean weaponTrigger) {

        // Project the cast-time snapshot down to what an effect landing LATER may read: the id,
        // plus the stats frozen on the caster's own thread. Built once, here, because this is the
        // last point that is still unambiguously the caster's frame -- a projectile's impact and
        // an area's pulse both resolve on somebody else's region.
        // The payload's headline damage rides the Caster so a status arm deep inside a burst can read
        // it as its CAP. Frozen here with everything else: a projectile is capped by what it was
        // fired with, not by what the caster holds when it lands.
        Caster source = Caster.of(caster)
                .withPayloadDamage(DamagePayload.headlineDamage(ability.onHit(), caster.attackDamage()))
                // The held weapon's gear score, frozen here with everything else, for the same reason:
                // a staff's bolt is priced by the staff that FIRED it, not by what is in hand when it
                // lands. It scales the authored literal in EffectApplier's Damage arm.
                .withTriggerScore(world.triggerScoreOf(caster.id()))
                // His OWN gear score (Update 6, 2026-12-20), frozen beside it on his thread: what a `gear_score: own` damage
                // reads, Shatter Step's and every tick of its trail.
                .withOwnScore(ownScoreFor(ability, caster.id()))
                // Which ability this is, for the PLAYERHIT trace only (Caster.withSource).
                .withSource(ability.id());
        // A WEAPON TRIGGER is a weapon hit (Caster.withWeaponHit; until 2026-12-12 it also carried the level damage
        // bonus, which Ben removed that day). A stone cast arrives here with
        // weaponTrigger false and leaves with it false. Frozen with everything else, so a staff's bolt
        // lands as the weapon hit it was fired as.
        // B2 (2026-11-23): a weapon trigger also carries the behaviours of the weapon that made it, frozen here. A stone cast
        // carries none (it is not made by the held weapon).
        if (weaponTrigger) source = source.withWeaponHit().withBehaviours(world.behavioursOf(caster.id()));

        // WHAT YOU HEAR WHEN YOU PRESS THE BUTTON. Fired here, before the switch, so it is
        // independent of cast shape and lands on the frame the cast was committed -- a projectile
        // must not wait for its impact to make a noise, which is the whole reason this hook exists.
        //
        // Only reached on a Success, so a cast refused by cooldown or mana is silent.
        //
        // It fires at aim.origin(). For a weapon that is the caster's EYE, and it is deliberately
        // NOT caster.position() -- note the Self arm below detonates at the FEET on purpose. The
        // two are ~1.5 blocks apart: irrelevant for a sound, visible for a particle. The origin is
        // right here because this is the muzzle, not the caster.
        //
        // THREADING: synchronous, on the thread execute() was entered on, which is the caster's
        // own region -- the same standing the onBasicAttackUse listener documents above. Nothing
        // here is scheduled, so there is no region hop to get wrong.
        effects.applyAll(ability.onCast(), source, null, aim.origin());

        // A melee use is charged on CONNECT (in the Melee arm of dispatch); every other shape is
        // charged at COMMIT, here. An arrow costs the bow whether or not it lands, like vanilla; a
        // swing that touches nothing is free.
        //
        // AND THIS IS WHY A FANNED RELEASE BILLS ONCE: the wear is here, on the press, not in the
        // per-shot dispatch below. Five arrows, one use -- the same argument the Melee arm makes
        // when a splashing payload catches five bodies.
        if (charges && !(ability.cast() instanceof CastSpec.Melee)) onBasicAttackUse.run();

        return source;
    }

    /**
     * ONE SHOT, ALONG ONE AIM. The cast-shape switch, split out of {@link #execute} so
     * {@link #executeFan} can run it once per direction without repeating what the press already
     * paid for.
     *
     * <p>Everything here is per-ARROW. Everything in {@link #commit} is per-PRESS. <b>That is the
     * only rule this split encodes, and getting a line on the wrong side of it is how a release
     * starts billing five uses or playing five sounds.</b>
     */
    private void dispatch(AbilityDefinition base, AbilityDefinition ability, CombatantSnapshot caster, Caster source,
                          Aim aim, boolean charges, long pressTick, double consumed) {
        // `ability` is the TUNED cast (G4); `base` the weapon's own, which only a volley needs: it re-tunes at each shot
        // off the behaviours that shot reads (ruling 1), so it must start from the untuned one.
        switch (ability.cast()) {
            // The caster is their own target: heals, buffs, self-detonations. Their handle
            // is fetched here rather than carried in the Success, which holds a snapshot.
            // The detonation lands at their FEET -- caster.position(), not the aim's
            // origin, which in production is an eye a metre and a half higher.
            case CastSpec.Self ignored ->
                    detonate(ability, source, self(caster), caster.position());

            case CastSpec.Melee melee -> {
                Combatant target = meleeTarget(caster, aim, melee);
                Vec3 impact = target != null ? target.state().position() : aim.pointAt(melee.reach());
                detonate(ability, source, target, impact);
                // ONCE per connecting swing. Outside detonate deliberately: a payload that splashes
                // -- a Burst catching five bodies -- is still ONE use, matching vanilla. Move this
                // inside the effect's per-entity loop and a sweep bills per body.
                if (charges && target != null) onBasicAttackUse.run();
            }

            // NEVER CAST BY US: bound only to the shot trigger, which no input names (WeaponDefinition refuses it elsewhere),
            // so dispatch cannot be reached with it. Its hit is landVanillaShot, from where vanilla's arrow lands.
            case CastSpec.Vanilla ignored -> { }

            case CastSpec.Ray ray -> launchRay(ability, source, aim, ray);

            case CastSpec.Projectile projectile -> launch(ability, source, aim, projectile, caster.position().y());

            case CastSpec.Dash dash -> dash(ability, caster, source, aim, dash);

            // NOTE WHAT IS NOT PASSED: `source`. A volley re-projects its caster before EVERY shot, so the
            // cast-frame projection above reaches no shot at all -- see volley(). `aim` IS passed, since
            // 2026-11-21, and is read ONLY by a locked-aim volley: the line captured at the cast.
            // The TUNED spec times the wind-up and its warning (read at the press: nothing can re-read a wind-up already
            // running); the BASE ability is what each shot re-tunes.
            case CastSpec.Volley volley -> beginVolley(base, caster.id(), volley, source.weaponHit(), aim, pressTick);

            case CastSpec.Cone cone -> beginCone(ability, source, aim, cone);

            // PULSES (Smolder, Z1): read no aim at all, only where the caster stands, at the cast and at each pulse.
            case CastSpec.Pulses pulses -> beginPulses(ability, source, caster, pulses);

            // HARVESTER (U3): one burst at his feet, priced by what the cost consumed (N, frozen at the cast).
            case CastSpec.ConsumedBurst burst -> consumedBurst(source, caster, burst, consumed);

            // HUNGER (U4): every weaker body in reach, a soul each, then half its max as flat damage.
            case CastSpec.Devour devour -> devour(caster, devour);

            case CastSpec.Orb orb -> throwOrb(ability, source, aim, orb);

            // A SUMMON CAST NEVER REACHES THE ENGINE (3a): the summon service decides the cap BEFORE the cast is charged
            // (D6: a refusal costs no mana and no cooldown). One arriving here is a wiring defect, named.
            case CastSpec.DirectSummon d -> throw new IllegalStateException("a direct_summon reached the engine; it is run by"
                    + " the summon service, before the cast is charged");
            case CastSpec.Summon s -> throw new IllegalStateException("summon cast '" + s.summonId()
                    + "' reached the engine; it is run by the summon service, before the cast is charged");
            // A WINDOW NEVER REACHES THE ENGINE (the Solar Divergence brief, W1, 2026-12-15): the stone opens it after the cast is
            // charged (StoneCaster). One arriving here is a wiring defect, named.
            case CastSpec.Window w -> throw new IllegalStateException("a window cast reached the engine; the Ability Stone"
                    + " opens it after the cast is charged");
            // A DECOY NEVER REACHES THE ENGINE (update 7's Levitate, O1): the stone hands it to the decoy service after the
            // cast is charged (StoneCaster). One arriving here is a wiring defect, named.
            case CastSpec.Decoy d -> throw new IllegalStateException("a decoy cast reached the engine; the Ability Stone"
                    + " hands it to the decoy service after the cast is charged");
            // A RAPID FIRE NEVER REACHES THE ENGINE (Gunslinger, 2026-12-24): the stone hands it to its own service likewise.
            case CastSpec.RapidFire r -> throw new IllegalStateException("a rapid_fire cast reached the engine; the Ability"
                    + " Stone hands it to the rapid-fire service after the cast is charged");
            // A POUNCE NEVER REACHES THE ENGINE (the Skreel Spear, K2, 2026-12-18): the held-Shift charge launches it after
            // the trigger is charged (PounceCharges), and only its LANDING comes here, as blastAt. One arriving here is a
            // wiring defect, named.
            case CastSpec.Pounce p -> throw new IllegalStateException("a pounce cast reached the engine; the held-Shift"
                    + " charge launches it after the trigger is charged");
            // A RING (Inferno, I4): reads no aim, only where the caster stands, at the cast and on every tick of its life.
            case CastSpec.Orbit orbit -> beginOrbit(ability, source, caster, orbit);
        }
    }

    /**
     * How far past the front the cone's world query reaches. {@code combatantsNear} finds bodies by their position (in
     * production, a box about it), and the cone judges the SIGHT POINT, which can stand an eye height above the feet; so
     * the query is padded and {@link ConeShell#reached} judges the exact distance. Covers any body whose sight point is
     * within 4 blocks of its position.
     */
    private static final double CONE_QUERY_PAD = 4.0;

    /**
     * START A CONE (the seat's brief of 2026-11-22, the Living Lantern, rulings 1 to 4). {@code aim} is the line captured
     * at the click, a pair of values; it is the only aim the cone ever reads (ruling 2), so the caster turning or
     * walking afterwards moves nothing. Instant ({@code travel_ticks 0}) runs its one pass inline, on the cast frame;
     * otherwise the first pass is a tick later, with the front at {@code range / N}.
     */
    private void beginCone(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Cone cone) {
        if (cone.travelTicks() == 0) {
            conePass(ability, caster, aim, cone, 0, Set.of());
            return;
        }
        world.schedule(aim.origin(), 1, () -> conePass(ability, caster, aim, cone, 1, Set.of()));
    }

    /**
     * ONE TICK OF THE FRONT. It draws the front, then strikes, nearest first, every body {@link ConeShell#reached}
     * finds in this tick's shell that the eye can SEE ({@code lineOfSightClear} from the origin to the body's sight
     * point, ruling 3: a block stops it; a body behind another body does not). Each struck body takes the
     * {@code on_hit} at its feet, as the melee swing's target does. {@code struck} carries the ids already struck
     * across ticks, as values (the Knell Beam's rule 7), so a body is struck once per cast.
     *
     * <p><b>A MISS LANDS NOTHING.</b> Unlike a ray, which goes off at its end, a cone that reaches nobody detonates
     * nowhere: its front IS its presentation, and an {@code on_hit} visual at the range's end would be a puff at a
     * point the cone never singles out.
     *
     * <p><b>THREADING.</b> Every pass after the first is {@code world.schedule} at the ORIGIN, so it runs on the region
     * owning the eye's point. The query reaches {@code range + CONE_QUERY_PAD} from there (10 blocks for a range of 6),
     * which on Folia can read a neighbouring region's chunks: the same standing as the defect the adapter documents on
     * {@code combatantsNear} for a ray's walk, and the reason a long cone would need chunk-column hops. Paper runs one
     * thread, so it does not bite there. Recorded, not guarded.
     */
    private void conePass(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Cone cone, int tick,
                          Set<UUID> struck) {
        int n = cone.travelTicks();
        double outer = n == 0 ? cone.range() : cone.range() * tick / n;
        double inner = n == 0 || tick <= 1 ? Double.NEGATIVE_INFINITY : cone.range() * (tick - 1) / n;

        if (cone.front() != null) {
            for (Vec3 point : ConeShell.frontPoints(aim, outer, cone.arcDegrees())) world.present(point, cone.front());
        }

        Set<UUID> struckNow = new HashSet<>(struck);
        var candidates = world.combatantsNear(aim.origin(), outer + CONE_QUERY_PAD);
        for (ConeShell.Reached reached : ConeShell.reached(aim, cone.arcDegrees(), inner, outer, candidates,
                caster.id(), struck)) {
            Combatant body = reached.combatant();
            if (!MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, body.state().side(), false, body.state().passive(), world.allegiance().allied(caster.id(), body.id()), world.friendship().friends(caster.id(), body.id()), MobHostility.PvpPath.CONE)) continue;
            if (!world.lineOfSightClear(aim.origin(), body.state().sightPoint())) continue;
            struckNow.add(body.id());
            detonate(ability, caster, body, body.state().position());
        }

        if (n == 0 || tick >= n) return;
        Set<UUID> carried = Set.copyOf(struckNow);
        world.schedule(aim.origin(), 1, () -> conePass(ability, caster, aim, cone, tick + 1, carried));
    }

    /**
     * START PULSES (Smolder, the seat's Z1 to Z7 and A5, 2026-11-27). The cast's line is written, a run is started in the
     * server's one {@link io.github.butterflysmp.rpg.core.combat.PulseRuns} (a run still pending for this caster is
     * replaced and its line written, cause {@code replaced}), and pulse 1 fires INLINE, on the cast's own tick, at the
     * caster's feet as the cast's snapshot read them.
     *
     * <p><b>THE CASTER IS FROZEN AT THE CAST</b> (CC'S CALL; the alternative is a volley's re-read before each pulse): one
     * {@code Caster} for all four pulses, so a crit rolled at the cast crits every hit of the run, and the held weapon's
     * score, his enchant percent and his class bonus are the cast's. An area field carries its caster the same way.
     */
    private void beginPulses(AbilityDefinition ability, Caster caster, CombatantSnapshot snapshot, CastSpec.Pulses spec) {
        beginPulses(ability, caster, snapshot.position(), spec);
    }

    /**
     * ONE INSTANT FRONT AT {@code origin} (the seat's build brief, Solar Divergence part 3, F5, 2026-12-15): the crash's
     * blast, committed as every cast is ({@link #execute}'s commit, so it is priced, scaled and traced as every ability's
     * hit), but at the point the caller names, his live feet where he came to rest, rather than at the snapshot's. Only a
     * pulses cast of ONE front with {@code travel_ticks} 0 is taken: anything later would outlive the landing that placed it.
     */
    public void blastAt(AbilityService.CastResult.Success success, Vec3 origin) {
        AbilityDefinition ability = success.ability();
        if (!(ability.cast() instanceof CastSpec.Pulses spec) || spec.count() != 1 || spec.travelTicks() != 0) {
            throw new IllegalArgumentException("blastAt takes one instant pulse front, was " + ability.cast());
        }
        Caster source = commit(ability, success.caster(), success.aim(), charges(ability), success.weaponTrigger());
        beginPulses(ability, source, origin, spec);
    }

    private void beginPulses(AbilityDefinition ability, Caster caster, Vec3 origin, CastSpec.Pulses spec) {
        String label = ability.id().toUpperCase(java.util.Locale.ROOT);
        world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.cast(label, caster.id()));
        var started = world.pulseRuns().start(caster.id(), label, spec.count());
        started.replaced().ifPresent(old -> {
            if (old.pendingHandle() >= 0) world.cancelScheduled(old.pendingHandle());
            world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.cancelled(
                    old.run().label(), caster.id(), old.remaining(), "replaced"));
        });
        firePulse(ability, caster, spec, started.run(), world.currentTick(), 1, origin);
    }

    /**
     * PULSE {@code n} FIRES at {@code origin}, the caster's feet on this tick, which is FIXED for this pulse's life (Z1).
     * Its line, its visual at the origin, its ring's tick 0 inline; then the NEXT pulse is scheduled ON THE CASTER
     * ({@link CombatWorld#scheduleOnCancellable}), so it runs on his thread and reads where he stands then, and its handle
     * is held by the run so his death, quit or world change ends it (Z5).
     *
     * <p><b>THREADING, AND WHY IT IS REGION-SAFE.</b> Pulse 1 runs on the cast's region (the caster's eye, a block and a
     * half above the feet it reads). Each later pulse runs on the caster's OWN thread, the only thread that may read his
     * position. Each ring tick after tick 0 is {@code world.schedule} at the pulse's fixed ORIGIN, so it runs on the region
     * owning that point, and each link of every chain is a {@code PendingWork} link registered at its point, so the
     * selftest's pad clean ends any of them there. The one Folia debt is the cone's, recorded on
     * {@link #conePass}: a ring's query reaches {@code radius} blocks from its origin and may read a neighbouring region's
     * chunks. Paper runs one thread, so it does not bite there.
     */
    private void firePulse(AbilityDefinition ability, Caster caster, CastSpec.Pulses spec,
                           io.github.butterflysmp.rpg.core.combat.PulseRuns.Run run, long castTick, int n, Vec3 origin) {
        // NO "is this run still current" CHECK HERE, and that is deliberate: every way a run ends (PulseRemovals, a
        // replacing cast) takes its pending link out first, so a link that runs belongs to a live run. A check here
        // could never fire. PulseRuns.fired ignores a stale run besides.
        var runs = world.pulseRuns();
        runs.fired(run, n);
        world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.pulse(run.label(), caster.id(), n, origin));
        if (spec.pulse() != null) world.present(origin, spec.pulse());
        ringPass(ability, caster, spec, run.label(), n, origin, 0, Set.of());
        if (n >= spec.count()) return;
        // WHEN (Z1): the next pulse is due at castTick + n x interval (PulseFront.pulseTick), on the server's tick, so a
        // pulse that ran a tick late does not push the rest late with it. Booked through the settle hop (X6 (a)).
        long due = io.github.butterflysmp.rpg.core.combat.PulseFront.pulseTick(castTick, n + 1, spec.intervalTicks());
        bookOnCaster(caster.id(), origin, run, due, () ->
                world.combatant(caster.id()).ifPresent(c ->
                        firePulse(ability, caster, spec, run, castTick, n + 1, c.state().position())));
    }

    /**
     * BOOK {@code task} ON THE CASTER FOR SERVER TICK {@code due}, EXACTLY, WHICHEVER PHASE THIS IS CALLED FROM (X6 (a),
     * 2026-11-27; CC'S CALL, the alternative below). Every link is a pending link of {@code run}, so its removal path
     * (death, quit, world change, stop, the selftest's clear, a replacing cast) cancels whichever is waiting.
     *
     * <p><b>WHY A SETTLE HOP, READ by javap on the pinned 26.1.2 server.</b> A cast reaches this executor through
     * {@code onRegion}, which on Paper is the GLOBAL region scheduler ({@code FallbackRegionScheduler.execute}), and
     * {@code MinecraftServer.tickChildren} runs the global scheduler's tick BEFORE every {@code EntityScheduler
     * .executeTick}. {@code EntityScheduler.schedule} keys a task at {@code tickCount + max(1, delay)} and
     * {@code executeTick} increments {@code tickCount} BEFORE it looks, so a delay booked from the global phase of tick
     * T, before the caster's own entity tick in T, runs at {@code T + delay - 1}: the boot of {@code 01be9d3b} read pulse
     * 2 at C+59 on every row, while pulses 3 and 4, booked from inside an entity tick, landed exactly. So the delay is
     * computed HERE ONLY AFTER a one-tick hop onto the caster: that hop runs in an entity phase (later in T itself when
     * booked from the global phase, at T + 1 when booked from an entity phase), where a delay counts exactly, and from
     * there {@code due - now} is right in both cases.
     *
     * <p><b>The alternative</b> was to subtract one when called from the cast's phase: it encodes Paper's phase order as
     * a constant in core, and is wrong the day a cast is run from an entity phase. The hop reads the clock where the
     * delay is counted instead. Its one cost: a due tick less than two ticks ahead of an entity-phase caller lands one
     * late (no authored interval is under 10).
     */
    private void bookOnCaster(UUID casterId, Vec3 lastKnown, io.github.butterflysmp.rpg.core.combat.PulseRuns.Run run,
                              long due, Runnable task) {
        var runs = world.pulseRuns();
        // No "is the run current" check in the hop: every removal cancels the pending link first (firePulse's own note).
        long settle = world.scheduleOnCancellable(casterId, lastKnown, 1, () -> {
            int delay = (int) Math.max(1, due - world.currentTick());
            long handle = world.scheduleOnCancellable(casterId, lastKnown, delay, task);
            if (handle >= 0) runs.pending(run, handle);
        });
        if (settle >= 0) runs.pending(run, settle);
    }

    /**
     * ONE TICK OF A PULSE'S RING (Z2, Z7). Draws the ring at {@link io.github.butterflysmp.rpg.core.combat.PulseFront#radiusAt},
     * then strikes, nearest first, every body the ring reaches ON THIS TICK by the one rule
     * ({@link io.github.butterflysmp.rpg.core.combat.PulseFront#reachTick} equal to {@code t}), that this pulse has not
     * struck, and that the sides table admits on {@link MobHostility.PvpPath#PULSE}.
     *
     * <p><b>"IN RANGE" IS THE BURST'S OWN MEASURE AND THE RING'S</b> (A5): the candidates are
     * {@code world.combatantsNear(origin, radius)}, the query a burst lands on (in production a BOX of half-extent
     * {@code radius} about the origin, {@code World#getNearbyEntities(center, r, r, r)}, so the vertical reach is the
     * box's), AND the body's HORIZONTAL distance from the fixed origin is within the radius; the strike is TIMED by that
     * horizontal distance. A body that walks in behind the ring is not struck: the ring reached its distance on an
     * earlier tick. NO LINE OF SIGHT is asked (CC'S CALL: a burst asks none; the alternative is the cone's eye trace).
     *
     * <p>Never the caster (his id); never a player ({@code PULSE} is spared); never a summon (PLAYER -> SUMMON is a "no").
     */
    private void ringPass(AbilityDefinition ability, Caster caster, CastSpec.Pulses spec, String label, int n,
                          Vec3 origin, int t, Set<UUID> struck) {
        double r = io.github.butterflysmp.rpg.core.combat.PulseFront.radiusAt(t, spec.radius(), spec.travelTicks());
        if (spec.ring() != null) {
            for (Vec3 point : io.github.butterflysmp.rpg.core.combat.PulseFront.ringPoints(origin, r)) {
                world.present(point, spec.ring());
            }
        }
        // THE SPIRAL (M2): its arms drawn over the stretch the front swept this tick, at the SAME radius function the hit
        // compares below, from this pulse's fixed origin. A drawing only: the hit is the whole circle.
        if (spec.spiral() != null) {
            var arms = spec.spiral();
            double from = io.github.butterflysmp.rpg.core.combat.PulseFront.radiusAt(t - 1, spec.radius(), spec.travelTicks());
            for (Vec3 point : io.github.butterflysmp.rpg.core.combat.PulseFront.spiralPoints(origin, from, r,
                    arms.arms(), arms.turns(), spec.radius())) {
                world.present(point, arms.visual());
            }
        }

        record Reached(Combatant body, double dist) {}
        java.util.List<Reached> reached = new java.util.ArrayList<>();
        for (Combatant c : world.combatantsNear(origin, spec.radius())) {
            if (struck.contains(c.id())) continue;
            double d = io.github.butterflysmp.rpg.core.combat.PulseFront.horizontal(origin, c.state().position());
            if (io.github.butterflysmp.rpg.core.combat.PulseFront.reachTick(d, spec.radius(), spec.travelTicks()) != t) continue;
            if (!pulseAdmits(caster, c)) continue;
            reached.add(new Reached(c, d));
        }
        reached.sort(java.util.Comparator.comparingDouble(Reached::dist));

        Set<UUID> struckNow = new HashSet<>(struck);
        for (Reached hit : reached) {
            struckNow.add(hit.body().id());
            pulseStrike(ability, caster, label, n, hit.body(), hit.dist(), origin);
        }

        if (t >= spec.travelTicks()) return;
        Set<UUID> carried = Set.copyOf(struckNow);
        world.schedule(origin, 1, () -> ringPass(ability, caster, spec, label, n, origin, t + 1, carried));
    }

    /**
     * WHO A PULSE MAY STRIKE, THE ONE RULE (Z4; shared with Inferno's ring since the seat's I6, 2026-12-22, so the ring
     * writes no second filter): never the caster (his id), and only whom the sides table admits on
     * {@link MobHostility.PvpPath#PULSE} (no player, no summon, no ally, no friend, no passive animal).
     */
    private boolean pulseAdmits(Caster caster, Combatant c) {
        if (c.id().equals(caster.id())) return false;
        return MobHostility.harms(MobHostility.ENGINE_ATTACKER, c.state().side(), false, c.state().passive(),
                world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()),
                MobHostility.PvpPath.PULSE);
    }

    /**
     * ONE PULSE STRIKE ON {@code body} (Z1, Z10; shared with Inferno's ring, I6): the ability's {@code on_hit} at the body's
     * feet through its own applier, which reports the amount it deals to this executor's listener AND to the line's
     * {@code sent=}: the one place the number is built ({@link EffectApplier}), never recomputed here. Then the hit line,
     * and the pulse-hit report if one is set (K2: the pounce's push, after the hit).
     */
    private void pulseStrike(AbilityDefinition ability, Caster caster, String label, int n, Combatant body, double dist,
                             Vec3 origin) {
        double[] sent = {0.0};
        new EffectApplier(world, (amount, element) -> {
            sent[0] += amount;
            onDirectDamage.accept(amount, element);
        }).applyAll(ability.onHit(), caster, body, body.state().position());
        world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.hit(label, caster.id(), n, body.id(), dist, sent[0]));
        if (pulseHitReport != null) pulseHitReport.struck(body, origin);
    }

    // ===================================================================================== THE RING (Inferno, I4 to I12)

    /**
     * START A RING (Inferno, the seat's I5 to I9, 2026-12-22). Read no aim: only where the caster stands. In order, on the
     * cast's own frame: his ring run is started in the server's one {@link io.github.butterflysmp.rpg.core.combat.OrbitRuns}
     * (a ring of his still live is ENDED first, cause {@code replaced}: no road reaches that today but a cooldown reset,
     * and the cooldown's floor is the ring's life); the {@code count} bodies are spawned at their tick-0 points about his
     * feet, each with its trail (and the flash, tick 0 being a flash tick); his bar is shown; the cast line is written;
     * then tick 1 is booked on him.
     *
     * <p><b>THE CASTER IS FROZEN AT THE CAST</b>, as a pulse run's is ({@link #beginPulses}): one {@code Caster} for all
     * ten damage ticks, so the crit rolled at the cast crits every hit of the ring, and the held score, his enchant percent
     * and his class bonus are the cast's. Only his POSITION is read again, each tick, on his own thread.
     */
    private void beginOrbit(AbilityDefinition ability, Caster caster, CombatantSnapshot snapshot, CastSpec.Orbit spec) {
        String label = ability.id().toUpperCase(java.util.Locale.ROOT);
        var started = world.orbitRuns().start(caster.id(), label);
        started.replaced().ifPresent(old -> clearOrbit(old, "replaced"));
        var run = started.run();

        long castTick = world.currentTick();
        Vec3 feet = snapshot.position();
        List<UUID> bodies = new java.util.ArrayList<>(spec.count());
        for (Vec3 at : io.github.butterflysmp.rpg.core.combat.OrbitRing.positions(feet, 0, spec)) {
            bodies.add(world.spawnOrbitBody(at, spec.block(), spec.bodySize()));
        }
        world.orbitRuns().bodies(run, bodies);
        drawOrbit(spec, io.github.butterflysmp.rpg.core.combat.OrbitRing.positions(feet, 0, spec), 0);
        world.showTimer(caster.id(), ability.displayName(), spec.durationTicks(), spec.durationTicks(), ability.element(),
                spec.barColor());
        world.traceNamed(caster.id(), (name, tick) -> io.github.butterflysmp.rpg.core.combat.OrbitRing.castLine(label, name,
                spec.count(), spec.startRadius(), tick));
        bookOrbitTick(ability, caster, spec, run, castTick, 1, feet);
    }

    /**
     * BOOK TICK {@code t} OF THE RING ON THE CASTER, for server tick {@code castTick + t} (I5: the ring follows him, so
     * each tick must run on HIS thread, the only one that may read where he stands). The link is a cancellable
     * {@code PendingWork} link held by the run, so every removal ends it. He is not here ({@code -1}): the ring ends,
     * cause {@code gone}.
     */
    private void bookOrbitTick(AbilityDefinition ability, Caster caster, CastSpec.Orbit spec,
                               io.github.butterflysmp.rpg.core.combat.OrbitRuns.Run run, long castTick, int t,
                               Vec3 lastKnown) {
        int delay = (int) Math.max(1, castTick + t - world.currentTick());
        long handle = world.scheduleOnCancellable(caster.id(), lastKnown, delay,
                () -> orbitTick(ability, caster, spec, run, castTick, t, lastKnown));
        if (handle < 0) {
            world.orbitRuns().finish(run).ifPresent(ended -> clearOrbit(ended, "gone"));
            return;
        }
        world.orbitRuns().pending(run, handle);
    }

    /**
     * ONE TICK OF THE RING, on his thread. EARLY IS RE-BOOKED, NOT RUN: a link booked from the cast's global phase on
     * Paper lands one tick short ({@link #bookOnCaster}'s account, READ there), so a tick that finds the server clock
     * before its due tick books itself again for the rest, from his entity phase, where a delay counts exactly. Then: the
     * bodies are placed at their tick-{@code t} points about his feet NOW, with their trail (and the flash on its ticks);
     * the bar is refreshed every second tick, as Solar Divergence's is; on a damage tick every body inside is struck
     * ({@link #orbitStrike}); at the duration the ring ends, cause {@code duration}; otherwise the next tick is booked.
     */
    private void orbitTick(AbilityDefinition ability, Caster caster, CastSpec.Orbit spec,
                           io.github.butterflysmp.rpg.core.combat.OrbitRuns.Run run, long castTick, int t,
                           Vec3 lastKnown) {
        var runs = world.orbitRuns();
        // No "is the run current" check is needed for correctness (every end cancels the pending link first, as a pulse
        // run's does), but a stale link must never move or strike: the check is cheap, so it is kept.
        if (!runs.isCurrent(run)) return;
        if (world.currentTick() < castTick + t) {
            bookOrbitTick(ability, caster, spec, run, castTick, t, lastKnown);
            return;
        }
        runs.ticked(run, t);
        Optional<Combatant> me = world.combatant(caster.id());
        // DEFENSIVE, AND INFERRED UNREACHABLE: a link runs on his entity scheduler, which does not run it once he is gone
        // (the fake drops it the same way), and a world change ends the ring by its event before his next tick. Kept so
        // a link that ever runs for a caster this world cannot find clears the ring rather than leaving it.
        if (me.isEmpty()) {
            runs.finish(run).ifPresent(ended -> clearOrbit(ended, "gone"));
            return;
        }
        Vec3 feet = me.get().state().position();
        List<Vec3> points = io.github.butterflysmp.rpg.core.combat.OrbitRing.positions(feet, t, spec);
        List<UUID> bodies = runs.bodiesOf(run);
        for (int i = 0; i < bodies.size() && i < points.size(); i++) world.placeOrbBody(bodies.get(i), points.get(i));
        drawOrbit(spec, points, t);
        if (t % 2 == 0 && t < spec.durationTicks()) {   // the last tick hides it instead
            world.updateTimer(caster.id(), ability.displayName(), spec.durationTicks() - t, spec.durationTicks());
        }
        if (io.github.butterflysmp.rpg.core.combat.OrbitRing.isDamageTick(t, spec)) {
            orbitStrike(ability, caster, spec, run.label(), t, feet);
        }
        if (t >= spec.durationTicks()) {
            runs.finish(run).ifPresent(ended -> clearOrbit(ended, "duration"));
            return;
        }
        bookOrbitTick(ability, caster, spec, run, castTick, t + 1, feet);
    }

    /** The trail at every body, and the flash on its ticks (I7). */
    private void drawOrbit(CastSpec.Orbit spec, List<Vec3> points, int t) {
        boolean flash = io.github.butterflysmp.rpg.core.combat.OrbitRing.flashes(t, spec);
        for (Vec3 p : points) {
            if (spec.trail() != null) world.present(p, spec.trail());
            if (flash) world.present(p, spec.flash());
        }
    }

    /**
     * ONE DAMAGE TICK (I6): every body INSIDE the ring now, struck ONCE, nearest first. "In range" is a pulse's own measure
     * ({@link #ringPass}): the candidates are {@code world.combatantsNear(feet, r)} (in production a BOX of half-extent
     * {@code r} about his feet, so the vertical reach is the box's), AND the body's HORIZONTAL distance from his feet is
     * within {@code r}, the ring's radius on this tick, the edge included. Who: {@link #pulseAdmits}, the pulse's one rule.
     * The hit: {@link #pulseStrike}, the pulse's one strike. Numbered {@code n} 1 to 10 in its hit lines.
     */
    private void orbitStrike(AbilityDefinition ability, Caster caster, CastSpec.Orbit spec, String label, int t,
                             Vec3 feet) {
        double r = io.github.butterflysmp.rpg.core.combat.OrbitRing.radiusAt(t, spec);
        int n = t / spec.intervalTicks();
        record Inside(Combatant body, double dist) {}
        List<Inside> inside = new java.util.ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (Combatant c : world.combatantsNear(feet, r)) {
            double d = io.github.butterflysmp.rpg.core.combat.PulseFront.horizontal(feet, c.state().position());
            if (!io.github.butterflysmp.rpg.core.combat.OrbitRing.inside(d, r)) continue;
            if (!pulseAdmits(caster, c)) continue;
            if (!seen.add(c.id())) continue;   // at most once a damage tick, whatever the query hands back
            inside.add(new Inside(c, d));
        }
        inside.sort(java.util.Comparator.comparingDouble(Inside::dist));
        for (Inside hit : inside) pulseStrike(ability, caster, label, n, hit.body(), hit.dist(), feet);
        int struck = inside.size();
        world.traceNamed(caster.id(), (name, tick) -> io.github.butterflysmp.rpg.core.combat.OrbitRing.tickLine(label, name,
                t, r, struck, tick));
    }

    /**
     * A RING ENDED BY THE ENGINE (its duration, its caster gone, or a newer ring of his): its pending link cancelled, its
     * bodies removed, his bar hidden, the end line written. Every other end (death, quit, world change, the disable, the
     * selftest's clear) is paper's {@code OrbitRemovals}, which does the same four things.
     */
    private void clearOrbit(io.github.butterflysmp.rpg.core.combat.OrbitRuns.Ended ended, String cause) {
        if (ended.pendingHandle() >= 0) world.cancelScheduled(ended.pendingHandle());
        for (UUID body : ended.bodies()) world.removeMarker(body);
        UUID who = ended.run().caster();
        world.hideTimer(who);
        world.traceNamed(who, (name, tick) -> io.github.butterflysmp.rpg.core.combat.OrbitRing.endLine(ended.run().label(),
                name, ended.tick(), cause, tick));
    }

    /**
     * How generous the dash is about "in the way" -- the perpendicular reach of the swept
     * line. Wide enough that clipping past a mob's shoulder still counts, not so wide it sweeps
     * bystanders a lane over. A hit-generosity constant, not a feel number, so it lives here
     * rather than in the yml -- and it is what the swept-line unit test mutates.
     */
    private static final double DASH_HIT_RADIUS = 1.5;

    /**
     * Land a basic melee hit on a target VANILLA already chose.
     *
     * <p>The sibling of the {@link CastSpec.Melee} arm in {@link #execute}, minus {@code meleeTarget}:
     * the player's own crosshair attack resolved the victim, so there is no cone to search, no arc to
     * test and no line of sight to trace -- vanilla did all three, and did them the way the player
     * expects. {@code meleeTarget} stays exactly as it is for ABILITIES like {@code void_slash},
     * where the arc is the feature rather than the bug.
     *
     * <p>Deliberately NOT taking a {@code CastResult.Success}: this path never went through
     * {@code AbilityService}'s check-spend-commit gate -- there is no cooldown to trip and no mana to
     * spend for a free swing -- and manufacturing a Success would claim it had.
     *
     * <p>The use-charge stays HERE, and outside {@link #detonate}, for the reason the Melee arm
     * documents: a payload that splashes is still ONE use. Keeping it in this class rather than in
     * the paper wiring is what keeps "what costs a use, and when" in a single place; a check left to
     * the caller is a check the next caller forgets.
     *
     * <p>{@code target} is never null here. Vanilla does not raise a damage event without a victim,
     * which is exactly why this arm has no miss case while the cone arm does.
     *
     * <p>MUST be called on the thread owning the victim's region, like every other entry point.
     */
    public void landBasicMelee(AbilityDefinition ability, CombatantSnapshot caster,
                               Combatant target, double chargeScale) {
        // The score is set here too, even though the WeaponDamage arm a basic melee usually lands
        // IGNORES it -- the stat already carries it. A melee weapon's ability can still author a
        // LITERAL Damage effect, and a site that silently carried BASELINE would price that literal
        // as unscored while every other route scaled it.
        // Always a weapon hit: this arm is reached only from a held weapon's vanilla-melee trigger.
        // K1 (the seat's ruling on FR3, 2026-12-09): it still detonates at the VICTIM's position, so every effect lands
        // where it always has; only its knockback is handed a direction, attacker's feet to victim's on the level
        // (MeleeKnockback). The attacker's aim is a live read, legal here: a melee hit is within reach, so the attacker
        // shares the victim's region, the thread this runs on.
        Vec3 knockback = io.github.butterflysmp.rpg.core.combat.MeleeKnockback.direction(
                caster.position(), target.state().position(), world.aimOf(caster.id()));
        effects.applyAllLandedByMelee(ability.onHit(), Caster.of(caster, chargeScale)
                .withPayloadDamage(DamagePayload.headlineDamage(ability.onHit(), caster.attackDamage()))
                .withTriggerScore(world.triggerScoreOf(caster.id()))
                .withOwnScore(ownScoreFor(ability, caster.id()))   // Update 6: read where the trigger score is, when used
                .withSource(ability.id())
                .withWeaponHit()
                // B2: the swing is made by the weapon in hand NOW, so its behaviours are read now.
                .withBehaviours(world.behavioursOf(caster.id())),
                target, target.state().position(), knockback);
        // The one rule (charges), as the other two sites ask it. Reached only for a vanilla-driven melee trigger, which is a
        // basic attack by construction (BasicMelee), so for every shipped weapon this is the isBasicAttack it replaced.
        if (charges(ability)) onBasicAttackUse.run();
    }

    /**
     * THE HIT OF A VANILLA-DRIVEN SHOT (the seat's ruling 10, 2026-11-22): the weapon's {@code shot} on_hit lands on the
     * target vanilla's arrow struck, through the same sum and the same PLAYERHIT line as every weapon hit. Unlike
     * {@link #landBasicMelee}, the SCORE is the one stamped at the shot, never the world's at the hit (he may hold another
     * weapon by then), and the basic-attack wear hook does NOT run: vanilla wore the bow at the shot.
     *
     * @param caster       the live shooter carrying the damage terms stamped at the shot ({@code ShotStamp.applyTo})
     * @param triggerScore the held weapon's gear score at the shot
     * @param chargeScale  the shot's force, clamped to 1 ({@code VanillaShot.chargeScale})
     */
    public void landVanillaShot(AbilityDefinition ability, CombatantSnapshot caster, int triggerScore,
                                Combatant target, double chargeScale) {
        landVanillaShot(ability, caster, triggerScore, List.of(), target, chargeScale);
    }

    /**
     * The same, with the BEHAVIOURS of the bow that released it (B2, 2026-11-23): stamped at the shot with the score,
     * never read at the hit.
     *
     * <p>THE OWN SCORE IS NOT CARRIED HERE (the seat's ruling on T10 (a), 2026-12-20): this Caster keeps
     * {@code GearScore.BASELINE} as its own score, because a shot's scores are captured at release and handed in, and
     * carrying the own score would take a new argument through the paper callers, so a {@code gear_score: own} damage
     * on a {@code shot} trigger would be priced at 100 ({@code ShatterStepContentTest} turns red on one in shipped content).
     */
    public void landVanillaShot(AbilityDefinition ability, CombatantSnapshot caster, int triggerScore,
                                List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours,
                                Combatant target, double chargeScale) {
        detonate(ability, Caster.of(caster, chargeScale)
                .withPayloadDamage(DamagePayload.headlineDamage(ability.onHit(), caster.attackDamage()))
                .withTriggerScore(triggerScore)
                .withSource(ability.id())
                .withWeaponHit()
                .withBehaviours(behaviours),
                target, target.state().position());
    }

    /**
     * Move the caster, then hit whoever the intended line ran through.
     *
     * The impulse is fetched through the caster's live handle -- the only other arm that
     * touches the caster's own entity is Self, the same way. Direction arrives already resolved
     * (WASD or look) as the aim; core neither knows nor cares which it was. The hit-set is the
     * INTENDED line from the caster's feet, not the ballistic path physics will actually carry
     * them down -- see SweptLine. The payload reuses the same EffectApplier the grenade does:
     * the caster is excluded, players are excluded (mob-only), any visual fires once.
     */
    private void dash(AbilityDefinition ability, CombatantSnapshot caster, Caster source,
                      Aim aim, CastSpec.Dash dash) {
        // Horizontal drive along the resolved direction, plus a touch of up so the caster
        // leaves the ground and first-tick friction does not eat the horizontal velocity.
        Vec3 drive = aim.direction();
        // Directed untargeted effects (an ember fan) fire toward the caster's FACING. For a
        // reverse-facing dash that is the opposite of the drive: you throw forward, then
        // retreat away from what you threw.
        Vec3 facing = dash.direction() == CastSpec.DashDirection.REVERSE_FACING ? drive.negate() : drive;

        Combatant self = world.combatant(caster.id()).orElse(null);
        if (self != null) {
            Vec3 impulse = drive.scale(dash.speed()).add(new Vec3(0, dash.lift(), 0));
            self.handle().applyImpulse(impulse);
            // Ruling 31: queued AFTER the impulse on the same handle, so the mark exists before the take-off.
            // A slam is the same mark with a hook (the seat's ruling 5, F-d): one arm, never both.
            if (!dash.onLand().isEmpty()) self.handle().armLanding(slam(ability, caster, source, dash, facing));
            else if (dash.safeLanding()) self.handle().armSafeLanding();
        }

        Vec3 origin = caster.position();
        double reach = dash.distance();
        Vec3 midpoint = origin.add(drive.scale(reach / 2));
        var candidates = world.combatantsNear(midpoint, reach / 2 + DASH_HIT_RADIUS);

        List<Combatant> hits = SweptLine.enemiesAlong(
                origin, drive, reach, DASH_HIT_RADIUS, candidates, caster.id(), io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER,
                world.allegiance(), world.friendship());

        // Origin is the caster's PRE-dash snapshot feet, so the embers launch from where you
        // stood, not from where the impulse is carrying you.
        effects.applyToSet(ability.onHit(), source, hits, origin, facing);
    }

    /**
     * SUNDER'S SLAM (PLAN-melee-class.md section 8.2, S1): the dash's {@code on_land} at the LIVE feet, when and
     * however the leap comes down. The {@code source} Caster is the one frozen at cast, like a grenade's: the slam
     * lands with the cast's numbers whatever the caster picked up mid-air. The trace goes first, so the log reads
     * the landing before the hits it caused. No target set: {@code on_land} is untargeted by schema (a burst finds
     * its own), and the caster is excluded from it as from every burst.
     */
    private LandingHook slam(AbilityDefinition ability, CombatantSnapshot caster, Caster source,
                             CastSpec.Dash dash, Vec3 facing) {
        return new LandingHook() {
            @Override public void landed(Vec3 feet, Touchdown how) {
                world.traceLanding(caster.id(), ability.id(), how, feet);
                effects.applyToSet(dash.onLand(), source, List.of(), feet, facing);
            }

            @Override public void ended(Touchdown how) {
                world.traceLanding(caster.id(), ability.id(), how, null);
            }
        };
    }

    /**
     * A DECOY'S END (update 7's Time Bomb, P2 and P3, 2026-12-21): {@code effects} applied at {@code at}, the body, as a
     * slam's {@code on_land} is applied at the feet: untargeted (a burst finds its own, and leaves him and his friends out
     * as every burst of his does). The Caster is frozen now, on his thread, with his OWN gear score (what a
     * {@code recorded_damage} floor reads) and no weapon hit: the decoy was the stone's cast. Nothing is charged and no
     * {@code on_cast} plays. Returns how many hits dealt damage, for the TIMEBOMB line.
     */
    public int detonateAt(String abilityId, CombatantSnapshot caster, List<EffectSpec> effects, Vec3 at) {
        int[] victims = {0};
        Caster source = Caster.of(caster)
                .withTriggerScore(world.triggerScoreOf(caster.id()))
                .withOwnScore(io.github.butterflysmp.rpg.core.ability.effect.OwnScoreUse.anyOwn(effects)
                        ? world.ownScoreOf(caster.id()) : io.github.butterflysmp.rpg.core.weapon.GearScore.BASELINE)
                .withSource(abilityId);
        new EffectApplier(world, (amount, element) -> victims[0]++).applyToSet(effects, source, List.of(), at,
                new Vec3(1, 0, 0));
        return victims[0];
    }

    /**
     * The caster's own handle, or null if they are already gone -- a Self cast decided on
     * one frame and resolved on another. Targeted effects skip a null target, so a dead
     * man's heal simply does not land.
     */
    private Combatant self(CombatantSnapshot caster) {
        return world.combatant(caster.id()).orElse(null);
    }

    /**
     * Throw it. The caster is captured as a frozen value and never dereferenced again: a
     * grenade with a 100-tick fuse outlives its thrower's logout, and holding the
     * Combatant would pin a Bukkit entity for five seconds. Same rule as an Area.
     *
     * The flight itself is {@link ProjectileFlight}; impact simply detonates the ability's onHit
     * here, exactly as before the extraction. The Caster rides the flight rather than being closed
     * over, so the freeze is explicit at the boundary where the per-tick region hop happens.
     */
    private void launch(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec) {
        // A volley's shot (fireInner) carries no feet: CastSpec.Volley refuses a polygon spread, so NaN is never read.
        launch(ability, caster, aim, spec, Double.NaN);
    }

    /**
     * {@code feetY} is the height of the caster's FEET at the press ({@code CombatantSnapshot.position}), the plane a
     * polygon spread lands on (the seat's G3, 2026-12-22). Every other projectile ignores it.
     */
    private void launch(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec, double feetY) {
        // A SHOT THAT BURSTS (Solar Flare, the seat's F1 to F8, 2026-11-27): first, because no weapon behaviour reshapes
        // it (a stone cast carries none) and its run, its numbering and its lines are its own.
        if (spec.burst() != null) {
            launchBursting(ability, caster, aim, spec);
            return;
        }
        // ONE ROLL, N DELIVERIES -- AND THE ROLL IS NOT MADE HERE, WHICH IS THE POINT.
        //
        // Every body below shares the single `caster` this method was handed. That Caster was
        // built ONCE in commit(), from a snapshot taken ONCE on the player's own thread, and the
        // CRIT WAS DRAWN INTO THAT SNAPSHOT -- BukkitCombatant.snapshot says so in those words:
        // "drawn HERE and frozen -- once per cast, never per damage arm". So a seven-body spread
        // crits as a unit, the same way a Burst catching five bodies already does.
        //
        // *** SAY IT HERE BECAUSE A BUILD THAT RE-ROLLED PER BODY WOULD PASS EVERY TEST THAT DOES
        // NOT STAGE A CRIT. *** Without a crit the seven amounts are identical either way, so the
        // defect is invisible to any row that does not deliberately produce one. The property is
        // INHERITED from where the snapshot is taken, not built here -- which means the way to
        // break it is to move the expansion ABOVE commit(), not to change anything in this method.
        //
        // The loop is here rather than in paper for exactly that reason: WeaponFire's fan path
        // spends one quiver round PER OFFSET (`yawOffsets.length`), so a spread expanded there
        // would bill seven rounds for one press. Expanded below commit it bills one, by
        // construction rather than by a second rule that could drift.
        // CLUSTER BOMBS (F9, 2026-11-26): its weapon's fused throw is replaced by ONE big chunk, here, below the commit, so
        // the press still pays once (F6). BehaviourCasts.clusterBombs is the same function the tooltip asks (T1).
        Optional<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> cluster =
                BehaviourCasts.clusterBombs(ability.id(), spec, caster.behaviours());
        if (cluster.isPresent()) {
            launchCluster(ability, caster, aim, spec, cluster.get(),
                    (io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ClusterBombs) cluster.get().behaviour());
            return;
        }
        if (spec.spread() != null) {
            // SHATTER CAPS (2026-11-24): its weapon's spread is replaced by ONE stone, here, below the commit, so the
            // press still bills one round and one cooldown, as the spread does.
            // THE ability-id CHECK STAYS after the weapon filter (paper BehaviourItems.activeOf, 2026-11-24), because the
            // two ask different questions: the filter, "is this the weapon's ITEM"; this, "is this the weapon's CAST". They
            // differ only on a volley's per-shot re-read (the seat's ruling 1: the weapon in hand at each shot), where a
            // weapon swapped in mid-volley lends its behaviours to a cast another weapon pressed. No shipped volley fires a
            // spread, so here it is a belt; Focused Beam's identical check is not (knell_beam's volley is a ray).
            // TRUE TOOLTIPS (2026-11-26, T1): the choice is BehaviourCasts.shatter, the same function the tooltip asks.
            Optional<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> stone =
                    BehaviourCasts.shatter(ability.id(), spec, caster.behaviours());
            if (stone.isPresent()) {
                launchStone(ability, caster, aim, spec, stone.get(),
                        (io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Shatter) stone.get().behaviour());
                return;
            }
            // A POLYGON (the seat's G3, 2026-12-22, the Blast Fungus; Ben: "land in a triangle/square/pentagon/hexagon in
            // front of the player"): one ordinary fused chunk a corner, each with its own launch velocity
            // (PolygonSpread.plan), all thrown now. None down the middle. CastSpec.Projectile admits a polygon only on a fused
            // projectile with gravity, so every one is a launchFused, exactly as launchOne's fused arm throws one.
            if (spec.spread().polygon()) {
                if (Double.isNaN(feetY)) {
                    throw new IllegalStateException("a polygon spread reached a launch with no feet height (a volley's"
                            + " shot): CastSpec.Volley refuses one, so this is a bypassed loader");
                }
                io.github.butterflysmp.rpg.core.combat.PolygonSpread.Throw plan =
                        io.github.butterflysmp.rpg.core.combat.PolygonSpread.plan(aim.origin(), feetY, aim.direction(),
                                aim.right(), spec.speed(), spec.gravity(), spec.spread().count(), spec.spread().radius());
                for (Vec3 velocity : plan.velocities()) {
                    ProjectileFlight.launchFused(world, caster, aim.origin(), velocity, spec.gravity(), spec.fuseTicks(),
                            new ProjectileFlight.Look(spec.trail(), spec.item(), null),
                            (point, cause) -> effects.detonateFused(ability.onHit(), caster, point));
                }
                return;
            }
            for (Vec3 direction : SpreadPattern.directionsFor(aim.direction(), aim.right(), spec.spread())) {
                launchOne(ability, caster, aim.pointing(direction), spec);
            }
            return;
        }
        launchOne(ability, caster, aim, spec);
    }

    /**
     * FIRE A FAN THAT BURSTS (Solar Flare, F1 to F8, F13). Every body flies the engine's own flight
     * ({@link io.github.butterflysmp.rpg.core.combat.ProjectileFlight}: its segment trace, its collision, its lifetime),
     * down the spread's own directions ({@link io.github.butterflysmp.rpg.core.combat.SpreadPattern}: a count of 3 at 30
     * degrees is the aim and the aim turned 30 degrees to each side, in his view plane). Where each stops, ONE pulse front
     * goes out ({@link #burstAt}), Smolder's own ring.
     *
     * <p><b>NUMBERED LEFT TO RIGHT</b> (CC'S CALL; the alternative is the spread's own order, the aim first): n is the
     * rank of the direction's component along his RIGHT, so a fan of three is n=1 at -30, n=2 on the aim, n=3 at +30.
     * Ties keep the spread's order (a stable sort).
     *
     * <p>One run per caster in {@link io.github.butterflysmp.rpg.core.combat.PulseRuns}, counting the shots still to
     * burst; its removal path (death, quit, world change, stop, clear_state, the row-start clean) ends it, and each
     * flight asks at every step whether its run is still current, so a shot in flight ends there with its body. A ring
     * already expanding finishes (Smolder's CC'S CALL). The caster is FROZEN at the cast: one Caster, one crit, for every
     * shot and every ring.
     */
    private void launchBursting(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec) {
        String label = ability.id().toUpperCase(java.util.Locale.ROOT);
        var salvo = spec.salvo();
        java.util.List<Vec3> directions = new java.util.ArrayList<>(spec.spread() == null
                ? java.util.List.of(aim.direction())
                : SpreadPattern.directionsFor(aim.direction(), aim.right(), spec.spread()));
        Vec3 right = aim.right();
        directions.sort(java.util.Comparator.comparingDouble(d -> d.normalize().dot(right)));

        world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.cast(label, caster.id()));
        var runs = world.pulseRuns();
        var started = runs.start(caster.id(), label, salvo != null ? salvo.count() : directions.size());
        started.replaced().ifPresent(old -> {
            if (old.pendingHandle() >= 0) world.cancelScheduled(old.pendingHandle());
            world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.cancelled(
                    old.run().label(), caster.id(), old.remaining(), "replaced"));
        });
        var run = started.run();
        if (salvo != null) {
            salvoShot(ability, caster, spec, run, world.currentTick(), 1, aim);
            return;
        }
        for (int i = 0; i < directions.size(); i++) {
            fireBursting(ability, caster, spec, run, i + 1, aim.origin(), directions.get(i).normalize());
        }
    }

    /**
     * SALVO SHOT {@code n} (Solar Flare, the seat's N1, 2026-11-28): fired now, straight down {@code aim} (shot 1: the
     * cast's own aim; each later shot: the aim read on his own thread on its own tick, Ben's "yes" to "each fireball
     * follows his aim at the moment it leaves"), then the next booked for {@code castTick + n x interval} on the server's
     * tick through the pulses' own scheduling ({@link #bookOnCaster}), a pending link of the run, so his death, quit,
     * world change, the stop, the selftest's clear and the pad's clean end the shots still to come. Numbered 1 to N in
     * launch order. The caster is the cast's, frozen: one crit for every shot. A caster with no aim on a later shot's tick
     * (he is gone) fires nothing more; his removal ends the run.
     */
    private void salvoShot(AbilityDefinition ability, Caster caster, CastSpec.Projectile spec,
                           io.github.butterflysmp.rpg.core.combat.PulseRuns.Run run, long castTick, int n, Aim aim) {
        var salvo = spec.salvo();
        fireBursting(ability, caster, spec, run, n, aim.origin(), aim.direction().normalize());
        if (n >= salvo.count()) return;
        bookOnCaster(caster.id(), aim.origin(), run, castTick + (long) n * salvo.intervalTicks(), () ->
                world.aimOf(caster.id()).ifPresent(next -> salvoShot(ability, caster, spec, run, castTick, n + 1, next)));
    }

    /** One bursting shot: its line, its body and its flight down {@code direction} from {@code origin}, and its burst. */
    private void fireBursting(AbilityDefinition ability, Caster caster, CastSpec.Projectile spec,
                              io.github.butterflysmp.rpg.core.combat.PulseRuns.Run run, int n, Vec3 origin, Vec3 direction) {
        var runs = world.pulseRuns();
        var look = new io.github.butterflysmp.rpg.core.combat.ProjectileFlight.Look(
                spec.trail(), spec.item(), spec.body(), spec.bodyScale());
        world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.shot(run.label(), caster.id(), n, direction));
        io.github.butterflysmp.rpg.core.combat.ProjectileFlight.launch(world, caster, origin,
                direction.scale(spec.speed()), spec.gravity(), spec.maxLifetimeTicks(), look, seekOf(spec),
                () -> runs.isCurrent(run),
                new io.github.butterflysmp.rpg.core.combat.ProjectileFlight.Impact() {
                    // F3's origins: on a MOB, the struck body's own position (its feet), so the ring reaches it at
                    // distance 0 and on the burst's tick (F5: the direct hit adds nothing); on a BLOCK, the point
                    // the trace met it; at the END OF RANGE, the end of the last step.
                    @Override public void at(Combatant target, Vec3 point) {
                        burstAt(ability, caster, spec.burst(), run, n, target != null ? "mob" : "block",
                                target != null ? target.state().position() : point);
                    }

                    @Override public void expired(Vec3 point, Vec3 velocity) {
                        burstAt(ability, caster, spec.burst(), run, n, "range", point);
                    }
                });
    }

    /**
     * SHOT {@code n} BURSTS at {@code origin}: its line, its visual, and ONE pulse front's tick 0 inline -- {@link #ringPass},
     * Smolder's own, with its own struck set (F5: three shots, three rings; a body inside two or three takes each).
     */
    private void burstAt(AbilityDefinition ability, Caster caster, CastSpec.Pulses spec,
                         io.github.butterflysmp.rpg.core.combat.PulseRuns.Run run, int n, String cause, Vec3 origin) {
        world.pulseRuns().landed(run);
        world.tracePulse(io.github.butterflysmp.rpg.core.combat.PulseLine.burst(run.label(), caster.id(), n, cause, origin));
        if (spec.pulse() != null) world.present(origin, spec.pulse());
        ringPass(ability, caster, spec, run.label(), n, origin, 0, Set.of());
        if (burstReport != null) burstReport.burst(origin, cause);
    }

    /** One body, down one direction. The spread above is N of these; everything else is one. */
    private void launchOne(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec) {
        // A FUSED CHUNK (the seat's F1 to F3, 2026-11-26, the Blast Fungus): it rests on a block, goes off on its fuse or
        // on a mob it touches in flight, and its on_hit is a detonation where it is (FusedPayload, EffectApplier). Each
        // body of a spread is its own chunk with its own fuse (F5). The press already paid once, in commit (F6).
        if (spec.fused()) {
            ProjectileFlight.launchFused(world, caster, aim.origin(), aim.direction().scale(spec.speed()), spec.gravity(),
                    spec.fuseTicks(), new ProjectileFlight.Look(spec.trail(), spec.item(), null),
                    (point, cause) -> effects.detonateFused(ability.onHit(), caster, point));
            return;
        }
        // AIRBURST (2026-11-23): a behaviour of the weapon that made this cast may end the flight at a TRAVEL distance
        // and split it. Only when that distance is reached inside the authored lifetime; otherwise the shot flies as
        // authored and never splits (it cannot travel that far).
        // TRUE TOOLTIPS (2026-11-26, T1): BehaviourCasts.airburst decides, for the press and for the tooltip alike.
        Optional<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> splitting =
                BehaviourCasts.airburst(spec, caster.behaviours());
        if (splitting.isPresent()) {
            io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst burst =
                    (io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst) splitting.get().behaviour();
            launchToSplit(ability, caster, aim, spec, splitting.get(), burst,
                    io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst
                            .ticksToTravel(burst.travelBlocks(), spec.speed()));
            return;
        }
        // PIERCING (the seat's P2, 2026-12-12): read HERE, on the shot's own frame, and only for the weapon's own trigger (a
        // stone cast is not made by the held weapon, as for its behaviours). Fixed at the shot; 0 is the plain flight.
        int pierces = caster.weaponHit() ? world.piercesOf(caster.id()) : 0;
        // THE WHISPER OF THE VOID (brief R1, 2026-12-18): an arrow of a weapon whose on_hit authors a void pull is COUNTED
        // here, on the shot's own frame, and the row in force travels with it (voidPullImpact). Only the weapon's own trigger.
        ProjectileFlight.Impact impact = (target, point) -> detonate(ability, caster, target, point);
        Optional<EffectSpec.ShotPull> pull = io.github.butterflysmp.rpg.core.enchant.VoidPulls.authored(ability.onHit());
        if (pull.isPresent() && caster.weaponHit()) impact = voidPullImpact(ability, caster, pull.get());
        // FRAGMENTATION (the Crystal Shard Staff's; the seat's brief of 2026-12-21): a projectile of its weapon's own cast
        // splits where it strikes a mob. The loader refuses it on a weapon whose on_hit authors a void pull, so the two
        // never wrap one impact.
        Optional<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> fragmenting =
                BehaviourCasts.fragmentation(ability.id(), caster.behaviours());
        if (fragmenting.isPresent()) impact = fragmentationImpact(ability, caster, fragmenting.get());
        ProjectileFlight.launch(world, caster, aim.origin(), aim.direction().scale(spec.speed()),
                spec.gravity(), spec.drag(), spec.maxLifetimeTicks(),
                // All three presentation fields, mapped straight across. The exclusion between
                // `item` and `body` is the RECORDS' invariant at both ends, so this is a copy and
                // not a decision -- and a Projectile that got past its own constructor cannot
                // produce a Look that fails its one.
                new ProjectileFlight.Look(spec.trail(), spec.item(), spec.body()),
                seekOf(spec), pierces, impact);
    }

    /**
     * ONE ARROW OF A WEAPON THAT CARRIES A VOID PULL (the Whisper of the Void; the seat's brief R1, 2026-12-18). ON THE
     * SHOT'S FRAME: the row in force ({@code VoidPulls.inForce}: the weapon's default, or the active Voidpiercer level the
     * cast froze), and the player's count, decided and remembered ({@code ShotCounts.shoot}), with its {@code VOIDPULL shot}
     * line. Both travel with this arrow: what he does to the bow while it flies changes nothing.
     *
     * <p>AT EACH IMPACT the arrow's own on_hit lands as every arrow's does (its damage and knockback unchanged). A CARRYING
     * arrow then places the pull at the FEET of the FIRST body its own damage landed on (a direct damage reported by this
     * impact's applier), ONCE for the arrow: a pierced second body gets none (RULED for R1). A wall, a miss or a spent
     * lifetime resolves no body and places nothing; the count has already returned to 0 (SEAT PLACEHOLDER 2026-12-18).
     *
     * <p>THE COUNT IS PER LAUNCHED PROJECTILE (B4, amendment 1, 2026-12-18): it is taken here, once per {@code launchOne}.
     * So a spread or a Shatter weapon that authored a {@code void_pull} would count each body it launches, and a staged
     * Airburst returns before this point and would count nothing. The Whisper fires one arrow a draw, so for it a launch
     * is a shot.
     */
    private ProjectileFlight.Impact voidPullImpact(AbilityDefinition ability, Caster caster, EffectSpec.ShotPull pull) {
        var force = io.github.butterflysmp.rpg.core.enchant.VoidPulls.inForce(pull, ability.id(), caster.behaviours());
        var decision = world.shotCounts().shoot(caster.id(), ability.id(), force.every());
        world.traceNamed(caster.id(), (name, tick) ->
                io.github.butterflysmp.rpg.core.enchant.VoidPulls.shotLine(name, ability.id(), force, decision, tick));
        if (!decision.carries()) return (target, point) -> detonate(ability, caster, target, point);
        boolean[] placed = {false};
        return (target, point) -> {
            boolean[] landed = {false};
            new EffectApplier(world, (amount, element) -> {
                landed[0] = true;
                onDirectDamage.accept(amount, element);
            }).applyAll(ability.onHit(), caster, target, point);
            if (target == null || !landed[0] || placed[0]) return;
            placed[0] = true;
            Vec3 centre = target.state().position();   // the FEET (CombatantSnapshot.position), never the impact point
            world.traceNamed(caster.id(), target.id(), (name, victim, tick) -> io.github.butterflysmp.rpg.core.enchant
                    .VoidPulls.placedLine(name, ability.id(), victim, target.id(), centre, force.reach(), tick));
            effects.placeShotPull(pull, force.reach(), caster, centre);
        };
    }

    /**
     * ONE CRYSTAL OF A WEAPON CARRYING FRAGMENTATION (the seat's brief of 2026-12-21, G2). AT EACH IMPACT the crystal's own
     * on_hit lands exactly as {@link #detonate} lands it (the same applier on the same world, its direct-damage listener
     * forwarded). Then, ONLY when the impact struck a MOB and the crystal's own damage LANDED on it, the split
     * ({@link io.github.butterflysmp.rpg.core.ability.effect.CrystalSplit#split}) at the point of impact, at the level the
     * cast froze. A block, a spent lifetime, a player or a refused body splits nothing. Runs on the impact's thread.
     */
    private ProjectileFlight.Impact fragmentationImpact(AbilityDefinition ability, Caster caster,
                                                        io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour active) {
        // var: the compiler takes the type from the right-hand side (here, the cast's Fragmentation).
        var fragmentation = (io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Fragmentation) active.behaviour();
        return (target, point) -> {
            // A one-element array: a lambda may only read a local it never reassigns, so the listener writes into this.
            boolean[] landed = {false};
            new EffectApplier(world, (amount, element) -> {
                landed[0] = true;
                onDirectDamage.accept(amount, element);
            }).applyAll(ability.onHit(), caster, target, point);
            if (target == null || !landed[0]) return;
            if (!io.github.butterflysmp.rpg.core.mob.MobHostility.countsAsAMobHit(target.state().side())) return;
            // THE SEAT'S A1 (2026-12-21): "landed" is the Damage arm's report, made before the server's damage gate is
            // asked (that runs later, on the body's own task), so a crystal striking a body the gate refuses (the dragon
            // fight's immortal Mage) would still read as landed. Ask the gate's own decision here: such a crystal splits
            // nothing. The same thread the homing pick asks it from (CombatWorld.hitRefusedNow).
            if (world.hitRefusedNow(target.id())) return;
            io.github.butterflysmp.rpg.core.ability.effect.CrystalSplit.split(world, caster, active.enchantId(),
                    active.level(), fragmentation, ability.onHit(), target.id(), point);
        };
    }

    /**
     * CLUSTER BOMBS' BIG CHUNK (F9, 2026-11-26; Ben: "throws 1 big blast fungus that splits into 3 dealing 55/80/105",
     * "make the blast size of the big bomb 5 blocks"). ONE fused chunk down the aim on the WEAPON's own flight (its speed,
     * gravity, fuse and trail) and the same fuse rules; its body is the enchant's item, or the weapon's. When it goes off
     * (at rest on its fuse, in the air on its fuse, or on a mob it touches) it lands the level's damage in a burst of the
     * enchant's radius (the gear score scales it: the same Damage arm, the same frozen caster), and at the same moment its
     * ordinary chunks split out from that point ({@link #splitCluster}).
     */
    private void launchCluster(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec,
                               io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour active,
                               io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ClusterBombs bombs) {
        double amount = bombs.damageAt(active.level());
        List<io.github.butterflysmp.rpg.core.ability.effect.EffectSpec> bigOnHit =
                BehaviourCasts.clusterBig(ability.onHit(), amount, bombs.element(), bombs.radius(), bombs.needsSight());
        Caster bigCaster = caster.withPayloadDamage(amount);
        String item = bombs.item() != null ? bombs.item() : spec.item();
        Vec3 heading = io.github.butterflysmp.rpg.core.combat.ClusterSplit.heading(aim.direction(), aim.right());
        ProjectileFlight.launchFused(world, bigCaster, aim.origin(), aim.direction().scale(spec.speed()), spec.gravity(),
                spec.fuseTicks(), new ProjectileFlight.Look(spec.trail(), item, null),
                (point, cause) -> {
                    effects.detonateFused(bigOnHit, bigCaster, point);
                    splitCluster(ability, caster, spec, bombs, heading, point);
                });
    }

    /**
     * THE SPLIT (F9; Ben: "Split out in a triangle shape", "the 3 that split from it deal the normal 55 damage", "Yes it
     * rises"): {@code splitCount} ORDINARY chunks leave {@code point} on the triangle {@code ClusterSplit} gives, each its own
     * fused flight with the enchant's split fuse from THIS moment, each going off as the weapon's own chunk: the weapon's
     * on_hit, priced by the press's frozen caster (the item's score and its damage enchants at the press, as every hit of
     * a press is; CC'S CALL, the alternative re-reads the item at the split, off the caster's thread). A split chunk born
     * inside a block meets that block on its first step and RESTS at the centre (READ: {@code VoxelShape.clip} returns a
     * hit at the trace's first sample when it is inside the shape), then goes off on its fuse.
     */
    private void splitCluster(AbilityDefinition ability, Caster caster, CastSpec.Projectile spec,
                              io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ClusterBombs bombs, Vec3 heading,
                              Vec3 point) {
        List<Vec3> throws_ = io.github.butterflysmp.rpg.core.combat.ClusterSplit.velocities(heading, bombs.splitCount(),
                bombs.splitDistance(), bombs.splitLift(), spec.gravity());
        world.traceSplit(caster.id(), caster.source(), point, throws_.size());
        for (Vec3 velocity : throws_) {
            ProjectileFlight.launchFused(world, caster, point, velocity, spec.gravity(), bombs.splitFuseTicks(),
                    new ProjectileFlight.Look(spec.trail(), spec.item(), null),
                    (at, cause) -> effects.detonateFused(ability.onHit(), caster, at));
        }
    }

    /**
     * HOW FAR SHORT OF A SOLID BLOCK AN ORB STOPS, in blocks (SEAT PLACEHOLDER 2026-11-23): its centre rests this far back
     * along the throw from the block's face, so its body is never inside the block.
     */
    static final double ORB_STANDOFF = 0.5;

    /**
     * THE THROWN ORB (Lapis Crystal's D2; Ben, 2026-11-23: "throws an orb out about 12 blocks in the direction the player
     * is looking and it floats there for 15s" / "One orb at a time"). Its rest point is the aim's {@code range} or, short
     * of that, {@link #ORB_STANDOFF} before the first solid block ({@code sweepRay}'s {@code blockAt}; bodies do not stop
     * it). A standing orb of his is removed first (cause {@code replaced}). The body flies there over
     * {@code flightTicks}, driven a step a tick as a projectile's marker is; on arrival the orb RESTS ({@code ORB rest}
     * line) and its {@code lifeTicks} start; at their end it is removed (cause {@code expired}), unless a newer throw or a
     * removal already took it (the generation).
     *
     * <p>The orb remembers the GRANT that threw it (the active behaviour whose ability this is): its weapon, enchant and
     * level, for D3's beam and shots. An orb no grant threw remembers none.
     */
    private void throwOrb(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Orb orb) {
        Vec3 direction = aim.direction().normalize();
        Vec3 end = aim.origin().add(direction.scale(orb.range()));
        Optional<Vec3> block = world.sweepRay(aim.origin(), end, caster.id(), 0.0).blockAt();
        Vec3 rest = io.github.butterflysmp.rpg.core.combat.OrbPath.restPoint(aim.origin(), direction, orb.range(),
                block, ORB_STANDOFF);

        String weaponId = null, enchantId = null;
        int level = 0;
        for (io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour active : caster.behaviours()) {
            if (active.behaviour() instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.GrantTrigger g
                    && g.ability().id().equals(ability.id())) {
                weaponId = g.weaponId();
                enchantId = active.enchantId();
                level = active.level();
            }
        }

        io.github.butterflysmp.rpg.core.combat.Orbs orbs = world.orbs();
        // THE BODY, ONE OF TWO KINDS (Ben's item 3, 2026-11-23): the item marker D2 shipped, or a block display.
        boolean blockBody = orb.block() != null;
        UUID marker = blockBody ? world.spawnOrbBlock(caster.id(), aim.origin(), orb.block())
                : world.spawnOrbMarker(aim.origin(), orb.item(), orb.flightTicks() + orb.lifeTicks());
        // THE BACKSTOP (the seat's ruling (b)): a display has no vanilla despawn, so its own removal is scheduled at the
        // throw, past the orb's whole flight and life, and removes THAT body by id whatever the store says. Every proper
        // removal cancels it; it acts only when every other removal was skipped.
        long backstop = !blockBody ? -1 : world.scheduleCancellable(aim.origin(),
                orb.flightTicks() + orb.lifeTicks() + ORB_BACKSTOP_MARGIN_TICKS, () -> {
                    // And the body's look beat, if the store still holds its orb (Ben's changes, 2026-11-23): the
                    // backstop ends every task that animates the body it removes.
                    orbs.of(caster.id()).filter(o -> o.markerId().equals(marker)).filter(o -> o.lookTask() >= 0)
                            .ifPresent(o -> world.cancelScheduled(o.lookTask()));
                    world.removeMarker(marker);
                    world.traceOrb(caster.id(), "removed", rest, "backstop");
                });
        io.github.butterflysmp.rpg.core.combat.Orbs.PlaceResult placed = orbs.place(caster.id(), marker, rest,
                orb.radius(), orb.lifeTicks(), weaponId, enchantId, level, shotOf(orb), backstop);
        // THE CLAIM, ONLY NOW THE STORE OWNS IT (the seat's fix of #265, 2026-11-23): on 78826389 the block body carried
        // the orb tag from inside its spawn, and the sweep at its add found it unowned, every throw.
        world.claimOrbBody(marker);
        placed.replaced().ifPresent(old -> {
            // Every removal cancels the old orb's expiry (the seat's item 6) and its backstop (ruling (b)): its generation
            // guard already made the expiry harmless, and now nothing of it stays scheduled either.
            cancelOrbTasks(old);
            world.removeMarker(old.markerId());
            world.traceOrb(caster.id(), "removed", old.restPoint(), "replaced");
        });

        long generation = placed.placed().generation();
        Vec3 origin = aim.origin();
        Vec3 step = rest.subtract(origin).scale(1.0 / orb.flightTicks());
        // THE FLIGHT, ONE PATH FOR BOTH BODIES (the seat's ruling (a)): the item is handed this tick's step as velocity
        // and vanilla moves it by it; the display, which has no physics, is PLACED where that step ends, so after the
        // drive at tick t both stand at origin + (t + 1) x step, and both reach the rest point after the drive at tick
        // flightTicks - 1. The last placement is the rest point itself, not the sum of steps.
        flightStep(marker, blockBody, origin, step, rest, 0, orb.flightTicks());
        for (int tick = 1; tick < orb.flightTicks(); tick++) {
            int t = tick;
            world.schedule(origin, tick, () -> flightStep(marker, blockBody, origin, step, rest, t, orb.flightTicks()));
        }
        world.schedule(rest, orb.flightTicks(), () -> {
            if (blockBody) world.placeOrbBody(marker, rest);
            else world.driveMarker(marker, Vec3.ZERO);
            orbs.arrive(caster.id(), generation, world.currentTick()).ifPresent(arrived -> {
                world.traceOrb(caster.id(), "rest", arrived.restPoint(), "");
                // THE EXPIRY, by handle (the seat's item 6, 2026-11-23): the LINGER work=1 that opened LC2R2-LC4R2 on
                // efa38636 was this task, left scheduled by OrbRemovals.remove. It could not act (removeIf matches only
                // its own generation); the orb now carries its handle, and every removal cancels it.
                long expiry = world.scheduleCancellable(rest, orb.lifeTicks(),
                        () -> orbs.removeIf(caster.id(), generation).ifPresent(gone -> {
                            cancelOrbTasks(gone);   // its backstop and its look beat; its own handle is spent
                            world.removeMarker(gone.markerId());
                            world.traceOrb(caster.id(), "removed", gone.restPoint(), "expired");
                        }));
                orbs.expiring(caster.id(), generation, expiry);
                // ITS LOOK AT REST (Ben's changes, 2026-11-23): the bob, the turn and the particles, on a beat, about
                // the rest point, which does not move. A still body (no beat) has none.
                if (blockBody && orb.block().animated()) {
                    orbBeat(caster.id(), generation, marker, orb.block(), rest, arrived.arrivedTick());
                }
            });
        });
    }

    /** The orb cast's shot, in {@code Orbs}' own terms; null for an orb with none. */
    /**
     * How far past an orb's flight and life its body's BACKSTOP fires (the seat's ruling (b), 2026-11-23): 100 ticks, five
     * seconds, CC's figure, not a ruled one. Long enough that the proper expiry (at flight + life) always runs first, and it
     * changes nothing a player sees unless every other removal was skipped.
     */
    static final int ORB_BACKSTOP_MARGIN_TICKS = 100;

    /**
     * Step {@code tick} of an orb's flight (0 at the throw): an item body is handed {@code step} as velocity; a block body
     * is placed where that step ends, {@code origin + (tick + 1) x step}, or at {@code rest} itself on the last step.
     */
    private void flightStep(UUID marker, boolean block, Vec3 origin, Vec3 step, Vec3 rest, int tick, int flightTicks) {
        if (!block) {
            world.driveMarker(marker, step);
            return;
        }
        world.placeOrbBody(marker, tick + 1 >= flightTicks ? rest : origin.add(step.scale(tick + 1)));
    }

    /** Cancel an orb's expiry and its body's backstop, each if it has one: what every proper removal does. */
    private void cancelOrbTasks(io.github.butterflysmp.rpg.core.combat.Orbs.Orb orb) {
        if (orb.expiryTask() >= 0) world.cancelScheduled(orb.expiryTask());
        if (orb.backstopTask() >= 0) world.cancelScheduled(orb.backstopTask());
        if (orb.lookTask() >= 0) world.cancelScheduled(orb.lookTask());
    }

    /**
     * ONE BEAT OF A RESTING BODY'S LOOK (Ben, 2026-11-23: "Make it float up and down and spin slightly similar to a dropped
     * item"; "Add a few particles around the lapis crystal"). Scheduled {@code beatTicks} ahead at the rest point and
     * recorded on the orb ({@code Orbs.looking}), so every removal cancels it; when it runs it sets the display's
     * transformation to {@code look.pose(t)} interpolated over the beat, presents the particles at the rest point, and
     * schedules the next. It stops by itself if the orb is gone or replaced, or its body is gone. The ONE task does both
     * the motion and the particles. The rest point, what the beam meets and where the shots start, never moves.
     */
    private void orbBeat(UUID owner, long generation, UUID body, CastSpec.OrbBlock look, Vec3 rest, long restTick) {
        io.github.butterflysmp.rpg.core.combat.Orbs orbs = world.orbs();
        long handle = world.scheduleCancellable(rest, look.beatTicks(), () -> {
            boolean live = orbs.of(owner).filter(o -> o.generation() == generation).isPresent();
            if (!live || world.markerLocation(body).isEmpty()) return;
            world.poseOrbBody(body, look.pose(world.currentTick() - restTick), look.beatTicks());
            if (look.particles() != null) world.present(rest, look.particles());
            orbBeat(owner, generation, body, look, rest, restTick);
        });
        orbs.looking(owner, generation, handle);
    }

    private static io.github.butterflysmp.rpg.core.combat.Orbs.Shot shotOf(CastSpec.Orb orb) {
        CastSpec.OrbShot s = orb.shot();
        return s == null ? null
                : new io.github.butterflysmp.rpg.core.combat.Orbs.Shot(s.radius(), s.percentByLevel(), s.element(), s.visual());
    }

    /**
     * WHICH ORB THIS BEAM MAY MEET (D3; Ben: "Shooting this crystal with the Right Click ability"): HIS OWN orb only (the
     * orb is looked up by the beam's caster), RESTING, with a shot, and only when the beam is a trigger of the weapon that
     * GRANTED the orb (the ability's id is {@code <that weapon>/<input>}: the Lapis Staff's beam is
     * {@code lapis_staff/right_click}). No weapon or enchant id is written here; the orb remembers its grant.
     */
    private Optional<io.github.butterflysmp.rpg.core.combat.Orbs.Orb> meetsOrb(AbilityDefinition ability, Caster caster) {
        return world.orbs().of(caster.id())
                .filter(io.github.butterflysmp.rpg.core.combat.Orbs.Orb::resting)
                .filter(o -> o.shot() != null && o.weaponId() != null)
                .filter(o -> ability.id().startsWith(o.weaponId() + "/"));
    }

    /**
     * THE CRYSTAL'S SHOTS (D3; Ben: "the crystal to shoot all enemies within a 8 block range for 20/30/40% of the damage
     * of the right click"; "The orb stays for the entire duration": it is not used up). Every living MOB whose feet are
     * within the shot's radius of the orb's centre (a true sphere, as the shockwave's) and to whose sight point the orb has
     * a clear line, each struck once for {@code beam's authored damage x percent / 100}: the beam's FIRST Damage effect,
     * read from the beam's own ability NOW (never copied into the enchant). SECONDARY damage (B4): its own source
     * {@code <enchant>/crystal}, never a hit (so Kinetic Tremors never counts it), no behaviour, never himself, never a
     * player. It carries every term of the BEAM that set it off, exactly as a shockwave carries its hit's (ruling 2): the
     * beam's gear score, damage enchant, class and level bonus, charge and crit.
     *
     * <p><b>EACH SHOT IS DRAWN</b> (Ben, 2026-11-23: "Draw a line with particles from the crystal to the target with the
     * same particles the right click uses"): {@code beamVisual} is the RAY that met the orb's own {@code beam}, passed in
     * at the moment it fires (never copied into the enchant). One line from the rest point to each struck mob's sight
     * point, and an {@code ORBSHOT} trace line for each; a ray that names no beam draws and traces nothing (the loader
     * warns about such a weapon).
     */
    private void orbShots(AbilityDefinition beam, String beamVisual, Caster caster,
                          io.github.butterflysmp.rpg.core.combat.Orbs.Orb orb) {
        io.github.butterflysmp.rpg.core.combat.Orbs.Shot shot = orb.shot();
        // TRUE TOOLTIPS (2026-11-26, T1): the shot's amount is BehaviourCasts.orbShotAmount, the one the tooltip prints.
        java.util.OptionalDouble shotAmount = BehaviourCasts.orbShotAmount(beam.onHit(),
                new CastSpec.OrbShot(shot.radius(), shot.percentByLevel(), shot.element(), shot.visual()), orb.level());
        if (shotAmount.isEmpty()) return;
        double amount = shotAmount.getAsDouble();
        Vec3 centre = orb.restPoint();
        List<Combatant> struck = new java.util.ArrayList<>();
        for (Combatant c : world.combatantsNear(centre, shot.radius())) {
            if (c.id().equals(caster.id())) continue;                     // never himself
            if (!MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, c.state().side(), false, c.state().passive(), world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()), MobHostility.PvpPath.CRYSTAL_SHOT)) continue;
            if (!c.state().alive()) continue;
            if (c.state().position().distanceSquared(centre) > shot.radius() * shot.radius()) continue;   // the sphere
            if (!world.lineOfSightClear(centre, c.state().sightPoint())) continue;                        // a clear line
            struck.add(c);
        }
        if (beamVisual != null) {
            for (Combatant c : struck) {
                Vec3 to = c.state().sightPoint();
                world.presentAlong(centre, to, beamVisual);
                world.traceOrbShot(caster.id(), centre, to, beamVisual);
            }
        }
        List<io.github.butterflysmp.rpg.core.ability.effect.EffectSpec> specs = new java.util.ArrayList<>();
        if (shot.visual() != null) specs.add(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Visual(shot.visual()));
        specs.add(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Damage(amount, shot.element()));
        // A plain applier, as the shockwave's: secondary damage reports to no direct-damage listener (the melee sweep's).
        new io.github.butterflysmp.rpg.core.ability.effect.EffectApplier(world)
                .applyToSet(specs, caster.asSecondary(orb.enchantId() + "/crystal"), struck, centre, Vec3.ZERO);
    }

    /**
     * THE AIRBURST'S FLIGHT (Ben, 2026-11-23: "It splits into three faster not homing projectiles after 12 blocks of
     * travel", then 14; "The Air Burst Flames projectile goes the 14 blocks and then those projectiles go an additional 14
     * blocks"; "Doesn't split if it hits something first"). The shot is the authored one, homing and all, cut to
     * {@code splitTicks}. A HIT before then lands its authored on_hit and nothing more. Running out of those ticks having
     * hit nothing is {@link ProjectileFlight.Impact#expired}: the split.
     */
    private void launchToSplit(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec,
                               io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour active,
                               io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst burst, int splitTicks) {
        ProjectileFlight.launch(world, caster, aim.origin(), aim.direction().scale(spec.speed()),
                spec.gravity(), splitTicks,
                new ProjectileFlight.Look(spec.trail(), spec.item(), spec.body()),
                seekOf(spec),
                new ProjectileFlight.Impact() {
                    @Override public void at(Combatant target, Vec3 point) {
                        detonate(ability, caster, target, point);
                    }

                    @Override public void expired(Vec3 point, Vec3 velocity) {
                        split(ability, caster, aim, spec, active, burst, point, velocity);
                    }
                });
    }

    /**
     * The split: {@code count} bursts from {@code point}, fanned about the shot's direction of travel there
     * ({@link io.github.butterflysmp.rpg.core.combat.SplitBasis#sidewaysOf} for "sideways"), each seeking for itself when
     * the enchant declares the bursts' own homing block (Ben, 2026-11-23: "I want the Airburst Flames to seek as well";
     * none, and they fly straight), each landing
     * the ability's on_hit with every Damage replaced by the level's amount in the burst's element. They are PRIMARY hits
     * (the same caster; they count for any behaviour that counts hits), and they never split again: they are launched
     * here, not through {@link #launchOne}.
     */
    private void split(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec,
                       io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour active,
                       io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst burst, Vec3 point, Vec3 velocity) {
        double amount = burst.damageAt(active.level());
        List<io.github.butterflysmp.rpg.core.ability.effect.EffectSpec> onHit =
                BehaviourCasts.replaceDamage(ability.onHit(), amount, burst.element());
        // The burst's damage is the headline now, so a status capped by the payload (scorch) is capped by THIS hit.
        Caster burstCaster = caster.withPayloadDamage(amount);
        Vec3 forward = velocity.lengthSquared() == 0 ? aim.direction() : velocity.normalize();
        Vec3 sideways = io.github.butterflysmp.rpg.core.combat.SplitBasis.sidewaysOf(forward, aim.right());
        List<Vec3> directions = SpreadPattern.directionsFor(forward, sideways,
                new CastSpec.Spread(burst.count(), burst.angleDegrees(), 0));
        int burstTicks = io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Airburst
                .ticksToTravel(burst.burstTravelBlocks(), burst.speed());
        world.traceSplit(caster.id(), caster.source(), point, directions.size());
        // The bursts' OWN homing block (the enchant's), never the shot's: each burst re-chooses the nearest visible live
        // mob every tick (ProjectileFlight.steer), so two may choose the same one. Null: straight, as before.
        ProjectileFlight.Seek seek = burst.homing() == null ? null
                : new ProjectileFlight.Seek(burst.homing().lerp(), burst.homing().activationBlocks(),
                        burst.homing().searchRadius());
        for (Vec3 direction : directions) {
            ProjectileFlight.launch(world, burstCaster, point, direction.scale(burst.speed()), spec.gravity(), burstTicks,
                    new ProjectileFlight.Look(spec.trail(), spec.item(), spec.body()), seek,
                    (target, at) -> effects.applyAll(onHit, burstCaster, target, at));
        }
    }

    /**
     * SHATTER CAPS' STONE (Ben, 2026-11-24: "it shoots 1 stone that splits into 4 cobble after traveling 5 blocks. The
     * damage of the Stone is 35/60/85"; "follow with gearscore"). ONE body along the aim at the enchant's speed, its
     * item, the weapon's trail, no homing, the weapon's gravity, flying {@code caps.splitTicks()}. Its hit is the
     * weapon's own on_hit with every damage replaced by the level's amount in the enchant's element, through the same
     * applier as every hit (so the gear score scales it, the knockback and the hit visual ride as authored, and it
     * counts as one primary hit). A BLOCK on its path ends it as it ends the weapon's chunk: {@code at(null, point)},
     * the untargeted effects (the hit visual) where it stopped, no damage, no split (READ, {@code ProjectileFlight}).
     * Running out of its ticks having hit nothing is the split ({@link #shatter}).
     */
    private void launchStone(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec,
                             io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour active,
                             io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.Shatter caps) {
        double amount = caps.damageAt(active.level());
        List<io.github.butterflysmp.rpg.core.ability.effect.EffectSpec> onHit =
                BehaviourCasts.replaceDamage(ability.onHit(), amount, caps.element());
        Caster stoneCaster = caster.withPayloadDamage(amount);
        ProjectileFlight.launch(world, stoneCaster, aim.origin(), aim.direction().scale(caps.speed()), spec.gravity(),
                caps.splitTicks(), new ProjectileFlight.Look(spec.trail(), caps.item(), null), null,
                new ProjectileFlight.Impact() {
                    @Override public void at(Combatant target, Vec3 point) {
                        effects.applyAll(onHit, stoneCaster, target, point);
                    }

                    @Override public void expired(Vec3 point, Vec3 velocity) {
                        shatter(ability, caster, aim, spec, point, velocity);
                    }
                });
    }

    /**
     * THE SHATTER: the weapon's OWN cast leaves {@code point} (Ben: "the usual 40", "their full reach", "the same
     * pattern"). Its spread is the weapon's, READ from {@code spec} now (never copied into the enchant), built about the
     * stone's direction of travel with THE PRESS'S OWN RIGHT VECTOR ({@code aim.right()}, the shooter's, which the
     * {@link Aim} carried to here), so the basis is the one the press would have used: rotation 90 still puts the
     * triangle's point up, and straight up it is as well defined as at a press. Each chunk is the weapon's shot
     * ({@link #launchOne}): its speed, item, trail, homing, on_hit and full lifetime, as the original caster.
     */
    private void shatter(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Projectile spec, Vec3 point,
                         Vec3 velocity) {
        Vec3 forward = velocity.lengthSquared() == 0 ? aim.direction() : velocity.normalize();
        List<Vec3> directions = SpreadPattern.directionsFor(forward, aim.right(), spec.spread());
        world.traceSplit(caster.id(), caster.source(), point, directions.size());
        for (Vec3 direction : directions) {
            launchOne(ability, caster, new Aim(point, direction, aim.right()), spec);
        }
    }

    /**
     * The content's homing block in the flight's own vocabulary, or null for a bolt that flies where
     * it was aimed.
     *
     * <p><b>THE SAME MAPPING {@code Look} ALREADY GETS, AND FOR THE SAME REASON.</b>
     * {@code core.combat} imports nothing from {@code core.ability}, so the flight cannot take a
     * {@code CastSpec} type and this call site is where the two vocabularies meet. Null in, null
     * out: a projectile with no homing block is byte-identical to what it was before this field
     * existed.
     */
    private static ProjectileFlight.Seek seekOf(CastSpec.Projectile spec) {
        CastSpec.Homing homing = spec.homing();
        return homing == null ? null
                : new ProjectileFlight.Seek(homing.lerp(), homing.activationBlocks(),
                        homing.searchRadius());
    }

    /**
     * Walk the aim to its first obstruction, or to its full range if there is none.
     *
     * Chunk column by chunk column, not all at once. A single trace over a 30-block range
     * reads every chunk it crosses, and a chunk belongs to exactly one region -- so one
     * trace could read several regions from a thread that owns only the first. Ending each
     * segment on a chunk plane confines it to one column, and therefore to one region. A
     * fixed segment length would not: it straddles a plane whatever length you pick.
     *
     * The first segment runs inline, on the cast frame, exactly as launch() calls step()
     * inline. So a ray that never leaves its column is still hitscan. Every segment after
     * the first costs a tick, which means A RAY IS NO LONGER HITSCAN in general, and its
     * cost varies with aim -- a diagonal crosses more planes than an axis-aligned shot.
     *
     * 2026-12-20, INSTANT BEAMS (Ben: "yes", to "Do you want beams to hit instantly at any
     * range, as described?"): THE PARAGRAPH ABOVE IS HISTORY. The column walk stays; the
     * hand-off between columns is now CombatWorld.continueAt, which runs the next segment
     * NOW when this thread owns its column and costs a tick only when it does not. On Paper
     * the main thread owns every column, so a ray of any range resolves, and its whole beam
     * is drawn, in the tick it is fired. The per-tick cost survives only as the Folia path.
     *
     * CORRECTED 2026-12-20 (Update 6 tidy, T7; the seat's review of #642): "its whole beam is
     * drawn, in the tick it is fired" is ONE TICK GENEROUS. The damage and the RAY line are in
     * the tick of the cast. The beam's particles go through presentAlong, which hops through
     * the scheduler's onRegion, so the whole beam is drawn together ONE TICK AFTER the damage,
     * as segment 0 always was. A gate row reads the draw at T + 1.
     */
    /**
     * How far from the ray's ORIGIN the beam starts being drawn. The first blocks are skipped.
     *
     * <p><b>ADOPTED 2026-09-10</b>, on the gate. It began PROVISIONAL -- {@code cfde822}'s number
     * for {@code cfde822}'s geometry -- with {@code GATE-beam-gap.md} named as the authority that
     * would rule it. The gate ran, the operator ruled: <i>"it's much better."</i> An adopted value
     * changed is a DECISION; a provisional one changed is HOUSEKEEPING, which is why the label
     * moves rather than being left to disclaim something already settled.
     *
     * <p><b>AND THE EVIDENCE CLASS IS NAMED, BECAUSE "1.0, ADOPTED" WITH NO SOURCE IS A MAGIC
     * NUMBER.</b> This was adopted on <b>the operator's ruling from a boot ANSWERED BY BLANKET</b>
     * -- two sentences covering the whole gate -- <b>not on a per-setting measurement.</b> G5a's
     * design asked for BETTER/SAME/WORSE on {@code All} and {@code Decreased} separately, and those
     * figures were never taken. So: the direction is ruled and solid; the MAGNITUDE has never been
     * measured against an alternative. Nobody has compared 1.0 to 0.5 or 1.5. A future retune has a
     * ruling to argue with, not a number.
     *
     * <p><b>WHY IT EXISTS.</b> {@code GATE-cursed-emerald.md} CE4 measured that the Cursed Emerald's
     * beam is hard to see through at BOTH 3 and 30 blocks. Ten times the particle count changing
     * nothing is evidence against density and for a fixed NEAR-FIELD cause: the beam starts at the
     * eye and runs down the view axis, so the nearest few metres dominate screen coverage and are
     * identical at every range. This fixes that cause for EVERY ray weapon rather than one weapon's
     * multiplier -- the Lapis Staff draws from the eye too, which is why the fix could not live in a
     * content file.
     *
     * <p><b>THERE IS A CEILING ON THIS NUMBER AND NOTHING ENFORCES IT, SO IT IS WRITTEN HERE.</b>
     * A beam shorter than the gap draws NOTHING AT ALL. The tightest gate stagings are CE4's near
     * shot at <b>3 blocks</b> and {@code GATE-lapis-staff.md} L0's at <b>~3</b>; L6's is 5. At a gap
     * of 3 those rows fire at a wall, see no beam whatsoever, and report "not blinding" -- <b>true,
     * and measuring nothing.</b> The row would pass by drawing zero particles, which is a pass
     * indistinguishable from never having run, in the rows whose whole job is verifying this
     * constant. At 1.0 CE4's near staging still has two blocks of beam. <b>Keep it well under 3.</b>
     */
    private static final double BEAM_ORIGIN_GAP = 1.0;

    private void launchRay(AbilityDefinition ability, Caster caster, Aim aim, CastSpec.Ray ray) {
        String beam = ray.beam();
        List<Vec3> endpoints = ChunkTraversal.segmentEndpoints(aim.origin(), aim.direction(), ray.range());
        // THE RAY'S OWN START, frozen as values for its RAY trace line (INSTANT BEAMS, 2026-12-20): where and on which
        // tick it was fired, so the line can say how far it reached and how many ticks the walk took.
        RayShot shot = new RayShot(aim.origin(), world.currentTick());
        if (ray.sweeps()) {
            // The Knell Beam's ray (pierce or tolerance, 2026-11-21): its own walk, below. Every other ray goes on to
            // stepRay, unchanged: the first body or block ends it, on castRay.
            stepSweep(ability, caster, ray, aim.origin(), aim.pointAt(BEAM_ORIGIN_GAP), endpoints, 0, Set.of(), shot);
            return;
        }
        // THE GAP BOUNDARY IS COMPUTED ONCE, HERE, AND THREADED UNCHANGED. This is the whole of the
        // origin-relative property: `aim` dies at the end of this method -- neither origin nor
        // direction is available to stepRay -- so a gap derived per segment would be derived from a
        // chunk plane instead of from the muzzle. Two implementations that do exactly that, and why
        // they are wrong, are recorded at stepRay's call to presentAlong.
        stepRay(ability, caster, beam, aim.origin(), aim.pointAt(BEAM_ORIGIN_GAP), endpoints, 0, shot);
    }

    /**
     * Where a ray was fired from and on which tick (INSTANT BEAMS, 2026-12-20). Values only, threaded through the walk
     * unchanged like {@code beamStart}, for {@link #rayLine}. A {@code record} is a small class whose fields are fixed
     * when it is made.
     */
    private record RayShot(Vec3 origin, long firedTick) {}

    /**
     * A point INSIDE the column the NEXT segment lies in: that segment's midpoint (INSTANT BEAMS, 2026-12-20, the
     * brief's I3). Not {@code to}: {@code to} lies ON a chunk plane, and a plane coordinate belongs to the column on its
     * POSITIVE side ({@code columnOf}). Travelling {@code +x} that is the next column; travelling {@code -x} it is the
     * column just walked, so asking about {@code to} would ask the wrong region.
     *
     * <pre>
     *   +x, to = 16.0, next = 32.0: columnOf(16.0) = 1, midpoint 24.0 -> 1   the same
     *   -x, to = 32.0, next = 16.0: columnOf(32.0) = 2, midpoint 24.0 -> 1   to would ask column 2
     * </pre>
     */
    private static Vec3 insideNextColumn(Vec3 to, Vec3 next) {
        return to.add(next.subtract(to).scale(0.5));
    }

    /**
     * THE RAY TRACE LINE (INSTANT BEAMS, 2026-12-20, the brief's I8): one line per ray when its walk ends, under
     * {@code /rpg mobtrace} (through {@link CombatWorld#traceNamed}), beside PLAYERHIT. {@code fired} is the tick the ray
     * was fired on and {@code tick} the tick its walk ended on; {@code length} is the blocks from its origin to where it
     * ended (the body, the block, the orb, or its range); {@code planes} is the chunk planes the walk crossed, so
     * {@code columns = planes + 1}. On Paper {@code tick} equals {@code fired} at any range: a gate reads that.
     */
    public static String rayLine(String player, String source, long fired, long tick, double length, int planes) {
        return "RAY player=" + player + " source=" + source + " fired=" + fired + " tick=" + tick
                + " waited=" + (tick - fired) + " length=" + num(length) + " planes=" + planes
                + " columns=" + (planes + 1);
    }

    private void traceRay(AbilityDefinition ability, Caster caster, RayShot shot, Vec3 end, int index) {
        double length = end.subtract(shot.origin()).length();
        world.traceNamed(caster.id(), (name, tick) ->
                rayLine(name, ability.id(), shot.firedTick(), tick, length, index));
    }

    /**
     * One chunk column of a ray. Mirrors step(): trace, act, or hand the next segment to
     * the region that owns it. The caster is a UUID, never a handle -- a ray now outlives
     * the frame that fired it, so the rule that governs projectiles governs this too.
     *
     * The walk stops at the first body. Nothing here needs to remember who has already been
     * struck; if rays are ever made to PIERCE, that changes, and a set of already-hit ids
     * would have to be threaded through these calls.
     */
    private void stepRay(AbilityDefinition ability, Caster caster, String beam, Vec3 from,
                         Vec3 beamStart, List<Vec3> endpoints, int index, RayShot shot) {
        Vec3 to = endpoints.get(index);

        Optional<RayHit> hit = world.castRay(from, to, caster.id(), MobHostility.ENGINE_ATTACKER);
        // LAPIS CRYSTAL'S SEAM (D3, 2026-11-23): his own staff's beam that passes his resting orb BEFORE it reaches what it
        // struck stops AT the orb, and the orb fires (orbShots) instead of the beam detonating. See meetsOrb.
        Optional<io.github.butterflysmp.rpg.core.combat.Orbs.Orb> orb = meetsOrb(ability, caster);
        Optional<Vec3> atOrb = orb.flatMap(o -> io.github.butterflysmp.rpg.core.combat.OrbIntercept.along(from,
                hit.map(RayHit::point).orElse(to), o.restPoint(), o.radius()));

        // THE BEAM IS DRAWN AS THE RAY WALKS -- one segment per tick, not hitscan and not deferred
        // to the impact point. The operator's reasoning, recorded here because someone will
        // eventually read the delay as a bug and try to "fix" it:
        //
        //   "Particles only render about 30 blocks out, so particles visible to the caster will be
        //    drawn within about a tick -- imperceptible to the caster. For a non-caster observing
        //    the beam under optimal conditions the beam would take about 5 ticks to render, next to
        //    unobservable. The slight delay doesn't matter, especially in combat."
        //
        // MEASURED 2026-09-10 (GATE-volley.md, V3): THE ESTIMATE ABOVE IS RIGHT, AND THE NUMBER IS
        // 32 BLOCKS. It is a CLIENT cap, not a setting anything here tunes, so it does not move with
        // server config. The reasoning stands unchanged -- but note what it now implies, which the
        // estimate was never precise enough to say: A RAY WHOSE RANGE EXCEEDS 32 DRAWS ONLY ITS
        // NEAR HALF. It still hits at full range; the beam simply stops. That is invisible from this
        // file and belongs to whoever authors a `range:` -- see GATE-volley.md V3 for the
        // consequence, which is content's, not this method's.
        //
        // MAKING THE RAY HITSCAN TO REMOVE THAT DELAY WOULD REINTRODUCE THE FOLIA REGION PROBLEM
        // THE CHUNK-COLUMN WALK EXISTS TO PREVENT -- see launchRay above and CombatWorld.castRay.
        // The walk is not in the way of the beam; it is what makes a one-hop beam segment legal at
        // all, because a segment bounded by chunk planes lies inside one region by construction.
        //
        // 2026-12-20, INSTANT BEAMS: THE TWO PARAGRAPHS ABOVE ARE KEPT AS THE RECORD AND ARE NO
        // LONGER THE RULING. Players reported that beams felt wrong; Ben: "I believe this is because
        // the old server beam weapons hit instantly no matter how far where as this server has a
        // slight delay when crossing chunk borders", and "yes" to beams hitting instantly at any
        // range. The delay is removed WITHOUT making the ray one trace, which is why the warning
        // above still holds and is not broken: every segment is still bounded by chunk planes and
        // traced on its own, and only the hand-off at the bottom of this method changed, from
        // schedule(to, 1, ...) to continueAt. continueAt runs the next segment inline ONLY when this
        // thread owns the column that segment lies in, and otherwise hops a tick as before. On Paper
        // the main thread owns every column, so the whole ray resolves and is drawn in one tick; on
        // Folia a segment in a column this thread does not own still waits for its region.
        //
        // CORRECTED 2026-12-20 (Update 6 tidy, T7; the seat's review of #642): "resolves and is
        // drawn in one tick" reads as the SAME tick, and it is not. The ray resolves (damage, the
        // RAY line) in the tick it is fired; every segment's presentAlong hops through onRegion, so
        // the whole beam is drawn together ONE TICK AFTER the damage, as segment 0 always was.
        //
        // DRAW TO WHERE THE RAY ACTUALLY REACHED, NOT TO THE SEGMENT'S FAR END. castRay traces
        // [from, to] and a hit lands at hit.point() SOMEWHERE INSIDE that, so a beam drawn from-to
        // would carry on THROUGH the wall or the body that just stopped it. Drawn BEFORE the
        // detonation so the line reads as arriving at the burst rather than trailing out of it.
        // THE FIRST BEAM_ORIGIN_GAP BLOCKS ARE NOT DRAWN, AND THE GAP IS MEASURED FROM THE RAY'S
        // ORIGIN RATHER THAN FROM THIS SEGMENT'S START. `beamStart` was computed once in launchRay
        // and has been threaded here unchanged, which is the entire mechanism.
        //
        // TWO IMPLEMENTATIONS THAT LOOK EQUIVALENT AND ARE NOT. Both were considered and refused:
        //
        //   * Applying the gap inside presentAlong or BeamSamples.along. Those see only a segment's
        //     own `from`/`to`, so the skip is re-applied per segment: a 30-block beam crossing two
        //     chunk planes draws THREE holes instead of one.
        //   * Applying it only when index == 0. The gap then silently becomes
        //     min(GAP, distance to the first chunk plane). A caster at x = 32.4 facing -x has a
        //     0.4-BLOCK first segment -- on an ordinary full-range shot, not a point-blank one -- so
        //     a 1.0 gap would collapse to 0.4 by standing position.
        //
        // Both fail BY WHERE THE CASTER HAPPENS TO STAND, and a boot gate is one observation from
        // one spot -- a control that succeeds for the wrong reason. Comparing against a fixed world
        // point cannot fail that way: no segment boundary enters the comparison.
        Vec3 beamEnd = atOrb.orElse(hit.map(RayHit::point).orElse(to));
        Vec3 alongSegment = to.subtract(from);
        boolean gapEndsAhead = beamStart.subtract(from).dot(alongSegment) > 0;
        Vec3 drawFrom = gapEndsAhead ? beamStart : from;

        // A SEGMENT LYING ENTIRELY INSIDE THE GAP STILL CALLS presentAlong, WITH A ZERO-LENGTH SPAN.
        // BeamSamples.along returns List.of() for it, so nothing is drawn either way -- the call is
        // load-bearing for a TEST and for nothing else in production, which is exactly the shape of
        // a line a later cleanup deletes as dead. Removing it removes the WITNESS, not the
        // behaviour: FakeWorld records every call, so `presentedAlong.size()` positively witnesses
        // that the ray fired AND reached this line, and a span length of 0 only means something once
        // that is established. The alternative -- skipping the call -- asserts an ABSENCE, which
        // passes just as well when the cast never resolved, when the fixture authored no beam id, or
        // when a cost check tripped. A fixture wiring nothing passes it.
        //
        // aRayWithNoBeamDrawsNothing (CastExecutorTest) is this repo's own precedent, written before
        // this slice: it pairs its empty presentedAlong with a positive assertion on `presented` "so
        // this is not a test of a dead cast". A witness in the SAME list as the assertion cannot be
        // deleted separately from it.
        //
        // THE COLLAPSE POINT IS THIS SEGMENT'S OWN `from`, NOT `beamEnd`, AND THAT IS A REGION RULE
        // RATHER THAN A TASTE. PaperCombatWorld.presentAlong hops on ctx.scheduler().onRegion(from)
        // -- its javadoc's "the end the caller is already standing on".
        //
        // THE UNIVERSAL PROPERTY, stated as the guarantee rather than as an example: `from` is
        // ALWAYS in this segment's own column and is where the caller already stands. `beamEnd` is
        // guaranteed NEITHER -- for a non-final segment it is `to`, which lies exactly ON a chunk
        // plane, and a boundary coordinate belongs to the column on its POSITIVE side
        // (columnOf = floor(x / 16)). So collapsing to beamEnd schedules into a DIFFERENT region to
        // draw nothing, and falsifies that javadoc -- but ONLY when the ray travels +x or +z:
        //
        //   +x from 15.6 -> segment [15.6, 16.0], columnOf(16.0) = 1, segment column 0   HAZARD
        //   -x from 32.4 -> segment [32.4, 32.0], columnOf(32.0) = 2, segment column 2   none
        //
        // THE ASYMMETRY IS STATED BECAUSE THE FIRST DRAFT OF THIS COMMENT DID NOT. It cited the +x
        // instance under a universal that does not hold for -x/-z, and the test staged the rule on a
        // -x fixture where it could not bite. That is the same blind spot the paragraph above warns
        // about -- an implementation that fails BY AIM DIRECTION -- reappearing one layer up, inside
        // the warning about it. theSuppressedSegmentCollapsesToAPointInItsOwnCHUNKCOLUMN now stages
        // the +x case and carries a control proving its far end really is in the next column.
        //
        // COST, AND IT IS UNMEASURED: presentAlong schedules its region hop BEFORE BeamSamples
        // returns empty, so every suppressed segment costs one no-op hop. For a six-shot volley
        // fired point-blank that is six per cast. Nobody has timed it.
        boolean anythingToDraw = beamEnd.subtract(drawFrom).dot(alongSegment) > 0;
        if (beam != null) {
            if (anythingToDraw) world.presentAlong(drawFrom, beamEnd, beam);
            else world.presentAlong(from, from, beam);
        }

        if (atOrb.isPresent()) {
            traceRay(ability, caster, shot, atOrb.get(), index);
            orbShots(ability, beam, caster, orb.get());
            return;
        }
        if (hit.isPresent()) {
            traceRay(ability, caster, shot, hit.get().point(), index);
            // THE ONE TABLE: a summon never reaches here (Q3: castRay passes through it). What this reads is PvpPath.RAY,
            // PLAYER -> PLAYER: if Ben ever rules the ray spared, the ray still ends on him and lands untargeted.
            Combatant body = hit.get().combatant();
            boolean admitted = body == null
                    || MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, body.state().side(), false, body.state().passive(), world.allegiance().allied(caster.id(), body.id()), world.friendship().friends(caster.id(), body.id()), MobHostility.PvpPath.RAY);
            detonate(ability, caster, admitted ? body : null, hit.get().point());
            return;
        }

        boolean lastSegment = index == endpoints.size() - 1;
        if (lastSegment) {
            // A clean miss still goes off at the end of the aim, as it always has.
            traceRay(ability, caster, shot, to, index);
            detonate(ability, caster, null, to);
            return;
        }

        // beamStart rides across the region hop unchanged. It is a frozen Vec3, never a handle, so
        // it obeys the same rule as everything else threaded through this walk.
        // 2026-12-20, INSTANT BEAMS: continueAt, not schedule(to, 1, ...). It runs the next segment NOW when this thread
        // owns the column it lies in (on Paper, always), and otherwise exactly as schedule(.., 1, ..) did. It is asked
        // about a point INSIDE that column (insideNextColumn), never about `to`, which lies on the plane.
        world.continueAt(insideNextColumn(to, endpoints.get(index + 1)),
                () -> stepRay(ability, caster, beam, to, beamStart, endpoints, index + 1, shot));
    }

    /**
     * One chunk column of a PIERCING or TOLERANT ray (the seat's brief of 2026-11-21, the Knell Beam, rulings 1 and 2).
     * Mirrors {@link #stepRay}: trace, act, or hand the next segment to the region that owns it (since 2026-12-20,
     * INSTANT BEAMS, through {@code continueAt}: inline when this thread owns the next column, so on Paper the whole
     * sweep resolves in the tick it is fired).
     *
     * <ul>
     *   <li>The segment is clipped at the first block; nothing beyond it is struck.</li>
     *   <li>Who the clipped line strikes is {@link RaySweep#struck}: the Knell mob's {@code BeamLine.meets} on each
     *       body's box grown by the tolerance, nearest first. A body struck only in its MARGIN (not on its box) is
     *       refused unless the line can see it ({@code lineOfSightClear} from the struck point to the body's sight
     *       point), so a tolerance never reaches round a wall.</li>
     *   <li>{@code struck} is the set of ids already struck, carried across chunk-column hops as VALUES (ruling 7):
     *       a body met by two segments takes the {@code on_hit} once.</li>
     *   <li>Without {@code pierce} the first body struck ends the walk, as a plain ray's does. With it, the walk goes
     *       on to the range or the first block.</li>
     *   <li>The walk detonates at its END (the block or the range) only if it struck nobody, as a plain ray detonates
     *       once: a miss still lands, and a hit is not followed by a second, empty landing.</li>
     * </ul>
     */
    private void stepSweep(AbilityDefinition ability, Caster caster, CastSpec.Ray ray, Vec3 from, Vec3 beamStart,
                           List<Vec3> endpoints, int index, Set<UUID> struck, RayShot shot) {
        Vec3 to = endpoints.get(index);
        RaySweep sweep = world.sweepRay(from, to, caster.id(), ray.tolerance());
        Vec3 segmentEnd = sweep.blockAt().orElse(to);

        Set<UUID> struckNow = new HashSet<>(struck);
        Vec3 drawTo = segmentEnd;
        boolean stopped = sweep.blockAt().isPresent();
        double length = segmentEnd.subtract(from).length();
        if (length > 0) {
            BeamLine line = new BeamLine(from, segmentEnd.subtract(from).normalize(), length);
            for (RaySweep.Struck s : RaySweep.struck(line, ray.tolerance(), sweep.bodies())) {
                UUID id = s.combatant().id();
                if (struckNow.contains(id)) continue;
                if (!MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, s.combatant().state().side(), false, s.combatant().state().passive(), world.allegiance().allied(caster.id(), s.combatant().id()), world.friendship().friends(caster.id(), s.combatant().id()),
                        MobHostility.PvpPath.RAY)) continue;
                if (!s.exact() && !world.lineOfSightClear(s.point(), s.combatant().state().sightPoint())) continue;
                struckNow.add(id);
                detonate(ability, caster, s.combatant(), s.point());
                if (!ray.pierce()) {
                    drawTo = s.point();
                    stopped = true;
                    break;
                }
            }
        }

        Vec3 alongSegment = to.subtract(from);
        boolean gapEndsAhead = beamStart.subtract(from).dot(alongSegment) > 0;
        Vec3 drawFrom = gapEndsAhead ? beamStart : from;
        if (ray.beam() != null) {
            if (drawTo.subtract(drawFrom).dot(alongSegment) > 0) world.presentAlong(drawFrom, drawTo, ray.beam());
            else world.presentAlong(from, from, ray.beam());
        }

        boolean lastSegment = index == endpoints.size() - 1;
        if (stopped || lastSegment) {
            traceRay(ability, caster, shot, drawTo, index);
            if (struckNow.isEmpty()) detonate(ability, caster, null, segmentEnd);
            return;
        }
        Set<UUID> carried = Set.copyOf(struckNow);
        // 2026-12-20, INSTANT BEAMS: continueAt, as stepRay's hand-off (see there). `carried` is a value either way, so a
        // body met by two segments in the same tick still takes the on_hit once.
        world.continueAt(insideNextColumn(to, endpoints.get(index + 1)),
                () -> stepSweep(ability, caster, ray, to, beamStart, endpoints, index + 1, carried, shot));
    }

    /**
     * The nearest living thing inside the swing. arcDegrees is the full width of
     * the cone, so a 90-degree swing reaches 45 degrees either side of the aim.
     *
     * A candidate the caster cannot SEE is skipped: in range and in arc is not enough,
     * or a swing at a wall damages whoever stands behind it. The check is block-only
     * (see CombatWorld.lineOfSightClear), so a mob behind another mob is still fair game.
     *
     * Note the ordering. The line-of-sight skip MUST happen before nearestDistanceSquared
     * is assigned, never between the assignment and the target being taken -- a blocked
     * candidate that lowers the bound on its way out would push a CLEAR candidate behind
     * it out of contention and the swing would whiff entirely. Gating the bound behind the
     * verdict is also the cheaper of the two correct orders: the trace, the only expensive
     * call here, then runs once per improvement rather than once per candidate in the arc.
     *
     * This gates the DIRECT target only. A Burst or area payload detonating at the impact
     * still splashes through walls -- EffectApplier.applyToNearby is a plain radius query --
     * as does a Dash sweep. Deliberately out of scope here; do not read this as covering them.
     */
    private Combatant meleeTarget(CombatantSnapshot caster, Aim aim, CastSpec.Melee melee) {
        UUID casterId = caster.id();

        Combatant nearest = null;
        double nearestDistanceSquared = Double.POSITIVE_INFINITY;

        for (Combatant candidate : world.combatantsNear(aim.origin(), melee.reach())) {
            if (candidate.id().equals(casterId)) continue;
            if (!MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, candidate.state().side(), false, candidate.state().passive(), world.allegiance().allied(caster.id(), candidate.id()), world.friendship().friends(caster.id(), candidate.id()), MobHostility.PvpPath.SWING)) continue;

            // The angle test is Aim.withinArc, shared with the cone cast (2026-11-22): the swing tests the FEET.
            if (!aim.withinArc(candidate.state().position(), melee.arcDegrees())) continue;

            Vec3 toCandidate = candidate.state().position().subtract(aim.origin());
            double distanceSquared = toCandidate.lengthSquared();
            if (distanceSquared >= nearestDistanceSquared) continue;
            if (!world.lineOfSightClear(aim.origin(), candidate.state().sightPoint())) continue;

            nearestDistanceSquared = distanceSquared;
            nearest = candidate;
        }
        return nearest;
    }

    // sightPoint MOVED to CombatantSnapshot.sightPoint(), where ProjectileFlight's homing sight
    // gate can reach it too -- core.combat cannot see into core.ability. One definition, because a
    // second opinion about WHERE ON A TARGET you sight to is a disagreement between the sweep and
    // the bolt about whether the same mob is visible.


    /**
     * Start a volley: fire shot 1 after the wind-up, or inline if there is none.
     *
     * <p>{@code windupTicks == 0} runs the first shot on the cast frame rather than a tick later,
     * exactly as {@link #launchRay} runs its first chunk-column segment inline and for the same
     * reason -- the scheduler cannot defer by less than a tick, so deferring a zero wind-up would
     * quietly make it 1 and a "no wind-up" volley would be indistinguishable from a 1-tick one.
     */
    private void beginVolley(AbilityDefinition ability, UUID casterId, CastSpec.Volley spec, boolean weaponHit,
                             Aim castAim, long pressTick) {
        // LOCKED AIM (2026-11-21, the Knell Beam, ruling 3): the line captured HERE, at the cast, as values -- an origin
        // and a direction, never a handle (ruling 7). Null for a volley that re-aims every shot, as every volley did.
        Aim locked = spec.lockedAim() ? castAim : null;
        // The press's tick, carried as a value for the FOCUSED trace only (Focused Beam, 2026-11-24): nothing decides on it.
        // STAMPED AT THE PRESS, before WeaponFire's hop, and handed in (section 19): read here it was the CAST's tick,
        // one after the press on the server, which is why every FOCUSED line read tick - pressed = 19.
        if (spec.warning() != null) warn(spec, locked, casterId);
        if (spec.windupTicks() == 0) {
            volley(ability, casterId, spec, 0, weaponHit, locked, pressTick);
            return;
        }
        world.scheduleOn(casterId, spec.windupTicks(),
                () -> volley(ability, casterId, spec, 0, weaponHit, locked, pressTick));
    }

    /**
     * THE WARNING LINE (2026-11-21, the Knell Beam, ruling 4): the warning beam visual drawn along the LOCKED line, on
     * each windup tick in {@code flash_at} (0 now, on the cast frame). The volley's constructor guarantees a locked aim
     * and a ray to take the length from.
     *
     * <p><b>NOT CLIPPED AT BLOCKS, AS THE KNELL MOB'S IS NOT</b> (READ: {@code MobBeamer} draws its warning on the
     * locked full line and clips only the fired beam). Drawn per chunk-column segment, each {@code presentAlong} hopping
     * to its own region, as a ray's beam is drawn. A flash is skipped if the caster is gone by its tick.
     */
    private void warn(CastSpec.Volley spec, Aim locked, UUID casterId) {
        CastSpec.Ray ray = (CastSpec.Ray) spec.of();
        List<Vec3> endpoints = ChunkTraversal.segmentEndpoints(locked.origin(), locked.direction(), ray.range());
        Runnable draw = () -> {
            Vec3 from = locked.pointAt(BEAM_ORIGIN_GAP);
            for (Vec3 to : endpoints) {
                if (to.subtract(locked.origin()).length() <= BEAM_ORIGIN_GAP) continue;
                world.presentAlong(from, to, spec.warning().beam());
                from = to;
            }
        };
        for (int tick : spec.warning().flashAt()) {
            if (tick == 0) draw.run();
            else world.scheduleOn(casterId, tick, draw);
        }
    }

    /**
     * One shot of a volley, and then the clock for the next.
     *
     * <p><b>THE RE-READ IS THE MECHANISM, NOT AN OPTIMISATION.</b> Every other cast shape freezes
     * its caster once, at commit, because everything it does afterwards resolves somewhere the
     * caster's own stats cannot legally be read. A volley is the exception: it is scheduled ON the
     * caster, so each shot runs on the caster's own thread and a fresh read is both legal and the
     * point. Six shots off ONE projection would share one crit roll, one price and one line of
     * sight -- six copies of a single decision rather than a burst the player steers.
     *
     * <p>So each shot gets a fresh aim (where they are looking NOW) and a fresh
     * {@link io.github.butterflysmp.rpg.core.combat.Caster} (a new crit roll, and whatever weapon
     * they are holding at that tick). <b>A volley's stats are deliberately NOT atomic:</b> a player
     * who swaps weapons after shot 3 has shots 4 onward priced off the new one. That is a
     * consequence of the ruling, not an oversight.
     *
     * <p><b>BOTH READS ANSWER THE SAME CONDITION AND ANSWER IT THE SAME WAY.</b> An unreadable aim
     * means an unreadable caster, so it STOPS the volley -- it does NOT fall back to the cast
     * frame's aim. A fallback there would silently disable the re-aim this whole shape exists for:
     * the burst would fire down a line the player abandoned ten ticks ago, with no signal, and
     * present as "sometimes it doesn't follow" -- unreproducible, and read as lag.
     *
     * <p><b>TRIGGER -- why {@code execute}'s cast-frame projection is inert for a volley, which is
     * a LOADER guarantee rather than anything visible here.</b> That projection carries a crit roll
     * and is consumed only by {@code on_cast}. The cast-frame projection's crit roll is inert
     * BECAUSE {@code AbilitySchema.parseCastVisuals} refuses non-visual effects in {@code on_cast},
     * and visuals read no stats. If that ever admits a {@code Damage} effect, this roll becomes live
     * and crits independently of every shot. Recorded because a reader who checks only this class
     * sees a value rolled and discarded, and would delete it correctly on the evidence in front of
     * them.
     */
    private void volley(AbilityDefinition ability, UUID casterId, CastSpec.Volley spec, int shotIndex,
                        boolean weaponHit, Aim locked, long pressTick) {
        Combatant self = world.combatant(casterId).orElse(null);
        if (self == null || !self.state().alive()) return;   // gone, or dead: the volley stops
        // A LOCKED volley fires down the line captured at the cast, wherever the caster now stands or looks. An
        // unlocked one re-reads the live aim, and an unreadable aim stops it, as before.
        Aim live = locked != null ? locked : world.aimOf(casterId).orElse(null);
        if (live == null) return;                            // same condition, same answer

        // *** THIS IS WHERE A VOLLEY RE-PRICES, AND IT IS THIS LOOP THAT DOES IT -- NOT A LIVE FIELD.
        // *** Each shot rebuilds the WHOLE Caster from a fresh snapshot, an aim read this tick and a
        // gear score read this tick, so a player who swaps weapons mid-burst has the remaining shots
        // priced off whatever is now in hand. Every component of the Caster is still FROZEN once
        // built; what moves is that there is a new Caster per shot.
        //
        // INHERITED, NOT INTRODUCED. cursed_emerald.yml already documents exactly this for
        // enchantDamagePercent, classDamageBonus, chargeScale and critMultiplier -- "a player who
        // swaps weapons mid-burst has shots 4-6 priced off whatever is in hand at that tick". The
        // gear score joins a chain that already behaves this way. It is a volley-wrapper question and
        // it is UNRULED; do not "fix" it here.
        Caster source = Caster.of(self.state())
                .withPayloadDamage(DamagePayload.headlineDamage(ability.onHit(), self.state().attackDamage()))
                .withTriggerScore(world.triggerScoreOf(casterId))
                .withOwnScore(ownScoreFor(ability, casterId))   // Update 6: read where the trigger score is, when used
                .withSource(ability.id());
        // The flag is NOT re-read per shot -- there is nothing to re-read it from. It is how the volley
        // was PRESSED (a weapon trigger or a stone), carried down from commit's Caster by dispatch.
        // B2: a weapon-pressed volley reads the held weapon's behaviours per shot, exactly as it re-reads the gear score per
        // shot above (the inherited, UNRULED volley re-pricing; flagged in PLAN-enchant-columns.md, not decided here).
        if (weaponHit) source = source.withWeaponHit().withBehaviours(world.behavioursOf(casterId));

        // THE CAST TUNES OF THIS SHOT (G4, 2026-11-24): `ability` is the weapon's own, re-tuned here off the behaviours
        // this shot just read (ruling 1), so a weapon swapped in or out mid-volley moves this shot's damage and range and
        // the count the volley runs to. The wind-up was the press's (beginVolley).
        AbilityDefinition shot = CastTunes.tune(ability, source.behaviours());
        if (shot != ability) {
            source = source.withPayloadDamage(DamagePayload.headlineDamage(shot.onHit(), self.state().attackDamage()));
        }
        CastSpec.Volley shotSpec = shot.cast() instanceof CastSpec.Volley v ? v : spec;
        // VOLLEYSHOT (the Early Toll row, 2026-11-24): this shot's tick beside the press's, under mobtrace.
        world.traceVolleyShot(casterId, ability.id(), shotIndex, pressTick);

        // FOCUSED BEAM (2026-11-24): at the FIRST shot, which is the wind-up's end, a focused beam active on the weapon
        // that pressed this volley (its ability id is <weapon>/...; the swap case is EnchantBehaviour.FocusedBeam's
        // javadoc) fires ONE ray in place of every shot, and no further shot is scheduled. The behaviours, the aim and
        // the Caster are the ones this shot just read, so the beam is aimed and priced exactly as the first bolt would be.
        if (shotIndex == 0 && shotSpec.of() instanceof CastSpec.Ray ray) {
            // TRUE TOOLTIPS (2026-11-26, T1): BehaviourCasts.focusedBeam decides, for the press and for the tooltip alike.
            Optional<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> focused =
                    BehaviourCasts.focusedBeam(ability.id(), ray, source.behaviours());
            if (focused.isPresent()) {
                focusedBeam(shot, source, live, ray, focused.get(),
                        (io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.FocusedBeam) focused.get().behaviour(),
                        pressTick);
                return;
            }
        }

        fireInner(shot, source, live, shotSpec.of());

        if (shotIndex + 1 >= shotSpec.shots()) return;
        world.scheduleOn(casterId, shotSpec.intervalTicks(),
                () -> volley(ability, casterId, spec, shotIndex + 1, weaponHit, locked, pressTick));
    }

    /**
     * FOCUSED BEAM'S ONE RAY (Ben, 2026-11-24: "Fires one stronger beam after the wind up." / "108/162/216" / "No piece" /
     * "increase the range to 48 blocks" / "Yes", where he looks when the wind-up ends). The volley's OWN inner ray, read
     * here from the weapon's spec and never copied: its beam visual and tolerance as authored, its range replaced by the
     * enchant's, and pierce OFF (Ben: no pierce; it stops at the first body, as every bolt does). Its hit is the weapon's
     * own on_hit with every damage replaced by the level's amount in the enchant's element, landed by {@link #launchRay}
     * on a derived ability that keeps the weapon's id (so the PLAYERHIT source is the weapon's), through the same applier
     * as every hit: the gear score scales it, the hit visual rides as authored, and it is one primary hit.
     */
    private void focusedBeam(AbilityDefinition ability, Caster source, Aim aim, CastSpec.Ray ray,
                             io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour active,
                             io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.FocusedBeam beam, long pressTick) {
        double amount = beam.damageAt(active.level());
        AbilityDefinition focused = focusedBeamAbility(ability, amount, beam.element());
        world.traceFocusedBeam(source.id(), ability.id(), aim.origin(), beam.range(), pressTick);
        launchRay(focused, source.withPayloadDamage(amount), aim,
                new CastSpec.Ray(beam.range(), ray.beam(), false, ray.tolerance()));
    }

    /**
     * The Focused Beam's derived ability: the weapon's own, with every damage replaced by {@code amount} in {@code element}.
     * It keeps the weapon's {@code wears} (the seat's H2b, 2026-12-19), as every rebuild of a weapon cast does;
     * {@code CastExecutorRebuildsWearsTest} executes it.
     */
    static AbilityDefinition focusedBeamAbility(AbilityDefinition ability, double amount, String element) {
        List<io.github.butterflysmp.rpg.core.ability.effect.EffectSpec> onHit =
                BehaviourCasts.replaceDamage(ability.onHit(), amount, element);
        return new AbilityDefinition(ability.id(), ability.displayName(), ability.element(),
                ability.cooldownTicks(), ability.cost(), ability.cast(), onHit, ability.description(), ability.onCast(),
                ability.wears());
    }

    /**
     * Dispatch one shot's inner cast. The RUNTIME half of the whitelist {@code AbilitySchema}
     * enforces at load.
     *
     * <p>It is an EXHAUSTIVE pattern switch and not an {@code if} chain so that a seventh
     * {@code CastSpec} kind cannot become repeatable by default: it will not compile until someone
     * states an answer here. A gate says what it CAN be, never what it cannot.
     *
     * <p>The refusals are not tidiness. {@code dash} in particular is load-bearing:
     * {@code paper.weapon.DashAim} resolves a dash's direction BEFORE the region hop and matches on
     * the OUTER cast only, so a volley of dashes would reach here having silently lost its direction
     * resolution. {@code self} and {@code melee} land at a point the caster already occupies, so
     * repeating them is a sound with no mechanism behind it. A nested volley never reaches this --
     * {@code CastSpec.Volley}'s compact constructor refuses it at construction.
     *
     * <p>Reaching a refusal here means the loader's whitelist was bypassed, which is a programming
     * error rather than a content one -- hence a throw, where the loader gives a named, skipped file.
     */
    private void fireInner(AbilityDefinition ability, Caster source, Aim aim, CastSpec inner) {
        switch (inner) {
            case CastSpec.Ray ray -> launchRay(ability, source, aim, ray);
            case CastSpec.Projectile projectile -> launch(ability, source, aim, projectile);
            case CastSpec.Self ignored -> throw new IllegalStateException(notRepeatable("self"));
            case CastSpec.Melee ignored -> throw new IllegalStateException(notRepeatable("melee"));
            case CastSpec.Vanilla ignored -> throw new IllegalStateException(notRepeatable("vanilla"));
            case CastSpec.Dash ignored -> throw new IllegalStateException(notRepeatable("dash"));
            case CastSpec.Volley ignored -> throw new IllegalStateException(notRepeatable("volley"));
            case CastSpec.Cone ignored -> throw new IllegalStateException(notRepeatable("cone"));
            case CastSpec.Pulses ignored -> throw new IllegalStateException(notRepeatable("pulses"));
            case CastSpec.Orb ignored -> throw new IllegalStateException(notRepeatable("orb"));
            case CastSpec.Summon ignored -> throw new IllegalStateException(notRepeatable("summon"));
            case CastSpec.DirectSummon ignored -> throw new IllegalStateException(notRepeatable("direct_summon"));
            case CastSpec.ConsumedBurst ignored -> throw new IllegalStateException(notRepeatable("consumed_burst"));
            case CastSpec.Devour ignored -> throw new IllegalStateException(notRepeatable("devour"));
            case CastSpec.Window ignored -> throw new IllegalStateException(notRepeatable("window"));
            case CastSpec.Decoy ignored -> throw new IllegalStateException(notRepeatable("decoy"));
            case CastSpec.RapidFire ignored -> throw new IllegalStateException(notRepeatable("rapid_fire"));
            case CastSpec.Pounce ignored -> throw new IllegalStateException(notRepeatable("pounce"));
            case CastSpec.Orbit ignored -> throw new IllegalStateException(notRepeatable("orbit"));
        }
    }

    /**
     * THE CONSUMED BURST (Harvester, the seat's U3, 2026-11-29). N is what the cost of ALL took, frozen at the cast; the
     * damage and radius are {@link CastSpec.ConsumedBurst#at}'s. One burst at his FEET at the cast:
     *
     * <ul>
     *   <li><b>Who:</b> every body the server's search returns within the radius, cut to a SPHERE from his feet (the
     *       search is a box; READ: {@code PaperCombatWorld.combatantsNear}), never him, admitted by the one table on
     *       {@code PvpPath.CONSUMED_BURST} (MOB side only; a passive body spared, U1). Nearest first.</li>
     *   <li><b>What:</b> ORDINARY ability damage, a {@code Damage(30 x N, undead)} through the one applier: his held
     *       weapon's score and enchants scale it and the cast's one crit roll applies to every body (the frozen
     *       snapshot carries ONE multiplier). No status.</li>
     *   <li><b>Trace:</b> one {@code HARVESTER cast} line before the hits ({@link #harvesterLine}); each hit's own line
     *       follows from the applier.</li>
     * </ul>
     */
    private void consumedBurst(Caster source, CombatantSnapshot caster, CastSpec.ConsumedBurst burst, double consumed) {
        CastSpec.ConsumedBurst.Resolved at = burst.at(consumed);
        Vec3 feet = caster.position();
        world.traceNamed(caster.id(), (name, tick) -> harvesterLine(name, at, tick));
        if (burst.visual() != null) world.present(feet, burst.visual(), at.radius());
        double r2 = at.radius() * at.radius();
        record Reached(Combatant body, double d2) {}
        List<Reached> reached = new java.util.ArrayList<>();
        for (Combatant c : world.combatantsNear(feet, at.radius())) {
            if (c.id().equals(caster.id())) continue;
            double d2 = c.state().position().distanceSquared(feet);
            if (d2 > r2) continue;                                   // the sphere, not the search's box
            if (!MobHostility.harms(MobHostility.ENGINE_ATTACKER, c.state().side(), false, c.state().passive(), world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()),
                    MobHostility.PvpPath.CONSUMED_BURST)) continue;
            reached.add(new Reached(c, d2));
        }
        reached.sort(java.util.Comparator.comparingDouble(Reached::d2));
        List<Combatant> bodies = reached.stream().map(Reached::body).toList();
        effects.applyToSet(List.of(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Damage(at.damage(),
                burst.element())), source, bodies, feet, Vec3.ZERO);
    }

    /**
     * DEVOUR (Hunger, the seat's U4, 2026-11-29). At the cast: every body within the radius (a sphere from his feet), not
     * him, admitted by the table on {@code PvpPath.DEVOUR} (MOB side, not passive), whose max health is STRICTLY less than
     * his, both read from the snapshots taken at the cast. Nearest first. For EACH body, in this order:
     *
     * <ol>
     *   <li>HIS SOUL: {@code soulsPerBody} through {@link CombatWorld#grantSouls} (capped; no harvesting), traced
     *       {@code HUNGER soul};</li>
     *   <li>THE TAKE: {@code maxHealthFraction x ITS max}, FLAT, by the DoT tick's existing path: no crit
     *       ({@code CritState.NORMAL}), no defence ({@code DefenseRule.BYPASSED}), no accrual ({@code HitAccrual.inert()}),
     *       and not through the applier, so no score, no enchant, no behavioural hit. Credited to him (his id), so a
     *       kill is his and Reaper's or the Soul Knife's soul follows by the existing gain. Traced {@code HUNGER take}.</li>
     * </ol>
     * Then ONE {@code HUNGER cast} line, AFTER its bodies' lines because it carries their sum ({@code gained=}).
     */
    private void devour(CombatantSnapshot caster, CastSpec.Devour devour) {
        Vec3 feet = caster.position();
        double casterMax = caster.maxHealth();
        if (devour.visual() != null) world.present(feet, devour.visual(), devour.radius());
        double r2 = devour.radius() * devour.radius();
        record Reached(Combatant body, double d2) {}
        List<Reached> reached = new java.util.ArrayList<>();
        for (Combatant c : world.combatantsNear(feet, devour.radius())) {
            if (c.id().equals(caster.id()) || !c.state().alive()) continue;
            double d2 = c.state().position().distanceSquared(feet);
            if (d2 > r2) continue;
            if (!MobHostility.harms(MobHostility.ENGINE_ATTACKER, c.state().side(), false, c.state().passive(), world.allegiance().allied(caster.id(), c.id()), world.friendship().friends(caster.id(), c.id()),
                    MobHostility.PvpPath.DEVOUR)) continue;
            if (!CastSpec.Devour.weaker(c.state().maxHealth(), casterMax)) continue;
            reached.add(new Reached(c, d2));
        }
        reached.sort(java.util.Comparator.comparingDouble(Reached::d2));
        long gained = 0;
        for (Reached r : reached) {
            Combatant body = r.body();
            io.github.butterflysmp.rpg.core.combat.ResourcePool.Change soul = world.grantSouls(caster.id(),
                    devour.soulsPerBody());
            gained += Math.round(soul.after() - soul.before());
            world.traceNamed(caster.id(), body.id(), (name, victim, tick) -> "HUNGER soul player=" + name + " victim="
                    + victim + " before=" + Math.round(soul.before()) + " after=" + Math.round(soul.after()) + " tick=" + tick);
            double bodyMax = body.state().maxHealth();
            double amount = devour.take(bodyMax);
            body.handle().applyDamage(amount, caster.id(), io.github.butterflysmp.rpg.core.combat.CritState.NORMAL,
                    io.github.butterflysmp.rpg.core.combat.DefenseRule.BYPASSED, devour.element(),
                    io.github.butterflysmp.rpg.core.combat.HitAccrual.inert());
            world.traceNamed(caster.id(), body.id(), (name, victim, tick) -> hungerTakeLine(victim, bodyMax, amount, tick));
        }
        long total = gained;
        world.traceNamed(caster.id(), (name, tick) -> "HUNGER cast player=" + name + " casterMax=" + num(casterMax)
                + " selected=" + reached.size() + " gained=" + total + " tick=" + tick);
    }

    /** The U4 take line: {@code HUNGER take victim= max= amount= tick=}, no crit and no defence by construction. */
    public static String hungerTakeLine(String victim, double max, double amount, long tick) {
        return "HUNGER take victim=" + victim + " max=" + num(max) + " amount=" + num(amount)
                + " crit=none defense=bypassed tick=" + tick;
    }

    /** The U3 trace line: {@code HARVESTER cast player= souls= damage= radius= tick=}, damage and radius as authored. */
    public static String harvesterLine(String player, CastSpec.ConsumedBurst.Resolved at, long tick) {
        return "HARVESTER cast player=" + player + " souls=" + at.consumed() + " damage=" + num(at.damage())
                + " radius=" + num(at.radius()) + " tick=" + tick;
    }

    private static String num(double v) {
        return v == Math.rint(v) && Math.abs(v) < 1e15 ? Long.toString((long) v)
                : String.format(java.util.Locale.ROOT, "%.3f", v);
    }

    private static String notRepeatable(String type) {
        return "a volley cannot repeat cast type '" + type + "'; only ray and projectile are"
                + " repeatable, and the loader refuses the rest by name";
    }
    private void detonate(AbilityDefinition ability, Caster caster, Combatant target, Vec3 impact) {
        effects.applyAll(ability.onHit(), caster, target, impact);
    }
}
