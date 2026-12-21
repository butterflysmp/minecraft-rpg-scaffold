package io.github.butterflysmp.rpg.storage;

import com.google.gson.Gson;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HIS MANA, SAVED (the seat's M7, 2026-12-05). One optional number on the profile, added as {@code health} was: no schema
 * bump, ABSENT MEANS NONE SAVED, which a join reads as FULL. Unlike health, 0 is a value.
 */
class ManaProfileTest {

    @TempDir
    Path dir;

    private static final Executor DIRECT = Runnable::run;

    private static PlayerProfile profile() {
        return PlayerProfile.fresh(UUID.fromString("00000000-0000-0000-0000-0000000000ad"));
    }

    @Test
    void aFreshProfileHoldsNone_andAValueIsReadBack() {
        assertEquals(OptionalDouble.empty(), profile().savedMana());
        assertEquals(OptionalDouble.of(63.25), profile().withSavedMana(63.25).savedMana());
        assertEquals(OptionalDouble.empty(), profile().withSavedMana(63.25).withoutSavedMana().savedMana());
    }

    /** 0 IS A VALUE (a pylon, then a logout); a negative is stored as 0; only non-finite is stored absent. */
    @Test
    void zeroIsKept_aNegativeIsZero_nonFiniteIsAbsent() {
        assertEquals(OptionalDouble.of(0.0), profile().withSavedMana(0.0).savedMana(), "0 is not none");
        assertEquals(0.0, profile().withSavedMana(0.0).manaOrNull(), "0 is written as a key");
        assertEquals(OptionalDouble.of(0.0), profile().withSavedMana(-4.0).savedMana());
        assertEquals(0.0, profile().withSavedMana(-4.0).manaOrNull());
        for (double v : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertEquals(OptionalDouble.empty(), profile().withSavedMana(v).savedMana(), "stored " + v);
            assertNull(profile().withSavedMana(v).manaOrNull(), "no key for " + v);
        }
    }

    /** EVERY {@code with...} KEEPS HIS MANA: {@code HealthProfileTest}'s reflection scan, for this field. */
    @Test
    void everyWithMethodKeepsHisMana() throws Exception {
        PlayerProfile set = profile().withSavedMana(41.5).withSavedHealth(88.25);
        List<String> checked = new ArrayList<>();
        for (Method m : PlayerProfile.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers()) || Modifier.isStatic(m.getModifiers())) continue;
            if (!m.getName().startsWith("with") || m.getReturnType() != PlayerProfile.class) continue;
            if (m.getName().equals("withSavedMana") || m.getName().equals("withoutSavedMana")) continue;
            Object[] args = new Object[m.getParameterCount()];
            Class<?>[] types = m.getParameterTypes();
            for (int i = 0; i < args.length; i++) {
                Class<?> t = types[i];
                args[i] = t == int.class ? 3 : t == long.class ? 7L : t == boolean.class ? Boolean.TRUE
                        : t == double.class ? 3.0 : t == String.class ? "x"
                        : t == FightReturn.class ? new FightReturn("world", 0, 64, 0, 0f, 0f) : null;
            }
            PlayerProfile after = (PlayerProfile) m.invoke(set, args);
            assertEquals(OptionalDouble.of(41.5), after.savedMana(), m.getName() + " dropped his mana");
            checked.add(m.getName());
        }
        assertTrue(checked.contains("withSavedHealth") && checked.contains("withoutSavedHealth")
                && checked.contains("withSouls") && checked.size() >= 14, "the scan reached the with-methods: " + checked);
    }

    /** KEPT THROUGH A SAVE AND A LOAD, a fraction whole, and a 0 kept as 0. */
    @Test
    void hisManaRoundTripsThroughTheFileRepository() {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile set = profile().withSavedMana(57.36666666666667);
        repo.save(set).join();
        assertEquals(OptionalDouble.of(57.36666666666667), repo.load(set.playerId()).join().orElseThrow().savedMana());
        repo.save(set.withSavedMana(0.0)).join();
        assertEquals(OptionalDouble.of(0.0), repo.load(set.playerId()).join().orElseThrow().savedMana());
        repo.save(set.withoutSavedMana()).join();
        assertEquals(OptionalDouble.empty(), repo.load(set.playerId()).join().orElseThrow().savedMana());
    }

    /** NO SCHEMA BUMP: a file without the key reads absent; an untouched profile writes no key; the stamp did not move. */
    @Test
    void aFileWithoutTheKeyReadsAbsent_andTheStampDidNotMove() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        repo.save(plain).join();
        String json = Files.readString(dir.resolve(plain.playerId() + ".json"));
        assertFalse(json.contains("mana"), "an untouched profile writes no key: " + json);
        assertEquals(OptionalDouble.empty(), repo.load(plain.playerId()).join().orElseThrow().savedMana());
        assertEquals(6, PlayerProfile.CURRENT_SCHEMA_VERSION, "no bump");   // 6 since Update 6 piece one (2026-12-20): the v5 -> v6 Kinetic reset step. This field itself still bumped nothing.
        repo.save(plain.withSavedMana(50.0)).join();
        assertTrue(Files.readString(dir.resolve(plain.playerId() + ".json")).contains("\"mana\": 50.0"));
    }

    /** A hand-edited negative on disk reads 0, never below; a hand-edited 0 reads 0, never FULL. */
    @Test
    void aZeroOrNegativeValueOnDiskReadsZero() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        Path f = dir.resolve(plain.playerId() + ".json");
        for (String v : new String[]{"0", "-9.5"}) {
            repo.save(plain).join();
            Files.writeString(f, Files.readString(f).replaceFirst("\\{", "{\n  \"mana\": " + v + ","));
            assertEquals(OptionalDouble.of(0.0), repo.load(plain.playerId()).join().orElseThrow().savedMana(), v);
        }
    }

    /** The profile's shape on master before this field: every component up to {@code health}, and no {@code mana}. */
    private record OlderShape(int schemaVersion, UUID playerId, String archetypeId, long lifetimeXp,
                              @com.google.gson.annotations.SerializedName("health") Double healthOrNull) {}

    /**
     * WHAT AN OLDER BUILD DOES WITH THE KEY, EXECUTED on this project's Gson ({@code gson.version}, a plain instance as
     * {@code FilePlayerRepository}'s is): a record with no {@code mana} component parses a file that has one, without
     * error, and reads every other field. The control: the same file through THIS build reads the key.
     */
    @Test
    void anOlderShapeIgnoresTheKey() {
        PlayerProfile set = profile().withSavedMana(12.5).withSavedHealth(80.0);
        Gson gson = new Gson();
        String json = gson.toJson(set);
        assertTrue(json.contains("\"mana\":12.5"), json);
        OlderShape older = gson.fromJson(json, OlderShape.class);
        assertEquals(set.playerId(), older.playerId());
        assertEquals(80.0, older.healthOrNull());
        assertEquals(set.lifetimeXp(), older.lifetimeXp());
        assertEquals(OptionalDouble.of(12.5), gson.fromJson(json, PlayerProfile.class).savedMana(), "the control");
    }
}
