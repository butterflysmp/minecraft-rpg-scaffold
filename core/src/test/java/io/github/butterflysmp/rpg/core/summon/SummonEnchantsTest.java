package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * E2, T2 and C2 (the seat's brief of 2026-12-08): the summon's damage and max health, multiplied ONCE at the cast by the
 * percents its weapon carried, and the percents kept on the summon. The figures are the wolf's (23 damage, 160 health),
 * formatted as the SUMMON spawn line formats them ({@code %.3f}).
 */
class SummonEnchantsTest {

    private static final UUID HIM = new UUID(1, 1);
    private static final UUID BODY = new UUID(1, 2);

    private static SummonDefinition wolf() {
        return new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 160, 23, OptionalDouble.of(1.6),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), Optional.empty()));
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    @Test
    void e2_theDamageIsScaledThenMultipliedOnce_24Point150_25Point300_26Point450() {
        assertEquals("24.150", f(SummonEnchants.damage(23.0, 5)));
        assertEquals("25.300", f(SummonEnchants.damage(23.0, 10)));
        assertEquals("26.450", f(SummonEnchants.damage(23.0, 15)));
        assertEquals(23.0, SummonEnchants.damage(23.0, 0), 0.0, "no Empower: exactly the scaled damage");
    }

    @Test
    void t2_theHealthIsScaledThenMultipliedOnce_192_224_256() {
        assertEquals("192.000", f(SummonEnchants.health(160.0, 20)));
        assertEquals("224.000", f(SummonEnchants.health(160.0, 40)));
        assertEquals("256.000", f(SummonEnchants.health(160.0, 60)));
        assertEquals(160.0, SummonEnchants.health(160.0, 0), 0.0, "no Thick Skin: exactly the scaled health");
    }

    @Test
    void c2_theCastFixesBothFiguresAndKeepsThePercents() {
        SummonEnchants.AtCast at = new SummonEnchants.AtCast(15, 60);
        SummonStore.Summon s = SummonStore.Summon.cast(HIM, "bone_whistle", BODY, wolf(), 100, "kinetic", at);
        assertEquals("26.450", f(s.damage()));
        assertEquals("256.000", f(s.health()));
        assertEquals(23.0, s.authoredDamage(), 0.0, "the authored term is the file's, untouched");
        assertSame(at, s.enchants());
        // The score first, then the enchant: at score 200 the wolf's 23 is 46, and Empower III makes it 52.900.
        SummonStore.Summon two = SummonStore.Summon.cast(HIM, "bone_whistle", BODY, wolf(), 200, "kinetic", at);
        assertEquals("52.900", f(two.damage()));
        assertEquals("512.000", f(two.health()));
    }

    @Test
    void c2_theCastWithoutEnchantsIsTheOldCastExactly() {
        SummonStore.Summon plain = SummonStore.Summon.cast(HIM, "bone_whistle", BODY, wolf(), 100, "kinetic");
        assertEquals("23.000", f(plain.damage()));
        assertEquals("160.000", f(plain.health()));
        assertSame(SummonEnchants.AtCast.NONE, plain.enchants());
    }

    @Test
    void aPercentIsFiniteAndNotNegative() {
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(Double.POSITIVE_INFINITY, 0));
        assertThrows(IllegalArgumentException.class, () -> new SummonStore.Summon(HIM, "w", BODY, "s", 100, 1, 1, 1, "kinetic",
                null));
    }
}
