package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.RoundStore;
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
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PLAYER'S QUIVER ON SHIPPED CONTENT (the seat's Q1 and Q2, 2026-12-07; Ben: "unlink the Quiver from Bows and link
 * it to the player"). Read off the real content folder, and a shipped bow file re-authored with a quiver_size run
 * through the real loader.
 */
class PlayerQuiverContentTest {

    @TempDir
    Path dir;

    private Logger log;
    private final List<String> warnings = new ArrayList<>();

    @BeforeEach
    void setUp() {
        log = Logger.getLogger("PlayerQuiverContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) {
                if (record.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(record.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    /**
     * Q2's pin: ONLY a ranger_type crossbow authors quiver_size, and every bow is the player's quiver. RESTATED 2026-12-23
     * (Ben: "Bows no longer reload."): a bow authored a reload; it authors none.
     */
    @Test
    void onlyACrossbowAuthorsAQuiverSize_andEveryBowIsThePlayers() {
        Map<String, Integer> sized = new TreeMap<>();
        Map<String, String> stores = new TreeMap<>();
        for (WeaponDefinition w : RangerTypeContentTest.shipped().all()) {
            if (w.quiverSize() > 0) {
                sized.put(w.id(), w.quiverSize());
                assertEquals(RangerType.CROSSBOW, w.ranger().orElseThrow().type(), w.id() + " authors quiver_size");
            }
            if (w.roundStore() != RoundStore.NONE) stores.put(w.id(), w.roundStore().name());
            if (w.ranger().map(r -> r.type() == RangerType.BOW).orElse(false)) {
                assertEquals(0, w.quiverSize(), w.id());
                assertEquals(0, w.reloadTicks(), w.id() + " declares no reload");
                assertFalse(w.hasReload(), w.id());
                assertTrue(w.usesRounds(), w.id());
            }
        }
        assertEquals(Map.of("boltor", 8, "breacher", 2, "crossbow", 5, "dragons_breath", 5, "gilded_crossbow", 6, "locust", 12),
                sized, "the six crossbows' magazines (RESTATED 2026-12-12, B7: five -> six, + gilded_crossbow's 6, Ben's \"Magazine 6\"); the five unmoved");
        // RESTATED 2026-12-12 (B7): + the gilded bow and crossbow, each its base's store. Eleven pairs pass Map.of's ten.
        assertEquals(new TreeMap<>(Map.ofEntries(
                Map.entry("bow", "PLAYER_QUIVER"), Map.entry("short_bow", "PLAYER_QUIVER"), Map.entry("withered_shortbow", "PLAYER_QUIVER"),
                Map.entry("dragons_plume", "PLAYER_QUIVER"), Map.entry("gilded_bow", "PLAYER_QUIVER"),
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): the player's quiver, as every bow
                Map.entry("tattered_bow", "PLAYER_QUIVER"), Map.entry("whisper_of_the_void", "PLAYER_QUIVER"),   // RESTATED 2026-12-18 (R1): + whisper_of_the_void, the plain Bow's store
                Map.entry("boltor", "ITEM"), Map.entry("breacher", "ITEM"), Map.entry("crossbow", "ITEM"),
                Map.entry("dragons_breath", "ITEM"), Map.entry("locust", "ITEM"), Map.entry("gilded_crossbow", "ITEM"))),
                stores, "the slingshot, the Gilded Slingshot and the Revenant Repeater use no store, so are absent");
    }

    /**
     * Q2, THROUGH THE REAL LOADER: the shipped bow.yml with a quiver_size added is refused by name, and the refusal names
     * the player's quiver. The control: the same file as shipped loads, with no warning.
     */
    @Test
    void aBowAuthoringAQuiverSizeIsRefusedNamingThePlayersQuiver() throws IOException, Exception {
        Path shippedBow = Path.of(PlayerQuiverContentTest.class.getResource("/content/weapons/bow.yml").toURI());
        String yaml = Files.readString(shippedBow, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("bow.yml"), yaml, StandardCharsets.UTF_8);
        WeaponRegistry control = new WeaponLoader(log).loadAll(new File(dir.toString()));
        assertTrue(control.find("bow").isPresent(), "the control: the shipped file loads");
        assertEquals(List.of(), warnings);

        Files.writeString(dir.resolve("bow.yml"), yaml + "\nquiver_size: 8\n", StandardCharsets.UTF_8);
        WeaponRegistry refused = new WeaponLoader(log).loadAll(new File(dir.toString()));
        assertTrue(refused.find("bow").isEmpty(), "a bow with a quiver_size does not load");
        assertTrue(String.join("\n", warnings).contains(
                "is a bow and declares quiver_size; a bow's arrows are the player's quiver, not the weapon's"),
                String.join("\n", warnings));
    }

    /**
     * B6 (u8/e-bow-refill, 2026-12-23), THROUGH THE REAL LOADER: a bow naming a reload_ticks or an ammo, at any value, is
     * refused, and the refusal names the file and the key. The controls: the shipped bow.yml loads with no warning, and a
     * crossbow, whose file has a reload_ticks, loads beside it.
     */
    @Test
    void aBowNamingAReloadOrAnAmmoIsRefusedByFileAndKey() throws IOException, Exception {
        Path weapons = Path.of(PlayerQuiverContentTest.class.getResource("/content/weapons/bow.yml").toURI()).getParent();
        String bow = Files.readString(weapons.resolve("bow.yml"), StandardCharsets.UTF_8);
        String crossbow = Files.readString(weapons.resolve("boltor.yml"), StandardCharsets.UTF_8);
        assertTrue(crossbow.contains("reload_ticks:"), "the control names the key");
        Files.writeString(dir.resolve("boltor.yml"), crossbow, StandardCharsets.UTF_8);
        for (String line : List.of("reload_ticks: 160", "reload_ticks: 0", "ammo: arrow")) {
            warnings.clear();
            Files.writeString(dir.resolve("bow.yml"), bow, StandardCharsets.UTF_8);
            WeaponRegistry control = new WeaponLoader(log).loadAll(new File(dir.toString()));
            assertTrue(control.find("bow").isPresent() && control.find("boltor").isPresent(), "the controls load");
            assertEquals(List.of(), warnings);

            Files.writeString(dir.resolve("bow.yml"), bow + "\n" + line + "\n", StandardCharsets.UTF_8);
            WeaponRegistry refused = new WeaponLoader(log).loadAll(new File(dir.toString()));
            assertTrue(refused.find("bow").isEmpty(), line);
            assertTrue(refused.find("boltor").isPresent(), "a crossbow keeps its reload");
            // RESTATED 2026-12-23 (u8/f-free-reload, R3): the ammo row reads the one refusal every weapon gets, not a bow's own.
            String refusal = line.startsWith("ammo:")
                    ? "weapon 'bow.yml': weapon 'bow' declares " + line + "; no weapon reloads from the inventory, so remove the key"
                    : "weapon 'bow.yml': weapon 'bow' is a bow and declares " + line
                            + "; a bow has no reload and takes no ammo, the player's quiver refills itself";
            assertTrue(String.join("\n", warnings).contains(refusal), String.join("\n", warnings));
        }
    }
}
