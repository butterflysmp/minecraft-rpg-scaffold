package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S1 OF THE SLINGSHOT (the seat's brief, 2026-12-06): the third Ranger type. A slingshot fires on its release (the
 * {@code draw} trigger, through the same release entry as a bow), after a wind-up of {@code wind_ticks}; it has no
 * store, so no reload, and no left-click. Every refusal is CAUSED with a weapon valid but for that one shape, beside the
 * control that differs only in it ({@link RangerTypeTest}'s method).
 */
class SlingshotTypeTest {

    private static final RangerSpec SLINGSHOT = RangerSpec.slingshot(12);

    private static TriggerBinding trigger(String input) {
        return new TriggerBinding(input, new AbilityDefinition("w/" + input, "Shot", "kinetic", 0, null, null,
                List.of(), List.of()));
    }

    private static WeaponDefinition weapon(String material, double baseDamage, int quiver, int reload,
                                           List<TriggerBinding> triggers, RangerSpec spec) {
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, material, baseDamage, 0.0, 0.0,
                quiver, reload, triggers, List.of(), Optional.empty(), false, 0.0, 0.0, Optional.ofNullable(spec));
    }

    private static WeaponDefinition control() {
        return weapon("stick", 6.0, 0, 0, List.of(trigger("draw")), SLINGSHOT);
    }

    private static String refused(Runnable build) {
        return assertThrows(IllegalArgumentException.class, build::run).getMessage();
    }

    @Test
    void theControlLoads() {
        WeaponDefinition w = control();
        assertEquals(RangerType.SLINGSHOT, w.storeType());
        assertEquals(12, w.windTicks());
        assertEquals(0, w.drawTicks(), "a slingshot is not a drawn bow");
    }

    @Test
    void aSlingshotHasNoStore() {
        String m = refused(() -> weapon("stick", 6.0, 8, 60, List.of(trigger("draw")), SLINGSHOT));
        assertTrue(m.contains("is a slingshot and declares quiver_size"), m);
    }

    /**
     * A reload is refused on every weapon that has no store (the generic rule), and a slingshot may have no store; so the
     * reload input does nothing on one: {@code Quivers.tryReloadHeldWeapon} filters on {@link WeaponDefinition#hasQuiver}.
     */
    @Test
    void aSlingshotHasNoReload_soTheReloadInputDoesNothing() {
        String m = refused(() -> weapon("stick", 6.0, 0, 60, List.of(trigger("draw")), SLINGSHOT));
        assertTrue(m.contains("declares reload_ticks but no quiver_size"), m);
        assertFalse(control().hasQuiver(), "no store, so the reload input's filter passes nothing");
    }

    @Test
    void aSlingshotHasNoLeftClick() {
        List<TriggerBinding> both = new ArrayList<>(List.of(trigger("draw"), trigger("left_click")));
        String m = refused(() -> weapon("stick", 6.0, 0, 0, both, SLINGSHOT));
        assertTrue(m.contains("is a slingshot and binds a left_click trigger"), m);
    }

    @Test
    void aSlingshotFiresOnItsReleaseAndHasNoRightClickOfItsOwn() {
        String none = refused(() -> weapon("stick", 6.0, 0, 0, List.of(trigger("right_click")), SLINGSHOT));
        assertTrue(none.contains("is a slingshot and binds no 'draw' trigger"), none);
        List<TriggerBinding> both = List.of(trigger("draw"), trigger("right_click"));
        String twice = refused(() -> weapon("stick", 6.0, 0, 0, both, SLINGSHOT));
        assertTrue(twice.contains("is a slingshot and binds a right_click trigger"), twice);
    }

    @Test
    void aSlingshotRequiresWindTicks() {
        String m = refused(() -> new RangerSpec(RangerType.SLINGSHOT, Optional.empty(), 0, false, 0));
        assertTrue(m.contains("a slingshot needs wind_ticks"), m);
        String neg = refused(() -> RangerSpec.slingshot(-1));
        assertTrue(neg.contains("wind_ticks must be > 0"), neg);
    }

    @Test
    void onlyASlingshotMayAuthorWindTicks_andItAuthorsNoDraw() {
        String bow = refused(() -> new RangerSpec(RangerType.BOW, Optional.empty(), 20, false, 12));
        assertTrue(bow.contains("wind_ticks is a slingshot's"), bow);
        String draw = refused(() -> new RangerSpec(RangerType.SLINGSHOT, Optional.empty(), 20, false, 12));
        assertTrue(draw.contains("draw_ticks is a bow's"), draw);
    }

    @Test
    void aSlingshotRequiresABaseDamage() {
        String m = refused(() -> weapon("stick", 0.0, 0, 0, List.of(trigger("draw")), SLINGSHOT));
        assertTrue(m.contains("is a slingshot and declares no attack_damage"), m);
    }

    /** Vanilla's own use of a bow or a crossbow would fight the wind-up (the account's R3 and R4). */
    @Test
    void aSlingshotIsNeverCarriedInABowOrACrossbow() {
        for (String material : List.of("bow", "crossbow", "minecraft:bow")) {
            String m = refused(() -> weapon(material, 6.0, 0, 0, List.of(trigger("draw")), SLINGSHOT));
            assertTrue(m.contains("is a slingshot and may not be carried in"), material + ": " + m);
        }
    }

    @Test
    void aSlingshotDeclaresNoException() {
        // RESTATED 2026-12-23 (u8/f-free-reload, R2): the example was OTHER_AMMO, an exception that no longer exists. The rule is the same.
        String m = refused(() -> weapon("stick", 6.0, 0, 0, List.of(trigger("draw")),
                new RangerSpec(RangerType.SLINGSHOT, Optional.of(RangerException.SOUL_FED), 0, false, 12)));
        assertTrue(m.contains("is a slingshot and declares ranger_exception"), m);
    }

    @Test
    void theTokenParses() {
        assertEquals(RangerType.SLINGSHOT, RangerType.fromName("slingshot"));
        assertEquals(RangerType.SLINGSHOT, RangerType.fromName(" Slingshot "));
    }

    // ------------------------------------------------------------------ B3 (2026-12-12): a borrowed model

    /** The Gilded Slingshot wears the Slingshot's pack model until Ben's skin: model: slingshot. */
    @Test
    void aSlingshotMayBorrowAnotherSlingshotsModel() {
        RangerSpec gilded = new RangerSpec(RangerType.SLINGSHOT, Optional.empty(), 0, false, 12, Optional.of("slingshot"));
        assertEquals(Optional.of("slingshot"), gilded.model());
        assertEquals(Optional.empty(), RangerSpec.slingshot(12).model(), "absent: it wears its own id's model");
    }

    @Test
    void onlyASlingshotMayBorrowAModel_andABlankOneIsRefused() {
        String bow = refused(() -> new RangerSpec(RangerType.BOW, Optional.empty(), 20, false, 0, Optional.of("slingshot")));
        assertTrue(bow.contains("model is a slingshot's"), bow);
        String crossbow = refused(() -> new RangerSpec(RangerType.CROSSBOW, Optional.empty(), 0, false, 0,
                Optional.of("slingshot")));
        assertTrue(crossbow.contains("model is a slingshot's"), crossbow);
        String blank = refused(() -> new RangerSpec(RangerType.SLINGSHOT, Optional.empty(), 0, false, 12, Optional.of(" ")));
        assertTrue(blank.contains("a blank model"), blank);
    }
}
