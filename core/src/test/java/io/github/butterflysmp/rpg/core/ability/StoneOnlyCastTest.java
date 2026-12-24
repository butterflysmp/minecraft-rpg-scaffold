package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.FakeWorld;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Aim;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE STONE-ONLY CASTS AND THE ENGINE, HELD IN STEP (A1.1, 2026-12-24): every permitted {@link CastSpec} is handed to the
 * engine, and {@link CastSpec#stoneOnly} must name exactly those the engine refuses for the Ability Stone. A new cast type
 * fails the first assertion until it is added here, and the second until its two answers agree.
 */
class StoneOnlyCastTest {

    private static final CastSpec BOLT = new CastSpec.Projectile(1.2, 0.03, 100);
    private static final List<CastSpec> EVERY = List.of(
            new CastSpec.Self(), new CastSpec.Melee(3, 90), new CastSpec.Vanilla(), new CastSpec.Ray(24), BOLT,
            new CastSpec.Dash(5, 1.1, 0.3, CastSpec.DashDirection.REVERSE_FACING), new CastSpec.Volley(0, 2, 4, BOLT),
            new CastSpec.Cone(6, 60, 6, null), new CastSpec.Pulses(1, 1, 3, 0, null, null, null),
            new CastSpec.Orb(12, 10, 300, 0.6, "heart_of_the_sea"), new CastSpec.ConsumedBurst(8, 1, 30, 30, "undead", null),
            new CastSpec.Devour(8, 0.5, 1, "undead", null),
            new CastSpec.Orbit(8, 6, 2, 200, 30, 20, 1.2, "magma_block", 0.4, null, null, 0, "red"),
            new CastSpec.Summon("wolf"), new CastSpec.DirectSummon(8),
            new CastSpec.Pounce(20, 12, 1.2, 3, 0.7, 0.4, null, 0, null, null, null, null),
            new CastSpec.Window(200, 3, "red"), new CastSpec.Decoy(160, 1.4, 2, 24, 10, 8, null, null),
            new CastSpec.RapidFire(120, 0.5, null, null));

    /** What the engine says of {@code cast}: its "reached the engine" refusal, or "" when it runs it. */
    private static String refusal(CastSpec cast) {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        ResourceCost all = cast instanceof CastSpec.ConsumedBurst ? ResourceCost.allOf("souls") : null;   // it must consume
        var success = new AbilityService.CastResult.Success(new AbilityDefinition("a", "A", "fire", 0, all, cast, List.of()),
                caster.snapshot(), new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), false);
        try {
            new CastExecutor(world).execute(success);
            return "";
        } catch (IllegalStateException refused) {
            if (!refused.getMessage().contains("reached the engine")) throw refused;
            return refused.getMessage();
        }
    }

    private static String name(CastSpec cast) {
        return cast.getClass().getSimpleName();
    }

    @Test
    void everyCastTypeIsAsked() {
        assertEquals(Arrays.stream(CastSpec.class.getPermittedSubclasses()).map(Class::getSimpleName).collect(Collectors.toSet()),
                EVERY.stream().map(StoneOnlyCastTest::name).collect(Collectors.toSet()));
    }

    @Test
    void theEngineRefusesOneForTheStoneExactlyWhenItIsStoneOnly() {
        for (CastSpec cast : EVERY) {
            assertEquals(refusal(cast).contains("the Ability Stone"), CastSpec.stoneOnly(cast), name(cast));
        }
        assertEquals(Set.of("Window", "Decoy", "RapidFire"),
                EVERY.stream().filter(CastSpec::stoneOnly).map(StoneOnlyCastTest::name).collect(Collectors.toSet()));
    }

    /** The other three the engine refuses belong to a WEAPON's trigger, and the stone could not cast one either. */
    @Test
    void theOtherRefusalsAreAWeaponTriggers() {
        assertEquals(Set.of("Summon", "DirectSummon", "Pounce"), EVERY.stream()
                .filter(c -> !refusal(c).isEmpty() && !CastSpec.stoneOnly(c)).map(StoneOnlyCastTest::name).collect(Collectors.toSet()));
    }
}
