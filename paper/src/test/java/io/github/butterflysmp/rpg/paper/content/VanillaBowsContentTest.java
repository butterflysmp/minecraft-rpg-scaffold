package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BOW AND THE CROSSBOW, AS BEN RULED THEM (2026-11-22, verbatim in each file's header and PLAN-weapon-tiers.md):
 * "The vanilla bow and cross bow are the wood/stone tier weapons"; "3. Bow at 14 and crossbow at 37"; "4. Both common
 * and kinetic"; "5. Vanilla crafting recipe and vanilla mob drops convert"; "I want to own the Quiver for the bow but
 * not the crossbow." Each SEAT PLACEHOLDER is pinned so that changing it is a visible edit.
 */
class VanillaBowsContentTest {

    private static Logger quiet() {
        Logger log = Logger.getLogger("VanillaBowsContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static File dir(String name) {
        File d = Path.of("src", "main", "resources", "content", name).toFile();
        assertTrue(d.isDirectory(), "no content directory " + d.getAbsolutePath());
        return d;
    }

    private static WeaponRegistry weapons() {
        return new WeaponLoader(quiet()).loadAll(dir("weapons"));
    }

    @Test
    void theBowIsBensNumbers() {
        WeaponDefinition bow = weapons().find("bow").orElseThrow();
        assertEquals("Bow", bow.displayName());
        assertEquals(WeaponClass.RANGER, bow.weaponClass());
        assertEquals(Rarity.COMMON, bow.rarity());              // Ben: "Both common and kinetic"
        assertEquals("kinetic", bow.element());
        assertEquals("bow", bow.material());
        assertEquals(23.0, bow.attackDamage(), 0.0);            // RESTATED 2026-12-12 (B7: 14 -> 23), BEN: "bow damage 14 -> 23"; was Ben: "Bow at 14"; x force is SEAT PLACEHOLDER
        // 2026-12-07 (the seat's Q2; Ben: "unlink the Quiver from Bows and link it to the player"). It was 8, on the bow.
        assertEquals(0, bow.quiverSize());
        assertEquals(io.github.butterflysmp.rpg.core.weapon.RoundStore.PLAYER_QUIVER, bow.roundStore());
        assertEquals(160, bow.reloadTicks());                  // Ben, 2026-12-08: "Increase the base quiver reload time to 8s"
        assertEquals("arrow", bow.ammo());
        assertEquals(Optional.of("bow"), bow.craftResult());   // Ben: "Vanilla crafting recipe ... convert"
        // THE BOW ENGINE (the Ranger rework, PR C, 2026-12-05): no longer vanilla's shot. Its draw is ours.
        assertTrue(bow.vanillaShotTrigger().isEmpty(), "the Bow binds no shot");
        assertTrue(bow.trigger("draw").isPresent(), "the Bow's release is its draw");
        assertEquals(20, bow.drawTicks(), "vanilla's full draw, SEAT PLACEHOLDER 2026-12-05");
        assertFalse(bow.chargeFan(), "only the Plume fans");
    }

    @Test
    void theCrossbowIsBensNumbers() {
        WeaponDefinition crossbow = weapons().find("crossbow").orElseThrow();
        assertEquals("Crossbow", crossbow.displayName());
        assertEquals(WeaponClass.RANGER, crossbow.weaponClass());
        assertEquals(Rarity.COMMON, crossbow.rarity());
        assertEquals("kinetic", crossbow.element());
        assertEquals("crossbow", crossbow.material());
        assertEquals(37.0, crossbow.attackDamage(), 0.0);      // Ben: "crossbow at 37"
        assertEquals(Optional.of("crossbow"), crossbow.craftResult());
        // THE CROSSBOW STANDARD (the Ranger rework, PR F, 2026-12-05; the seat's T7 and F8 (a)): a magazine weapon, one
        // shot per right-click. Until then it had no quiver ("Ben: not the crossbow's quiver") and vanilla's 25-tick
        // charge, through 'shot'; that is the record in crossbow.yml's header. Ben's 37 stands.
        assertTrue(crossbow.vanillaShotTrigger().isEmpty(), "the Crossbow binds no shot");
        assertEquals(5, crossbow.quiverSize(), "SEAT PLACEHOLDER 2026-12-05: a magazine of 5");
        assertEquals(60, crossbow.reloadTicks(), "RESTATED 2026-12-12 (B7: 40 -> 60), BEN: \"Crossbow Reload time 2s -> 3s\"; was a SEAT PLACEHOLDER of 2026-12-05");
        assertEquals("Magazine", crossbow.storeName());
        var shot = crossbow.trigger("right_click").orElseThrow().ability();
        assertEquals(40, shot.cooldownTicks(), "the fire interval, RESTATED 2026-12-12 (B7: 20 -> 40), BEN: \"Crossbow Time between shots 1.0s -> 2.0s\"; was a SEAT PLACEHOLDER of 2026-12-05");
        var cast = assertInstanceOf(CastSpec.Projectile.class, shot.cast(), "our projectile");
        assertEquals(3.15, cast.speed(), 0.0, "READ: vanilla's crossbow arrow, getShootingPower 3.15f");
        assertEquals(0.05, cast.gravity(), 0.0, "READ: AbstractArrow.getDefaultGravity");
        assertEquals("arrow", cast.body());
        assertEquals(List.of(new EffectSpec.WeaponDamage("kinetic"), new EffectSpec.Knockback(0.1)), shot.onHit(),
                "one kinetic weapon hit, 37, and knockback 0.1 (Ben, 2026-12-05: \"2. sure\")");
    }

    /** Both claims hold across ALL shipped gear, and both materials convert on arrival (the swords' route). */
    @Test
    void bothRecipesAreClaimedAndBothMaterialsConvertOnArrival() {
        WeaponRegistry weapons = weapons();
        List<GearDefinition> all = new ArrayList<>(weapons.all());
        all.addAll(new ShieldLoader(quiet()).loadAll(dir("shields")).all());
        all.addAll(new ArmorLoader(quiet()).loadAll(dir("armor")).all());
        all.addAll(new ToolLoader(quiet()).loadAll(dir("tools")).all());
        List<String> problems = new ArrayList<>();
        CraftResultIndex index = CraftResultIndex.build(all, List.of(), problems::add);
        assertEquals(List.of(), problems, "no contest anywhere in shipped gear");
        assertEquals("bow", index.forResult("bow").orElseThrow().id());
        assertEquals("crossbow", index.forResult("crossbow").orElseThrow().id());

        ArrivalClaims claims = ArrivalClaims.build(weapons.all(), index, new SmithingUpgrades(List.of()), problems::add);
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "bow"), claims.decide(false, "bow"));
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "crossbow"), claims.decide(false, "crossbow"));
        // CONTROL: a minted short_bow (tagged) is left alone; ruling 13, a mob's own bow is never asked (it is not an
        // arrival into a player's inventory).
        assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, claims.decide(true, "bow").kind());
        assertEquals(List.of(), problems);
    }

    /** Ruling H: the Bow keeps the full ranger pool; the Crossbow's is power and unbreaking. */
    @Test
    void eachPoolHoldsOnlyWhatTheWeaponHas() {
        RollPools roll = RollPools.load();
        // 2026-12-07 (Q2): no expanded_quiver: a bow has no quiver on its item (it moves to the leggings, E1).
        // RESTATED 2026-12-20 (unbreakable gear, update 6): - unbreaking on both, every weapon being unbreakable.
        assertEquals(List.of("deft_hands", "looting", "power"),   // 2026-12-20 (update 6): + looting, every weapon
                roll.after(roll.weapons().find("bow").orElseThrow()));
        // 2026-12-07 (E1): no expanded_quiver either: it rolls on leggings, on no weapon.
        assertEquals(List.of("deft_hands", "extended_mag", "looting", "power"),   // 2026-12-20 (update 6): + looting, every weapon. 2026-12-07 (M1): + extended_mag, a magazine
                roll.after(roll.weapons().find("crossbow").orElseThrow()),
                "PR F (2026-12-05): a reload gives it deft_hands; it held only power and unbreaking until then");
    }
}
