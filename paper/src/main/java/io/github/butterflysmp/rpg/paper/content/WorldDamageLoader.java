package io.github.butterflysmp.rpg.paper.content;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.logging.Logger;

/**
 * {@code content/world_damage.yml}, the game-wide damage rules (PLAN-world-damage.md). Two values: Ben's void share
 * (2026-11-19, PLAN-dragon-fight.md section 1 j), the fraction of a player's MAXIMUM health one void tick takes
 * ({@code core}'s {@code VoidShare}); and Ben's PUNCH (2026-12-12, "Yes punching should do 5"), our damage dealt by a
 * player's melee hit on a mob with no weapon of ours in hand ({@code core}'s {@code Punch}). And (2026-12-14) the SPEAR
 * CHARGE's two numbers, its reference speed and its cap ({@code core}'s {@code SpearCharge.Rule}): SEAT PLACEHOLDERS, OPEN
 * FOR BEN. A refused or absent spear charge leaves a charge's landing dealing nothing of ours, as before 2026-12-14.
 *
 * <p>Each value logs its own line: {@code Loaded world damage} (the void, unchanged since it shipped) or a
 * {@code Refusing the void rule} line; and {@code Loaded punch} or a {@code Refusing the punch} line. <b>A refused or
 * absent void share leaves the void as the server's own</b> ({@code VanillaDamagePolicy} PASSes VOID); <b>a refused or
 * absent punch leaves a punch dealing nothing</b>, as before 2026-12-12. Each says so: a rule that silently did not load
 * would read exactly like one that did. The two are read independently, so one refused never refuses the other.
 */
public final class WorldDamageLoader {

    /** The parsed rules. An empty value means that rule is not ours (the void) or deals nothing (the punch). */
    public record Rules(OptionalDouble voidShare, OptionalDouble punchDamage,
                        Optional<io.github.butterflysmp.rpg.core.combat.SpearCharge.Rule> spearCharge) {

        /** Neither rule: the state before the loader runs, and when the file is absent. */
        public static Rules none() {
            return new Rules(OptionalDouble.empty(), OptionalDouble.empty(), Optional.empty());
        }
    }

    private final Logger log;

    public WorldDamageLoader(Logger log) {
        this.log = log;
    }

    public Rules load(File file) {
        if (!file.isFile()) {
            log.warning("Refusing the void rule: content/world_damage.yml is absent, so the void is the server's own"
                    + " (4 vanilla points a tick, which our store does not see).");
            log.warning("Refusing the punch: content/world_damage.yml is absent, so a punch deals nothing.");
            log.warning("Refusing the spear charge: content/world_damage.yml is absent, so a charge's landing deals nothing"
                    + " of ours.");
            return Rules.none();
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        return new Rules(voidShare(yaml, file), punchDamage(yaml, file), spearCharge(yaml, file));
    }

    private OptionalDouble voidShare(YamlConfiguration yaml, File file) {
        Object raw = yaml.get("void.share_of_max_per_tick");
        if (raw == null) {
            log.warning("Refusing the void rule: void.share_of_max_per_tick is missing from " + file.getName()
                    + ", so the void is the server's own.");
            return OptionalDouble.empty();
        }
        if (!(raw instanceof Number n) || !(n.doubleValue() > 0.0 && n.doubleValue() <= 1.0)) {
            log.warning("Refusing the void rule: void.share_of_max_per_tick is '" + raw + "' in " + file.getName()
                    + "; it must be a number in (0, 1]. The void is the server's own.");
            return OptionalDouble.empty();
        }
        double share = n.doubleValue();
        log.info(String.format(Locale.ROOT, "Loaded world damage: void takes %.2f of a player's maximum health per void"
                + " tick, defence bypassed; mobs unchanged", share));
        return OptionalDouble.of(share);
    }

    /** Ben, 2026-12-12: "Yes punching should do 5." A finite number above 0. */
    private OptionalDouble punchDamage(YamlConfiguration yaml, File file) {
        Object raw = yaml.get("punch.damage");
        if (raw == null) {
            log.warning("Refusing the punch: punch.damage is missing from " + file.getName()
                    + ", so a punch deals nothing.");
            return OptionalDouble.empty();
        }
        if (!(raw instanceof Number n) || !(n.doubleValue() > 0.0) || !Double.isFinite(n.doubleValue())) {
            log.warning("Refusing the punch: punch.damage is '" + raw + "' in " + file.getName()
                    + "; it must be a finite number above 0. A punch deals nothing.");
            return OptionalDouble.empty();
        }
        double damage = n.doubleValue();
        log.info(String.format(Locale.ROOT, "Loaded punch: %.2f of our damage, flat, on a mob hit with no weapon of ours"
                + " in hand", damage));
        return OptionalDouble.of(damage);
    }

    /**
     * The spear charge's reference speed and cap (2026-12-14; SEAT PLACEHOLDERS, OPEN FOR BEN). Both finite numbers above
     * 0, read together: one refused refuses the charge, and a charge's landing then deals nothing of ours.
     */
    private Optional<io.github.butterflysmp.rpg.core.combat.SpearCharge.Rule> spearCharge(YamlConfiguration yaml,
                                                                                          File file) {
        Object reference = yaml.get("spear_charge.reference_speed");
        Object cap = yaml.get("spear_charge.cap");
        if (reference == null || cap == null) {
            log.warning("Refusing the spear charge: spear_charge." + (reference == null ? "reference_speed" : "cap")
                    + " is missing from " + file.getName() + ", so a charge's landing deals nothing of ours.");
            return Optional.empty();
        }
        for (Object[] named : new Object[][] {{"reference_speed", reference}, {"cap", cap}}) {
            if (!(named[1] instanceof Number n) || !(n.doubleValue() > 0.0) || !Double.isFinite(n.doubleValue())) {
                log.warning("Refusing the spear charge: spear_charge." + named[0] + " is '" + named[1] + "' in "
                        + file.getName() + "; it must be a finite number above 0. A charge's landing deals nothing of ours.");
                return Optional.empty();
            }
        }
        var rule = new io.github.butterflysmp.rpg.core.combat.SpearCharge.Rule(((Number) reference).doubleValue(),
                ((Number) cap).doubleValue());
        log.info(String.format(Locale.ROOT, "Loaded spear charge: one full-bar jab at %.2f blocks a second of closing"
                + " speed, never more than %.2f jabs; one jab on a part of a multi-part body", rule.referenceSpeed(), rule.cap()));
        return Optional.of(rule);
    }
}
