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
import java.util.UUID;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ARROWS IN HIS QUIVER, SAVED (the seat's Q5, 2026-12-07). ONE optional integer on the profile, added as {@code mana}
 * was: no schema bump, and ABSENT READS 0 (SEAT PLACEHOLDER: a player starts with an empty quiver).
 */
class QuiverProfileTest {

    @TempDir
    Path dir;

    private static final Executor DIRECT = Runnable::run;

    private static PlayerProfile profile() {
        return PlayerProfile.fresh(UUID.fromString("00000000-0000-0000-0000-0000000000a7"));
    }

    @Test
    void aFreshProfileHoldsAnEmptyQuiver_andAValueIsReadBack() {
        assertEquals(0, profile().quiver());
        assertNull(profile().quiverOrNull(), "a fresh profile writes no key");
        assertEquals(17, profile().withQuiver(17).quiver());
        assertEquals(0, profile().withQuiver(0).quiver());
        assertEquals(0, profile().withQuiver(0).quiverOrNull(), "0 is written as a key");
    }

    /** A negative is stored as 0; no capacity clamp here: the record knows none (a join reads the count unclamped). */
    @Test
    void aNegativeIsZero_andNothingAboveIsClamped() {
        assertEquals(0, profile().withQuiver(-5).quiver());
        assertEquals(0, profile().withQuiver(-5).quiverOrNull());
        assertEquals(999, profile().withQuiver(999).quiver(), "no capacity is known to the record");
    }

    /** EVERY {@code with...} KEEPS HIS QUIVER: {@code ManaProfileTest}'s reflection scan, for this field. */
    @Test
    void everyWithMethodKeepsHisQuiver() throws Exception {
        PlayerProfile set = profile().withSavedMana(41.5).withSavedHealth(88.25).withSouls(4).withQuiver(19);   // withQuiver LAST: a with-method that drops it is caught BY NAME below, not in the fixture
        List<String> checked = new ArrayList<>();
        for (Method m : PlayerProfile.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers()) || Modifier.isStatic(m.getModifiers())) continue;
            if (!m.getName().startsWith("with") || m.getReturnType() != PlayerProfile.class) continue;
            if (m.getName().equals("withQuiver")) continue;
            Object[] args = new Object[m.getParameterCount()];
            Class<?>[] types = m.getParameterTypes();
            for (int i = 0; i < args.length; i++) {
                Class<?> t = types[i];
                args[i] = t == int.class ? 3 : t == long.class ? 7L : t == boolean.class ? Boolean.TRUE
                        : t == double.class ? 3.0 : t == String.class ? "x"
                        : t == FightReturn.class ? new FightReturn("world", 0, 64, 0, 0f, 0f) : null;
            }
            PlayerProfile after = (PlayerProfile) m.invoke(set, args);
            assertEquals(19, after.quiver(), m.getName() + " dropped his quiver");
            checked.add(m.getName());
        }
        assertTrue(checked.contains("withSavedMana") && checked.contains("withoutSavedMana")
                && checked.contains("withSouls") && checked.size() >= 16, "the scan reached the with-methods: " + checked);
        // And withQuiver keeps every other field: the mana scan covers it from the other side.
        PlayerProfile moved = set.withQuiver(2);
        assertEquals(set.savedMana(), moved.savedMana());
        assertEquals(set.savedHealth(), moved.savedHealth());
        assertEquals(set.souls(), moved.souls());
    }

    /** KEPT THROUGH A SAVE AND A LOAD, and a 0 kept as 0. */
    @Test
    void hisQuiverRoundTripsThroughTheFileRepository() {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile set = profile().withQuiver(23);
        repo.save(set).join();
        assertEquals(23, repo.load(set.playerId()).join().orElseThrow().quiver());
        repo.save(set.withQuiver(0)).join();
        assertEquals(0, repo.load(set.playerId()).join().orElseThrow().quiver());
    }

    /** NO SCHEMA BUMP: a file without the key reads 0; an untouched profile writes no key; the stamp did not move. */
    @Test
    void aFileWithoutTheKeyReadsEmpty_andTheStampDidNotMove() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        repo.save(plain).join();
        String json = Files.readString(dir.resolve(plain.playerId() + ".json"));
        assertFalse(json.contains("quiver"), "an untouched profile writes no key: " + json);
        assertEquals(0, repo.load(plain.playerId()).join().orElseThrow().quiver());
        assertEquals(6, PlayerProfile.CURRENT_SCHEMA_VERSION, "no bump");   // 6 since Update 6 piece one (2026-12-20): the v5 -> v6 Kinetic reset step. This field itself still bumped nothing.
        repo.save(plain.withQuiver(12)).join();
        assertTrue(Files.readString(dir.resolve(plain.playerId() + ".json")).contains("\"quiver\": 12"));
    }

    /** A hand-edited negative on disk reads 0, never below. */
    @Test
    void aNegativeValueOnDiskReadsZero() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        Path f = dir.resolve(plain.playerId() + ".json");
        repo.save(plain).join();
        Files.writeString(f, Files.readString(f).replaceFirst("\\{", "{\n  \"quiver\": -4,"));
        assertEquals(0, repo.load(plain.playerId()).join().orElseThrow().quiver());
    }

    /** The profile's shape on master before this field: every component up to {@code mana}, and no {@code quiver}. */
    private record OlderShape(int schemaVersion, UUID playerId, String archetypeId, long lifetimeXp,
                              @com.google.gson.annotations.SerializedName("mana") Double manaOrNull) {}

    /**
     * WHAT AN OLDER BUILD DOES WITH THE KEY, EXECUTED on this project's Gson (a plain instance, as
     * {@code FilePlayerRepository}'s is): a record with no {@code quiver} component parses a file that has one, without
     * error, and reads every other field. The control: the same file through THIS build reads the key.
     */
    @Test
    void anOlderShapeIgnoresTheKey() {
        PlayerProfile set = profile().withQuiver(21).withSavedMana(12.5);
        Gson gson = new Gson();
        String json = gson.toJson(set);
        assertTrue(json.contains("\"quiver\":21"), json);
        OlderShape older = gson.fromJson(json, OlderShape.class);
        assertEquals(set.playerId(), older.playerId());
        assertEquals(12.5, older.manaOrNull());
        assertEquals(set.lifetimeXp(), older.lifetimeXp());
        assertEquals(21, gson.fromJson(json, PlayerProfile.class).quiver(), "the control");
    }
}
