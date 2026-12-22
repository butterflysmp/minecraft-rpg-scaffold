package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.combat.DamageWindow;
import io.github.butterflysmp.rpg.core.mob.MobDamagePricing;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.VanillaDifficulty;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * THE DECOY'S DECISIONS (update 7's Levitate, the seat's O3 to O11, 2026-12-21), pure: the paper side reads the world into
 * values and asks here. A {@code type: decoy} cast ({@link CastSpec.Decoy}) hides its caster from every ordinary mob for its
 * duration and leaves an armour stand, "his body", that every ordinary mob near it is turned on.
 *
 * <p>BEN: "Goes invisible and untargetable for 8s and gains speed and jump boost. The new part is mobs target 'your body'
 * (The armor stand you leave behind) as a sort of taunt. you don't take damage from the armor stand. It acts solely as a
 * lure to mobs." Of the bosses: "The dragon and the Mage ignore the body and can still attack you" (his chosen option).
 * Of what ends it: "Everything except summoner weapons ends it early".
 */
public final class Decoys {

    private Decoys() {}

    // --- O9: THE ENDS --------------------------------------------------------------------------------------------------

    /** Why a decoy ended (O9). One state per player, ended once, at the FIRST of these. */
    public enum EndReason {
        /** Its duration ran out. */
        EXPIRED,
        /** He cast or attacked with anything but a Summoner weapon (O8). */
        BROKEN,
        /** He died. */
        DIED,
        /** He quit. */
        QUIT,
        /** He changed world (the body stands in the old one). */
        LEFT_WORLD,
        /** The plugin was disabled (every body removed). */
        STOPPED,
        /** Its start threw (AMENDMENT 2's C2, 2026-12-22): everything the start did is undone. */
        FAILED;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    // --- O4: THE TWO POTION EFFECTS -------------------------------------------------------------------------------------

    /** At the start: whether to apply ours, and his own effect of that type, remembered to give back what is left of it. */
    public record AtStart(boolean apply, Optional<Blinks.Effect> prior) {}

    /**
     * At the start, ours being {@code ticks} long at {@code amplifier}. He already has one at least as strong lasting the
     * whole state (or forever): it is NEVER touched and ours is not applied. Otherwise ours replaces his (remembered): the
     * paper side removes his and adds ours, so vanilla's merging of two instances never decides what the end removes. The
     * Blink's rule ({@code Blinks.invisibilityAtBlink}), with the amplifier asked as well, because Jump Boost has one.
     */
    public static AtStart atStart(int ticks, int amplifier, Optional<Blinks.Effect> current) {
        if (current.isPresent() && current.get().amplifier() >= amplifier
                && (current.get().infinite() || current.get().durationTicks() >= ticks)) {
            return new AtStart(false, current);
        }
        return new AtStart(true, current);
    }

