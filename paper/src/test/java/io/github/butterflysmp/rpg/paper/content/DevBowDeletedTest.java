package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.RefreshVerdict;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.PlumeDraw;
import io.github.butterflysmp.rpg.paper.weapon.VanillaShots;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D2 (the seat's brief, 2026-12-07; Ben: "Delete the Dev Bow. We don't need this anymore."). WHAT A {@code dev_long_bow}
 * ITEM ALREADY IN A PLAYER'S INVENTORY RESOLVES TO once its file is gone, on the SHIPPED content. No migration is built.
 *
 * <p>Every decision below is the one the server takes, from the item's {@code weapon_id} tag through the shipped
 * registry. READ, the code that acts on each (the report carries the whole read):
 * <ul>
 *   <li>the join's refresh ({@code GearRefresher.rebuild}) takes the {@code Dangling} arm: the item is LEFT UNTOUCHED and
 *       one {@code warnOnce} names the id;</li>
 *   <li>the draw ({@code PlumeDraw.drawWeapon}) finds no weapon, so the draw is not ours: vanilla draws and shoots it
 *       as a plain bow, from his own arrows;</li>
 *   <li>vanilla's wear is not cancelled on it ({@code VanillaShots.cancelsVanillaWear} of an empty lookup).</li>
 * </ul>
 */
class DevBowDeletedTest {

    private static final WeaponRegistry WEAPONS;

    static {
        Logger quiet = Logger.getLogger("DevBowDeletedTest-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        WEAPONS = new WeaponLoader(quiet).loadAll(new File("src/main/resources/content/weapons"));
    }

    @Test
    void theFileIsGoneAndTheRegistryHasNoDevBow() {
        assertFalse(Files.exists(Path.of("src/main/resources/content/weapons/dev_long_bow.yml")));
        assertFalse(Files.exists(Path.of("src/main/resources/resourcepack/assets/rpg/items/bow/dev_long_bow.json")));
        assertTrue(WEAPONS.find("dev_long_bow").isEmpty());
        assertTrue(WEAPONS.find("bow").isPresent(), "control: the registry is the shipped one");
    }

    /** The join's refresh: DANGLING, naming the id, never a remint into another weapon and never "not ours". */
    @Test
    void aLeftoverItemIsDanglingAndLeftAsItIs() {
        RefreshVerdict verdict = RefreshVerdict.decide("dev_long_bow", WEAPONS);
        assertEquals("dev_long_bow", assertInstanceOf(RefreshVerdict.Dangling.class, verdict).id());
        assertInstanceOf(RefreshVerdict.Remint.class, RefreshVerdict.decide("bow", WEAPONS), "control: the Bow re-mints");
    }

    /** The draw is not ours (vanilla's plain bow), and vanilla's wear is not cancelled on it. */
    @Test
    void itsDrawIsVanillasAndItsWearIsVanillas() {
        assertTrue(WEAPONS.find("dev_long_bow").filter(PlumeDraw::drawManaged).isEmpty(), "no managed draw");
        assertTrue(WEAPONS.find("bow").filter(PlumeDraw::drawManaged).isPresent(), "control: the Bow's draw is ours");
        assertFalse(VanillaShots.cancelsVanillaWear(WEAPONS.find("dev_long_bow")), "vanilla's wear applies");
    }
}
