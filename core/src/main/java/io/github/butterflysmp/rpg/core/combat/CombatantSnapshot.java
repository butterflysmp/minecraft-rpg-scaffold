package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.UUID;

/**
 * Everything worth knowing about a combatant, read once, on the thread that owns it.
 *
 * This exists because a read cannot hop a thread. Every mutator on CombatantHandle
 * dispatches onto the owning entity's thread and returns nothing; a reader has to return
 * a value, and blocking on a future from a region thread deadlocks. So the reads happen
 * exactly where they are legal -- at the moment the world hands the combatant over -- and
 * are frozen into this record.
 *
 * A record is an immutable data carrier, so this may safely cross a tick or a thread
 * boundary where a live entity may not. It may of course be STALE by then: a snapshot is a
 * photograph, not a window.
 *
 * {@code player} is the one piece of faction the engine currently needs: mob-only effects
 * (statuses, and a dash's payload) read it to leave players out of the target set. It is a
 * read like any other -- captured on the owning thread, frozen here -- so the rule that
 * excludes players can be exercised by a core unit test rather than living in adapter wiring
 * no test reaches.
 *
 * {@code attackSpeed} is the caster's resolved attack-speed multiplier, and it rides here for a
 * specific reason: {@code AbilityService.resolve} scales a basic attack's cooldown by it, and
 * resolve runs wherever the caster happened to call in from. Reading the stat store at that point
 * would be a cross-thread read of another combatant's state -- the exact defect the snapshot/handle
 * split exists to prevent. Captured on the caster's own thread at snapshot time, it is just
 * another frozen read. A photograph, so it may be stale by a tick; that is fine for a cadence.
 *
 * {@code attackDamage} is the caster's resolved ATTACK_DAMAGE stat, and it rides here for the same
 * reason one pass later. A {@code WeaponDamage} payload used to resolve its amount at HIT time
 * through a {@code CombatWorld.attackDamage(casterId)} port method: safe for melee, where the caster
 * is within reach of the target and so shares its region, but a Folia race for a PROJECTILE, whose
 * impact resolves on the TARGET'S region, cross-region from the caster. That port method no longer
 * exists -- the amount is frozen here at cast time and projected into {@link Caster}, so melee and
 * ranged read one identical, thread-legal value and the hit-time read is not merely discouraged but
 * unavailable. 0.0 when the combatant is untracked, matching {@code CombatantStats.attackValue}:
 * attack damage is a summand, so 0 correctly means "deals nothing" (unlike attack speed, a divisor,
 * which defaults to 1.0).
 *
 * {@code classDamageBonus} is the caster's resolved CLASS-DAMAGE stat: the sum of their equipped
 * {@code +N <Class> Damage} gear whose class matches the class of the weapon they are HOLDING. It
 * rides here for the third time for the same reason -- {@code EffectApplier} adds it to every direct
 * damage effect, and a projectile's payload lands on the target's region, cross-region from the
 * caster on Folia. Freezing it at cast time means a bow's {@code +Ranged} and a mage projectile's
 * {@code +Magic} are fixed at launch, exactly as {@code attackDamage} is, with no new threading rule
 * to remember. 0.0 when untracked -- a summand, like attack damage.
 *
 * Note what the FREEZE implies and the reconcile loop does not: swap weapons mid-flight and the
 * arrow already in the air keeps the bonus its launch-time class earned. That is the same rule the
 * attack-damage freeze established, and it is the correct one -- the shot was paid for when it was
 * taken.
 *
 * {@code enchantDamagePercent} is the caster's resolved ENCHANT-DAMAGE stat: the sum of the
 * percentages granted by the damage enchants active on the weapon they HOLD, whose class matches
 * that weapon's own. Fourth stat, same reason, same freeze -- a Sharpness III arrow is a 15% arrow
 * for its whole flight even if the bow is dropped before impact.
 *
 * It is a PERCENT rather than a multiplier, and 0.0 when untracked. That is not an oversight of the
 * summand/divisor rule but the reason the percent was chosen: {@code DamageEnchants.multiplier(0.0)}
 * is exactly 1.0, so the neutral absent value stays 0.0 and matches every other summand here. A
 * multiplier-valued component would have needed 1.0 -- a second convention beside
 * {@code attackSpeed}'s, on a field whose 0.0 default would silently zero all damage.
 *
 * {@code eyeHeight} is the one component here that does NOT follow the 0.0-is-neutral rule the
 * paragraphs above establish, and the compact constructor below rejects it rather than letting it
 * slide. It exists so melee target selection can trace a line of sight to a point on the target
 * instead of to the ground under it: {@code position} is the entity's FEET, so a sight ray ending
 * there hugs the floor for its whole final stretch and any lip, slab or step between caster and
 * target reads as a wall. Vanilla's own {@code LivingEntity.hasLineOfSight} traces eye to the
 * TARGET'S eye, and carrying the height here lets core do the same without knowing Bukkit exists --
 * self-correcting per mob size, so a chicken is not traced above its own head.
 *
 * A 0.0 here would not be neutral, it would silently restore exactly the eye-to-feet trace the
 * field was added to avoid, and nothing downstream would throw. That is the same shape of trap
 * {@code enchantDamagePercent} was made a percent to sidestep -- except that there the neutral
 * value genuinely was 0.0, and here there is no neutral value at all. So it fails loud instead.
 *
 * <p><b>No level damage.</b> A {@code levelDamageBonus} summand stood between {@code critMultiplier} and
 * {@code cooldownReductionPercent} until 2026-12-12, when Ben removed the level's damage bonus (<i>"I also want to
 * remove the damage bonus gained from player level."</i>). Every constructor lost that one argument; a call written
 * for the old eleven-argument form would now compile against the Chronos form with its level read as a cooldown
 * reduction, which is why every call site was edited by hand that day.
 *
 * <p>{@code passive} (the seat's U1, 2026-11-29; Ben: "5. Yes", area abilities spare passive animals and villagers): a
 * MOB-side body that is not a hostile kind and is not targeting a player at the capture. Read by the paper classifier
 * ({@code CombatSides.passive}) on the thread that owns the body, and asked ONLY by the sides table's area arm
 * ({@code MobHostility.harms}). False for a player and a summon, and for every snapshot built by the older constructors.
 *
 * <p>{@code maxHealth} (the seat's U4, 2026-11-29; Hunger: "less max health than the caster", "half of their max
 * health"): the CUSTOM store's max at the capture, NaN for a body the store does not track (and from every older
 * constructor), so a comparison against it is false and nothing is decided on a number nobody read.
 *
 * <p>{@code bodyHeight} (the seat's H1, 2026-11-29; Ben: "They are home to the feet of the target and it doesn't look
 * good"): the HEIGHT OF THE BODY'S BOUNDING BOX at the capture, in blocks, read by the adapter on the body's own thread.
 * Asked only by {@link #bodyAimPoint}, which a homing flight steers at. NaN from every older constructor, and NaN (or 0,
 * or below) decides nothing: the aim point falls back to the feet, which is where every flight steered before H1. It is
 * NOT derived from {@code eyeHeight} (H1): an eye is not a body's middle (a player's 1.62 of 1.8).
 */
