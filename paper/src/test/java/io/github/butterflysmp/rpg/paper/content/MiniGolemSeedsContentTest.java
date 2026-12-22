package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.recipe.RecipeDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonCap;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE MINI GOLEM SEEDS AS SHIPPED (the seat's brief of 2026-12-01, G1, G2, G6 and G8). The weapon with Ben's numbers; its
 * recipe ("same recipe"); its summon, loaded by the loader, equal to exactly the numbers the file declares; every vanguard
 * refusal caused and named; the visuals exist; the scaling EXECUTED; and the cap (D6, "B"): another weapon's summon alive
 * at max 1 refuses the cast, both ways, and a recast of its own replaces.
 */
class MiniGolemSeedsContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();
    private static final Path GOLEM = CONTENT.toPath().resolve("summons/mini_golem.yml");

    @TempDir Path dir;
    private final List<String> warnings = new ArrayList<>();

    private Logger quiet() {
        Logger log = Logger.getLogger("MiniGolemSeedsContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private SummonLoader loader() {
        return new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    /** Exactly the numbers the summon file declares, each with whose it is (the file's comments). */
    static SummonDefinition shippedGolem() {
        return new SummonDefinition("mini_golem", "iron_golem", "{owner}'s Golem", 320, 50, OptionalDouble.of(0.5),
                new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20, 1.2, 60, 0.5, 20, 32, 24, 100, 0.4,
                        "mini_golem_bolt_trail", "mini_golem_shot"));
    }

    private static AbilityDefinition trigger(WeaponDefinition w, String input) {
        return w.triggers().stream().filter(t -> t.input().equals(input)).map(TriggerBinding::ability).findFirst()
                .orElseThrow(() -> new AssertionError("no " + input));
    }

    @Test
    void theWeaponLoadsWithBensNumbers_andNoWarning() {
        WeaponDefinition w = new WeaponLoader(quiet()).loadAll(new File(CONTENT, "weapons")).find("mini_golem_seeds")
                .orElseThrow(() -> new AssertionError("mini_golem_seeds did not load: " + warnings));
        assertEquals(List.of(), warnings.stream().filter(m -> m.contains("mini_golem")).toList());
        assertEquals("Mini Golem Seeds", w.displayName());
        assertEquals(WeaponClass.SUMMONER, w.weaponClass());
        assertEquals(Rarity.COMMON, w.rarity(), "BEN: 8. Common");
        assertEquals("kinetic", w.element(), "BEN: 3. Kinetic");
        assertEquals("pumpkin_seeds", w.material(), "the old game's item");
        assertEquals(0.0, w.attackDamage(), "a direct_summon weapon carries no attack (P-2)");
        AbilityDefinition right = trigger(w, "right_click");
        assertEquals(400, right.cooldownTicks(), "BEN: 20 seconds");
        assertEquals(0, right.cooldownTicks() % 4, "on the 4-tick grid");
        assertEquals("mana", right.cost().resourceId());
        assertEquals(45.0, right.cost().amount(), "BEN: 45 mana");
        assertEquals(new CastSpec.Summon("mini_golem"), right.cast());
        CastSpec.DirectSummon left = assertInstanceOf(CastSpec.DirectSummon.class, trigger(w, "left_click").cast());
        assertEquals(32.0, left.reach(), "SEAT PLACEHOLDER, the whistle's");
        assertEquals(2, w.triggers().size(), "a right and a left, nothing else");
    }

    @Test
    void theRecipe_isBensSameRecipe_aCarvedPumpkinOverFourIron() {
        var recipes = new RecipeLoader(quiet()).loadAll(new File(CONTENT, "recipes"));
        RecipeDefinition r = recipes.find("mini_golem_seeds").orElseThrow(() -> new AssertionError("no recipe: " + warnings));
        assertEquals("mini_golem_seeds", r.mints());
        assertEquals(List.of(" P ", "III", " I "), r.shape());
        assertEquals(Map.of('P', "carved_pumpkin", 'I', "iron_ingot"), r.ingredients());
        assertTrue(recipes.find("bone_whistle").isPresent(), "control: the walk loads the other recipes");
    }

    @Test
    void theSummonLoads_exactlyItsFilesNumbers() {
        SummonRegistry r = loader().loadAll(GOLEM.getParent().toFile());
        assertEquals(List.of(), warnings, "every shipped summon loads clean");
        assertEquals(shippedGolem(), r.find("mini_golem").orElseThrow());
        assertEquals(17, shippedGolem().vanguard().boltLifetimeTicks(), "20 blocks at 1.2: 17 ticks");
        for (String id : List.of("mini_golem_bolt_trail", "mini_golem_shot")) {
            assertTrue(new File(CONTENT, "visuals/" + id + ".yml").isFile(), id);
        }
    }

    /** G6 and the brief's MG1, EXECUTED at the gate's score 120: 384 health, a melee of 60, a bolt of 30. */
    @Test
    void healthAndDamageScaleByTheCastScore() {
        SummonStore.Summon at120 = SummonStore.Summon.cast(new UUID(1, 1), "mini_golem_seeds", new UUID(1, 2),
                shippedGolem(), 120, "kinetic");
        assertEquals(384.0, at120.health(), "EXECUTED: 320 x 120 / 100");
        assertEquals(60.0, at120.damage(), "EXECUTED: 50 x 120 / 100, the melee");
        assertEquals(30.0, at120.damage() * shippedGolem().vanguard().boltFraction(), "EXECUTED: 60 x 0.5, the bolt");
        assertEquals("kinetic", at120.element(), "the WEAPON's element (E1)");
    }

    /** G8: D6 stands ("B"). At max 1, a wolf or a Blaze alive refuses the seeds, and the reverse; its own replaces. */
    @Test
    void theCap_refusesAcrossWeapons_andReplacesItsOwn() {
        OptionalInt one = OptionalInt.of(1);
        for (String other : List.of("bone_whistle", "blaze_lantern")) {
            assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("mini_golem_seeds", Set.of(other), one), other);
            assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide(other, Set.of("mini_golem_seeds"), one), other);
        }
        assertEquals(SummonCap.Verdict.REPLACE, SummonCap.decide("mini_golem_seeds", Set.of("mini_golem_seeds"), one),
                "a recast replaces its own golem, at full cost (REPLACE charges)");
        assertTrue(SummonCap.Verdict.REPLACE.charges());
        assertEquals(SummonCap.Verdict.NEW, SummonCap.decide("mini_golem_seeds", Set.of(), one));
    }

    // ------------------------------------------------------------------------------------------------ the loader (G2)

    private void refuses(String yaml, String why) throws IOException {
        warnings.clear();
        Files.writeString(dir.resolve("bad.yml"), yaml);
        SummonRegistry r = loader().loadAll(dir.toFile());
        assertEquals(0, r.size(), why);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("bad.yml") && w.contains(why)), why + ": " + warnings);
    }

    /** The file with one key's line replaced (or removed, {@code value} null), comments and all kept. */
    private static String with(String key, String value) throws IOException {
        StringBuilder out = new StringBuilder();
        boolean found = false;
        for (String line : Files.readAllLines(GOLEM)) {
            if (line.startsWith(key + ":")) {
                found = true;
                if (value != null) out.append(key).append(": ").append(value).append('\n');
            } else {
                out.append(line).append('\n');
            }
        }
        if (!found) throw new IllegalStateException("the fixture has no '" + key + "' line: the row would be hollow");
        return out.toString();
    }

    @Test
    void everyVanguardRefusal_isCausedAndNamed() throws IOException {
        for (String key : SummonLoader.VANGUARD_REQUIRED) refuses(with(key, null), "'" + key + "' is missing");
        for (String key : SummonLoader.VANGUARD_VISUALS) refuses(with(key, null), "'" + key + "' is missing; it names a visual");
        refuses(with("bolt_every_ticks", "60.5"), "must be a whole number of ticks");
        refuses(with("melee_leave_radius", "11"), "a charge would end where it begins");
        refuses(with("screen_distance", "9"), "it would never stand there");
        refuses(with("give_up_range", "19"), "could never reach a mob it must attack");
        refuses(with("knock_up", "0"), "knock_up must be more than 0");
        refuses(with("kind", "turret"), "a summon is a guard, a sentry, a vanguard, a watcher or a hive");   // RESTATED 2026-12-22 (the Beehive): + the hive. RESTATED 2026-12-18 (R2): + the watcher
    }

    @Test
    void aKeyOfAnotherKind_isRefused_namingEveryKindThatHasIt() throws IOException {
        String golem = Files.readString(GOLEM);
        refuses(golem + "trigger_radius: 8\n", "declares 'trigger_radius', which only a guard has; this summon is a vanguard");
        refuses(golem + "burst_shots: 3\n", "declares 'burst_shots', which only a sentry has; this summon is a vanguard");
        refuses(Files.readString(GOLEM.resolveSibling("bone_whistle_wolf.yml")) + "melee_radius: 8\n",
                "declares 'melee_radius', which only a vanguard has; this summon is a guard");
        refuses(Files.readString(GOLEM.resolveSibling("blaze_lantern_blaze.yml")) + "guard_radius: 8\n",
                "declares 'guard_radius', which only a guard or a vanguard has; this summon is a sentry");
        refuses(Files.readString(GOLEM.resolveSibling("bone_whistle_wolf.yml")) + "bolt_speed: 1\n",
                "declares 'bolt_speed', which only a sentry or a vanguard has; this summon is a guard");
    }
}