    /**
     * At the end, {@code elapsed} ticks after a start whose own effect was {@code ticks} long at {@code amplifier}, with
     * {@code now} his effect of that type at this moment. Removed only if it is still OURS (our amplifier, not infinite,
     * no longer than ours had left), and then given back: what remains of his own prior one, or {@code otherNeedsTicks}
     * if another state that hides him still runs that long (a Blink begun while this ran, which found ours long enough and
     * applied none of its own; 0 when none runs). The longer of the two is given back. Anything else (a longer or stronger
     * effect given meanwhile, milk having taken it off, a Blink's own) is left alone.
     *
     * <p>THE OVERLAP WITH A BLINK, BOTH WAYS (O4): a Blink that applied its own effect over ours ends by {@code
     * Blinks.invisibilityAtEnd}, which finds ours longer than its own and leaves it (or, ours having gone, gives back what is
     * left of ours as its prior); ours, ending under a Blink's own effect, finds it is not ours and leaves it. And a Blink that
     * applied none because ours was long enough is given back its remaining ticks here, through {@code otherNeedsTicks}.
     */
    public static Blinks.InvisibilityAtEnd atEnd(int ticks, int amplifier, AtStart start, int elapsed,
                                                 Optional<Blinks.Effect> now, int otherNeedsTicks) {
        if (!start.apply() || now.isEmpty()) return new Blinks.InvisibilityAtEnd(Blinks.EndAction.NOTHING, Optional.empty());
        Blinks.Effect e = now.get();
        int oursLeft = Math.max(0, ticks - elapsed);
        boolean isOurs = !e.infinite() && e.amplifier() == amplifier && e.durationTicks() <= oursLeft;
        if (!isOurs) return new Blinks.InvisibilityAtEnd(Blinks.EndAction.NOTHING, Optional.empty());
        int priorLeft = start.prior().map(p -> p.durationTicks() - elapsed).orElse(0);
        if (priorLeft > 0 && priorLeft >= otherNeedsTicks) {
            Blinks.Effect p = start.prior().get();
            return new Blinks.InvisibilityAtEnd(Blinks.EndAction.REMOVE_AND_RESTORE,
                    Optional.of(new Blinks.Effect(priorLeft, p.amplifier(), p.ambient(), p.particles(), p.icon())));
        }
        if (otherNeedsTicks > 0) {
            return new Blinks.InvisibilityAtEnd(Blinks.EndAction.REMOVE_AND_RESTORE,
                    Optional.of(new Blinks.Effect(otherNeedsTicks, amplifier, false, false, true)));
        }
        return new Blinks.InvisibilityAtEnd(Blinks.EndAction.REMOVE, Optional.empty());
    }

    /** Ours, as applied: {@code ticks} long, at {@code amplifier}, not ambient, NO particles, its icon shown (the Blink's look). */
    public static Blinks.Effect ours(int ticks, int amplifier) {
        return new Blinks.Effect(ticks, amplifier, false, false, true);
    }

    /** Jump Boost LEVEL n is vanilla amplifier n - 1 (Jump Boost II is amplifier 1); level 0 is none (-1). */
    public static int jumpAmplifier(int level) {
        return level - 1;
    }

    // --- O8: WHAT ENDS IT EARLY -----------------------------------------------------------------------------------------

    /**
     * An ACCEPTED cast ends it (BEN: "Everything except summoner weapons ends it early"), unless it was a WEAPON trigger
     * fired from a weapon whose class is SUMMONER. A stone's cast (an Active or the ultimate) ends it whatever is held.
     * {@code held} is the class of the weapon in his main hand at the cast, or null for none.
     */
    public static boolean endsOnCast(boolean weaponTrigger, WeaponClass held) {
        return !(weaponTrigger && held == WeaponClass.SUMMONER);
    }

    /**
     * WHICH ENDS FIRE THE BODY'S END EFFECTS (update 7's Time Bomb, P4, 2026-12-21): the timer (Ben: "When Levitate's timer
     * runs out") and an early end (BROKEN: SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN, his words name only the timer).
     * Never his death, his quit, a world change, the plugin's stop or a start that threw
     * (FAILED, AMENDMENT 2's C2: its undo bursts nothing). A body already gone fires nothing (the caller).
     */
    public static boolean firesOnEnd(EndReason why) {
        return why == EndReason.EXPIRED || why == EndReason.BROKEN;
    }

    /**
     * WHEN THE BURST RUNS, in ticks after the end (AMENDMENT 1's B1, the seat, 2026-12-22): a BROKEN end removes the body at
     * once and bursts on the NEXT tick at the captured place (1); the timer's end bursts at once, before the body goes (0).
     * Asked only of an end {@link #firesOnEnd} admits.
     */
    public static int burstDelayTicks(EndReason why) {
        return why == EndReason.BROKEN ? 1 : 0;
    }

    /** P6's line, always on. */
    public static String timeBombLine(String player, double recorded, double floor, double dealt, int victims) {
        return String.format(Locale.ROOT, "TIMEBOMB player=%s recorded=%.3f floor=%.3f dealt=%.3f victims=%d", player,
                recorded, floor, dealt, victims);
    }

