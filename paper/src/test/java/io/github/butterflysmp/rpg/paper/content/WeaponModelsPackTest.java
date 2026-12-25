package io.github.butterflysmp.rpg.paper.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.mining.PackBytes;
import io.github.butterflysmp.rpg.paper.weapon.BowModels;
import io.github.butterflysmp.rpg.paper.weapon.SlingshotItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponModel;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * G4 (pack/b-gilded-bow-skin, 2026-12-13): CONTENT AND PACK AGREE FOR EVERY WEAPON'S LOOK. Every item model a shipped
 * weapon mints with ({@link BowModels}, {@link SlingshotItems} and, since 2026-12-20, {@link WeaponModel}: the three mint sites in
 * {@code WeaponItems.mint}) has its
 * item definition in the pack; every {@code rpg:} model that definition reaches, through models and their parents, is
 * in the pack; every {@code rpg:} picture those models name is in the pack. "In the pack" means BOTH in the tree and in
 * {@link PackBytes#FILES}, the list the zip is built from: a file in the tree and not in the list is never sent.
 *
 * <p>Without this, a definition naming a model or picture the zip lacks draws vanilla's missing-model cube or the
 * magenta-and-black missing texture in Ben's hand, and nothing goes red until he draws the bow. Each bow's scale against
 * its draw_ticks is {@code BowModelsTest.everyDrawnBowsModelScalesItsPullToItsOwnDraw}.
 *
 * <p>Paths, READ from the 26.3 client (G1): an item definition {@code ns:path} is {@code assets/ns/items/path.json}, a
 * model {@code ns:path} is {@code assets/ns/models/path.json}, a texture {@code ns:path} is
 * {@code assets/ns/textures/path.png}; an unprefixed id is {@code minecraft:}. A {@code minecraft:} id is vanilla's own
 * and is not looked for in the pack.
 */
class WeaponModelsPackTest {

    private static final Path PACK = Path.of("src/main/resources/resourcepack");

    private static List<WeaponDefinition> shippedWeapons() {
        Logger quiet = Logger.getLogger("WeaponModelsPackTest-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        List<WeaponDefinition> all = new ArrayList<>(new WeaponLoader(quiet).loadAll(new File("src/main/resources/content/weapons")).all());
        assertFalse(all.isEmpty(), "the shipped weapons load");
        return all;
    }

    /**
     * The model a weapon mints with: WeaponItems.mint sets BowModels', then SlingshotItems', then (2026-12-20, the Blast
     * Fungus item piece) WeaponModel's, so the later one wins.
     */
    private static Optional<NamespacedKey> mintedModel(WeaponDefinition w) {
        Optional<NamespacedKey> own = WeaponModel.modelOf(w);
        if (own.isPresent()) return own;
        Optional<NamespacedKey> slingshot = SlingshotItems.modelOf(w);
        return slingshot.isPresent() ? slingshot : BowModels.modelOf(w);
    }

    private static void inThePack(String rel, String why) {
        assertTrue(Files.isRegularFile(PACK.resolve(rel)), rel + " is not in the pack's tree (" + why + ")");
        assertTrue(PackBytes.FILES.contains(rel), rel + " is missing from PackBytes.FILES, so never zipped (" + why + ")");
    }

    private static NamespacedKey key(String id) {
        return NamespacedKey.fromString(id.contains(":") ? id : "minecraft:" + id);
    }

    private static JsonObject json(String rel) throws IOException {
        return JsonParser.parseString(Files.readString(PACK.resolve(rel), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** Every {@code "model": "<id>"} string in an item definition, at any depth. */
    private static void modelsIn(JsonElement e, Set<String> out) {
        if (e.isJsonObject()) {
            for (var entry : e.getAsJsonObject().entrySet()) {
                JsonElement v = entry.getValue();
                if (entry.getKey().equals("model") && v.isJsonPrimitive()) out.add(v.getAsString());
                else modelsIn(v, out);
            }
        } else if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) modelsIn(x, out);
        }
    }

    @Test
    void everyModelAWeaponMintsWithReachesOnlyFilesThePackShips() throws IOException {
        Map<String, String> definitions = new TreeMap<>();   // weapon -> its item definition
        Set<String> models = new TreeSet<>();                // every rpg: model file reached
        Set<String> pictures = new TreeSet<>();              // every rpg: picture reached
        int vanillaRefs = 0;
        for (WeaponDefinition w : shippedWeapons()) {
            Optional<NamespacedKey> minted = mintedModel(w);
            if (minted.isEmpty()) continue;
            NamespacedKey item = minted.get();
            String definition = "assets/" + item.getNamespace() + "/items/" + item.getKey() + ".json";
            inThePack(definition, w.id() + " mints with " + item);
            definitions.put(w.id(), definition);

            Set<String> named = new TreeSet<>();
            modelsIn(json(definition), named);
            assertFalse(named.isEmpty(), definition + " names no model");
            List<String> queue = new ArrayList<>(named);
            while (!queue.isEmpty()) {
                NamespacedKey m = key(queue.remove(0));
                if (m.getNamespace().equals("minecraft")) { vanillaRefs++; continue; }
                String modelFile = "assets/" + m.getNamespace() + "/models/" + m.getKey() + ".json";
                inThePack(modelFile, definition + " reaches " + m);
                if (!models.add(modelFile)) continue;
                JsonObject model = json(modelFile);
                if (model.has("parent")) queue.add(model.get("parent").getAsString());
                if (model.has("textures")) {
                    for (var t : model.getAsJsonObject("textures").entrySet()) {
                        String ref = t.getValue().getAsString();
                        if (ref.startsWith("#")) continue;   // a reference to another texture slot, not a picture
                        NamespacedKey tex = key(ref);
                        if (tex.getNamespace().equals("minecraft")) continue;
                        String png = "assets/" + tex.getNamespace() + "/textures/" + tex.getKey() + ".png";
                        inThePack(png, modelFile + " names " + tex);
                        pictures.add(png);
                    }
                }
            }
        }
        // The walk is not empty, and it is exactly what this stack ships (2026-12-13). A new skin restates these.
        // RESTATED 2026-12-13 (pack/c-gilded-crossbow-skin, X6): + the Gilded Crossbow's definition, its 5 models, its 5 pictures.
        // RESTATED 2026-12-14 (pack/e-slingshot-rest, R5): + the Slingshot's at-rest model and Ben's picture, reached through
        // both slingshots (the Gilded Slingshot borrows the definition); the definitions themselves are unchanged.
        // RESTATED 2026-12-20 (the Blast Fungus item piece): + the Blast Fungus's definition, its model and Ben's picture.
        assertEquals(Map.of(
                "blast_fungus", "assets/rpg/items/weapon/blast_fungus.json",
                "gilded_crossbow", "assets/rpg/items/crossbow/gilded_crossbow.json",
                "gilded_bow", "assets/rpg/items/bow/gilded_bow.json",
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): its own definition, on vanilla's bow pictures
                "tattered_bow", "assets/rpg/items/bow/tattered_bow.json",
                "short_bow", "assets/rpg/items/bow/short_bow.json",
                "withered_shortbow", "assets/rpg/items/bow/withered_shortbow.json",
                "slingshot", "assets/rpg/items/slingshot/slingshot.json",
                "gilded_slingshot", "assets/rpg/items/slingshot/slingshot.json"), definitions);
        assertEquals(Set.of(
                "assets/rpg/models/item/bow/gilded_bow.json",
                "assets/rpg/models/item/bow/gilded_bow_pulling_0.json",
                "assets/rpg/models/item/bow/gilded_bow_pulling_1.json",
                "assets/rpg/models/item/bow/gilded_bow_pulling_2.json",
                "assets/rpg/models/item/crossbow/gilded_crossbow.json",
                "assets/rpg/models/item/crossbow/gilded_crossbow_pulling_0.json",
                "assets/rpg/models/item/crossbow/gilded_crossbow_pulling_1.json",
                "assets/rpg/models/item/crossbow/gilded_crossbow_pulling_2.json",
                "assets/rpg/models/item/crossbow/gilded_crossbow_arrow.json",
                "assets/rpg/models/item/slingshot/slingshot.json",
                "assets/rpg/models/item/weapon/blast_fungus.json"), models);
        assertEquals(Set.of(
                "assets/rpg/textures/item/bow/gilded_bow.png",
                "assets/rpg/textures/item/bow/gilded_bow_pulling_0.png",
                "assets/rpg/textures/item/bow/gilded_bow_pulling_1.png",
                "assets/rpg/textures/item/bow/gilded_bow_pulling_2.png",
                "assets/rpg/textures/item/crossbow/gilded_crossbow_standby.png",
                "assets/rpg/textures/item/crossbow/gilded_crossbow_pulling_0.png",
                "assets/rpg/textures/item/crossbow/gilded_crossbow_pulling_1.png",
                "assets/rpg/textures/item/crossbow/gilded_crossbow_pulling_2.png",
                "assets/rpg/textures/item/crossbow/gilded_crossbow_arrow.png",
                "assets/rpg/textures/item/slingshot/slingshot.png",
                "assets/rpg/textures/item/weapon/blast_fungus.png"), pictures);
        assertTrue(vanillaRefs > 0, "CONTROL: the walk met vanilla's own models (the short bows' and the slingshot's frames)");
    }

    /** The positive control for {@link #inThePack}: a path the pack does not ship is refused by both halves. */
    @Test
    void theLookupRefusesAFileThePackDoesNotShip() {
        String absent = "assets/rpg/items/bow/bow.json";
        assertFalse(Files.exists(PACK.resolve(absent)));
        assertFalse(PackBytes.FILES.contains(absent));
        assertTrue(PackBytes.FILES.contains("assets/rpg/items/bow/gilded_bow.json"), "CONTROL: a file it ships is listed");
    }
}
