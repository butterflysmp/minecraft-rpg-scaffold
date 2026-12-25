package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * C1 (the seat, 2026-12-08): THE LOADER'S OUTPUT for the shipped Bone Club and the nine other melee weapons, one line
 * each, by named fields. The Bone Club alone carries a jump attack (FR1); the other nine are unchanged (JA4): no jump
 * attack, and their hit is the left click's with multiplier 1.0.
 *
 * <p>Mutations, each run and reverted: {@code multiplier: 1.5} removed from bone_club.yml reds {@link #theLoadersOutput};
 * the jump_attack skip removed from {@code WeaponDefinition.vanillaMeleeTrigger} reds nothing here when the left click is
 * listed first, which is why {@code JumpAttackTest.theJumpAttackIsNeverTheVanillaMeleeTriggerWhicheverComesFirst} holds it.
 */
class FractureContentTest {

    private static Path content() {
        try {
            var url = FractureContentTest.class.getResource("/content");
            assertNotNull(url, "bundled content is missing from the test classpath");
            return Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static WeaponRegistry load(List<String> warnings) {
        Logger log = Logger.getLogger("FractureContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new WeaponLoader(log).loadAll(content().resolve("weapons").toFile());
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static String effects(List<EffectSpec> onHit) {
        List<String> out = new ArrayList<>();
        for (EffectSpec e : onHit) {
            out.add(switch (e) {
                case EffectSpec.WeaponDamage w -> "weapon_damage(" + w.element() + " x" + fmt(w.multiplier()) + ")";
                case EffectSpec.Knockback k -> "knockback(" + fmt(k.strength()) + ")";
                case EffectSpec.Visual v -> "visual(" + v.visualId() + ")";
                default -> e.getClass().getSimpleName();
            });
        }
        return String.join(",", out);
    }

    /** One weapon as the loader built it: its melee hit and, if any, its jump attack. */
    static String line(WeaponDefinition w) {
        String left = w.triggers().stream().filter(t -> BasicMeleeHit.is(t, w)).map(TriggerBinding::input)
                .findFirst().orElse("-");
        String hit = w.vanillaMeleeTrigger().map(a -> effects(a.onHit())).orElse("-");
        String jump = w.trigger(WeaponDefinition.JUMP_ATTACK).map(TriggerBinding::ability).map(a -> a.displayName()
                + " cost=" + costOf(a) + " cooldown=" + a.cooldownTicks() + " on_hit=" + effects(a.onHit()))
                .orElse("none");
        return w.id() + " hit=" + left + ":" + hit + " jump=" + jump;
    }

    private static String costOf(AbilityDefinition a) {
        ResourceCost c = a.cost();
        return c == null ? "null" : c.resourceId() + ":" + fmt(c.amount());
    }

    /** The vanilla melee trigger's own input, found by identity so a jump attack listed first cannot answer for it. */
    private static final class BasicMeleeHit {
        static boolean is(TriggerBinding t, WeaponDefinition w) {
            return w.vanillaMeleeTrigger().map(a -> a == t.ability()).orElse(false);
        }
    }

    @Test
    void theLoadersOutput() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry weapons = load(warnings);
        List<String> melee = weapons.all().stream().filter(w -> w.weaponClass() == WeaponClass.MELEE)
                .sorted(java.util.Comparator.comparing(WeaponDefinition::id)).map(FractureContentTest::line).toList();
        melee.forEach(System.out::println);
        assertEquals(List.of(
                "bone_club hit=left_click:weapon_damage(kinetic x1.000) jump=Fracture cost=strength:10.000 cooldown=0"
                        + " on_hit=weapon_damage(kinetic x1.500),knockback(2.300),visual(bone_club_fracture)",
                "broken_bottle hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "copper_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "copper_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "diamond_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "diamond_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "golden_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "golden_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "iron_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "iron_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "netherite_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "netherite_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): the swords' hit and no jump attack, READ off this run.
                "rusty_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                // RESTATED 2026-12-18 (K1: + skreel_spear): a melee weapon with the jab and no jump attack (its ability is
                // the held-Shift sneak_charge, which this line does not list).
                "skreel_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "soul_knife hit=left_click:weapon_damage(undead x1.000) jump=none",
                "stone_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "stone_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "wooden_spear hit=left_click:weapon_damage(kinetic x1.000) jump=none",
                "wooden_sword hit=left_click:weapon_damage(kinetic x1.000) jump=none"), melee);
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("bone_club")).toList());
    }

    /** No weapon of another class declares one (JA1's refusal is held by JumpAttackTest; this is the shipped content). */
    @Test
    void noOtherWeaponDeclaresAJumpAttack() {
        WeaponRegistry weapons = load(new ArrayList<>());
        List<String> with = weapons.all().stream()
                .filter(w -> w.trigger(WeaponDefinition.JUMP_ATTACK).isPresent()).map(WeaponDefinition::id).toList();
        assertEquals(List.of("bone_club"), with);
        assertTrue(weapons.all().size() >= 30, "control: the registry loaded, " + weapons.all().size());
    }

    /** FR6: the visual it names is shipped (the content validator refuses a dangling id at boot). */
    @Test
    void itsVisualIsShipped() {
        assertTrue(Files.isRegularFile(content().resolve("visuals").resolve("bone_club_fracture.yml")));
    }
}
