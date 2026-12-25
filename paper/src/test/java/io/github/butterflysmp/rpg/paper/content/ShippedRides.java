package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.summon.RideableWeapons;

import java.nio.file.Path;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * S2 (Soul Bond, 2026-12-08): THE RIDE QUANTITY ON SHIPPED CONTENT, built as {@code RpgPlugin} binds
 * {@code RideableWeapons.Late}: over the shipped weapons and summons, by production's own {@link RideableWeapons#rides}. The
 * pool tests pass it to {@code ShippedDurability.has(gear, rides)}, so they see the pool the roll sees.
 */
public final class ShippedRides {

    private ShippedRides() {}

    public static Predicate<String> over(WeaponRegistry weapons) {
        Logger quiet = Logger.getLogger("ShippedRides-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        SummonRegistry summons = new SummonLoader(quiet, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(Path.of("src", "main", "resources", "content", "summons").toFile());
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
        assertEquals(6, summons.all().size(), "CONTROL: the six shipped summons loaded (RESTATED 2026-12-22, the Beehive: 4 -> 5, + beehive_hive, ls content/summons/*.yml | wc -l = 5; RESTATED 2026-12-18, R2: 3 -> 4, + voidren_eye_guardian)");
        return id -> weapons.find(id).map(w -> RideableWeapons.rides(w, summons::find)).orElse(false);
    }

    public static Predicate<String> shipped() {
        Logger quiet = Logger.getLogger("ShippedRides-w-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        return over(new WeaponLoader(quiet).loadAll(Path.of("src", "main", "resources", "content", "weapons").toFile()));
    }
}
