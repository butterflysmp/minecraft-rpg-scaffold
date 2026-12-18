package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.build.CellKey;
import io.github.butterflysmp.rpg.core.build.Loadout;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B1 to B3 (the seat's groundwork brief, 2026-12-15; ST5 widened). An ability file may now PARSE a Strength cost; after the
 * pools load it is kept only if a pool offers it and every pool offering it is class: melee. Fixtures only: no shipped
 * ability changes its cost (B3).
 */
class AbilityStrengthCostLoadTest {

    @TempDir
    Path dir;

    private Logger log;
    private List<String> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("AbilityStrengthCostLoadTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private void ability(String id, String costYaml) throws IOException {
        Files.writeString(dir.resolve(id + ".yml"), "id: " + id + "\nelement: fire\ncooldown_ticks: 20\n" + costYaml
                + "cast:\n  type: self\non_hit: []\n", StandardCharsets.UTF_8);
    }

    private static PoolDefinition pool(String classId, String ultimate) {
        return new PoolDefinition(new CellKey(classId, "fire"), classId, List.of(ultimate), List.of("a", "b"),
                new Loadout(ultimate, "a", "b"));
    }

    private static PoolRegistry pools(PoolDefinition... defs) {
        PoolRegistry r = new PoolRegistry();
        for (PoolDefinition d : defs) r.register(d);
        return r;
    }

    private static final String STRENGTH_70 = "cost:\n  resource: strength\n  amount: 70\n";

    /** B1: an ability file now parses a Strength cost (the judgement is after the pools). */
    @Test
    void b1_anAbilityFileParsesAStrengthCost() throws IOException {
        ability("melee_ult", STRENGTH_70);
        AbilityRegistry loaded = new AbilityLoader(log).loadAll(dir.toFile());
        assertEquals(new ResourceCost(ResourceCost.STRENGTH, 70), loaded.find("melee_ult").orElseThrow().cost());
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    /** B1: offered by melee pools only, it is kept, and the registry is returned as it was. */
    @Test
    void b1_offeredOnlyByMeleeIsKept() throws IOException {
        ability("melee_ult", STRENGTH_70);
        AbilityLoader loader = new AbilityLoader(log);
        AbilityRegistry loaded = loader.loadAll(dir.toFile());
        assertSame(loaded, loader.refuseStrengthOutsideMelee(loaded, pools(pool("melee", "melee_ult"))));
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    /** B1: offered also by a ranger pool, it is refused by name and leaves the registry; a mana ability beside it stays. */
    @Test
    void b1_offeredAlsoByANonMeleePoolIsRefusedAndLeaves() throws IOException {
        ability("melee_ult", STRENGTH_70);
        ability("mana_ult", "cost:\n  amount: 20\n");
        AbilityLoader loader = new AbilityLoader(log);
        AbilityRegistry kept = loader.refuseStrengthOutsideMelee(loader.loadAll(dir.toFile()),
                pools(pool("melee", "melee_ult"), new PoolDefinition(new CellKey("ranger", "fire"), "r",
                        List.of("melee_ult", "mana_ult"), List.of("a", "b"), new Loadout("mana_ult", "a", "b"))));
        assertTrue(kept.find("melee_ult").isEmpty());
        assertTrue(kept.find("mana_ult").isPresent(), "mana is any pool's");
        assertEquals(List.of("Refusing ability 'melee_ult.yml': ability 'melee_ult' costs strength, which only a Melee"
                + " ability may (ST5): pool ranger/fire offers it and is not class: melee"), warnings);
    }

    /** B1: offered by no pool, it is refused and says so. */
    @Test
    void b1_offeredByNoPoolIsRefused() throws IOException {
        ability("orphan", STRENGTH_70);
        AbilityLoader loader = new AbilityLoader(log);
        AbilityRegistry kept = loader.refuseStrengthOutsideMelee(loader.loadAll(dir.toFile()), pools(pool("melee", "other")));
        assertTrue(kept.find("orphan").isEmpty());
        assertEquals(List.of("Refusing ability 'orphan.yml': ability 'orphan' costs strength, which only a Melee ability"
                + " may (ST5): no pool offers it"), warnings);
    }

    /** B2: an aspect's replace_cost and an enchant's ability still parse through parseCost, which still refuses Strength. */
    @Test
    void b2_theAspectAndEnchantParseStillRefusesStrength() throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(STRENGTH_70.replace("cost:\n  ", "").replace("\n  ", "\n"));
        var thrown = assertThrows(IllegalArgumentException.class, () -> AbilitySchema.parseCost(y));
        assertEquals("a cost of 'strength' is accepted only on a class: melee weapon's trigger", thrown.getMessage());
        String aspect = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/content/AspectLoader.java"));
        String enchant = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/content/EnchantLoader.java"));
        String abilities = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/content/AbilityLoader.java"));
        assertTrue(aspect.contains("AbilitySchema.parseCost(s.getConfigurationSection(\"replace_cost\"))"));
        assertTrue(enchant.contains("AbilitySchema.parseCost(a.getConfigurationSection(\"cost\"))"));
        assertTrue(abilities.contains("AbilitySchema.parseAbilityCost(s.getConfigurationSection(\"cost\"))")
                && !abilities.contains("AbilitySchema.parseCost("), "the ability file, and only it, takes the widened parse");
    }
}
