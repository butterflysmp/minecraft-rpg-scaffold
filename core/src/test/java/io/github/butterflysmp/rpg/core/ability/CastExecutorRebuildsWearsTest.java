package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.AspectApplication;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.AspectField;
import io.github.butterflysmp.rpg.core.build.NumberChange;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.ultimate.WindowAttacks;
import io.github.butterflysmp.rpg.core.weapon.PounceArc;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * THE {@code wears} KEY THROUGH EVERY REBUILD (the seat's H2b, 2026-12-19, closing a gap the reviewer found in #604): each
 * rebuild of a weapon cast that must CARRY the key carries it, and each that builds a new ability that must NOT wear drops it.
 * Executed through the real rebuilds, each fed a wearing ability AND a non-wearing one, so a rebuild that hard-codes either
 * answer is caught.
 */
class CastExecutorRebuildsWearsTest {

    private static AbilityDefinition ray(boolean wears) {
        return new AbilityDefinition("lapis_staff/right_click", "Staff", "water", 20, ResourceCost.FREE,
                new CastSpec.Ray(24, null), List.of(new EffectSpec.Damage(10, "water")), List.of(), List.of(), wears);
    }

    private static AbilityDefinition volley(boolean wears) {
        return new AbilityDefinition("crystal/right_click", "Volley", "water", 40, ResourceCost.FREE,
                new CastSpec.Volley(10, 3, 4, new CastSpec.Ray(24, null), false, null),
                List.of(new EffectSpec.Damage(10, "water")), List.of(), List.of(), wears);
    }

    /** CastTunes' two sites: its COOLDOWN arm's own constructor, and {@code with}, which every other arm uses. */
    @Test
    void bothCastTunesSitesCarryTheKey() {
        for (boolean wears : new boolean[] {true, false}) {
            AbilityDefinition cooled = CastTunes.apply(ray(wears), EnchantBehaviour.CastTune.Quantity.COOLDOWN, 4);
            assertEquals(16, cooled.cooldownTicks(), "CONTROL: the COOLDOWN arm ran");
            assertEquals(wears, cooled.wears(), "COOLDOWN, wears " + wears);

            AbilityDefinition harder = CastTunes.apply(ray(wears), EnchantBehaviour.CastTune.Quantity.DAMAGE, 5);
            assertEquals(new EffectSpec.Damage(15, "water"), harder.onHit().get(0), "CONTROL: the DAMAGE arm ran");
            assertEquals(wears, harder.wears(), "with(), by DAMAGE, wears " + wears);

            AbilityDefinition more = CastTunes.apply(volley(wears), EnchantBehaviour.CastTune.Quantity.SHOTS, 5);
            assertEquals(5, ((CastSpec.Volley) more.cast()).shots(), "CONTROL: the SHOTS arm ran");
            assertEquals(wears, more.wears(), "with(), by SHOTS, wears " + wears);
        }
    }

    @Test
    void anAspectCarriesTheKey() {
        for (boolean wears : new boolean[] {true, false}) {
            AspectDefinition cheaper = new AspectDefinition("quick", "quick", List.of(), "lapis_staff/right_click",
                    List.of(), List.of(), List.of(new NumberChange(AspectField.COOLDOWN_TICKS, -10, 0)));
            AbilityDefinition derived = AspectApplication.deriveUncached(ray(wears), List.of(cheaper));
            assertEquals(10, derived.cooldownTicks(), "CONTROL: the aspect applied");
            assertEquals(wears, derived.wears(), "wears " + wears);
        }
    }

    @Test
    void theFocusedBeamsRebuildCarriesTheKey() {
        for (boolean wears : new boolean[] {true, false}) {
            AbilityDefinition focused = CastExecutor.focusedBeamAbility(volley(wears), 108, "water");
            assertEquals(new EffectSpec.Damage(108, "water"), focused.onHit().get(0), "CONTROL: the beam's damage replaced");
            assertEquals(wears, focused.wears(), "wears " + wears);
        }
    }

    /** The three that build a NEW ability, paid for elsewhere: the window's fireball and crash, the pounce's landing. */
    @Test
    void theWindowsAttacksAndThePounceLandingNeverWear() {
        var fireball = new CastSpec.Window.Fireball(20.0, 2.0, "solar_flare_trail", "fire_charge", 2.5, "solar_flare_cast",
                5.0, "solar_flare_burst", 200.0);
        var crash = new CastSpec.Window.Crash(1.5, 8.0, 260.0, null);
        assertFalse(WindowAttacks.fireballAbility("solar_divergence", "fire", fireball).wears());
        assertFalse(WindowAttacks.crashAbility("solar_divergence", "fire", crash).wears());

        var pounce = new CastSpec.Pounce(20, 12, 1.2, 3.0, 0.7, 0.4, null, 0, null, null, null, null);
        var wearingTrigger = new AbilityDefinition("skreel_spear/sneak_charge", "Pounce", "kinetic", 120,
                new ResourceCost("strength", 10), pounce, List.of(new EffectSpec.Damage(40, "kinetic")), List.of(),
                List.of(), true);
        assertTrue(wearingTrigger.wears(), "CONTROL: the trigger fed in wears");
        assertFalse(PounceArc.landingAbility(wearingTrigger, pounce).wears(), "the landing is paid for at the launch");
    }
}