public record CombatantSnapshot(UUID id, Vec3 position, double eyeHeight, boolean alive,
                                io.github.butterflysmp.rpg.core.mob.MobHostility.Side side, double attackSpeed, double attackDamage,
                                double classDamageBonus, double enchantDamagePercent,
                                double critMultiplier,
                                double cooldownReductionPercent, boolean passive, double maxHealth, double bodyHeight,
                                boolean immovable) {

    /**
     * H1's AIM FRACTION: how far up the body, from the feet, a homing shot aims. 0.5 is the middle. SEAT PLACEHOLDER
     * 2026-11-29, OPEN FOR BEN. The ONE value: there is no per-weapon one (H1).
     */
    public static final double AIM_FRACTION = 0.5;

    /**
     * Every snapshot before B1 (amendment 1 to the seat's brief R1, 2026-12-18): not immovable. {@code immovable} is the
     * body's MOB FILE saying {@code immovable: true} (SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN: a player's pull does not
     * move a boss), read by the paper classifier ({@code CombatSides.immovable}) on the body's own thread. Asked by an
     * implosion's single pull ({@code EffectApplier.implode}); the drag asks the same fact through {@code DragVictims}.
     */
    public CombatantSnapshot(UUID id, Vec3 position, double eyeHeight, boolean alive,
                             io.github.butterflysmp.rpg.core.mob.MobHostility.Side side, double attackSpeed, double attackDamage,
                             double classDamageBonus, double enchantDamagePercent,
                             double critMultiplier, double cooldownReductionPercent,
                             boolean passive, double maxHealth, double bodyHeight) {
        this(id, position, eyeHeight, alive, side, attackSpeed, attackDamage, classDamageBonus, enchantDamagePercent,
                critMultiplier, cooldownReductionPercent, passive, maxHealth, bodyHeight, false);
    }

    /** Every snapshot before H1: body height unknown (NaN), so {@link #bodyAimPoint} is the feet. */
    public CombatantSnapshot(UUID id, Vec3 position, double eyeHeight, boolean alive,
                             io.github.butterflysmp.rpg.core.mob.MobHostility.Side side, double attackSpeed, double attackDamage,
                             double classDamageBonus, double enchantDamagePercent,
                             double critMultiplier, double cooldownReductionPercent,
                             boolean passive, double maxHealth) {
        this(id, position, eyeHeight, alive, side, attackSpeed, attackDamage, classDamageBonus, enchantDamagePercent,
                critMultiplier, cooldownReductionPercent, passive, maxHealth, Double.NaN);
    }

    /** Every snapshot before U4: max health unknown (NaN). */
    public CombatantSnapshot(UUID id, Vec3 position, double eyeHeight, boolean alive,
                             io.github.butterflysmp.rpg.core.mob.MobHostility.Side side, double attackSpeed, double attackDamage,
                             double classDamageBonus, double enchantDamagePercent,
                             double critMultiplier, double cooldownReductionPercent,
                             boolean passive) {
        this(id, position, eyeHeight, alive, side, attackSpeed, attackDamage, classDamageBonus, enchantDamagePercent,
                critMultiplier, cooldownReductionPercent, passive, Double.NaN);
    }

    /** Every snapshot before U1: not passive. */
    public CombatantSnapshot(UUID id, Vec3 position, double eyeHeight, boolean alive,
                             io.github.butterflysmp.rpg.core.mob.MobHostility.Side side, double attackSpeed, double attackDamage,
                             double classDamageBonus, double enchantDamagePercent,
                             double critMultiplier, double cooldownReductionPercent) {
        this(id, position, eyeHeight, alive, side, attackSpeed, attackDamage, classDamageBonus, enchantDamagePercent,
                critMultiplier, cooldownReductionPercent, false);
    }

    public CombatantSnapshot {
        if (eyeHeight <= 0) {
            throw new IllegalArgumentException(
                    "eyeHeight must be > 0, was " + eyeHeight
                            + " -- 0.0 is not a neutral default here, it traces sight to the feet");
        }
    }

    /**
     * Every caster before Chronos (2026-11-28): no cooldown reduction. {@code cooldownReductionPercent} is the caster's
     * cooldown-reduction stat (percent, unclamped; {@code CooldownReduction} clamps it where it is read), frozen here on
     * the caster's own thread at the press, so the percent a cooldown starts with is the one worn at that moment (T3).
     */
    public CombatantSnapshot(UUID id, Vec3 position, double eyeHeight, boolean alive,
                             io.github.butterflysmp.rpg.core.mob.MobHostility.Side side, double attackSpeed, double attackDamage,
                             double classDamageBonus, double enchantDamagePercent,
                             double critMultiplier) {
        this(id, position, eyeHeight, alive, side, attackSpeed, attackDamage, classDamageBonus, enchantDamagePercent,
                critMultiplier, 0.0, false);
    }

    /**
     * The point on this combatant a sight line traces TO: its eye, not its feet.
     *
     * <p>{@link #position()} is the entity's feet, so a ray ending there hugs the floor for its
     * whole final stretch and any lip, slab or step in between reads as a wall. Vanilla's own
     * {@code LivingEntity.hasLineOfSight} traces eye to the TARGET'S eye; this is that point.
     *
     * <p><b>IT LIVES HERE BECAUSE IT NOW HAS TWO CALLERS IN TWO PACKAGES, AND A SECOND OPINION
     * ABOUT IT WOULD BE A DISAGREEMENT ABOUT WHETHER THE SAME MOB IS VISIBLE.</b> It was a private
     * helper in {@code CastExecutor} while the melee sweep was the only thing that traced sight;
     * {@code ProjectileFlight}'s homing gate is the second, and {@code core.combat} cannot see
     * into {@code core.ability}. <b>Moved rather than copied</b> -- one definition, on the type
     * that already knows its own eye height, reachable from both.
     */
    public Vec3 sightPoint() {
        return position.add(new Vec3(0, eyeHeight, 0));
    }

    /**
     * THE BODY AIM POINT (H1): the point a homing shot steers TOWARD, {@code feet + (0, bodyHeight x AIM_FRACTION, 0)}.
     *
     * <p>A {@code bodyHeight} that is not a finite number above 0 (NaN from an older constructor, 0, a negative, an
     * infinity) decides nothing: the answer is the feet, {@link #position()}, exactly what the steer aimed at before H1.
     * Only the height moves; x and z are the feet's.
     *
     * <p><b>NOT {@link #sightPoint()}, and the two are not to be merged.</b> The sight point is where a line of sight
     * ends (the eye, vanilla's rule); this is where a shot goes. H2 keeps the sight line exactly as it was.
     */
    public Vec3 bodyAimPoint() {
        if (!(bodyHeight > 0 && Double.isFinite(bodyHeight))) return position;
        return position.add(new Vec3(0, bodyHeight * AIM_FRACTION, 0));
    }

    /**
     * This snapshot with {@code percent} added to its enchant damage percent (Haze's bonus, the seat's H4, 2026-12-23): the
     * percent damage enchants SUM, so a conditional one joins them here, at the firing, and is frozen with them.
     */
    public CombatantSnapshot plusEnchantDamage(double percent) {
        return new CombatantSnapshot(id, position, eyeHeight, alive, side, attackSpeed, attackDamage, classDamageBonus,
                enchantDamagePercent + percent, critMultiplier, cooldownReductionPercent, passive, maxHealth, bodyHeight,
                immovable);
    }

    /** Is this combatant a PLAYER? Derived from its side (the Summoner slice's 2a: the boolean became a side). */
    public boolean player() {
        return side == io.github.butterflysmp.rpg.core.mob.MobHostility.Side.PLAYER;
    }
}
