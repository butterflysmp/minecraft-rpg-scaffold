package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * WHICH SHIPPED WEAPON TRIGGERS WEAR, BY NAME, BEFORE AND AFTER THE BREACHER'S {@code wears: true} (Ben, 2026-12-19: "Yes,
 * the Breacher should wear one a shot"; the seat's G1). "Wears" is {@link CastExecutor#charges}: the hook that charges a
 * use runs for it. BEFORE is the rule as it stood ({@link DamagePayload#isBasicAttack} alone); AFTER is the rule as it is.
 * The only difference is the Breacher's {@code right_click}: the Dragon's Breath, the Skreel Spear's Pounce and every other
 * literal-damage trigger are unchanged.
 */
class WeaponWearsContentTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();
    private Logger log;

    @BeforeEach
    void captureWarnings() {
        log = Logger.getLogger("WeaponWearsContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private WeaponRegistry shipped() throws IOException {
        int copied = 0;
        try (var files = Files.list(Path.of("src", "main", "resources", "content", "weapons"))) {
            for (Path f : files.toList()) {
                if (!f.toString().endsWith(".yml")) continue;
                Files.copy(f, dir.resolve(f.getFileName()));
                copied++;
            }
        }
        WeaponRegistry registry = new WeaponLoader(log).loadAll(dir.toFile());
        assertTrue(copied > 20, "CONTROL: the shipped weapons were copied, " + copied);
        assertEquals(copied, registry.size(), "every shipped weapon loaded: " + warnings);
        return registry;
    }

    private static TreeSet<String> triggers(WeaponRegistry registry, java.util.function.Predicate<TriggerBinding> keep) {
        TreeSet<String> out = new TreeSet<>();
        for (WeaponDefinition w : registry.all()) {
            for (TriggerBinding t : w.triggers()) if (keep.test(t)) out.add(t.ability().id());
        }
        return out;
    }

    /**
     * THE SET, BY NAME: 33 triggers (READ off this test's first run, 2026-12-19, on u4/s-wear-gaps, then written down). Every
     * entry but {@code breacher/right_click} is a basic attack, which wore before this change.
     */
    static final List<String> WEARING = List.of(
            "boltor/right_click", "bone_club/jump_attack", "bone_club/left_click", "bow/draw", "breacher/right_click",
            "broken_bottle/left_click", "copper_spear/left_click", "copper_sword/left_click", "crossbow/right_click",
            "diamond_spear/left_click", "diamond_sword/left_click", "dragons_plume/draw", "gilded_bow/draw",
            "gilded_crossbow/right_click", "gilded_slingshot/draw", "golden_spear/left_click", "golden_sword/left_click",
            "iron_spear/left_click", "iron_sword/left_click", "locust/right_click", "netherite_spear/left_click",
            "netherite_sword/left_click", "revenant_repeater/right_click", "short_bow/draw", "skreel_spear/left_click",
            "slingshot/draw", "soul_knife/left_click", "stone_spear/left_click", "stone_sword/left_click",
            "whisper_of_the_void/draw", "withered_shortbow/draw", "wooden_spear/left_click", "wooden_sword/left_click");

    @Test
    void exactlyTheseShippedTriggersWearAndOnlyTheBreachersShotIsNew() throws IOException {
        WeaponRegistry registry = shipped();
        TreeSet<String> before = triggers(registry, t -> DamagePayload.isBasicAttack(t.ability().onHit()));
        TreeSet<String> after = triggers(registry, t -> CastExecutor.charges(t.ability()));
        TreeSet<String> all = triggers(registry, t -> true);
        assertTrue(all.size() > after.size(), "CONTROL: some shipped triggers do not wear");

        assertEquals(new TreeSet<>(WEARING), after, "the shipped triggers that wear");
        TreeSet<String> added = new TreeSet<>(after);
        added.removeAll(before);
        TreeSet<String> lost = new TreeSet<>(before);
        lost.removeAll(after);
        assertEquals(List.of("breacher/right_click"), List.copyOf(added), "the one trigger that wears now and did not");
        assertEquals(List.of(), List.copyOf(lost), "no trigger that wore stops wearing");
    }

    /** The key reached the definition, both answers, on shipped files: the Breacher's shot carries it, nothing else does. */
    @Test
    void onlyTheBreachersShotAuthorsTheKey() throws IOException {
        WeaponRegistry registry = shipped();
        assertEquals(List.of("breacher/right_click"), List.copyOf(triggers(registry, t -> t.ability().wears())));
        assertFalse(registry.find("dragons_breath").orElseThrow().triggers().stream().anyMatch(t -> t.ability().wears()),
                "the Dragon's Breath does not wear, on purpose (its file says so)");
        assertFalse(registry.find("skreel_spear").orElseThrow().triggers().stream()
                .anyMatch(t -> CastExecutor.charges(t.ability()) && !DamagePayload.isBasicAttack(t.ability().onHit())),
                "the Skreel Spear's Pounce does not wear");
        assertTrue(warnings.isEmpty(), "shipped content is silent: " + warnings);
    }

    private static String crossbow(String wearsLine) {
        return "id: fixture\nelement: kinetic\nrarity: common\nclass: ranger\nmaterial: crossbow\nranger_type: crossbow\n"
                + "quiver_size: 2\nreload_ticks: 60\n"
                + "triggers:\n  right_click:\n    cooldown_ticks: 20\n" + wearsLine
                + "    cast:\n      type: ray\n      range: 12\n"
                + "    on_hit:\n      - type: damage\n        amount: 6\n        element: kinetic\n";
    }

    private WeaponRegistry loadOne(String yaml) throws IOException {
        Files.writeString(dir.resolve("fixture.yml"), yaml, StandardCharsets.UTF_8);
        return new WeaponLoader(log).loadAll(dir.toFile());
    }

    @Test
    void theKeyArrivesTrueAndItsAbsenceIsFalse() throws IOException {
        assertTrue(loadOne(crossbow("    wears: true\n")).find("fixture").orElseThrow()
                .trigger("right_click").orElseThrow().ability().wears());
        assertFalse(loadOne(crossbow("")).find("fixture").orElseThrow()
                .trigger("right_click").orElseThrow().ability().wears());
        assertTrue(warnings.isEmpty(), "wears is a known trigger key: " + warnings);
    }

    /**
     * A {@code wears:} that is not a boolean refuses the file, by name, as a weapon's {@code dev_item} does. No shipped file
     * reaches this arm; only this test does, by authoring the bad value.
     */
    @Test
    void aWearsThatIsNotABooleanRefusesTheFileByName() throws IOException {
        WeaponRegistry registry = loadOne(crossbow("    wears: yes please\n"));
        assertTrue(registry.find("fixture").isEmpty(), "the file is refused");
        assertTrue(warnings.stream().anyMatch(w -> w.equals("Skipping malformed weapon 'fixture.yml': weapon 'fixture'"
                + " trigger 'right_click' has wears: yes please; it must be true or false")), "named: " + warnings);
    }
}
