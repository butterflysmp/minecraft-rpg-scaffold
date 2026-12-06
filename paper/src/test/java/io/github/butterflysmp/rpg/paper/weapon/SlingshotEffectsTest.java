package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoEffect;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.SlingshotShot;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.AmmoLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S6 ON THE SHIPPED CONTENT AND ITS WIRING (the seat's brief, 2026-12-06). The decisions are core's
 * ({@code AmmoImpactsTest}); here, what each shipped ammunition's shot carries, and the joints no unit test can drive
 * (a live sheep, a spawned chicken), pinned in the method that holds each.
 */
class SlingshotEffectsTest {

    private static Logger quiet() {
        Logger log = Logger.getLogger("SlingshotEffectsTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static final WeaponRegistry WEAPONS = new WeaponLoader(quiet()).loadAll(new File("src/main/resources/content/weapons"));
    private static final AmmoRegistry AMMO = new AmmoLoader(quiet(), name -> true).loadAll(new File("src/main/resources/content/ammo"));

    private static List<EffectSpec> carried(String ammoMaterial) {
        AmmoDefinition a = AMMO.forMaterial(ammoMaterial).orElseThrow();
        List<EffectSpec> authored = WEAPONS.find("slingshot").orElseThrow().trigger(WeaponDefinition.DRAW_TRIGGER)
                .orElseThrow().ability().onHit();
        return SlingshotShot.of(a, ammoMaterial, 1.0, 3.0, 100).onHit(authored);
    }

    /** A dye's shot: NO damage event, no knockback (every targeted effect dropped); the sheep effect, in its colour. */
    @Test
    void aDyesShotCarriesOnlyItsSheepEffect() {
        assertEquals(List.of(new EffectSpec.AmmoImpact(AmmoEffect.DYE_SHEEP, "lime_dye")), carried("lime_dye"));
    }

    @Test
    void anEggsShotDamagesPushesAndHatches() {
        assertEquals(List.of(new EffectSpec.WeaponDamage("kinetic"), new EffectSpec.Knockback(0.1),
                new EffectSpec.AmmoImpact(AmmoEffect.HATCH_CHICKEN, "egg")), carried("egg"));
    }

    /** The snowball, the flint, the nuggets and the amethyst: no effect beyond their stats (S6). */
    @Test
    void everyOtherAmmunitionCarriesTheSlingshotsPayloadUnchanged() {
        List<EffectSpec> authored = List.of(new EffectSpec.WeaponDamage("kinetic"), new EffectSpec.Knockback(0.1));
        for (String m : List.of("snowball", "flint", "gold_nugget", "copper_nugget", "iron_nugget", "amethyst_shard")) {
            assertEquals(authored, carried(m), m);
        }
    }

    // ------------------------------------------------------------------ the wiring, read from source

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";

    private static String code(String file) throws IOException {
        return Files.readString(Path.of(P + file), StandardCharsets.UTF_8).replace("\r", "")
                .replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
    }

    @Test
    void theShotCarriesItsPayload_andTheWorldPerformsTheImpact() throws IOException {
        assertTrue(code("weapon/WeaponFire.java").contains(".withOnHit(shot.onHit(binding.ability().onHit()))"),
                "the shot's payload replaces the authored one");
        assertTrue(code("adapter/PaperCombatWorld.java").contains(
                "io.github.butterflysmp.rpg.paper.weapon.SlingshotImpacts.apply(world, ctx, caster, target, effect, item, at);"));
    }

    @Test
    void theEggHatchesByVanillasRollsAndReason() throws IOException {
        String impacts = code("weapon/SlingshotImpacts.java");
        assertTrue(impacts.contains("int chicks = AmmoImpacts.chicks(random.nextInt(8), random.nextInt(32));"), "both rolls");
        assertTrue(impacts.contains("world.spawn(spot, Chicken.class, CreatureSpawnEvent.SpawnReason.EGG, chicken -> {"));
        assertTrue(impacts.contains("chicken.setBaby();"));
        assertTrue(impacts.contains("new ItemStack(material).getData(DataComponentTypes.CHICKEN_VARIANT)"), "the egg's variant");
    }

    @Test
    void theDyeDoesWhatAHandHeldDyeDoes() throws IOException {
        String impacts = code("weapon/SlingshotImpacts.java");
        assertTrue(impacts.contains("if (!(entity instanceof Sheep sheep)) {"), "on anything else, nothing");
        assertTrue(impacts.contains("if (!AmmoImpacts.dyes(!sheep.isDead(), sheep.isSheared(), before, colour)) {"));
        assertTrue(impacts.contains("if (!event.callEvent()) {"), "a cancelled event dyes nothing");
        assertTrue(impacts.contains("sheep.setColor(event.getColor());"), "the EVENT's colour, as vanilla");
    }
}
