package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.BuildRules;
import io.github.butterflysmp.rpg.core.build.Loadout;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GUNSLINGER'S FILES (update 8 piece l, C1, C2 and C7, 2026-12-24): Ben's numbers, the pool that offers it, its two visuals. */
class GunslingerContentTest {

    private static final File CONTENT = new File("src/main/resources/content");

    @TempDir
    Path dir;
    private Logger log;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("GunslingerContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private static String shipped(String file) throws IOException {
        return Files.readString(new File(CONTENT, file).toPath(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private AbilityRegistry abilities(String yaml) throws IOException {
        Files.writeString(dir.resolve("gunslinger.yml"), yaml, StandardCharsets.UTF_8);
        return new AbilityLoader(log).loadAll(dir.toFile());
    }

    @Test
    void bensNumbers() throws IOException {
        AbilityDefinition a = abilities(shipped("abilities/gunslinger.yml")).find("gunslinger").orElseThrow(() -> new AssertionError(warnings));
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals("<white>Gunslinger</white>", a.displayName());
        assertEquals("kinetic", a.element(), "BEN: \"New Kinetic Ranger Ability\"");
        assertEquals(600, a.cooldownTicks(), "BEN: \"30 seconds cooldown\"");
        assertEquals("mana", a.cost().resourceId());
        assertEquals(40, a.cost().amount(), "BEN: \"costs 40 mana\"");
        assertEquals(new CastSpec.RapidFire(120, 0.5, "gunslinger_cast", "gunslinger_end"), a.cast(), "BEN: \"lasts 6 seconds\", \"by 50%\"");
        assertTrue(a.onHit().isEmpty());
        assertEquals(List.of("Increases rate of fire of all ranged weapons by 50% for 6 seconds."), a.description());
        assertFalse(shipped("abilities/gunslinger.yml").contains("flavor:"), "no flair line");
    }

    @Test
    void bothNumbersAreRequired_andJudged() throws IOException {
        String yaml = shipped("abilities/gunslinger.yml");
        for (String key : List.of("duration_ticks", "bonus")) {
            warnings.clear();
            String without = yaml.lines().filter(l -> !l.trim().startsWith(key + ":")).reduce("", (x, y) -> x + y + "\n");
            assertTrue(abilities(without).find("gunslinger").isEmpty(), key);
            assertTrue(warnings.stream().anyMatch(w -> w.contains(key)), key + " " + warnings);
        }
        for (String[] bad : new String[][] {{"duration_ticks: 120", "duration_ticks: 0"}, {"bonus: 0.5", "bonus: 0"}}) {
            assertTrue(yaml.contains(bad[0]), "CONTROL");
            assertTrue(abilities(yaml.replace(bad[0], bad[1])).find("gunslinger").isEmpty(), bad[1]);
        }
    }

    @Test
    void onlyTheStonesOwnCastMayBeOne() throws IOException {
        String volley = shipped("abilities/gunslinger.yml").replace("  type: rapid_fire\n  duration_ticks: 120", """
                  type: volley
                  windup_ticks: 0
                  shots: 2
                  interval_ticks: 4
                  of:
                    type: rapid_fire
                    duration_ticks: 120
                    bonus: 0.5
                """.stripTrailing());
        assertTrue(abilities(volley).find("gunslinger").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("cannot repeat cast type 'rapid_fire'")), warnings.toString());

        warnings.clear();
        AbilityRegistry registry = abilities(shipped("abilities/gunslinger.yml"));
        var aspect = new AspectDefinition("a", "A", List.of(), "gunslinger", List.of(), List.of(), List.of(),
                new AspectDefinition.Recast("gunslinger", 1, 20));
        assertEquals(Optional.of("its recast's follow-up 'gunslinger' is a 'type: rapid_fire' cast, which only the Ability"
                + " Stone's own cast starts"), AspectLoader.recastRefusal(aspect, new PoolRegistry(), registry::find));

        Path other = Files.createDirectories(dir.resolve("other"));
        Files.writeString(other.resolve("fast_blade.yml"), """
                id: fast_blade
                element: fire
                rarity: common
                class: melee
                triggers:
                  right_click:
                    cooldown_ticks: 20
                    cast:
                      type: rapid_fire
                      duration_ticks: 120
                      bonus: 0.5
                    on_hit: []
                """, StandardCharsets.UTF_8);
        assertTrue(new WeaponLoader(log).loadAll(other.toFile()).find("fast_blade").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("binds a 'type: rapid_fire' cast to 'right_click'")), warnings.toString());

        Path enchants = Files.createDirectories(dir.resolve("enchants"));
        Files.writeString(enchants.resolve("faster.yml"), """
                display_name: "X"
                max_level: 1
                effect: grant_trigger
                class: universal
                weapon: lapis_staff
                grant_trigger:
                  input: left_click
                  ability:
                    cooldown_ticks: 20
                    cast:
                      type: rapid_fire
                      duration_ticks: 120
                      bonus: 0.5
                """, StandardCharsets.UTF_8);
        var weapons = new WeaponLoader(log).loadAll(new File(CONTENT, "weapons"));
        warnings.clear();
        assertTrue(EnchantLoader.withWeapons(log, e -> true, weapons::find, false).loadAll(enchants.toFile()).find("faster").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("grant_trigger: a 'type: rapid_fire' cast is cast only by the"
                + " Ability Stone")), warnings.toString());
    }

