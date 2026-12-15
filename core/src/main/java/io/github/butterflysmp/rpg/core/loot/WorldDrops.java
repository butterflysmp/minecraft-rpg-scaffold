package io.github.butterflysmp.rpg.core.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.DoubleSupplier;

/**
 * THE WORLD DROP DECISION (the seat's loot brief, W2, W3 and W8, 2026-12-15). Pure: the rules, one event and a source
 * of draws in [0, 1) give the rules that landed. The paper hooks mint those for the player they found.
 *
 * <p><b>Each rule is its own roll</b>, one draw per applicable rule per event, in the file's order, landing when the draw
 * is below its chance. Two rules of one source are independent: both can land. <b>The cascade is not used.</b>
 *
 * <p>Nothing lands, and no draw is taken, when no player was found, or when a dying mob is one of our custom mobs
 * (it carries a {@code mob_id}), whatever vanilla type it is built on.
 */
public final class WorldDrops {

    private WorldDrops() {}

    /** The draw that lands every applicable rule: {@code /rpg loot land} feeds it, so it runs the real decision. */
    public static final DoubleSupplier EVERY_RULE_LANDS = () -> 0.0;

    public static List<WorldDropRule> decide(List<WorldDropRule> rules, WorldDropEvent event, DoubleSupplier random) {
        if (!event.playerFound()) return List.of();
        if (event.kind() == WorldDropKind.MOB_DEATH && event.carriesOurMobId()) return List.of();
        List<WorldDropRule> landed = new ArrayList<>();
        for (WorldDropRule rule : rules) {
            if (!rule.appliesTo(event.kind(), event.key())) continue;
            if (random.getAsDouble() < rule.chance()) landed.add(rule);
        }
        return List.copyOf(landed);
    }

    /**
     * Every source the rules name, sorted: {@code kind:key} for a death or a chest, {@code barter} for the barter. The
     * Loaded line counts these.
     */
    public static List<String> sources(List<WorldDropRule> rules) {
        TreeSet<String> out = new TreeSet<>();
        for (WorldDropRule r : rules) {
            if (r.kind() == WorldDropKind.BARTER) {
                out.add(r.kind().key());
            } else {
                for (String key : r.on()) out.add(r.kind().key() + ":" + key);
            }
        }
        return List.copyOf(out);
    }
}
