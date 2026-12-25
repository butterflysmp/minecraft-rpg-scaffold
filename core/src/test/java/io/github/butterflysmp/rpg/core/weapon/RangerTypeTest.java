package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T1 AND T2 OF THE RANGER REWORK (the seat, 2026-12-05): each type's forbidden shapes are refused by
 * {@link WeaponDefinition}, each by a message naming the shape; each store wears its type's name. Every refusal is
 * CAUSED here with a weapon that is valid but for that one shape, beside a control that differs only in it.
 */
class RangerTypeTest {

    private static List<TriggerBinding> rightClick(ResourceCost cost) {
        return List.of(new TriggerBinding("right_click", new AbilityDefinition("w/right_click", "Fire", "kinetic", 16,
                cost, null, List.of(), List.of())));
    }

    /** A bow fires on its draw (T1, PR D); every other type here on a right_click. */
    private static List<TriggerBinding> triggersFor(ResourceCost cost, RangerSpec spec) {
        if (spec == null || spec.type() != RangerType.BOW) return rightClick(cost);
        return List.of(new TriggerBinding("draw", new AbilityDefinition("w/draw", "Draw", "kinetic", 0,
                cost, null, List.of(), List.of())));
    }

    private static WeaponDefinition weapon(WeaponClass weaponClass, String material, int quiver, String ammo,
                                           ResourceCost cost, RangerSpec spec) {
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, weaponClass, material, 0.0, 0.0, 0.0,
                quiver, quiver > 0 ? 60 : 0, triggersFor(cost, spec), List.of(), Optional.empty(), false, ammo, 0.0, 0.0,
                Optional.ofNullable(spec));
    }

    private static String refusal(WeaponClass weaponClass, String material, int quiver, String ammo, ResourceCost cost,
                                  RangerSpec spec) {
        return assertThrows(IllegalArgumentException.class,
                () -> weapon(weaponClass, material, quiver, ammo, cost, spec)).getMessage();
    }

    private static final RangerSpec BOW = RangerSpec.bow(20, false);
    private static final RangerSpec CROSSBOW = RangerSpec.of(RangerType.CROSSBOW);

    @Test
    void theControlsLoad() {
        // Every refusal below differs from one of these in exactly the shape it refuses.
        weapon(WeaponClass.RANGER, "bow", 0, null, null, BOW);
        weapon(WeaponClass.RANGER, "crossbow", 8, null, null, CROSSBOW);
        weapon(WeaponClass.RANGER, "crossbow", 0, null, new ResourceCost("souls", 1),
                RangerSpec.of(RangerType.CROSSBOW, RangerException.SOUL_FED));
        weapon(WeaponClass.RANGER, "crossbow", 2, "cobblestone", null,
                RangerSpec.of(RangerType.CROSSBOW, RangerException.OTHER_AMMO));
        // No spec: the record refuses nothing new (the loader refuses a Ranger weapon with none).
        weapon(WeaponClass.RANGER, "crossbow", 2, "cobblestone", null, null);
    }

    @Test
    void aTypeOnAWeaponThatIsNotARangerIsRefused() {
        String m = refusal(WeaponClass.MAGE, "bow", 0, null, null, BOW);
        assertTrue(m.contains("declares ranger_type bow but its class is mage, not ranger"), m);
    }

    @Test
    void eachTypeIsCarriedInItsOwnMaterial() {
        String bow = refusal(WeaponClass.RANGER, "crossbow", 0, null, null, BOW);
        assertTrue(bow.contains("is a bow and must be carried in material 'bow', got 'crossbow'"), bow);
        String crossbow = refusal(WeaponClass.RANGER, "bow", 8, null, null, CROSSBOW);
        assertTrue(crossbow.contains("is a crossbow and must be carried in material 'crossbow', got 'bow'"), crossbow);
        // A namespaced token is the same material, as CraftResultToken normalises every other.
        weapon(WeaponClass.RANGER, "minecraft:bow", 0, null, null, BOW);
    }

    private static WeaponDefinition bowAuthoring(int quiver, int reload, List<TriggerBinding> triggers) {
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, "bow", 0.0, 0.0, 0.0, quiver,
                reload, triggers, List.of(), Optional.empty(), false, null, 0.0, 0.0, Optional.of(BOW));
    }

    private static TriggerBinding binding(String input) {
        return new TriggerBinding(input, new AbilityDefinition("w/" + input, "Draw", "kinetic", 0, null, null, List.of(),
                List.of()));
    }

    /**
     * Q2 (the seat, 2026-12-07; Ben: "unlink the Quiver from Bows and link it to the player"). THIS ROW WAS
     * {@code aBowCarriesAQuiver}, which refused a bow WITHOUT a quiver_size ("every bow carries a quiver"); the rule is
     * reversed, so the row is. The control is {@link #theControlsLoad}'s bow.
     *
     * <p>AND REVERSED AGAIN FOR THE RELOAD, 2026-12-23 (u8/e-bow-refill, B6; Ben: "Bows no longer reload."): this row was
     * {@code aBowDeclaresNoQuiverSize_andMustDeclareAReload}, which refused a bow WITHOUT a reload_ticks. It now refuses one
     * that has it.
     */
    @Test
    void aBowDeclaresNoQuiverSize_andNoReload() {
        String sized = assertThrows(IllegalArgumentException.class,
                () -> bowAuthoring(8, 0, List.of(binding("draw")))).getMessage();
        assertTrue(sized.contains("is a bow and declares quiver_size; a bow's arrows are the player's quiver"), sized);
        String reload = assertThrows(IllegalArgumentException.class,
                () -> bowAuthoring(0, 60, List.of(binding("draw")))).getMessage();
        assertTrue(reload.contains("is a bow and declares reload_ticks; a bow has no reload, the player's quiver refills"
                + " itself"), reload);
        assertEquals(0, bowAuthoring(0, 0, List.of(binding("draw"))).reloadTicks(), "the control");
    }

    /**
     * A BOW STILL MAY NOT BIND left_click. The control is the draw alone. (Restated 2026-12-23: its reason was the reload; it is
     * now Ben's "Left-click does nothing on a bow.")
     */
    @Test
    void aBowStillMayNotBindLeftClick() {
        String m = assertThrows(IllegalArgumentException.class,
                () -> bowAuthoring(0, 0, List.of(binding("draw"), binding("left_click")))).getMessage();
        assertTrue(m.contains("is a bow, and a left-click does nothing on a bow, so it may not declare a left_click"
                + " trigger"), m);
        bowAuthoring(0, 0, List.of(binding("draw")));
    }

    /**
     * Q2: THE GENERIC "reload_ticks but no quiver_size" REFUSAL EXEMPTS A BOW AND NOTHING ELSE. The bow loads above; a
     * crossbow, a typeless weapon and a slingshot of the same shape are still refused by it.
     */
    @Test
    void theReloadWithoutAQuiverRefusalExemptsABowAndNothingElse() {
        String crossbow = assertThrows(IllegalArgumentException.class, () -> new WeaponDefinition("w", "W", "kinetic",
                Rarity.COMMON, WeaponClass.RANGER, "crossbow", 0.0, 0.0, 0.0, 0, 60, rightClick(null), List.of(),
                Optional.empty(), false, null, 0.0, 0.0, Optional.of(CROSSBOW))).getMessage();
        assertTrue(crossbow.contains("declares reload_ticks but no quiver_size"), crossbow);
        String typeless = assertThrows(IllegalArgumentException.class, () -> new WeaponDefinition("w", "W", "kinetic",
                Rarity.COMMON, WeaponClass.RANGER, "bow", 0.0, 0.0, 0.0, 0, 60, rightClick(null), List.of(),
                Optional.empty(), false, null, 0.0, 0.0, Optional.empty())).getMessage();
        assertTrue(typeless.contains("declares reload_ticks but no quiver_size"), typeless);
        String slingshot = assertThrows(IllegalArgumentException.class, () -> new WeaponDefinition("w", "W", "kinetic",
                Rarity.COMMON, WeaponClass.RANGER, "bow", 0.0, 0.0, 0.0, 0, 60, List.of(binding("draw")), List.of(),
                Optional.empty(), false, null, 0.0, 0.0, Optional.of(RangerSpec.slingshot(20))))
                .getMessage();
        assertTrue(slingshot.contains("declares reload_ticks but no quiver_size"), slingshot);
    }

    @Test
    void aBowDeclaresNoException() {
        String m = refusal(WeaponClass.RANGER, "bow", 0, null, null, RangerSpec.of(RangerType.BOW, RangerException.SOUL_FED));
        assertTrue(m.contains("is a bow and declares ranger_exception soul_fed"), m);
    }

    @Test
    void soulFedHasNoStoreAndCostsSouls() {
        RangerSpec soulFed = RangerSpec.of(RangerType.CROSSBOW, RangerException.SOUL_FED);
        String store = refusal(WeaponClass.RANGER, "crossbow", 8, null, new ResourceCost("souls", 1), soulFed);
        assertTrue(store.contains("declares ranger_exception soul_fed and a quiver_size"), store);
        String free = refusal(WeaponClass.RANGER, "crossbow", 0, null, null, soulFed);
        assertTrue(free.contains("declares ranger_exception soul_fed but its right_click costs no souls"), free);
        String mana = refusal(WeaponClass.RANGER, "crossbow", 0, null, new ResourceCost("mana", 1), soulFed);
        assertTrue(mana.contains("costs no souls"), mana);
    }

    @Test
    void otherAmmoIsDeclaredBothWays() {
        String undeclared = refusal(WeaponClass.RANGER, "crossbow", 2, "cobblestone", null, CROSSBOW);
        assertTrue(undeclared.contains("reloads from 'cobblestone', not the arrow, and does not declare ranger_exception"
                + " other_ammo"), undeclared);
        String arrow = refusal(WeaponClass.RANGER, "crossbow", 2, null, null,
                RangerSpec.of(RangerType.CROSSBOW, RangerException.OTHER_AMMO));
        assertTrue(arrow.contains("declares ranger_exception other_ammo but its ammo is the arrow"), arrow);
    }

    @Test
    void theStoreIsAQuiverOnABowAndAMagazineOnACrossbow() {
        assertEquals("Quiver", weapon(WeaponClass.RANGER, "bow", 0, null, null, BOW).storeName());
        assertEquals("Magazine", weapon(WeaponClass.RANGER, "crossbow", 8, null, null, CROSSBOW).storeName());
        assertEquals("Quiver", weapon(WeaponClass.RANGER, "crossbow", 8, null, null, null).storeName(),
                "no type: the word every store wore before the rework");
        assertEquals("Magazine: 5/5", WeaponLoreLines.quiverLine(
                weapon(WeaponClass.RANGER, "crossbow", 5, null, null, CROSSBOW).storeName(), OptionalInt.of(5), 5));
        assertEquals("Quiver: 3/8", WeaponLoreLines.quiverLine("Quiver", OptionalInt.of(3), 8));
    }

    private static WeaponDefinition bowWith(String input, RangerSpec spec) {
        List<TriggerBinding> triggers = List.of(new TriggerBinding(input, new AbilityDefinition("w/" + input, "Draw",
                "kinetic", 0, null, null, List.of(), List.of())));
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, "bow", 0.0, 0.0, 0.0, 0, 0,
                triggers, List.of(), Optional.empty(), false, null, 0.0, 0.0, Optional.of(spec));
    }

    @Test
    void aDrawAndItsLengthComeTogether() {
        // T4: the control, a drawn bow with its N.
        assertEquals(12, bowWith("draw", RangerSpec.bow(12, false)).drawTicks());
        String noLength = assertThrows(IllegalArgumentException.class,
                () -> bowWith("draw", RangerSpec.of(RangerType.BOW))).getMessage();
        assertTrue(noLength.contains("binds the 'draw' trigger but declares no draw_ticks"), noLength);
        String noDraw = assertThrows(IllegalArgumentException.class,
                () -> bowWith("right_click", RangerSpec.bow(12, false))).getMessage();
        assertTrue(noDraw.contains("is a bow and binds no 'draw' trigger; a bow fires on its draw"), noDraw);
    }

    @Test
    void aBowHasNoRightClickOfItsOwn() {
        // T1, PR D: the draw AND a right_click. The control is bowWith("draw", ...) above, which loads.
        List<TriggerBinding> both = List.of(
                new TriggerBinding("draw", new AbilityDefinition("w/draw", "Draw", "kinetic", 0, null, null, List.of(), List.of())),
                new TriggerBinding("right_click", new AbilityDefinition("w/right_click", "Fire", "kinetic", 12, null, null,
                        List.of(), List.of())));
        String m = assertThrows(IllegalArgumentException.class, () -> new WeaponDefinition("w", "W", "kinetic",
                Rarity.COMMON, WeaponClass.RANGER, "bow", 0.0, 0.0, 0.0, 0, 0, both, List.of(), Optional.empty(), false,
                null, 0.0, 0.0, Optional.of(RangerSpec.bow(12, false)))).getMessage();
        assertTrue(m.contains("is a bow and binds a right_click trigger; a bow's right-click is its draw"), m);
    }

    @Test
    void aDrawIsABowsAndTheFanNeedsADraw() {
        String crossbow = assertThrows(IllegalArgumentException.class, () -> new RangerSpec(RangerType.CROSSBOW,
                Optional.empty(), 20, false)).getMessage();
        assertEquals("draw_ticks is a bow's; a crossbow has no draw", crossbow);
        String fan = assertThrows(IllegalArgumentException.class, () -> new RangerSpec(RangerType.BOW,
                Optional.empty(), 0, true)).getMessage();
        assertEquals("charge_fan counts from a full draw, so it needs draw_ticks", fan);
        assertTrue(bowWith("draw", RangerSpec.bow(20, true)).chargeFan());
    }

    private static WeaponDefinition crossbowWith(String input, int cooldown, int quiver, RangerSpec spec, ResourceCost cost) {
        List<TriggerBinding> triggers = List.of(new TriggerBinding(input, new AbilityDefinition("w/" + input, "Fire",
                "kinetic", cooldown, cost, null, List.of(), List.of())));
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, "crossbow", 0.0, 0.0, 0.0,
                quiver, quiver > 0 ? 60 : 0, triggers, List.of(), Optional.empty(), false, null, 0.0, 0.0,
                Optional.of(spec));
    }

    @Test
    void aCrossbowFiresOnePerRightClickWithAnInterval() {
        // T1/T7, PR F. The control: right_click at 20 with a magazine of 5 loads.
        crossbowWith("right_click", 20, 5, CROSSBOW, null);
        String noClick = assertThrows(IllegalArgumentException.class,
                () -> crossbowWith("left_click", 20, 0, CROSSBOW, null)).getMessage();
        assertTrue(noClick.contains("is a crossbow and binds no right_click"), noClick);
        String noInterval = assertThrows(IllegalArgumentException.class,
                () -> crossbowWith("right_click", 0, 5, CROSSBOW, null)).getMessage();
        assertTrue(noInterval.contains("its right_click declares no cooldown_ticks"), noInterval);
    }

    @Test
    void aCrossbowCarriesAMagazineUnlessItIsSoulFed() {
        String noStore = assertThrows(IllegalArgumentException.class,
                () -> crossbowWith("right_click", 20, 0, CROSSBOW, null)).getMessage();
        assertTrue(noStore.contains("is a crossbow with no quiver_size and does not declare ranger_exception soul_fed"),
                noStore);
        // The declared exception is what lets it have none (the Revenant Repeater's shape).
        crossbowWith("right_click", 16, 0, RangerSpec.of(RangerType.CROSSBOW, RangerException.SOUL_FED),
                new ResourceCost("souls", 1));
    }

    @Test
    void theTokensParse() {
        assertEquals(RangerType.BOW, RangerType.fromName(" Bow "));
        assertEquals(RangerType.CROSSBOW, RangerType.fromName("crossbow"));
        assertEquals(null, RangerType.fromName("sling"), "an unknown token; \"slingshot\" is a type since S1 (SlingshotTypeTest)");
        assertEquals(RangerException.SOUL_FED, RangerException.fromName("soul_fed"));
        assertEquals(RangerException.OTHER_AMMO, RangerException.fromName("OTHER_AMMO"));
        assertEquals(null, RangerException.fromName("souls"));
    }
}
