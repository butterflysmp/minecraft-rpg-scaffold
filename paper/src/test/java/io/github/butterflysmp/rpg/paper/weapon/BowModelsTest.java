package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * T6 OF THE RANGER REWORK (2026-12-05): each drawn bow's pack model scales {@code use_duration} by {@code 1/draw_ticks},
 * so the pull frames and the server's force cannot drift. Read off the SHIPPED content and the SHIPPED pack files.
 */
class BowModelsTest {

    private static final Pattern SCALE = Pattern.compile("\"scale\"\\s*:\\s*([0-9.]+)");

    private static WeaponRegistry shipped() {
        Logger quiet = Logger.getLogger("BowModelsTest-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        return new WeaponLoader(quiet).loadAll(new File("src/main/resources/content/weapons"));
    }

    private static double scaleIn(Path model) throws IOException {
        Matcher m = SCALE.matcher(Files.readString(model));
        assertTrue(m.find(), "no scale in " + model);
        double scale = Double.parseDouble(m.group(1));
        assertFalse(m.find(), "one range_dispatch, one scale: " + model);
        return scale;
    }

    @Test
    void everyDrawnBowsModelScalesItsPullToItsOwnDraw() throws IOException {
        Map<String, Integer> checked = new TreeMap<>();
        for (WeaponDefinition weapon : shipped().all()) {
            // N5 (2026-12-05): no draw, or vanilla's own 20, means NO model from this stack, and no pack file.
            if (weapon.drawTicks() <= 0 || weapon.drawTicks() == 20) {
                assertTrue(BowModels.modelOf(weapon).isEmpty(), weapon.id() + " wears no model of this stack");
                assertFalse(Files.exists(Path.of("src/main/resources/resourcepack/assets/rpg/items/bow/" + weapon.id()
                        + ".json")), weapon.id() + ": no pack model");
                continue;
            }
            var key = BowModels.modelOf(weapon).orElseThrow();
            assertEquals("rpg:bow/" + weapon.id(), key.asString());
            Path model = Path.of("src/main/resources/resourcepack/assets/rpg/items/" + key.getKey() + ".json");
            assertTrue(Files.isRegularFile(model), "missing pack model for " + weapon.id() + ": " + model);
            double scale = scaleIn(model);
            assertEquals(1.0, scale * weapon.drawTicks(), 1e-9,
                    weapon.id() + ": scale " + scale + " x draw_ticks " + weapon.drawTicks() + " must be 1");
            checked.put(weapon.id(), weapon.drawTicks());
        }
        assertEquals(Map.of("short_bow", 12, "withered_shortbow", 16), checked,   // 2026-12-07: - dev_long_bow (deleted); 2026-12-06: + dev_long_bow (S11)
                "the two bows whose draw is not 20, each checked (the loop is not empty)");
    }

    /** The mint wears it. Read from SOURCE (mint needs a live ItemMeta): UNGUARDABLE, NOT UNGUARDED, beyond this line. */
    @Test
    void theMintSetsTheModel() throws IOException {
        String raw = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/WeaponItems.java"));
        String code = raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        assertTrue(code.length() < raw.length(), "comment stripping removed nothing");
        assertTrue(code.contains("BowModels.modelOf(weapon).ifPresent(meta::setItemModel);"));
    }

    @Test
    void theModelIsVanillasBowJsonButForItsScale() throws IOException {
        // READ, the 26.3 client jar: assets/minecraft/items/bow.json, scale 0.05, thresholds 0.65 and 0.9.
        String bow = Files.readString(Path.of("src/main/resources/resourcepack/assets/rpg/items/bow/withered_shortbow.json"));
        String shortBow = Files.readString(Path.of("src/main/resources/resourcepack/assets/rpg/items/bow/short_bow.json"));
        assertEquals(bow.replaceAll("\"scale\": [0-9.]+", "S"), shortBow.replaceAll("\"scale\": [0-9.]+", "S"),
                "the models differ by their scale and nothing else");
        for (String frame : new String[]{"minecraft:item/bow_pulling_0", "minecraft:item/bow_pulling_1",
                "minecraft:item/bow_pulling_2", "\"threshold\": 0.65", "\"threshold\": 0.9", "minecraft:use_duration"}) {
            assertTrue(bow.contains(frame), frame);
        }
    }
}
