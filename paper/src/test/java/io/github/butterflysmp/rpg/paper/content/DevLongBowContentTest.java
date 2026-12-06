package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S11 (the seat's brief, 2026-12-06): THE DEV 2-SECOND BOW IS THE BOW BUT FOR THREE THINGS. Ben: "I want to try a longer
 * draw time like 2s" / "just add a dev weapon for it and we will remove it later". Its draw is 40, it is a dev item, its
 * name says dev; and it claims no plain bow and no recipe makes it. Nothing else about bows moves: the Bow is asserted
 * unchanged beside it.
 */
class DevLongBowContentTest {

    private static final WeaponRegistry WEAPONS;

    static {
        Logger quiet = Logger.getLogger("DevLongBowContentTest-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        WEAPONS = new WeaponLoader(quiet).loadAll(new File("src/main/resources/content/weapons"));
    }

    @Test
    void itIsTheBowButForItsDrawItsFlagAndItsName() {
        WeaponDefinition bow = WEAPONS.find("bow").orElseThrow();
        WeaponDefinition dev = WEAPONS.find("dev_long_bow").orElseThrow();
        assertEquals(40, dev.drawTicks(), "Ben's 2 s");
        assertTrue(dev.devItem());
        assertEquals("Dev Bow (2s Draw)", dev.displayName(), "SEAT PLACEHOLDER: a name that says dev");
        assertEquals(Optional.empty(), dev.craftResult(), "it claims no plain bow, so the Bow's claim stands alone");
        // Everything else is the Bow's, field by field: the record with the four differences put back is the Bow.
        WeaponDefinition back = new WeaponDefinition(bow.id(), bow.displayName(), dev.element(), dev.rarity(),
                dev.weaponClass(), dev.material(), dev.attackDamage(), dev.attackSpeed(), dev.sweep(), dev.quiverSize(),
                dev.reloadTicks(), dev.triggers().stream().map(t -> new io.github.butterflysmp.rpg.core.weapon.TriggerBinding(
                        t.input(), new io.github.butterflysmp.rpg.core.ability.AbilityDefinition(
                        t.ability().id().replace("dev_long_bow", "bow"), t.ability().displayName().replace(dev.displayName(), bow.displayName()), t.ability().element(),
                        t.ability().cooldownTicks(), t.ability().cost(), t.ability().cast(), t.ability().onHit(),
                        t.ability().description(), t.ability().onCast()))).toList(),
                dev.flavor(), bow.craftResult(), dev.unscored(), dev.ammo(), dev.critChance(), dev.soulHarvesting(),
                Optional.of(io.github.butterflysmp.rpg.core.weapon.RangerSpec.bow(bow.drawTicks(), dev.chargeFan())), false);
        assertEquals(bow, back);
        // And the Bow itself did not move.
        assertEquals(20, bow.drawTicks());
        assertFalse(bow.devItem());
        assertEquals(Optional.of("bow"), bow.craftResult());
    }

    @Test
    void noRecipeMintsIt() throws IOException {
        List<Path> recipes;
        try (Stream<Path> walk = Files.list(Path.of("src/main/resources/content/recipes"))) {
            recipes = walk.filter(p -> p.toString().endsWith(".yml")).toList();
        }
        assertFalse(recipes.isEmpty(), "the walk is blind");
        int mints = 0;
        for (Path p : recipes) {
            String text = Files.readString(p, StandardCharsets.UTF_8);
            if (text.contains("mints: dev_long_bow")) mints++;
            if (text.contains("mints: slingshot")) mints += 100;   // CONTROL: a recipe the walk must see
        }
        assertEquals(100, mints, "the slingshot's recipe is seen (the control) and none mints the dev bow");
    }

    @Test
    void itsPullFramesFinishAtItsOwnDraw() {
        assertEquals("rpg:bow/dev_long_bow",
                io.github.butterflysmp.rpg.paper.weapon.BowModels.modelOf(WEAPONS.find("dev_long_bow").orElseThrow())
                        .orElseThrow().asString());
    }
}
