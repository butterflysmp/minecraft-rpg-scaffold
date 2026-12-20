package io.github.butterflysmp.rpg.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HIS HEALTH, SAVED (the seat's H1, 2026-12-03; BEN: "B, what you log out with"). One optional number on the profile,
 * added as {@code souls} was: no schema bump. ABSENT MEANS "NEVER SAVED", which a join reads as FULL; a player who quit
 * dead or at 0 saves absent.
 */
class HealthProfileTest {

    @TempDir
    Path dir;

    private static final Executor DIRECT = Runnable::run;

    private static PlayerProfile profile() {
        return PlayerProfile.fresh(UUID.fromString("00000000-0000-0000-0000-0000000000ce"));
    }

    @Test
    void aFreshProfileHoldsNone_andAValueIsReadBack() {
        assertEquals(OptionalDouble.empty(), profile().savedHealth());
        assertEquals(OptionalDouble.of(137.5), profile().withSavedHealth(137.5).savedHealth());
        assertEquals(OptionalDouble.empty(), profile().withSavedHealth(137.5).withoutSavedHealth().savedHealth());
    }

    /** Dead or at 0 is stored as ABSENT (the next login is a respawn at full); so is anything that is not a number. */
    @Test
    void zeroNegativeAndNonFiniteAreStoredAbsent() {
        for (double v : new double[]{0.0, -0.0, -4.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertEquals(OptionalDouble.empty(), profile().withSavedHealth(v).savedHealth(), "stored " + v);
            assertEquals(null, profile().withSavedHealth(v).healthOrNull(), "no key for " + v);
        }
        assertEquals(OptionalDouble.of(0.001), profile().withSavedHealth(0.001).savedHealth(), "any positive is kept");
    }

    /** EVERY {@code with...} KEEPS HIS HEALTH: {@code SoulsProfileTest}'s reflection scan, for this field. */
    @Test
    void everyWithMethodKeepsHisHealth() throws Exception {
        PlayerProfile set = profile().withSavedHealth(88.25);
        List<String> checked = new ArrayList<>();
        for (Method m : PlayerProfile.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers()) || Modifier.isStatic(m.getModifiers())) continue;
            if (!m.getName().startsWith("with") || m.getReturnType() != PlayerProfile.class) continue;
            if (m.getName().equals("withSavedHealth") || m.getName().equals("withoutSavedHealth")) continue;
            Object[] args = new Object[m.getParameterCount()];
            Class<?>[] types = m.getParameterTypes();
            for (int i = 0; i < args.length; i++) {
                Class<?> t = types[i];
                args[i] = t == int.class ? 3 : t == long.class ? 7L : t == boolean.class ? Boolean.TRUE
                        : t == double.class ? 3.0 : t == String.class ? "x"
                        : t == FightReturn.class ? new FightReturn("world", 0, 64, 0, 0f, 0f) : null;
            }
            PlayerProfile after = (PlayerProfile) m.invoke(set, args);
            assertEquals(OptionalDouble.of(88.25), after.savedHealth(), m.getName() + " dropped his health");
            checked.add(m.getName());
        }
        assertTrue(checked.contains("withSouls") && checked.contains("withLastSeen") && checked.size() >= 12,
                "the scan reached the with-methods: " + checked);
    }

    /** KEPT THROUGH A SAVE AND A LOAD (a logout, a server stop and start), and a fraction survives whole. */
    @Test
    void hisHealthRoundTripsThroughTheFileRepository() {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile set = profile().withSavedHealth(162.83333333333334);
        repo.save(set).join();
        assertEquals(OptionalDouble.of(162.83333333333334), repo.load(set.playerId()).join().orElseThrow().savedHealth());
        repo.save(set.withoutSavedHealth()).join();
        assertEquals(OptionalDouble.empty(), repo.load(set.playerId()).join().orElseThrow().savedHealth());
    }

    /**
     * NO SCHEMA BUMP, for {@code souls}'s reason: a profile written before this field has no key and reads absent (FULL,
     * the old behaviour); an untouched profile writes no key; the stamp stays where it was.
     */
    @Test
    void aFileWithoutTheKeyReadsAbsent_andTheStampDidNotMove() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        repo.save(plain).join();
        String json = Files.readString(dir.resolve(plain.playerId() + ".json"));
        assertFalse(json.contains("health"), "an untouched profile writes no key: " + json);
        assertEquals(OptionalDouble.empty(), repo.load(plain.playerId()).join().orElseThrow().savedHealth());
        assertEquals(6, PlayerProfile.CURRENT_SCHEMA_VERSION, "no bump");   // 6 since Update 6 piece one (2026-12-20): the v5 -> v6 Kinetic reset step. This field itself still bumped nothing.
        repo.save(plain.withSavedHealth(50.0)).join();
        assertTrue(Files.readString(dir.resolve(plain.playerId() + ".json")).contains("\"health\": 50.0"));
    }

    /** A hand-edited 0 or negative on disk reads absent (FULL), never a dead login. */
    @Test
    void aZeroOrNegativeValueOnDiskReadsAbsent() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        Path f = dir.resolve(plain.playerId() + ".json");
        for (String v : new String[]{"0", "-9.5"}) {
            repo.save(plain).join();
            Files.writeString(f, Files.readString(f).replaceFirst("\\{", "{\n  \"health\": " + v + ","));
            assertEquals(OptionalDouble.empty(), repo.load(plain.playerId()).join().orElseThrow().savedHealth(), v);
        }
    }
}