    /** His attack that LANDED ends it, unless made with a SUMMONER weapon. A bare hand (null) ends it. */
    public static boolean endsOnHit(WeaponClass held) {
        return held != WeaponClass.SUMMONER;
    }

    // A PROJECTILE HE LAUNCHED ends it, always (AMENDMENT 2's C5, 2026-12-22): the main-hand exemption of A2a is removed.
    // READ: no Summoner weapon's item can launch a vanilla projectile (blaze_lantern.yml is a lantern, bone_whistle.yml a
    // bone, mini_golem_seeds.yml pumpkin seeds), and the plugin's own projectiles are spawned with no shooter. So every
    // launch whose shooter is he is a launch by something other than a Summoner weapon (DecoyService.onLaunch).

    /**
     * WHEN A HIT ON THE BODY IS DECIDED (AMENDMENT 2's C3, 2026-12-22): a MOB's hit, the only kind that records, waits
     * until every handler of ours that could cancel it has run (it is recorded at HIGHEST, only if nobody cancelled it,
     * and cancelled there); every other hit records nothing and is cancelled at once (LOW), so no handler of ours prices it.
     */
    public static boolean waitsForCancellers(Hitter hitter) {
        return hitter == Hitter.MOB;
    }

    // --- O5: UNTARGETABLE ----------------------------------------------------------------------------------------------

    /**
     * Does a mob's taking of a target get refused? Only when the target is a player whose decoy runs, and the mob is not a
     * boss (BEN: "The dragon and the Mage ignore the body and can still attack you"). Other players are unaffected: this is
     * about mobs (SEAT PLACEHOLDER 2026-12-21).
     */
    public static boolean refuses(boolean targetDecoying, boolean mobIsBoss) {
        return targetDecoying && !mobIsBoss;
    }

    // --- O6: WHO IS LURED ----------------------------------------------------------------------------------------------

    /** What a mob holds as its target now, as the lure sees it. */
    public enum Holds { NOTHING, CASTER, BODY, OTHER }

    /**
     * One mob near the body, read on its own thread. {@code side} is {@code CombatSides.of}; {@code hostileKind} is
     * {@code Enemy}; {@code oneOfOurs} carries our mob id; {@code boss} is the dragon or a fight's Mage; {@code refused}
     * says one of our target rules refuses this mob ANY target today (a stationary mob, a paired Skreel, a shot);
     * {@code distanceSq} is from the body.
     */
    public record Near(MobHostility.Side side, boolean hostileKind, boolean oneOfOurs, boolean boss, boolean refused,
                       double distanceSq, Holds holds) {}

    /**
     * Is this mob turned on the body (O6)? An ORDINARY mob (MOB side, not a boss) within the radius that the house's rules
     * would let attack him: a hostile kind, one of ours, or one already on him (a wolf he angered). A passive animal
     * minding its own business is not. A summon never is (its side is SUMMON). A mob our rules refuse any target, or one
     * that holds another target (another player, a summon), is left alone (SEAT PLACEHOLDER 2026-12-21: the taunt does not
     * steal a mob from another fight). One already on the body is re-asserted.
     */
    public static boolean lures(Near n, double radius) {
        if (n.side() != MobHostility.Side.MOB || n.boss() || n.refused()) return false;
        if (!(n.distanceSq() <= radius * radius)) return false;
        if (n.holds() == Holds.OTHER) return false;
        return n.hostileKind() || n.oneOfOurs() || n.holds() == Holds.CASTER || n.holds() == Holds.BODY;
    }

    // --- O7: WHAT A HIT ON THE BODY RECORDS ----------------------------------------------------------------------------

    /** Who dealt a hit on the body, by the house's sides. NONE is the world (fire, fall, a cactus). */
    public enum Hitter { MOB, PLAYER, SUMMON, NONE }

