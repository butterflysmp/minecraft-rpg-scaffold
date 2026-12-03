package io.github.butterflysmp.rpg.storage;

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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HIS SOULS, STORED (the seat's S5, 2026-11-28; BEN: "Yes you keep them"). Persisted as the other profile fields are,
 * behind {@code PlayerRepository}. A missing or unreadable value loads as 0, never as full; no schema bump.
 */
class SoulsProfileTest {

    @TempDir
    Path dir;

    private static final Executor DIRECT = Runnable::run;

    private static PlayerProfile profile() {
        return PlayerProfile.fresh(UUID.fromString("00000000-0000-0000-0000-0000000000cd"));
    }

    @Test
    void aFreshProfileHoldsZero_andAValueIsReadBack() {
        assertEquals(0, profile().souls());
        assertEquals(17, profile().withSouls(17).souls());
        assertEquals(0, profile().withSouls(-4).souls(), "a negative is stored as 0");
    }

    /** EVERY {@code with...} KEEPS HIS SOULS: the reflection scan {@code MaxSummonsProfileTest} runs, for this field. */
    @Test
    void everyWithMethodKeepsHisSouls() throws Exception {
        PlayerProfile set = profile().withSouls(23);
        List<String> checked = new ArrayList<>();
        for (Method m : PlayerProfile.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(m.getModifiers()) || Modifier.isStatic(m.getModifiers())) continue;
            if (!m.getName().startsWith("with") || m.getReturnType() != PlayerProfile.class) continue;
            if (m.getName().equals("withSouls")) continue;
            Object[] args = new Object[m.getParameterCount()];
            Class<?>[] types = m.getParameterTypes();
            for (int i = 0; i < args.length; i++) {
                Class<?> t = types[i];
                args[i] = t == int.class ? 3 : t == long.class ? 7L : t == boolean.class ? Boolean.TRUE : t == double.class ? 3.0
                        : t == String.class ? "x"
                        : t == FightReturn.class ? new FightReturn("world", 0, 64, 0, 0f, 0f) : null;
            }
            PlayerProfile after = (PlayerProfile) m.invoke(set, args);
            assertEquals(23, after.souls(), m.getName() + " dropped his souls");
            checked.add(m.getName());
        }
        assertTrue(checked.size() >= 10, "the scan reached the with-methods: " + checked);
    }

    /** KEPT THROUGH A SAVE AND A LOAD (a logout, a server stop and start): 0 survives as 0, 23 as 23. */
    @Test
    void hisSoulsRoundTripThroughTheFileRepository() {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile set = profile().withSouls(23);
        repo.save(set).join();
        assertEquals(23, repo.load(set.playerId()).join().orElseThrow().souls());
        repo.save(set.withSouls(0)).join();
        assertEquals(0, repo.load(set.playerId()).join().orElseThrow().souls());
    }

    /** A profile written before souls has no key, and reads 0 (never full); an untouched fresh profile writes no key. */
    @Test
    void aFileWithoutTheKeyReadsZero() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        repo.save(plain).join();
        String json = Files.readString(dir.resolve(plain.playerId() + ".json"));
        assertFalse(json.contains("souls"), "an untouched profile writes no key: " + json);
        assertEquals(0, repo.load(plain.playerId()).join().orElseThrow().souls());
        assertEquals(PlayerProfile.CURRENT_SCHEMA_VERSION, repo.load(plain.playerId()).join().orElseThrow().schemaVersion());
    }

    /** A negative value on disk (hand-edited) reads 0. */
    @Test
    void aNegativeValueOnDiskReadsZero() throws Exception {
        FilePlayerRepository repo = new FilePlayerRepository(dir, DIRECT);
        PlayerProfile plain = profile();
        repo.save(plain).join();
        Path f = dir.resolve(plain.playerId() + ".json");
        String json = Files.readString(f);
        Files.writeString(f, json.replaceFirst("\\{", "{\n  \"souls\": -9,"));
        assertEquals(0, repo.load(plain.playerId()).join().orElseThrow().souls());
    }
}
