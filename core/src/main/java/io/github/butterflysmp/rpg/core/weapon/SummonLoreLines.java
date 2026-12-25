package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonFireball;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrain;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A SUMMONER WEAPON'S NUMBERS, AS ITS TOOLTIP PRINTS THEM (the Summoner lore piece, 2026-12-21; Ben: "get some of the
 * numbers out of the ability description to better look like other weapons in the game", and his answer "Stat lines at
 * the top (Recommended)").
 *
 * <p><b>EVERY NUMBER IS THE ENGINE'S, FOR THE SUMMON THIS ITEM WOULD CAST.</b> Health and damage come from
 * {@link SummonStore.Summon#cast} itself, handed the score and the summoner enchants the cast would be handed
 * ({@code WeaponFire}: the main hand's own score, {@code GearScoreItems.heldScore}, and {@code SummonEnchantItems.atCast}
 * off the same item). The golem's bolt is {@link SummonVanguard#boltAmount} of that summon, the fireball
 * {@link SummonFireball#damage} of it. So no figure here is a second formula that could drift from the hit; and none is
 * typed: each comes off the summon's content file.
 *
 * <p>The labels {@code Summon Health}, {@code Summon Damage} and {@code Attack Speed} are Ben's chosen option's;
 * {@code Bolt Damage} and {@code Bolt Attack Speed} are SEAT PLACEHOLDERS 2026-12-21. The speeds are seconds between
 * attacks, through {@link WeaponLoreLines#cooldownLabel} ("2.5s", "2.0s"): the other weapons' {@code Attack Speed} line
 * prints a RATE ({@link WeaponLoreLines#rangedAttackSpeedLabel}), which would print 0.4 for this 2.5 s.
 */
public final class SummonLoreLines {

    private SummonLoreLines() {}

    public static final String HEALTH = "Summon Health: ";
    public static final String DAMAGE = "Summon Damage: ";
    public static final String SPEED = "Attack Speed: ";
    public static final String BOLT_DAMAGE = "Bolt Damage: ";        // SEAT PLACEHOLDER 2026-12-21
    public static final String BOLT_SPEED = "Bolt Attack Speed: ";   // SEAT PLACEHOLDER 2026-12-21

    /** One stat line: a gray label and a red value. */
    public record Row(String label, String value) {}

    /** Nobody: the tooltip's summon has no owner and no body. Only its numbers are read. */
    private static final UUID NOBODY = new UUID(0L, 0L);

    /** The summon this item would cast at {@code score} with {@code enchants}, built by the cast itself. */
    public static SummonStore.Summon asCast(SummonDefinition def, int score, SummonEnchants.AtCast enchants) {
        return SummonStore.Summon.cast(NOBODY, "", NOBODY, def, score, "", enchants);
    }

    /**
     * The stat block, top to bottom: health, damage (with the sentry's burst as {@code " x N"}, written as a volley's shot
     * count is), the attack's period, and for a vanguard that has a bolt its damage and period.
     */
    public static List<Row> stats(SummonDefinition def, int score, SummonEnchants.AtCast enchants) {
        SummonStore.Summon s = asCast(def, score, enchants);
        List<Row> rows = new ArrayList<>();
        if (def.kind() instanceof SummonDefinition.Hive hive) return hiveStats(hive, s, score, enchants);
        rows.add(new Row(HEALTH, WeaponLoreLines.damageNumber(s.health())));
        String shots = def.kind() instanceof SummonDefinition.Sentry sentry && sentry.shots() > 1
                ? " x " + sentry.shots() : "";
        rows.add(new Row(DAMAGE, WeaponLoreLines.damageNumber(s.damage()) + shots));
        rows.add(new Row(SPEED, WeaponLoreLines.cooldownLabel(attackTicks(def.kind()))));
        if (def.kind() instanceof SummonDefinition.Vanguard v && v.bolt().isPresent()) {
            rows.add(new Row(BOLT_DAMAGE, WeaponLoreLines.damageNumber(SummonVanguard.boltAmount(v, s))));
            rows.add(new Row(BOLT_SPEED, WeaponLoreLines.cooldownLabel(v.boltEveryTicks())));
        }
        return rows;
    }

    /** THE BEEHIVE (2026-12-22, H9): the hive's labels. SEAT PLACEHOLDERS 2026-12-22. */
    public static final String HIVE_HEALTH = "Hive Health: ";
    public static final String HIVE_DURATION = "Hive Duration: ";
    public static final String BEE_HEALTH = "Bee Health: ";
    public static final String BEE_DAMAGE = "Bee Damage: ";

    /**
     * H9: a hive's stat block: its health, as the cast scales it, and how long it stands, in whole seconds when whole
     * ("30s"), else to a tenth.
     */
    static List<Row> hiveStats(SummonDefinition.Hive hive, SummonStore.Summon s, int score,
                              SummonEnchants.AtCast enchants) {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(HIVE_HEALTH, WeaponLoreLines.damageNumber(s.health())));
        rows.add(new Row(HIVE_DURATION, seconds(io.github.butterflysmp.rpg.core.summon.SummonHive.lifeTicks(hive, enchants))));   // S1: with an active Swarm
        // H9, B2 (u7/be-bees): its bee, as the same cast would make it (the hive's score and enchants, B8).
        if (hive.bees().isPresent()) {
            SummonDefinition beeDef = hive.bees().get().bee();
            SummonStore.Summon bee = asCast(beeDef, score, enchants);
            rows.add(new Row(BEE_HEALTH, WeaponLoreLines.damageNumber(bee.health())));
            rows.add(new Row(BEE_DAMAGE, WeaponLoreLines.damageNumber(bee.damage())));
            rows.add(new Row(SPEED, WeaponLoreLines.cooldownLabel(attackTicks(beeDef.kind()))));
        }
        return rows;
    }

    /** Ticks as seconds: "30s" when whole, else "30.5s". */
    static String seconds(int ticks) {
        return ticks % 20 == 0 ? (ticks / 20) + "s" : String.format(java.util.Locale.ROOT, "%.1fs", ticks / 20.0);
    }

    /**
     * The ticks between two of this kind's own attacks, each the clock its goal waits on: the guard's bite
     * ({@code attack_cadence_ticks}), the sentry's burst ({@code burst_every_ticks}, from a burst's first shot), the
     * vanguard's melee ({@code melee_cadence_ticks}), the watcher's beam ({@code beam_every_ticks}).
     */
    static int attackTicks(SummonDefinition.Kind kind) {
        return switch (kind) {
            case SummonDefinition.Guard g -> g.attackCadenceTicks();
            case SummonDefinition.Sentry s -> s.burstEveryTicks();
            case SummonDefinition.Vanguard v -> v.meleeCadenceTicks();
            case SummonDefinition.Watcher w -> w.beamEveryTicks();
            case SummonDefinition.Hive h -> 0;   // a hive attacks nothing (2026-12-22); stats() never asks it
        };
    }

    /**
     * A riding ability's damage figure, or empty when it shows none: the fireball's, as {@link SummonFireball#damage}
     * computes it for this summon; the bite's is the summon's own damage (each body bitten takes {@code summon.damage()},
     * READ in {@code SummonBites}), already the {@code Summon Damage} line, so it shows none; the leap deals none.
     */
    public static Optional<String> ridingDamage(RideAbility ability, SummonDefinition def, int score,
                                                SummonEnchants.AtCast enchants) {
        // X11 (2026-12-22): and the Blaze Train's touch, as SummonTrain.damage computes it for this summon.
        if (ability == RideAbility.TRAIN) {
            return def.ride().flatMap(SummonDefinition.Ride::train)
                    .map(t -> WeaponLoreLines.damageNumber(SummonTrain.damage(asCast(def, score, enchants))));
        }
        if (ability != RideAbility.FIREBALL) return Optional.empty();
        return def.ride().flatMap(SummonDefinition.Ride::fireball)
                .map(f -> WeaponLoreLines.damageNumber(SummonFireball.damage(asCast(def, score, enchants))));
    }

    /**
     * W7 (the seat's brief of 2026-12-22): IS THIS RIDING ABILITY'S BLOCK PRINTED for an item carrying {@code enchants}?
     * The fireball's only when the item's Fireball enchant is ACTIVE at level 1 or more
     * ({@link SummonEnchants.AtCast#carriesFireball}, read by the cast's own read, so a locked or inactive Fireball shows no
     * block: SEAT PLACEHOLDER 2026-12-22). The bite and the leap are the summon's own, and always print.
     */
    public static boolean shows(RideAbility ability, SummonEnchants.AtCast enchants) {
        return switch (ability) {
            case FIREBALL -> enchants.carriesFireball();
            case TRAIN -> enchants.carriesTrain();   // X11 (2026-12-22): the Blaze Train's, only with it active
            case BITE, LEAP -> true;
        };
    }

    /**
     * A riding ability's cooldown line, in the abilities' cadence style ("Cooldown: 5.0s"), or "" for none. The
     * fireball's own clock ({@code ride.fireball.cooldown_ticks}). The bite's clock is the summon's attack period, already
     * the {@code Attack Speed} line, so it shows none here. The leap ridden has NO cooldown (Ben, 2026-12-17: "Remove the
     * cooldown on the jump while riding"; {@code SummonRides.jump} refuses it only flying or airborne, READ), so it
     * shows none: its {@code cooldown_ticks} is the wolf's own leap's only.
     */
    public static String ridingCadence(RideAbility ability, SummonDefinition def) {
        if (ability == RideAbility.TRAIN) {   // X11 (2026-12-22): its own clock, ride.train.cooldown_ticks
            return def.ride().flatMap(SummonDefinition.Ride::train)
                    .map(t -> WeaponLoreLines.cadenceLine(t.cooldownTicks(), ResourceCost.FREE)).orElse("");
        }
        if (ability != RideAbility.FIREBALL) return "";
        return def.ride().flatMap(SummonDefinition.Ride::fireball)
                .map(f -> WeaponLoreLines.cadenceLine(f.cooldownTicks(), ResourceCost.FREE)).orElse("");
    }
}