    /**
     * THE QUANTITY RECORDED (NAME THE QUANTITY; the seat's ruling of O7): for one hit on the body by a MOB, the amount that
     * hit would have been SENT to a player standing there, priced by the house's own mob pricing, BEFORE any defence of the
     * victim's: for its melee, the mob's seeded attack ({@code CombatantStats.attackValue}, which is
     * {@code MobScaling.attackDamage} of its vanilla attribute at its gear score, the number {@code onMobMeleeAttack} sends
     * a player); for anything else (its vanilla projectile, its explosion, a shot of ours) {@link MobDamagePricing#price}
     * of the event's own amount at the source's resolved score (the number {@code RerouteDamagePrice} sends a player). A
     * player's hit, a summon's, or the world's records 0. Never negative; a NaN records 0.
     *
     * <p>CORRECTED 2026-12-22 (AMENDMENT 1's A7): "the number {@code onMobMeleeAttack} sends a player" holds for every
     * ordinary mob, and NOT for the fight's dragon: its melee on the body records its seeded attack, which is 0, while a
     * player it bites is priced by the fight's own bite. That 0 is left as it is: bosses are not fooled.
     *
     * <p>The event's amount on the body is NOT scaled by the victim's difficulty (READ: vanilla scales a hit by difficulty
     * in {@code Player.hurtServer} only; the body's hit box is a Mannequin, whose hurt is {@code LivingEntity.hurtServer}).
     * CORRECTED 2026-12-22 (AMENDMENT 4's E1): this said no undifficulting was applied. A guardian's beam carries a HARD
     * bonus of its own, whatever its victim, so the body's raw amount goes through the player path's own function
     * ({@link #bodyRawAmount}) before {@link #admitted} decides whether it counts, and how much of it (AMENDMENT 3's D1;
     * A7's hurt window over every hit is withdrawn).
     *
     * <p>WHAT REACHES IT (AMENDMENT 2's C1, 2026-12-22, READ in the pinned jar): a mob's melee, and a mob's projectile
     * (an arrow, a fireball, a bolt): the hit box is pickable ({@code LivingEntity.isPickable} is {@code collides}), so
     * {@code Entity.canBeHitByProjectile} holds and {@code Projectile.canHitEntity} lets a mob's projectile hit it. The
     * damage is cancelled, so {@code hurtServer} answers false and the arrow is turned back ({@code AbstractArrow.onHitEntity}:
     * {@code ProjectileDeflection.REVERSE}), as from any living thing whose hit is refused. A PLAYER's own projectile never
     * reaches it ({@code Projectile.canHitEntity} asks {@code Player.canSee}, and no player is shown the hit box), and a
     * projectile of ours is turned away by its {@code ProjectileHitEvent} ({@code onPlumeBodyHit}), as from any mob. A
     * mob's hit that another handler of ours cancels records nothing ({@link #waitsForCancellers}).
     */
    public static double recorded(Hitter hitter, boolean melee, double meleeAttack, double eventAmount,
                                  Optional<MobDamagePricing.Resolved> source) {
        if (hitter != Hitter.MOB) return 0.0;
        double v = melee ? meleeAttack : source.map(s -> MobDamagePricing.price(eventAmount, s)).orElse(0.0);
        return v > 0 ? v : 0.0;
    }

    // --- D1 (AMENDMENT 3, 2026-12-22): A MOB'S HIT ON THE BODY IS ADMITTED AS THE PLAYER PATH ADMITS IT --------------------
    //
    // A7 (2026-12-22) WAS THE SEAT'S, RESTED ON A FALSE PREMISE, AND IS WITHDRAWN. It gave the body vanilla's hurt window
    // over every hit, on the claim that a player takes about two of ten zombies' hits a second. He takes all ten:
    // onMobMeleeAttack tokens the event to 0.01, so vanilla's lastHurt is about 0.01 and every later swing inside the window
    // gets through and is priced in full (DamageWindow's javadoc: "onMobMeleeAttack consults no window at all"). The body now
    // records what a player would take, by the same code where there is any.

