package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.paper.content.ShippedDurability;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import net.kyori.adventure.text.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EVERY SHIPPED GEAR ITEM'S TOOLTIP, rendered through the one function each kind's {@code applyLore} calls
 * ({@code WeaponItems.tooltip}, {@code ArmorItems.tooltip}, {@code ShieldItems.tooltip}, {@code ToolItems.tooltip},
 * {@code AccessoryLore.build}), BARE and with enchants. The order test (O4) and the report's renders both read it.
 *
 * <p>The enchanted states, and the reason for each:
 * <ul>
 *   <li>EACH POOL ENCHANT ALONE at its top level: every enchant any slot can hold (the roll's own pools,
 *       {@code TrueTooltipsConsistencyTest.poolsOf}), one at a time.
 *   <li>EVERY SLOT FILLED at its top level: per slot, the first enchant by id in that slot's pool that no earlier slot
 *       took (the convention playtest-reads L1 used, so the renders compare with L1's).
 *   <li>An accessory: AS MINTED (its declared enchants at their {@code starts_at}), and EVERY DECLARED ENCHANT at its
 *       {@code max_level}.
 * </ul>
 * The gear score is stamped at 100 on every scoreable item, so its line shows (L1's call).
 */
final class GearTooltipFixtures {

    private static final Logger LOG = Logger.getLogger(GearTooltipFixtures.class.getName());

    private GearTooltipFixtures() {}

    /** One rendered tooltip: what it is, and its lines. */
    record Rendered(String label, GearDefinition gear, EnchantState state, List<Component> lore) {}

    static final OptionalInt SCORE = OptionalInt.of(100);

    static List<ToolDefinition> tools() {
        List<ToolDefinition> tools = new ArrayList<>(new ToolLoader(LOG)
                .loadAll(new File("src/main/resources/content/tools")).all());
        tools.sort((a, b) -> a.id().compareTo(b.id()));
        assertTrue(tools.size() > 5, "CONTROL: the shipped tools loaded, " + tools.size());
        return tools;
    }

    static List<AccessoryDefinition> accessories(TrueTooltipsConsistencyTest.Content c) {
        List<AccessoryDefinition> all = new ArrayList<>(new AccessoryLoader(LOG, 100.0, c.enchants()::find)
                .loadAll(new File("src/main/resources/content/accessories"), id -> false).all());
        all.sort((a, b) -> a.id().compareTo(b.id()));
        assertTrue(all.size() >= 10, "CONTROL: the shipped accessories loaded (dev items included: the short constructor loads them), " + all.size());
        return all;
    }

    /** One enchant, active at its top level, in {@code slot}. */
    static EnchantState oneAt(int slot, String enchantId, int level) {
        return EnchantState.empty().addCandidate(slot, enchantId).withLevel(slot, 0, level).withActive(slot, 0);
    }

    /** Per slot, the first pool enchant by id no earlier slot took, at its top level: slot -> id. */
    static Map<Integer, String> everySlot(GearDefinition gear, TrueTooltipsConsistencyTest.Content c) {
        Map<Integer, String> picked = new LinkedHashMap<>();
        var gearClass = GearItems.gearClassOf(gear);
        if (gearClass == null) return picked;
        Set<String> taken = new HashSet<>();
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            List<String> pool = new ArrayList<>();
            for (EnchantRoll.Rollable r : EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(gear),
                    gear.gearElement(), ShippedDurability.has(gear, io.github.butterflysmp.rpg.paper.content.ShippedRides.shipped()), gearClass,
                    c.roster())) {
                pool.add(r.enchantId());
            }
            pool.sort(String::compareTo);
            for (String id : pool) {
                if (taken.add(id)) {
                    picked.put(slot, id);
                    break;
                }
            }
        }
        return picked;
    }

    static EnchantState stateOf(Map<Integer, String> picked, TrueTooltipsConsistencyTest.Content c) {
        // The state's columns are added in order (EnchantState refuses a gap), so a pool slot left empty is skipped and the
        // next pick takes the next column. The engine and the tooltip read effective(), never the column index.
        EnchantState s = EnchantState.empty();
        int col = 0;
        for (String id : picked.values()) {
            int top = c.enchants().find(id).orElseThrow().maxLevel();
            s = s.addCandidate(col, id).withLevel(col, 0, top).withActive(col, 0);
            col++;
        }
        return s;
    }

    /** An accessory's declared enchants, every one at its max_level, by the table's own state operations. */
    static EnchantState everyDeclaredAtTop(AccessoryDefinition a, TrueTooltipsConsistencyTest.Content c) {
        List<AccessoryEnchant> declared = a.enchants();
        EnchantState s = GuaranteedEnchant.minted(declared);
        for (int col = 0; col < declared.size(); col++) {
            int top = c.enchants().find(declared.get(col).enchantId()).orElseThrow().maxLevel();
            s = s.withLevel(col, 0, top).withActive(col, 0);
        }
        return AccessoryItems.honoured(declared, s, c.enchants());
    }

    static List<Component> tooltip(GearDefinition gear, EnchantState state, TrueTooltipsConsistencyTest.Content c) {
        return switch (gear) {
            case WeaponDefinition w -> WeaponItems.tooltip(w, c.elements(), OptionalInt.empty(), OptionalInt.empty(),
                    SCORE, state, c.enchants());
            case ArmorDefinition a -> ArmorItems.tooltip(a, state, c.enchants(), SCORE);
            case ShieldDefinition s -> ShieldItems.tooltip(s, state, c.enchants(), SCORE);
            case ToolDefinition t -> ToolItems.tooltip(t, state, c.enchants());
            case AccessoryDefinition a -> a.enchantable()
                    ? AccessoryLore.build(a, AccessoryItems.honoured(a.enchants(), state, c.enchants()), c.enchants())
                    : AccessoryLore.build(a);
        };
    }

    /** Every shipped gear item, bare, each pool enchant alone, and every slot filled (accessories: minted and top). */
    static List<Rendered> everyRendering() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(c.weapons());
        gear.addAll(c.armor());
        gear.addAll(c.shields());
        gear.addAll(tools());
        List<Rendered> out = new ArrayList<>();
        for (GearDefinition g : gear) {
            out.add(new Rendered(g.id() + " bare", g, EnchantState.empty(), tooltip(g, EnchantState.empty(), c)));
            for (String e : TrueTooltipsConsistencyTest.poolsOf(g, c)) {
                int top = c.enchants().find(e).orElseThrow().maxLevel();
                out.add(new Rendered(g.id() + " + " + e + " " + top, g, oneAt(0, e, top), tooltip(g, oneAt(0, e, top), c)));
            }
            Map<Integer, String> every = everySlot(g, c);
            if (!every.isEmpty()) {
                out.add(new Rendered(g.id() + " every slot " + every, g, stateOf(every, c), tooltip(g, stateOf(every, c), c)));
            }
        }
        for (AccessoryDefinition a : accessories(c)) {
            out.add(new Rendered(a.id() + " as minted", a, a.enchantable() ? AccessoryItems.honoured(a.enchants(), EnchantState.empty(), c.enchants()) : EnchantState.empty(), tooltip(a, EnchantState.empty(), c)));
            if (a.enchantable()) {
                out.add(new Rendered(a.id() + " every declared at top", a, everyDeclaredAtTop(a, c), tooltip(a, everyDeclaredAtTop(a, c), c)));
            }
        }
        return out;
    }
}