    /** The shipped pools, with every shipped fragment and aspect resolved, so no cell is skipped. */
    private PoolRegistry pools() {
        var abilities = new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
        var fragments = new FragmentLoader(log, status -> true).loadAll(new File(CONTENT, "fragments"));
        var aspects = new AspectLoader(log).loadAll(new File(CONTENT, "aspects"));
        return new PoolLoader(log).loadAll(new File(CONTENT, "builds"), id -> abilities.find(id).isPresent(),
                id -> fragments.find(id).isPresent(), id -> aspects.find(id).map(AspectDefinition::target),
                id -> fragments.find(id).map(io.github.butterflysmp.rpg.core.build.FragmentDefinition::target));
    }

    /** Every Ranger offers it, in either slot; no class's or element's default holds it, and no other class's pool does. */
    @Test
    void everyRangerMayPickIt_andNoDefaultMoved() {
        PoolRegistry pools = pools();
        List<String> rangers = new ArrayList<>();
        int others = 0;
        for (PoolDefinition pool : pools.all()) {
            Loadout d = pool.defaultLoadout();
            String where = pool.cell().toString();
            assertFalse(d.active1().equals("gunslinger") || d.active2().equals("gunslinger"), where);
            if (!pool.cell().classId().equals("ranger")) {
                assertFalse(pool.actives().contains("gunslinger"), where);
                others++;
                continue;
            }
            rangers.add(pool.cell().elementId() + " " + pool.actives() + " default [" + d.active1() + ", " + d.active2() + "]");
        }
        assertEquals(6 * 3, others, "CONTROL: every other cell was asked");
        assertEquals(List.of(
                "fire [solar_lance, recall, gunslinger] default [recall, solar_lance]",
                "nature [placeholder_active_a_nature, recall, gunslinger] default [recall, placeholder_active_a_nature]",
                "undead [placeholder_active_a_undead, recall, gunslinger] default [recall, placeholder_active_a_undead]",
                "void [placeholder_active_a_void, recall, gunslinger] default [recall, placeholder_active_a_void]",
                "water [placeholder_active_a_water, recall, gunslinger] default [recall, placeholder_active_a_water]",
                "wither [placeholder_active_a_wither, recall, gunslinger] default [recall, placeholder_active_a_wither]"),
                rangers.stream().sorted().toList());
    }

    @Test
    void eitherSlotTakesIt() {
        PoolRegistry pools = pools();
        int picked = 0;
        for (PoolDefinition pool : pools.all()) {
            if (!pool.cell().classId().equals("ranger")) continue;
            Loadout d = pool.defaultLoadout();
            var now = new LoadoutResolution.Equipped(d.ultimate(), d.active1(), d.active2(), true);
            for (LoadoutSlot slot : List.of(LoadoutSlot.ACTIVE_1, LoadoutSlot.ACTIVE_2)) {
                assertTrue(BuildRules.choices(pool, slot).contains("gunslinger"));
                var after = BuildRules.pick(pool, now, slot, "gunslinger").orElseThrow();
                assertEquals(slot == LoadoutSlot.ACTIVE_1 ? new BuildRules.Picked(d.ultimate(), "gunslinger", d.active2())
                        : new BuildRules.Picked(d.ultimate(), d.active1(), "gunslinger"), after, pool.cell() + " " + slot);
                picked++;
            }
        }
        assertEquals(12, picked, "CONTROL: six Rangers, two slots");
    }

    @Test
    void onlyGunslingerUsesTheType_andItsVisualsAreWhiteDustAndOneBorrowedSound() throws IOException {
        List<String> using = new ArrayList<>();
        try (var files = Files.walk(CONTENT.toPath())) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                if (Files.readString(p, StandardCharsets.UTF_8).matches("(?s).*\\n\\s*type:\\s*rapid_fire\\b.*")) {
                    using.add(p.getFileName().toString());
                }
            }
        }
        assertEquals(List.of("gunslinger.yml"), using);
        for (String id : List.of("gunslinger_cast", "gunslinger_end")) {
            String v = shipped("visuals/" + id + ".yml");
            assertTrue(v.contains("particle: DUST\n    color: [255, 255, 255]\n"), id);
            assertEquals(1, v.split("- type: sound", -1).length - 1, id);
            assertTrue(v.contains("key: block.note_block.pling"), id);
        }
        assertTrue(shipped("visuals/skreel_spear_full.yml").contains("key: block.note_block.pling"), "whose sound it borrows");
    }
}