    /**
     * WHAT ONE HIT ON THE BODY RECORDS (D1), as the player path would price AND ADMIT it, READ per kind of mob hit:
     * <ul>
     *   <li><b>MELEE</b> ({@code ENTITY_ATTACK} by the mob itself): a player's is {@code RpgListeners.onMobMeleeAttack},
     *       which consults no window, so the body records the full price ({@link #recorded}) every time, and the window is
     *       not touched.</li>
     *   <li><b>ANYTHING ELSE</b> (its vanilla projectile, its explosion, any cause {@code VanillaDamagePolicy} reroutes): a
     *       player's is {@code RpgListeners.onEnvironmentalDamage}, which admits the RAW amount through
     *       {@link DamageWindow#claim} ({@code bypassesCooldown} false) and prices only what the claim returns. The body does
     *       exactly that, through ITS OWN {@code DamageWindow} (one per body, in its {@link DecoyStates.Tally}), and prices
     *       the claim with {@link #recorded}. The raw amount handed in is {@link #bodyRawAmount}'s (AMENDMENT 4's E1): the
     *       player path's own undifficulting, so both claim the same raw figure.</li>
     * </ul>
     * A player's, a summon's or the world's hit records 0 and claims nothing. A raw amount that is not positive (or NaN)
     * records 0 and opens no window.
     */
    public static double admitted(Hitter hitter, boolean melee, double meleeAttack, double rawAmount,
                                  Optional<MobDamagePricing.Resolved> source, DamageWindow window, UUID body) {
        if (hitter != Hitter.MOB) return 0.0;
        if (melee) return recorded(hitter, true, meleeAttack, rawAmount, source);
        if (!(rawAmount > 0)) return 0.0;
        double claimed = window.claim(body, rawAmount, false);
        return claimed > 0 ? recorded(hitter, false, 0.0, claimed, source) : 0.0;
    }

    /**
     * THE BODY'S RAW AMOUNT FOR A MOB'S HIT (AMENDMENT 4's E1, 2026-12-22): the event's amount through the SAME function
     * the player path uses ({@code RpgListeners.onEnvironmentalDamage}: {@link VanillaDifficulty#undifficulted}), with the
     * same guardian test, and {@code scalesWithDifficulty} false because it is FALSE for a victim that is not a player
     * (READ, javap, the pinned 26.3 server jar: {@code DamageSource.scalesWithDifficulty} is read in {@code Player.hurtServer}
     * and in none of {@code LivingEntity}, {@code Avatar} or {@code Mannequin}). So only the guardian's HARD bonus comes off
     * ({@code Guardian$GuardianAttackGoal.tick}: 1, plus 2 on HARD, plus 2 for an elder, whatever its target).
     */
    public static double bodyRawAmount(double eventAmount, VanillaDifficulty.Difficulty difficulty, boolean guardianBeam) {
        return VanillaDifficulty.undifficulted(eventAmount, difficulty, false, guardianBeam);
    }

    /**
     * A MOB'S ARROW THAT THE BODY TOOK IS REMOVED (AMENDMENT 4's E2, 2026-12-22): an arrow-kind projectile (any
     * {@code AbstractArrow}: an arrow, a spectral arrow, a drowned's trident) whose MOB's hit the body took, that is,
     * recorded or absorbed by its window ({@link #admitted} claimed it: a mob's non-melee hit with a positive raw amount).
     * Otherwise vanilla turns it back, still the mob's, because the body's damage is always cancelled. A hit another
     * handler refused never reaches this (the caller returns first); a melee hit is no projectile's; a projectile that is
     * not arrow-kind ends on its own impact (READ: {@code LargeFireball}, {@code SmallFireball}, {@code WitherSkull},
     * {@code DragonFireball}, {@code LlamaSpit}, {@code ShulkerBullet}, the wind charges and the thrown potions discard
     * themselves in their own {@code onHit}).
     */
    public static boolean removesProjectile(boolean arrowKind, Hitter hitter, boolean melee, double rawAmount) {
        return arrowKind && hitter == Hitter.MOB && !melee && rawAmount > 0;
    }

