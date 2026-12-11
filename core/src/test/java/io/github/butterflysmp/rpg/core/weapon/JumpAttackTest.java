package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE JUMP ATTACK (the seat's JA1, JA3, JA5 and JA6, 2026-12-08).
 *
 * <p>JA3: on vanilla's critical verdict, with a {@code jump_attack} trigger and enough Strength, the trigger CASTS and the
 * cost is spent exactly once; short, NOTHING is spent and the plain hit lands; not critical, the purse is never asked.
 * JA1: the trigger is accepted only on a melee weapon whose left click is the melee hit, refused elsewhere by name.
 */
class JumpAttackTest {

    /** A purse that records every spend, so "spent once" and "spent nothing" are counted, not inferred. */
    private static final class Purse implements JumpAttack.Purse {
        double value;
        final List<Double> spends = new ArrayList<>();

        Purse(double value) {
            this.value = value;
        }

        @Override public double current() {
            return value;
        }

        @Override public boolean trySpend(double amount) {
            spends.add(amount);
            if (value < amount) return false;
            value -= amount;
            return true;
        }
    }

    static AbilityDefinition hit(String id, ResourceCost cost, double multiplier) {
        return new AbilityDefinition(id, id.equals("jump") ? "Fracture" : "Swing", "kinetic", 0, cost,
                new CastSpec.Melee(3.0, 120.0), List.of(new EffectSpec.WeaponDamage("kinetic", multiplier)));
    }

    private static final ResourceCost TEN = new ResourceCost(ResourceCost.STRENGTH, 10);

    private static Optional<TriggerBinding> jump() {
        return Optional.of(new TriggerBinding(WeaponDefinition.JUMP_ATTACK, hit("jump", TEN, 1.5)));
    }

    @Test
    void aCriticalHitWithEnoughStrengthCastsAndSpendsOnce() {
        Purse purse = new Purse(100);
        var outcome = assertInstanceOf(JumpAttack.Outcome.Cast.class, JumpAttack.decide(true, jump(), purse));
        assertEquals("Fracture", outcome.trigger().displayName());
        assertEquals(10.0, outcome.cost());
        assertEquals(100.0, outcome.before());
        assertEquals(90.0, outcome.after());
        assertEquals(List.of(10.0), purse.spends, "spent exactly once");
    }

    @Test
    void exactlyEnoughCasts() {
        Purse purse = new Purse(10);
        var outcome = assertInstanceOf(JumpAttack.Outcome.Cast.class, JumpAttack.decide(true, jump(), purse));
        assertEquals(0.0, outcome.after());
    }

    @Test
    void aCriticalHitShortOfStrengthIsRefusedAndSpendsNothing() {
        Purse purse = new Purse(5);
        var outcome = assertInstanceOf(JumpAttack.Outcome.Refused.class, JumpAttack.decide(true, jump(), purse));
        assertEquals(10.0, outcome.needed());
        assertEquals(5.0, outcome.had());
        assertEquals(5.0, purse.value, "nothing spent");
    }

    @Test
    void aHitThatIsNotCriticalNeverAsksThePurse() {
        Purse purse = new Purse(100);
        assertInstanceOf(JumpAttack.Outcome.Plain.class, JumpAttack.decide(false, jump(), purse));
        assertEquals(List.of(), purse.spends);
        assertEquals(100.0, purse.value);
    }

    @Test
    void aCriticalHitOnAWeaponWithNoJumpAttackIsPlain() {
        Purse purse = new Purse(100);
        assertInstanceOf(JumpAttack.Outcome.Plain.class, JumpAttack.decide(true, Optional.empty(), purse));
        assertEquals(List.of(), purse.spends);
    }

    @Test
    void theTwoLinesByNamedFields() {
        var cast = (JumpAttack.Outcome.Cast) JumpAttack.decide(true, jump(), new Purse(100));
        assertEquals("JUMPATTACK cast player=Ben weapon=bone_club ability=Fracture cost=10.000 before=100.000"
                        + " after=90.000 victim=v-uuid tick=77",
                JumpAttack.castLine("Ben", "bone_club", cast, "v-uuid", 77));
        var refused = (JumpAttack.Outcome.Refused) JumpAttack.decide(true, jump(), new Purse(5));
        assertEquals("JUMPATTACK refused player=Ben weapon=bone_club needed=10.000 had=5.000 tick=78",
                JumpAttack.refusedLine("Ben", "bone_club", refused, 78));
    }

    // ---- JA1: where the trigger may be declared ----

    private static WeaponDefinition weapon(WeaponClass weaponClass, TriggerBinding... triggers) {
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, weaponClass,
                WeaponDefinition.DEFAULT_MATERIAL, 44.0, 0.8, SweepShare.NONE,
                List.of(triggers), List.of());
    }

    private static TriggerBinding left() {
        return new TriggerBinding("left_click", hit("swing", ResourceCost.FREE, 1.0));
    }

    private static TriggerBinding jumpWith(ResourceCost cost) {
        return new TriggerBinding(WeaponDefinition.JUMP_ATTACK, hit("jump", cost, 1.5));
    }

    @Test
    void aMeleeWeaponWithAMeleeLeftClickTakesIt() {
        WeaponDefinition w = assertDoesNotThrow(() -> weapon(WeaponClass.MELEE, left(), jumpWith(TEN)));
        assertTrue(w.trigger(WeaponDefinition.JUMP_ATTACK).isPresent());
        assertEquals(1.0, ((EffectSpec.WeaponDamage) w.vanillaMeleeTrigger().orElseThrow().onHit().get(0)).multiplier(),
                "the LEFT CLICK is the vanilla melee trigger, never the jump attack");
    }

    /** First-wins must still find the left click when the jump attack is listed FIRST. */
    @Test
    void theJumpAttackIsNeverTheVanillaMeleeTriggerWhicheverComesFirst() {
        WeaponDefinition w = weapon(WeaponClass.MELEE, jumpWith(TEN), left());
        assertEquals("swing", w.vanillaMeleeTrigger().orElseThrow().id());
    }

    @Test
    void itIsRefusedOnEveryOtherClassByName() {
        for (WeaponClass c : List.of(WeaponClass.MAGE, WeaponClass.SUMMONER)) {
            var thrown = assertThrows(IllegalArgumentException.class,
                    () -> weapon(c, left(), jumpWith(ResourceCost.FREE)), c.name());
            assertEquals("weapon 'w' declares a 'jump_attack' trigger, which only a class: melee weapon may; its class is "
                    + c.name().toLowerCase(java.util.Locale.ROOT), thrown.getMessage());
        }
    }

    @Test
    void itIsRefusedWhenTheLeftClickIsNotAMeleeHit() {
        TriggerBinding notMelee = new TriggerBinding("left_click", new AbilityDefinition("l", "L", "kinetic", 0,
                ResourceCost.FREE, new CastSpec.Self(), List.of(new EffectSpec.Heal(1.0))));
        var thrown = assertThrows(IllegalArgumentException.class,
                () -> weapon(WeaponClass.MELEE, notMelee, jumpWith(TEN)));
        assertEquals("weapon 'w' declares a 'jump_attack' trigger but its left_click is not a melee hit (a melee cast"
                + " with a weapon_damage payload), so there is no hit for it to replace", thrown.getMessage());
    }

    @Test
    void itIsRefusedWhenItIsNotAMeleeHitItself() {
        TriggerBinding notMelee = new TriggerBinding(WeaponDefinition.JUMP_ATTACK, new AbilityDefinition("j", "J",
                "kinetic", 0, TEN, new CastSpec.Self(), List.of(new EffectSpec.Heal(1.0))));
        var thrown = assertThrows(IllegalArgumentException.class, () -> weapon(WeaponClass.MELEE, left(), notMelee));
        assertEquals("weapon 'w' declares a 'jump_attack' trigger that is not a melee hit itself; it must be a melee"
                + " cast with a weapon_damage payload", thrown.getMessage());
    }

    @Test
    void itIsRefusedWhenItCostsMana() {
        var mana = assertThrows(IllegalArgumentException.class,
                () -> weapon(WeaponClass.MELEE, left(), jumpWith(new ResourceCost(ResourceCost.DEFAULT_RESOURCE, 10))));
        assertEquals("weapon 'w' declares a 'jump_attack' trigger that costs mana; a jump attack costs an amount of"
                + " strength, or nothing", mana.getMessage());
    }

    @Test
    void itsLoreLabelIsJumpAttack() {
        assertEquals("Jump Attack", WeaponLoreLines.inputLabel(WeaponDefinition.JUMP_ATTACK));
        assertEquals("Left-Click", WeaponLoreLines.inputLabel("left_click"), "control: the rule is untouched");
    }
}
