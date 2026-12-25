package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.SweepShare;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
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
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Weapons load through the same fail-soft contract as abilities: a malformed file is
 * logged, named, and skipped, and every other weapon still loads. These tests pin that,
 * plus the two decisions of Phase 1: element defaults to kinetic, rarity to common, and
 * a trigger parses as an ability body through the shared AbilitySchema.
 */
class WeaponLoaderTest {

    @TempDir
    Path dir;

    private Logger log;
    private List<LogRecord> warnings;

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("WeaponLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) {
                if (record.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(record);
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private void write(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
    }

    private WeaponRegistry load() {
        return new WeaponLoader(log).loadAll(new File(dir.toString()));
    }

    private String warningText() {
        return String.join("\n", warnings.stream().map(LogRecord::getMessage).toList());
    }

    private static final String VALID = """
            id: ironblade
            element: kinetic
            rarity: common
            class: melee
            triggers:
              left_click:
                cooldown_ticks: 10
                cast:
                  type: melee
                  reach: 3.5
                  arc_degrees: 120
                on_hit:
                  - type: damage
                    amount: 8
                    element: kinetic
            """;

    @Test
    void loadsAValidWeaponAndSynthesizesTheTriggerId() throws IOException {
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size());
        WeaponDefinition weapon = registry.find("ironblade").orElseThrow();
        assertEquals("kinetic", weapon.element());
        assertEquals(Rarity.COMMON, weapon.rarity());
        assertEquals(WeaponClass.MELEE, weapon.weaponClass());

        TriggerBinding binding = weapon.trigger("left_click").orElseThrow();
        AbilityDefinition ability = binding.ability();
        assertEquals("ironblade/left_click", ability.id(), "the cooldown key must be (weapon, input)");
        assertInstanceOf(CastSpec.Melee.class, ability.cast());
        assertEquals(ResourceCost.FREE, ability.cost(), "no cost section means free");
        var damage = assertInstanceOf(EffectSpec.Damage.class, ability.onHit().get(0));
        assertEquals(8, damage.amount(), 1e-9);
        assertTrue(warnings.isEmpty(), warningText());
    }

    /**
     * A trigger's cast is the shared AbilitySchema, so any cast type an ability supports works
     * in a weapon trigger unchanged -- including `dash`, which dash triggers lean on. This
     * pins that shared-grammar guarantee: if a weapon-specific cast path ever crept back in and
     * hardcoded a subset, `dash` in a trigger would break and this reddens.
     */
    @Test
    void loadsADashCastInATrigger() throws IOException {
        write("dash_fixture.yml", """
                id: dash_fixture
                element: kinetic
                class: mage
                triggers:
                  left_click:
                    cast:
                      type: dash
                      distance: 12
                      speed: 1.6
                      lift: 0.4
                    on_hit:
                      - type: damage
                        amount: 8
                        element: fire
                """);

        WeaponRegistry registry = load();

        TriggerBinding binding = registry.find("dash_fixture").orElseThrow().trigger("left_click").orElseThrow();
        var dash = assertInstanceOf(CastSpec.Dash.class, binding.ability().cast());
        assertEquals(12, dash.distance(), 1e-9);
        assertEquals(0.4, dash.lift(), 1e-9);
        assertTrue(warnings.isEmpty(), warningText());
    }

    @Test
    void elementDefaultsToKineticWhenOmitted() throws IOException {
        write("plainsword.yml", """
                id: plainsword
                class: melee
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);

        WeaponRegistry registry = load();

        assertEquals("kinetic", registry.find("plainsword").orElseThrow().element());
        assertTrue(warnings.isEmpty(), warningText());
    }

    @Test
    void rarityDefaultsToCommonWhenOmitted() throws IOException {
        write("plainsword.yml", """
                id: plainsword
                element: kinetic
                class: melee
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);

        assertEquals(Rarity.COMMON, load().find("plainsword").orElseThrow().rarity());
        assertTrue(warnings.isEmpty(), warningText());
    }

    @Test
    void unknownRarityIsSkippedNotCrashed() throws IOException {
        write("aaa_shiny.yml", """
                id: shiny
                element: kinetic
                rarity: mythic
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size(), "the valid weapon must still load");
        assertTrue(warningText().contains("aaa_shiny.yml"), warningText());
        assertTrue(warningText().contains("mythic"), warningText());
    }

    /** class is REQUIRED: a weapon that omits it is skipped and named, not silently defaulted. */
    @Test
    void missingClassIsSkippedNotCrashed() throws IOException {
        write("aaa_classless.yml", """
                id: classless
                element: kinetic
                rarity: common
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size(), "the valid weapon still loads");
        assertTrue(warningText().contains("aaa_classless.yml"), warningText());
        assertTrue(warningText().contains("class"), warningText());
        // Mutation: default the loader's missing class to MELEE -> the classless weapon loads -> reddens.
    }

    /** An unknown class value skips-and-names, exactly like a bad rarity. (Its fixture was class: summoner until SUMMONER landed, 2026-11-24.) */
    @Test
    void unknownClassIsSkippedNotCrashed() throws IOException {
        write("aaa_summon.yml", """
                id: summon
                element: kinetic
                class: summoners
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size());
        assertTrue(warningText().contains("aaa_summon.yml"), warningText());
        assertTrue(warningText().contains("summoners"), warningText());
    }

    /** A trigger's authored name and description carry into the ability for the tooltip. */
    @Test
    void triggerNameAndDescriptionLoad() throws IOException {
        write("named.yml", """
                id: named
                element: fire
                class: mage
                triggers:
                  right_click:
                    name: "Fireball"
                    description:
                      - "Hurl a bursting ember."
                      - "Scorches all it catches."
                    cast:
                      type: projectile
                    on_hit:
                      - type: damage
                        amount: 12
                        element: fire
                """);

        WeaponRegistry registry = load();

        assertTrue(warnings.isEmpty(), warningText());
        var ability = registry.find("named").orElseThrow().trigger("right_click").orElseThrow().ability();
        assertEquals("Fireball", ability.displayName());
        assertEquals(List.of("Hurl a bursting ember.", "Scorches all it catches."), ability.description());
    }

    /** A scalar description: is a content mistake -- getStringList drops it, so the loader warns, named. */
    @Test
    void scalarDescriptionWarnsButStillLoads() throws IOException {
        write("scalar.yml", """
                id: scalar
                element: fire
                class: mage
                triggers:
                  right_click:
                    name: "Bolt"
                    description: "this should have been a list"
                    cast:
                      type: projectile
                    on_hit:
                      - type: damage
                        amount: 8
                        element: fire
                """);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size(), "a scalar description is cosmetic -- the weapon still loads");
        assertTrue(warningText().contains("scalar.yml") || warningText().contains("description"), warningText());
        assertTrue(registry.find("scalar").orElseThrow().trigger("right_click").orElseThrow()
                .ability().description().isEmpty(), "the dropped scalar leaves an empty description");
    }

    /**
     * A misspelled element no longer skips the weapon. Element is a content id now, carried
     * by the loader and validated by ContentValidator at boot -- a bad value warns, it does
     * not lose the weapon.
     */
    @Test
    void anUnknownElementValueStillLoads() throws IOException {
        write("plasmasword.yml", """
                id: plasmasword
                element: plasma
                class: melee
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size());
        assertEquals("plasma", registry.find("plasmasword").orElseThrow().element(), "carried as-is");
        assertTrue(warnings.isEmpty(), warningText());
    }

    /** attack_damage is optional: a ranged/costed weapon (bow, staff) has no melee and declares none. */
    @Test
    void attackDamageDefaultsToZeroWhenOmitted() throws IOException {
        write("plainsword.yml", """
                id: plainsword
                element: kinetic
                class: melee
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);

        assertEquals(0, load().find("plainsword").orElseThrow().attackDamage(), 1e-9,
                "no attack_damage field -> 0 (no melee stat)");
        assertTrue(warnings.isEmpty(), warningText());
    }

    /** A negative attack_damage is a content bug: WeaponDefinition rejects it, so the file is skipped
     *  and named, exactly like any other malformed weapon -- not silently loaded as a heal-on-hit. */
    @Test
    void aNegativeAttackDamageIsSkippedNotCrashed() throws IOException {
        write("aaa_cursed.yml", """
                id: cursed
                element: kinetic
                class: melee
                attack_damage: -5
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: weapon_damage
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size(), "the valid weapon still loads");
        assertTrue(warningText().contains("aaa_cursed.yml"), warningText());
        assertTrue(warningText().contains("attack_damage"), warningText());
        // Mutation: drop the attackDamage < 0 guard in WeaponDefinition -> the cursed weapon loads -> reddens.
    }


    /**
     * attack_speed is optional in general -- a ranged or costed weapon has no melee cadence to
     * state, and 0 is the "not declared" reading the reconciler treats as absent.
     */
    @Test
    void attackSpeedDefaultsToZeroWhenOmittedOnAWeaponWithNoMeleeBasic() throws IOException {
        write("plainbow.yml", """
                id: plainbow
                element: kinetic
                class: ranger
                ranger_type: crossbow
                material: crossbow
                quiver_size: 5
                reload_ticks: 40
                attack_damage: 6
                triggers:
                  right_click:
                    cooldown_ticks: 15
                    cast:
                      type: projectile
                    on_hit:
                      - type: weapon_damage
                        element: kinetic
                """);

        assertEquals(0, load().find("plainbow").orElseThrow().attackSpeed(), 1e-9,
                "no attack_speed field -> 0, and a ranged basic attack needs none");
        assertTrue(warnings.isEmpty(), warningText());
    }

    /**
     * But a weapon whose basic hit VANILLA delivers must declare one, and the file is skipped and
     * named if it does not.
     *
     * This guard exists because the failure is otherwise SILENT and was measured: with no authored
     * speed nothing writes the wielder's attack-speed attribute, so it sits at the player base 4.0
     * -- a 5-tick charge period inside a 10-tick i-frame window, where every allowed swing is
     * already fully charged and AttackCharge is dead code. The weapon would load, mint, swing, and
     * deal damage; only the feel would be quietly wrong. A named skip is much the better failure.
     */
    @Test
    void aVanillaDrivenMeleeWeaponWithNoAttackSpeedIsSkippedRatherThanSilentlyWrong() throws IOException {
        write("aaa_speedless.yml", """
                id: speedless
                element: kinetic
                class: melee
                attack_damage: 8
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: weapon_damage
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size(), "the valid weapon still loads");
        assertTrue(warningText().contains("aaa_speedless.yml"), warningText());
        assertTrue(warningText().contains("attack_speed"), warningText());
        // Mutation: drop the vanilla-driven-melee guard in WeaponDefinition -> the speedless weapon
        // loads and swings at the bare-fist 4.0 -> reddens.
    }

    /**
     * The same weapon WITHOUT a vanilla-driven melee trigger loads fine at speed 0 -- proving the
     * guard keys on the trigger shape and not merely on being class: melee. Same file, same class,
     * same attack_damage; only the payload differs (a literal, so an ability rather than a basic
     * attack), and that flips the verdict.
     */
    @Test
    void aMeleeClassWeaponWithNoBasicAttackNeedsNoSpeed() throws IOException {
        write("ritualblade.yml", """
                id: ritualblade
                element: kinetic
                class: melee
                attack_damage: 8
                triggers:
                  left_click:
                    cooldown_ticks: 20
                    cast:
                      type: melee
                    on_hit:
                      - type: damage
                        amount: 8
                        element: kinetic
                """);

        assertEquals(0, load().find("ritualblade").orElseThrow().attackSpeed(), 1e-9);
        assertTrue(warnings.isEmpty(), warningText());
        // Mutation: widen the guard to any class: melee weapon -> this is skipped -> reddens.
    }

    /** A negative attack_speed is a content bug, rejected like a negative attack_damage. */
    @Test
    void aNegativeAttackSpeedIsSkippedNotCrashed() throws IOException {
        write("aaa_backwards.yml", """
                id: backwards
                element: kinetic
                class: melee
                attack_damage: 8
                attack_speed: -1.6
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: weapon_damage
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        assertEquals(1, load().size(), "the valid weapon still loads");
        assertTrue(warningText().contains("aaa_backwards.yml"), warningText());
        assertTrue(warningText().contains("attack_speed"), warningText());
        // Mutation: drop the attackSpeed < 0 guard -> it loads, and the reconciler writes a negative
        // speed onto the player -> reddens.
    }

    /** The sweep fraction parses off the file, like the two stats beside it. */
    @Test
    void aDeclaredSweepIsReadFromTheFile() throws IOException {
        write("blade.yml", """
                id: blade
                element: kinetic
                class: melee
                attack_damage: 8
                attack_speed: 1.6
                sweep: 0.5
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: weapon_damage
                        element: kinetic
                """);

        assertEquals(0.5, load().find("blade").orElseThrow().sweep(), 1e-9);
        // Mutation: read the key under any other name -> the default 0 wins, the weapon silently
        // stops sweeping, and nothing anywhere reports it -> reddens.
    }

    /** Absent means no sweep -- the reason this field is not a migration for an operator's files. */
    @Test
    void sweepDefaultsToNoneWhenOmitted() throws IOException {
        write("ironblade.yml", VALID);

        assertEquals(SweepShare.NONE, load().find("ironblade").orElseThrow().sweep(),
                "a weapon file with no sweep key loads and simply does not sweep");
        assertTrue(warnings.isEmpty(), warningText());
        // Mutation: default the key to 0.5, or make it required -> an operator's already-edited
        // weapon file either sweeps unasked or is REJECTED on the next restart, which is exactly the
        // Stage 2 attack_speed migration this field was shaped to avoid -> reddens.
    }

    /** A negative sweep is a content bug, rejected and named like a negative attack_speed. */
    @Test
    void aNegativeSweepIsSkippedNotCrashed() throws IOException {
        write("aaa_inverted.yml", """
                id: inverted
                element: kinetic
                class: melee
                attack_damage: 8
                attack_speed: 1.6
                sweep: -0.5
                triggers:
                  left_click:
                    cast:
                      type: melee
                    on_hit:
                      - type: weapon_damage
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        assertEquals(1, load().size(), "the valid weapon still loads");
        assertTrue(warningText().contains("aaa_inverted.yml"), warningText());
        assertTrue(warningText().contains("sweep"), warningText());
        // Mutation: drop the sweep < 0 guard -> it loads and every swept mob is HEALED by the swing
        // -> reddens.
    }

    /**
     * A sweep on a weapon with no melee basic is named, not silently ignored -- and the rest of the
     * content still loads, which is the whole argument for a per-file skip over a boot failure.
     */
    @Test
    void aSweepOnAWeaponWithNoMeleeBasicIsSkippedAndNamed() throws IOException {
        write("aaa_sweepy_bow.yml", """
                id: sweepy_bow
                element: kinetic
                class: ranger
                material: bow
                sweep: 0.5
                triggers:
                  right_click:
                    cast:
                      type: projectile
                    on_hit:
                      - type: damage
                        amount: 6
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        assertEquals(1, load().size(), "the valid weapon still loads");
        assertTrue(warningText().contains("aaa_sweepy_bow.yml"), warningText());
        assertTrue(warningText().contains("sweep"), warningText());
        // Mutation: drop the cross-field guard -> the bow loads carrying a sweep that nothing will
        // ever read, and the author is never told it does nothing -> reddens.
    }
    @Test
    void aWeaponWithNoTriggersSectionIsSkippedNotCrashed() throws IOException {
        write("aaa_bare.yml", """
                id: bare
                element: kinetic
                rarity: common
                class: melee
                """);
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size());
        assertTrue(warningText().contains("aaa_bare.yml"), warningText());
        assertTrue(warningText().contains("triggers"), warningText());
    }

    @Test
    void aTriggerWithAnUnknownCastTypeIsSkippedNotCrashed() throws IOException {
        write("aaa_warp.yml", """
                id: warp
                element: kinetic
                class: melee
                triggers:
                  left_click:
                    cast:
                      type: teleport
                    on_hit:
                      - type: damage
                        amount: 5
                        element: kinetic
                """);
        write("ironblade.yml", VALID);

        WeaponRegistry registry = load();

        assertEquals(1, registry.size());
        assertTrue(warningText().contains("aaa_warp.yml"), warningText());
        assertTrue(warningText().contains("teleport"), warningText());
    }

    @Test
    void everyFileBrokenStillBootsWithZeroWeapons() throws IOException {
        write("a.yml", "id: a\nelement: kinetic\n");            // no triggers -> skipped
        write("b.yml", "id: b\nelement: fire\ntriggers:\n  left_click:\n    cast:\n      type: teleport\n"); // unknown cast -> skipped

        WeaponRegistry registry = assertDoesNotThrow(this::load);

        assertEquals(0, registry.size());
        assertEquals(3, warnings.size(), "two file warnings plus the summary");
    }

    @Test
    void missingDirectoryYieldsEmptyRegistry() {
        var registry = new WeaponLoader(log).loadAll(new File(dir.toFile(), "does_not_exist"));
        assertEquals(0, registry.size());
    }

    /**
     * The content we actually ship, parsed by the loader we actually run.
     *
     * <p>REPOINTED 2026-11-21 from {@code ironblade} (a dev weapon, deleted that day) to {@code iron_sword}, the shipped
     * sword whose shape is ironblade's basic attack (iron_sword.yml's header). Every assertion is unchanged but the id.
     */
    @Test
    void bundledIronSwordContentLoads() throws IOException {
        try (var in = getClass().getResourceAsStream("/content/weapons/iron_sword.yml")) {
            assertNotNull(in, "bundled iron_sword is missing from the classpath");
            Files.write(dir.resolve("iron_sword.yml"), in.readAllBytes());
        }

        WeaponRegistry registry = load();

        assertTrue(warnings.isEmpty(), warningText());
        assertEquals(1, registry.size());
        WeaponDefinition weapon = registry.find("iron_sword").orElseThrow();
        assertEquals("kinetic", weapon.element());
        assertEquals(Rarity.COMMON, weapon.rarity());
        assertEquals(WeaponClass.MELEE, weapon.weaponClass(), "iron_sword declares class melee");
        assertEquals("iron_sword/left_click", weapon.trigger("left_click").orElseThrow().ability().id());

        // The melee damage is a STAT: a top-level attack_damage, and a weapon_damage on_hit that
        // reads it (no literal amount buried in the effect). This locks the SHAPE of that promotion
        // on the shipped file. The magnitude is balance and deliberately floats -- but > 0 is not
        // decorative: the WeaponDamage check below holds for attack_damage: 0 too, which would be a
        // sword that reads as a basic attack and deals nothing.
        assertTrue(weapon.attackDamage() > 0,
                "iron_sword declares a melee damage stat for its weapon_damage swing to read");
        var swing = weapon.trigger("left_click").orElseThrow().ability().onHit().get(0);
        var weaponDamage = assertInstanceOf(EffectSpec.WeaponDamage.class, swing,
                "the swing deals weapon_damage (the caster's stat), not a literal Damage");
        assertEquals("kinetic", weaponDamage.element());

        // The SWEEP fraction is authored on the shipped blade. Half, so a bystander takes half of
        // whatever the primary took -- the number the boot gate reads as "a real reward for a big
        // swing, not an instant clear".
        assertEquals(0.5, weapon.sweep(), 1e-9, "iron_sword declares a sweep fraction");
        // Mutation: revert the swing to `type: damage` / drop attack_damage -> reddens.
    }

    // bundledEmberbladeContentLoads DELETED 2026-11-21 with emberblade (a dev weapon). It pinned, on a SHIPPED file, a
    // free melee left-click and a costed (mana) right-click projectile on ONE weapon. No shipped weapon has that shape
    // now, so that rule died with the weapon; the shape in memory is still exercised by core's WeaponServiceTest.

    /**
     * The shipped bow: a non-sword material, and a free right-click projectile shot.
     *
     * <p>REPOINTED 2026-11-21 from {@code hunters_bow} (a dev weapon, deleted that day) to {@code short_bow}, the shipped
     * bow with the same three properties (right_click, free, a projectile weapon_damage basic). Two things hunters_bow
     * had and short_bow does not are no longer pinned here: NO quiver (short_bow authors quiver_size 8), and a
     * weapon_damage BEHIND a leading visual (short_bow's is first). CORRECTED 2026-11-21: this said "dragons_plume's draw
     * trigger is now the shipped case", and that is FALSE. The Plume's draw puts its visual in on_cast, and its on_hit
     * opens with weapon_damage. No shipped weapon has the shape now; it is pinned in memory only, by core's
     * DamagePayloadTest.aVisualAheadOfAWeaponDamageDoesNotShadowIt.
     */
    @Test
    void bundledShortBowContentLoads() throws IOException {
        try (var in = getClass().getResourceAsStream("/content/weapons/short_bow.yml")) {
            assertNotNull(in, "bundled short_bow is missing from the classpath");
            Files.write(dir.resolve("short_bow.yml"), in.readAllBytes());
        }

        WeaponRegistry registry = load();

        assertTrue(warnings.isEmpty(), warningText());
        assertEquals(1, registry.size());
        WeaponDefinition weapon = registry.find("short_bow").orElseThrow();
        assertEquals("bow", weapon.material(), "a non-sword weapon");
        assertEquals(WeaponClass.RANGER, weapon.weaponClass(), "the bow is a ranger weapon");

        // NO SWEEP, and this is how a non-blade has none: by omitting the key, not by appearing on
        // some hard-coded exclusion list. WeaponDefinition would in fact REFUSE to load this file if
        // it declared one, since a projectile trigger has no vanilla-driven melee swing to sweep from.
        assertEquals(SweepShare.NONE, weapon.sweep(), "the bow declares no sweep");

        // The shot is on its DRAW since the Ranger rework (PR D, 2026-12-05; it was right_click),
        // free (the Ranger economy), and a projectile (the ranged trigger).
        assertTrue(weapon.trigger("left_click").isEmpty(), "no left-click binding: left-click is free");
        var shot = weapon.trigger("draw").orElseThrow().ability();
        assertTrue(weapon.trigger("right_click").isEmpty(), "a bow's right-click is its draw");
        assertEquals(ResourceCost.FREE, shot.cost(), "the shot is free -- the bow carries the damage");
        assertInstanceOf(CastSpec.Projectile.class, shot.cast());
        // The fire rate (cooldown_ticks) is deliberately NOT asserted: it is pure balance, and no
        // bound is defensible either, since the old ability_stone dev weapon (since deleted) shipped cooldown_ticks: 0. The three
        // properties this block is about -- on right_click, free, projectile -- are the three above.

        // The shot is a STAT-READING basic attack, not a literal: an attack_damage stat on the
        // weapon, and a weapon_damage payload that reads it back. This is what makes a "+N Ranged
        // Damage" modifier have something to grip, and what earns the shot attack-speed scaling.
        //
        // The magnitude floats, but > 0 is load-bearing rather than decorative: DamagePayload maps a
        // WeaponDamage effect to WEAPON_STAT regardless of the number (isBasicAttack passes 0.0
        // outright), so the two assertions below would BOTH still pass on attack_damage: 0 -- a bow
        // that renders as a basic attack, gets attack-speed scaled, and deals nothing.
        assertTrue(weapon.attackDamage() > 0, "short_bow declares a ranged damage stat to read");
        assertTrue(DamagePayload.isBasicAttack(shot.onHit()),
                "the bow's shot must be a basic attack");
        assertEquals(DamagePayload.DamageSource.WEAPON_STAT,
                DamagePayload.of(shot.onHit(), weapon.attackDamage()).orElseThrow().source(),
                "the amount comes from the stat, not a literal amount: in content");
        assertFalse(weapon.flavor().isEmpty(), "the bow authors flavour");
    }

    /**
     * The shipped staff: a costed right-click projectile -- the Mage's commit primary.
     *
     * <p>REPOINTED 2026-11-21: this was ember_staff (a blaze_rod), a dev weapon deleted that day on Ben's word. flint_staff
     * is the costed fire staff now, on a stick.
     */
    @Test
    void bundledFlintStaffContentLoads() throws IOException {
        try (var in = getClass().getResourceAsStream("/content/weapons/flint_staff.yml")) {
            assertNotNull(in, "bundled flint_staff is missing from the classpath");
            Files.write(dir.resolve("flint_staff.yml"), in.readAllBytes());
        }

        WeaponRegistry registry = load();

        assertTrue(warnings.isEmpty(), warningText());
        WeaponDefinition weapon = registry.find("flint_staff").orElseThrow();
        assertEquals("stick", weapon.material(), "a staff, not a sword or a bow");
        assertEquals(WeaponClass.MAGE, weapon.weaponClass(), "the staff is a mage weapon");

        // COSTED, unlike the bow's free shot -- the Mage spends mana to deal damage.
        var shot = weapon.trigger("right_click").orElseThrow().ability();
        assertEquals("mana", shot.cost().resourceId());
        assertTrue(shot.cost().amount() > 0, "the bolt is costed, not free");   // magnitude is balance
        assertInstanceOf(CastSpec.Projectile.class, shot.cast());
    }

    /**
     * WHICH right-click presses are basic attacks -- the fact RpgListeners.onRightClick keys on when
     * it decides whether a refused press earns chat feedback.
     *
     * The bow's shot is a basic attack, so a rejected shot is SILENT: it is bound to right_click
     * only so that binding suppresses the vanilla draw, and spamming fire is attacking, not casting.
     * The staff's Bolt is a costed ability, so a rejected press still says "On cooldown for Xs" --
     * a deliberate special deserves an answer.
     *
     * Pinned here because the listener itself is boot-witnessed. If someone later converts
     * ember_staff to a weapon_damage basic attack (the open Mage decision in NEXT.md), this reddens
     * and makes them notice they have also just silenced the staff's feedback.
     *
     * REPOINTED 2026-11-21: the bow was hunters_bow and is now short_bow; emberblade's Fireball (a costed right-click on
     * a MELEE weapon) left with emberblade, a dev weapon deleted that day. The staff carries the costed half alone.
     * And the staff was ember_staff (deleted 2026-11) until feat/ember-staff-deleted the same day; it is flint_staff now,
     * whose Fire Bolt is the same shape (a costed literal damage, not a weapon_damage basic attack). The sentence above
     * about converting "ember_staff" now applies to flint_staff.
     */
    @Test
    void onlyTheBowsShotIsABasicAttack() throws IOException {
        for (String id : List.of("short_bow", "flint_staff")) {
            try (var in = getClass().getResourceAsStream("/content/weapons/" + id + ".yml")) {
                assertNotNull(in, "bundled " + id + " is missing from the classpath");
                Files.write(dir.resolve(id + ".yml"), in.readAllBytes());
            }
        }

        WeaponRegistry registry = load();
        assertTrue(warnings.isEmpty(), warningText());
        assertEquals(2, registry.size(), "both weapons must load, or the rest of this proves nothing");

        assertTrue(DamagePayload.isBasicAttack(registry.find("short_bow").orElseThrow().trigger("draw").orElseThrow()
                        .ability().onHit()),
                "the bow's shot is a basic attack -- a refused shot must be silent");
        assertFalse(isBasicAttackOnRightClick(registry, "flint_staff"),
                "the staff's Bolt is a costed ability -- it keeps its feedback");
    }

    private static boolean isBasicAttackOnRightClick(WeaponRegistry registry, String weaponId) {
        return DamagePayload.isBasicAttack(registry.find(weaponId).orElseThrow()
                .trigger("right_click").orElseThrow().ability().onHit());
    }

    // ------------------------------------------------------------------ the unknown-key warning

    /**
     * A MISSPELLED KEY IS READ BY NOBODY, SO NO VALUE GUARD CAN SEE IT.
     *
     * <p>This is the hole the quiver opened and the reason the check exists. Every other guard in
     * this pipeline validates a value that WAS read -- {@code WeaponDefinition} refuses a negative
     * quiver, a reload with nothing to reload, a magazine that can never be refilled. None of them
     * can fire here: {@code s.getInt("quivver_size", NO_QUIVER)} simply returns the default, the file
     * loads perfectly cleanly, and the only symptom is a crossbow that turns out to have no magazine
     * at all.
     *
     * <p>CAUSES the condition rather than asserting the arm exists: a real file with a real typo,
     * through the real {@code loadAll}, with the warning read back by its text. The weapon is also
     * asserted to LOAD and to have no quiver, because the warning alone would not prove the
     * fail-soft half -- a check that skipped the file would be worse than the typo.
     */
    @Test
    void aMisspelledKeyWarnsByNameAndTheWeaponStillLoads() throws IOException {
        write("crossbow.yml", VALID.replace("id: ironblade", "id: crossbow\nquivver_size: 8"));

        WeaponRegistry registry = load();

        assertTrue(warningText().contains("quivver_size"), warningText());
        assertTrue(warningText().contains("crossbow"), "the warning must NAME the file: " + warningText());
        WeaponDefinition weapon = registry.find("crossbow").orElseThrow();
        assertFalse(weapon.hasQuiver(), "and the consequence: the typo silently produced no magazine");
    }

    /**
     * THE POSITIVE CONTROL, and without it the row above proves much less than it looks.
     *
     * <p>A check that warned about EVERY key would pass the typo test just as convincingly. So a
     * weapon authoring the full legitimate schema -- every key {@code parse} reads, plus the
     * redundant {@code id} -- must draw no warning at all. This is also what catches a key present in
     * {@code parse} but missing from {@code KNOWN_KEYS}, which is the hand-maintained set's one real
     * failure mode.
     */
    @Test
    void aWeaponAuthoringTheWholeSchemaDrawsNoUnknownKeyWarning() throws IOException {
        write("full.yml", """
                id: full
                display_name: "Full"
                element: kinetic
                rarity: common
                class: ranger
                ranger_type: crossbow
                material: crossbow
                attack_damage: 0
                attack_speed: 0
                sweep: 0
                quiver_size: 3
                reload_ticks: 7
                craft_result: diamond
                flavor:
                  - "Every key, spelled correctly."
                triggers:
                  right_click:
                    name: "Shot"
                    description:
                      - "Every trigger key, spelled correctly."
                    cooldown_ticks: 14
                    cost:
                      resource: mana
                      amount: 10
                    cast:
                      type: ray
                      range: 30
                    on_cast:
                      - type: visual
                        visual_id: lapis_cast
                    on_hit:
                      - type: damage
                        amount: 4
                        element: kinetic
                """);

        WeaponRegistry registry = load();

        // The trigger block authors all SEVEN of TRIGGER_KEYS, so this is the positive control for
        // both levels at once -- a check that warned about every key would fail here, at either
        // depth.
        assertTrue(warnings.isEmpty(), "the legitimate schema must be silent: " + warningText());
        WeaponDefinition weapon = registry.find("full").orElseThrow();
        assertTrue(weapon.hasQuiver());
        assertEquals(3, weapon.quiverSize());
        assertEquals(7, weapon.reloadTicks());
    }

    /**
     * A MISSPELLED KEY INSIDE A TRIGGER, WHICH IS THE LAYER THAT MATTERS MORE.
     *
     * <p>{@code s.getKeys(false)} is not recursive, so the top-level check cannot see this at all.
     * And the key at risk is the worst one in the schema: <b>{@code cooldown_ticks} IS the weapon's
     * fire rate.</b> Misspell it and the weapon fires at the default cadence with a tooltip that
     * reads correctly and nothing anywhere reporting a problem -- "silently wrong rather than
     * visibly broken" in its sharpest form.
     *
     * <p>This is why the check was extended BEFORE {@code quiver_stone.yml} is authored rather than
     * after. That file is a brand-new hand-written trigger block whose whole job is to yield the
     * held-right-click repeat-rate measurement; a silently-ignored key in it would still be a valid
     * weapon, just one measuring a different configuration than it claims to -- a control succeeding
     * for the wrong reason, on the single artifact whose number slice C depends on.
     *
     * <p>The warning must name the TRIGGER as well as the weapon, or a file with several triggers
     * sends the reader hunting.
     */
    @Test
    void aMisspelledKeyInsideATriggerWarnsAndNamesTheTrigger() throws IOException {
        write("crossbow.yml", VALID
                .replace("id: ironblade", "id: crossbow")
                .replace("    cooldown_ticks: 10", "    cooldwon_ticks: 10"));

        WeaponRegistry registry = load();

        assertTrue(warningText().contains("cooldwon_ticks"), warningText());
        assertTrue(warningText().contains("left_click"),
                "the warning must name the TRIGGER, not just the weapon: " + warningText());
        assertTrue(warningText().contains("crossbow"), warningText());
        // And the consequence, which is the whole reason this is worth a warning: the weapon loads
        // and fires, at a cadence nobody chose.
        assertEquals(0, registry.find("crossbow").orElseThrow()
                        .trigger("left_click").orElseThrow().ability().cooldownTicks(),
                "the misspelling silently left the fire rate at the default");
    }

    /**
     * KNOWN_KEYS AND THE KEYS {@code parse} ACTUALLY READS MUST BE THE SAME SET, BOTH WAYS.
     *
     * <p>The three behavioural rows around this one cannot see a STALE entry -- a key left in
     * KNOWN_KEYS after {@code parse} stopped reading it. Authoring such a key then warns nothing and
     * does nothing, <b>which is the exact defect this guard exists to prevent, reintroduced by the
     * guard's own staleness.</b> Measured rather than reasoned: a bogus {@code "sweap"} entry passed
     * all 33 rows in silence. The typo row uses a deliberate misspelling and is unaffected; the other
     * two assert SILENCE, and a stale entry produces silence.
     *
     * <p>So the set is checked against the source that consumes it. <b>Matched on the READ pattern
     * {@code s.getX("key")} rather than on the bare literal</b>, and that is load-bearing: every key
     * also appears inside the KNOWN_KEYS declaration itself, so a plain "is this string in the file"
     * check would be satisfied by the declaration and pass for every entry however stale -- a control
     * that succeeds for the wrong reason.
     *
     * <p>{@code s.} is also what separates the two axes: top-level reads go through {@code s}, while
     * trigger-level reads go through {@code t}, and only the former are in scope here.
     *
     * <p>On {@code DamageSignatureTest}'s idiom -- a condition that would otherwise be invisible at
     * the point where it is broken, written where it WILL be seen, in a red build.
     */
    @Test
    void knownKeysAndTheKeysParseActuallyReadsAreTheSameSet() throws IOException {
        Path source = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg",
                "paper", "content", "WeaponLoader.java");
        assertTrue(Files.isRegularFile(source), "source not found at " + source.toAbsolutePath());
        String raw = Files.readString(source, StandardCharsets.UTF_8);

        // COMMENTS MUST GO BEFORE ANYTHING IS MATCHED, and this is not defensive tidying -- the
        // first version of this test FAILED because of it. KNOWN_KEYS' own javadoc explains the
        // hazard using a worked example, `s.getInt("quivver_size", NO_QUIVER)`, and the scan
        // dutifully reported `quivver_size` as a key the loader reads. This repository makes that
        // shape the NORM rather than an edge case: its javadocs quote their own call sites
        // constantly, which CLAUDE.md records as the reason a mutation target usually appears twice.
        // A source scan that does not strip prose is reading documentation as if it were code.
        String text = raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");

        // AND THE STRIPPER NEEDS ITS OWN CONTROL, because a stripper that silently did nothing
        // returns the whole file and every assertion below still runs -- on the unstripped text,
        // which is the state that just failed. `{@code` appears only inside javadoc.
        assertTrue(text.length() < raw.length(), "comment stripping removed nothing");
        assertFalse(text.contains("{@code"), "javadoc survived the strip; the scan would read prose");

        // TWO LEVELS, TWO NAMESPACES, TWO SCANS. The receiver is the discriminator and it is the
        // only one available: top-level reads go through `s`, trigger-level reads through `t`, and
        // both happen in this one file. Merging the sets would make `cast:` legal at the top level
        // and `material:` legal inside a trigger, so they are checked apart.
        Set<String> readTopLevel = keysReadVia("s", text);
        Set<String> readTrigger = keysReadVia("t", text);

        // A scan that discovers nothing reads exactly like a scan that found everything in order.
        assertFalse(readTopLevel.isEmpty(), "no s.getX(\"...\") reads found -- measured nothing");
        assertFalse(readTrigger.isEmpty(), "no t.getX(\"...\") reads found -- measured nothing");

        // `id` is the one legitimate member of KNOWN_KEYS that parse never reads: it comes from the
        // FILENAME, and every shipped file writes it redundantly, so without it every weapon warns.
        // Exempted by name so the exemption is a decision rather than a hole. TRIGGER_KEYS needs no
        // such exemption -- a trigger's input is the section NAME, not a key inside it.
        Set<String> declaredTopLevel = new java.util.TreeSet<>(WeaponLoader.KNOWN_KEYS);
        assertTrue(declaredTopLevel.remove("id"), "KNOWN_KEYS must carry 'id' -- files all author it");

        // `ammo` is the one key parse reads only to REFUSE (F3, 2026-12-23), so it is no known key. Exempted by name, as `id` is.
        assertTrue(readTopLevel.remove("ammo"), "parse must look for 'ammo', to refuse it");
        assertFalse(declaredTopLevel.contains("ammo"), "and it is not a key a weapon may carry");

        assertEquals(declaredTopLevel, readTopLevel,
                "KNOWN_KEYS and the top-level keys parse reads have diverged. Entries here but never "
                        + "read are STALE and silently re-open the hole this guard closes; keys read "
                        + "but not listed warn on legitimate content.");
        assertEquals(new java.util.TreeSet<>(WeaponLoader.TRIGGER_KEYS), readTrigger,
                "TRIGGER_KEYS and the trigger keys parse reads have diverged -- the same hazard as "
                        + "above, one layer down, where cooldown_ticks lives.");
    }

    /** Keys read off {@code receiver} in already-comment-stripped source. */
    private static Set<String> keysReadVia(String receiver, String strippedSource) {
        Set<String> found = new java.util.TreeSet<>();
        Matcher m = Pattern.compile("\\b" + receiver + "\\.(?:get|is)\\w*\\(\"([a-z_]+)\"")
                .matcher(strippedSource);
        while (m.find()) found.add(m.group(1));
        return found;
    }

    /**
     * AND THE SHIPPED FILES THEMSELVES MUST BE SILENT, which neither row above can establish.
     *
     * <p>Both of those use fixtures written by this test, so they prove the check behaves on inputs
     * it was designed against. They cannot tell anyone whether the check is about to warn on every
     * boot about nine real weapons -- and a guard that cries wolf on legitimate content is one that
     * gets muted, then removed. The real files are the population; the fixtures are the sample.
     */
    @Test
    void everyShippedWeaponFileIsSilentUnderTheUnknownKeyCheck() throws IOException {
        Path shipped = Path.of("src", "main", "resources", "content", "weapons");
        assertTrue(Files.isDirectory(shipped), "shipped weapons not found at " + shipped.toAbsolutePath());

        int copied = 0;
        try (var files = Files.list(shipped)) {
            for (Path file : files.toList()) {
                if (!file.toString().endsWith(".yml")) continue;
                Files.copy(file, dir.resolve(file.getFileName().toString()));
                copied++;
            }
        }
        // A scan that discovers nothing must fail loudly rather than pass quietly.
        assertTrue(copied > 0, "no shipped weapon files were copied -- this test measured nothing");

        WeaponRegistry registry = load();

        assertEquals(copied, registry.size(), "every shipped weapon must load, or the silence below is free");
        assertTrue(warnings.isEmpty(), "shipped content must not warn: " + warningText());
    }

    /**
     * *** THE unscored DECLARATION ROUND-TRIPS FROM YAML INTO THE DEFINITION, AND BOTH ANSWERS ARE
     * READ FROM SHIPPED CONTENT. ***
     *
     * <p><b>Until the consumers land, {@code WeaponDefinition.unscored()} has NO production
     * callers</b> -- the flag is authored, parsed, stored, and read by nobody. A field in that state
     * is indistinguishable from one the loader silently drops: {@code volley_stone.yml} could say
     * {@code unscored: true}, {@code parse} could forget to pass it, and every row in this file and
     * every row in {@code GearScoreTest} would still be green.
     *
     * <p><b>So the round trip is witnessed here, on the real shipped files, rather than assumed from
     * the two halves being present.</b> {@code knownKeysAndTheKeysParseActuallyReadsAreTheSameSet}
     * proves the key is READ; it cannot prove the value REACHES the record.
     *
     * <p><b>Both answers, deliberately.</b> A row asserting only {@code true} passes on a loader that
     * hardcoded {@code true}; a row asserting only {@code false} passes on one that dropped the read
     * entirely. The pair is what makes either mistake red. {@code boltor} is the negative because it
     * is a real shipped weapon that scores, and it is the new-content reference this project cites.
     */
    @Test
    void theUnscoredDeclarationReachesTheDefinitionAndOnlyVolleyStoneCarriesIt() throws IOException {
        // 2026-11-24 (PR B): the Volley Stone was DELETED. The declaration and its mechanism stay; the TRUE half now reads
        // the TEST-ONLY fixture (the stone's file, moved), and NO SHIPPED ITEM IS UNSCORED NOW (the row below).
        for (String path : new String[] {"/fixtures/weapons/volley_fixture.yml", "/content/weapons/boltor.yml"}) {
            try (var in = getClass().getResourceAsStream(path)) {
                assertNotNull(in, path + " is missing from the classpath");
                Files.write(dir.resolve(path.substring(path.lastIndexOf('/') + 1)), in.readAllBytes());
            }
        }
        assertNull(getClass().getResource("/content/weapons/volley_fixture.yml"), "the fixture does not ship");
        assertNull(getClass().getResource("/content/weapons/volley_stone.yml"), "and the stone is gone");

        WeaponRegistry registry = load();
        assertTrue(warnings.isEmpty(), warningText());
        assertEquals(2, registry.size(), "both fixtures loaded -- a scan of one proves nothing");

        assertTrue(registry.find("volley_fixture").orElseThrow().unscored(),
                "VOLLEY_STONE MUST DECLARE ITSELF UNSCORED. If this reads false the declaration was"
                        + " dropped between the YAML and the record, and the exclusion is inert --"
                        + " the stone re-enters the top two and raises every drop the player takes.");
        assertFalse(registry.find("boltor").orElseThrow().unscored(),
                "AND ABSENT MUST MEAN SCORED. If this reads true the default inverted and every"
                        + " weapon in the game silently stopped carrying a score.");
    }

    /**
     * <b>NO SHIPPED ITEM IS UNSCORED NOW (2026-11-24, PR B).</b> The stone was the only declarer. Every shipped weapon
     * file is loaded and none carries the flag; the control is the row above, where the same loader reads {@code true}
     * from the fixture, so a loader that dropped the flag cannot pass both.
     */
    @Test
    void noShippedWeaponDeclaresItselfUnscored() throws IOException {
        int copied = 0;
        try (var files = Files.list(Path.of("src/main/resources/content/weapons"))) {
            for (Path f : files.toList()) {
                Files.copy(f, dir.resolve(f.getFileName()));
                copied++;
            }
        }
        WeaponRegistry registry = load();
        assertTrue(copied >= 7, "the walk copied only " + copied + " files -- blind");
        assertEquals(copied, registry.size(), "every shipped weapon loaded: " + warningText());
        assertEquals(List.of(), registry.all().stream().filter(WeaponDefinition::unscored).map(WeaponDefinition::id).toList(),
                "a shipped weapon declares itself unscored");
    }

    // --- THE AMMUNITION KEY IS GONE (u8/f-free-reload, F3, 2026-12-23) --------------------------------------------------
    // Ben: "Crossbows do not need arrows in the inventory." DELETED with it: theAmmoKeyArrivesAndItsAbsenceIsTheArrow (the key
    // round-tripped, absent was the arrow) and anAmmoNoItemAnswersToIsNamedAtBoot (ContentValidator.validateAmmo).

    private static String quiverWeapon(String id, String extraLine) {
        return "id: " + id + "\nelement: kinetic\nrarity: common\nclass: ranger\nmaterial: crossbow\n"
                + "ranger_type: crossbow\n" + "quiver_size: 2\nreload_ticks: 60\n" + extraLine
                + "triggers:\n  right_click:\n    cooldown_ticks: 20\n    cast:\n      type: ray\n      range: 12\n"
                + "    on_hit:\n      - type: damage\n        amount: 6\n        element: kinetic\n";
    }

    /**
     * A weapon file naming {@code ammo:} with a value is refused by file and key: the old default, an empty string and an
     * empty list included. A key with no value at all is
     * {@link #anAmmoWithNoValueIsNotRefusedAndLoadsAsIfTheLineWereAbsent}.
     */
    @Test
    void aWeaponNamingAnAmmoIsRefusedByFileAndKey() throws IOException {
        write("control.yml", quiverWeapon("control", ""));
        // The value as written in the file, and as the refusal prints it (rows "" and [] added 2026-12-23, A2.2).
        for (String[] row : new String[][] {{"cobblestone", "cobblestone"}, {"arrow", "arrow"}, {"\"\"", ""}, {"[]", "[]"}}) {
            String item = row[1];
            warnings.clear();
            write("named.yml", quiverWeapon("named", "ammo: " + row[0] + "\n"));
            WeaponRegistry registry = load();
            assertTrue(registry.find("control").isPresent(), "CONTROL: the same file without the key loads");
            assertTrue(registry.find("named").isEmpty(), "refused: ammo: " + row[0]);
            assertTrue(warningText().contains("weapon 'named.yml': weapon 'named' declares ammo: " + item
                    + "; no weapon reloads from the inventory, so remove the key"), warningText());
        }
    }

    /**
     * A2.1 (2026-12-23): the refusal comes BEFORE the unknown-key loop, so the log never says "will be ignored" of a key the
     * loader reads and refuses the file over.
     */
    @Test
    void aRefusedAmmoIsNeverAlsoCalledIgnored() throws IOException {
        write("typo.yml", quiverWeapon("typo", "amo: arrow\n"));
        load();
        assertTrue(warningText().contains("unknown key 'amo'") && warningText().contains("will be ignored"),
                "CONTROL: the capture sees that line for a key that IS ignored: " + warningText());
        Files.delete(dir.resolve("typo.yml"));
        warnings.clear();

        write("named.yml", quiverWeapon("named", "ammo: arrow\n"));
        assertTrue(load().find("named").isEmpty(), "refused");
        assertTrue(warningText().contains("weapon 'named' declares ammo: arrow"), warningText());
        assertFalse(warningText().contains("will be ignored"), "the refused key is also called ignored: " + warningText());
    }

    /**
     * A KNOWN GAP, ACCEPTED BY THE SEAT (A2.2, 2026-12-23): {@code ammo:} with no value ({@code ammo:}, {@code ~} or
     * {@code null}) is not refused. The weapon loads, with no log line, exactly as the same file without the line: a key that
     * carries nothing asks for nothing. If this reddens because such a file is now refused, the gap was closed: say so here.
     */
    @Test
    void anAmmoWithNoValueIsNotRefusedAndLoadsAsIfTheLineWereAbsent() throws IOException {
        write("w.yml", quiverWeapon("w", ""));
        WeaponDefinition without = load().find("w").orElseThrow();
        for (String line : List.of("ammo:", "ammo: ~", "ammo: null")) {
            warnings.clear();
            write("w.yml", quiverWeapon("w", line + "\n"));
            assertEquals(without, load().find("w").orElseThrow(), line);
            assertTrue(warnings.isEmpty(), line + ": " + warningText());
        }
    }
}
