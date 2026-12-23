package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.FragmentDefinition;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import io.github.butterflysmp.rpg.storage.BuildMigrations;
import io.github.butterflysmp.rpg.storage.CellLoadout;
import io.github.butterflysmp.rpg.storage.PlayerBuild;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SHATTER STEP ON EVERY MAGE (Update 7, 2026-12-21). Ben: "Shatter step should be available on all mage elements"; asked how,
 * "Replaces a placeholder, equipped (Recommended)" and "Second Step only (Recommended)"; asked about saved builds, "Swap in
 * Shatter Step (Recommended)".
 *
 * <p>Through the SHIPPED content and the real loaders. The Mage cells are walked from the pool registry, never from a
 * hand-written list: every Mage cell offers Shatter Step and equips it on the left by default, offers Second Step, and lists
 * no {@code placeholder_active_a_*}; only the Fire Mage offers Purify and the Ember Step fragment. And the saved-build step
 * ({@code BuildMigrations} v4 -&gt; v5) reaches exactly the Mage cells that lost their placeholder, and what it writes is
 * what those pools now offer, so the slot resolves to Shatter Step and not to an empty one.
 */
class MageShatterStepContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000000f");

    private record Shipped(AbilityRegistry abilities, PoolRegistry pools, List<String> warnings) {}

    /** The loaders in RpgPlugin.onEnable's order, as AllPairsContentTest loads them. */
    private static Shipped load() {
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getLogger("MageShatterStepContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= java.util.logging.Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        AbilityRegistry abilities = new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
        var fragments = new FragmentLoader(log, name -> true).loadAll(new File(CONTENT, "fragments"));
        var aspects = new AspectLoader(log).loadAll(new File(CONTENT, "aspects"));
        PoolRegistry pools = new PoolLoader(log).loadAll(new File(CONTENT, "builds"),
                id -> abilities.find(id).isPresent(), id -> fragments.find(id).isPresent(),
                id -> aspects.find(id).map(AspectDefinition::target),
                id -> fragments.find(id).map(FragmentDefinition::target));
        return new Shipped(abilities, pools, warnings);
    }

    /** Every Mage cell the registry holds; fails loudly when it finds none, or fewer than the six elements. */
    private static List<PoolDefinition> mages(Shipped s) {
        assertEquals(List.of(), s.warnings(), "no pool file was skipped");
        List<PoolDefinition> mages = s.pools().all().stream().filter(p -> p.cell().classId().equals("mage")).toList();
        assertEquals(6, mages.size(), "CONTROL: the walk sees all six Mage cells: " + mages);
        return mages;
    }

    @Test
    void everyMageOffersShatterStepOnTheLeftByDefault_andSecondStep() {
        for (PoolDefinition pool : mages(load())) {
            String where = pool.cell().toString();
            assertTrue(pool.actives().contains("shatter_step"), where + " " + pool.actives());
            assertEquals("shatter_step", pool.defaultLoadout().active1(), where + ": left click");
            assertTrue(pool.aspects().contains("second_step"), where + " " + pool.aspects());
        }
    }

    @Test
    void onlyTheFireMageOffersPurifyAndTheEmberStepFragment() {
        int fire = 0;
        for (PoolDefinition pool : mages(load())) {
            boolean isFire = pool.cell().elementId().equals("fire");
            if (isFire) fire++;
            assertEquals(isFire, pool.actives().contains("purify"), pool.cell() + " " + pool.actives());
            assertEquals(isFire, pool.fragments().contains("fragment_ember_step"), pool.cell() + " " + pool.fragments());
        }
        assertEquals(1, fire, "CONTROL: the Fire Mage was among them");
    }

    @Test
    void noMageListsAFirstPlaceholderActive() {
        for (PoolDefinition pool : mages(load())) {
            assertTrue(pool.actives().stream().noneMatch(id -> id.startsWith("placeholder_active_a_")), pool.cell() + " " + pool.actives());
            assertFalse(pool.defaultLoadout().active2().startsWith("placeholder_active_a_"), pool.cell().toString());
        }
    }

    /**
     * THE SAVED-BUILD STEP REACHES EXACTLY THE CELLS THAT LOST THEIR PLACEHOLDER. Those are the Mage cells, from the
     * registry, still on placeholders: each offers its {@code placeholder_active_b_<element>} (the pair's survivor), and
     * its {@code placeholder_active_a_<element>} is a loaded ability (other classes still list it) that this pool no longer
     * offers. The Fire Mage, which never had a placeholder, is not among them.
     */
    @Test
    void theStepsElementsAreTheMagesThatLostTheirPlaceholder() {
        Shipped s = load();
        Set<String> lost = mages(s).stream()
                .filter(p -> p.actives().contains("placeholder_active_b_" + p.cell().elementId()))
                .map(p -> p.cell().elementId())
                .filter(e -> s.abilities().find(BuildMigrations.removedMagePlaceholder(e)).isPresent())
                .filter(e -> !s.pools().find("mage", e).orElseThrow().actives().contains(BuildMigrations.removedMagePlaceholder(e)))
                .collect(Collectors.toSet());
        assertEquals(5, lost.size(), "CONTROL: five, the Fire Mage never had one: " + lost);
        assertEquals(lost, BuildMigrations.MAGES_GAINING_SHATTER_STEP);
    }

    /**
     * A SAVED BUILD, CARRIED, RESOLVES TO SHATTER STEP. For each Mage cell from the registry that lost its placeholder: a v4
     * build saving it on the left (and the cell's right default) comes out of the step equipping Shatter Step on the left,
     * through LoadoutResolution, which reads an unoffered id as EMPTY. Without the step the left slot is that hole.
     */
    @Test
    void aSavedPlaceholderResolvesToShatterStepAfterTheStep() {
        Shipped s = load();
        int checked = 0;
        for (PoolDefinition pool : mages(s)) {
            String e = pool.cell().elementId();
            if (e.equals("fire")) continue;
            String right = pool.defaultLoadout().active2();
            PlayerBuild v4 = new PlayerBuild(4, PLAYER, List.of(new CellLoadout("mage", e, pool.defaultLoadout().ultimate(),
                    Arrays.asList(BuildMigrations.removedMagePlaceholder(e), right), null, null)));
            CellLoadout carried = BuildMigrations.migrate(v4).loadout("mage", e).orElseThrow();
            LoadoutResolution.Equipped equipped = LoadoutResolution.resolve(pool, Optional.of(new LoadoutResolution.Saved(
                    carried.ultimate(), carried.actives().get(0), carried.actives().get(1))));
            assertEquals(Optional.of("shatter_step"), equipped.idFor(LoadoutSlot.ACTIVE_1), e);
            assertEquals(Optional.of(right), equipped.idFor(LoadoutSlot.ACTIVE_2), e);
            checked++;
        }
        assertEquals(5, checked, "CONTROL: every non-fire Mage was visited");
    }

    /** Every other class's cell that still lists a {@code placeholder_active_a_*}, walked from the registry, keeps it. */
    @Test
    void anotherClassesSavedPlaceholderIsKept() {
        Shipped s = load();
        int checked = 0;
        for (PoolDefinition pool : s.pools().all()) {
            if (pool.cell().classId().equals("mage")) continue;
            for (String id : pool.actives()) {
                if (!id.startsWith("placeholder_active_a_")) continue;
                CellLoadout saved = new CellLoadout(pool.cell().classId(), pool.cell().elementId(), null,
                        Arrays.asList(id, null), null, null);
                assertEquals(List.of(saved), BuildMigrations.migrate(new PlayerBuild(4, PLAYER, List.of(saved))).cells(),
                        pool.cell() + " " + id);
                checked++;
            }
        }
        assertEquals(15, checked, "CONTROL: four Melee, five Ranger and six Summoner cells still list one");
    }
}