    // --- A5 (AMENDMENT 1, 2026-12-22): WHERE THE BODY STANDS ------------------------------------------------------------

    /**
     * WHERE THE BODY STANDS (SEAT PLACEHOLDER 2026-12-22): on his feet if he stands on the ground; otherwise on the top of
     * the first solid block straight below his feet whose top is no more than {@code maxDrop} below them; otherwise where he
     * is. {@code topOf} answers the top (an absolute y) of the block at that block y if it is solid, empty if it is not (or
     * cannot be read: an unloaded chunk). The x and z are his.
     */
    public static io.github.butterflysmp.rpg.core.Vec3 standAt(io.github.butterflysmp.rpg.core.Vec3 feet, boolean onGround,
                                                              double maxDrop,
                                                              java.util.function.IntFunction<java.util.OptionalDouble> topOf) {
        if (onGround || !(maxDrop > 0)) return feet;
        int from = (int) Math.floor(feet.y());
        int to = (int) Math.floor(feet.y() - maxDrop) - 1;
        for (int y = from; y >= to; y--) {
            java.util.OptionalDouble top = topOf.apply(y);
            if (top.isEmpty()) continue;
            double t = top.getAsDouble();
            if (t > feet.y()) continue;                       // a block he is inside, not below him
            if (feet.y() - t > maxDrop) return feet;          // the first ground is too far down
            return new io.github.butterflysmp.rpg.core.Vec3(feet.x(), t, feet.z());
        }
        return feet;
    }

    // --- A1 (AMENDMENT 1, 2026-12-22): EVERY STEP OF AN END RUNS ---------------------------------------------------------

    /** One named step of a decoy's end. */
    public record Step(String name, Runnable run) {}

    /** The first step that threw, and what it threw. */
    public record Failure(String step, RuntimeException error) {}

    /**
     * Run every step in order, WHATEVER ANY OF THEM THROWS: a step that throws does not stop the next. Returns the first
     * failure (the caller logs it once, at WARNING), empty when none threw. So the body is removed, and his effects taken
     * off, even if a step between them fails (AMENDMENT 1's A1).
     */
    public static Optional<Failure> runEach(java.util.List<Step> steps) {
        Failure first = null;
        for (Step s : steps) {
            try {
                s.run().run();
            } catch (RuntimeException e) {
                if (first == null) first = new Failure(s.name(), e);
            }
        }
        return Optional.ofNullable(first);
    }

    public static String failureLine(String player, Failure f) {
        return "LEVITATE end-failed player=" + player + " step=" + f.step() + " error=" + f.error();
    }

    /** AMENDMENT 2's C2: the ONE warning of a start that threw, naming the first undo step that also threw, if one did. */
    public static String startFailedLine(String player, RuntimeException cause, Optional<Failure> undo) {
        return "LEVITATE start-failed player=" + player + " error=" + cause
                + undo.map(f -> " undo-step=" + f.step() + " undo-error=" + f.error()).orElse("");
    }

    // --- O11: THE LINES ------------------------------------------------------------------------------------------------

    public static String startLine(String player, java.util.UUID body, long endsTick) {
        return "LEVITATE start player=" + player + " body=" + body + " ends_tick=" + endsTick;
    }

    public static String endLine(String player, EndReason why, int hits, double recorded) {
        return String.format(Locale.ROOT, "LEVITATE end player=%s why=%s hits=%d recorded=%.3f", player, why.token(), hits,
                recorded);
    }

    public static String lureLine(String player, int mobs) {
        return "LEVITATE lure player=" + player + " mobs=" + mobs;
    }

    public static String hitLine(String player, String by, double amount) {
        return String.format(Locale.ROOT, "LEVITATE hit player=%s by=%s amount=%.3f", player, by, amount);
    }
}
