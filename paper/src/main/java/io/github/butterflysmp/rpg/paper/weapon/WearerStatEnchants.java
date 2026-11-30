package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.enchant.ManaBank;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;

/**
 * THE ONE FUNCTION for what a worn item's wearer-stat enchant grants (the seat's E5, 2026-11-30): "One function gives the
 * value for armor and for an accessory (do not copy ManaBankModifierItems' arithmetic)". {@code ManaBankModifierItems}
 * (each armor piece) and {@code Accessories} (each worn accessory) both call {@link #contribution}, so a future cap or
 * curve on Mana Bank reaches both by construction. Mana Battery the same since the seat's M6 (2026-11-30):
 * {@code ManaBatteryModifierItems} (armor) and {@code Accessories} both call here, and the per-five-seconds conversion is
 * applied HERE, once.
 *
 * <p>The arithmetic is unchanged from the armor scan's: the ACTIVE enchants' summed curve value for the effect
 * ({@link EnchantValues#totalFor}), then the effect's own seam ({@link ManaBank#contribution}) when it boosts at all.
 * Zero means "no source", the absent-not-zeroed convention every scanner keeps.
 */
public final class WearerStatEnchants {

    private WearerStatEnchants() {}

    /**
     * The stat modifier {@code state}'s active enchants grant for {@code effect}, or 0.0 for none.
     *
     * @throws IllegalArgumentException for an effect that is not a wearer stat ({@link EnchantEffect#wearerStat()} null)
     */
    public static double contribution(EnchantState state, EnchantRegistry enchants, EnchantEffect effect) {
        if (effect == null || effect.wearerStat() == null) {
            throw new IllegalArgumentException(effect + " is not a wearer stat (EnchantEffect.wearerStat)");
        }
        double bonus = EnchantValues.totalFor(state, enchants, effect);
        return switch (effect) {
            case MAX_MANA -> ManaBank.boosts(bonus) ? ManaBank.contribution(bonus) : ManaBank.NONE;
            // M6 (the seat, 2026-11-30): Mana Battery. Authored per FIVE seconds; the stat is per second. The ONE conversion
            // (ManaRegen.perSecondFromPerFiveSeconds), then the one seam, exactly the expression armor's scan used before it
            // called here. ManaRegen.boosts is strictly > 0, so a locked or absent enchant writes NO source.
            case MANA_REGEN -> ManaRegen.boosts(bonus)
                    ? ManaRegen.contribution(ManaRegen.perSecondFromPerFiveSeconds(bonus)) : ManaRegen.NONE;
            // G3 (the seat, 2026-11-30): Growth, flat max health, armor's scan's expression moved here unchanged.
            case MAX_HEALTH -> io.github.butterflysmp.rpg.core.enchant.Growth.boosts(bonus)
                    ? io.github.butterflysmp.rpg.core.enchant.Growth.contribution(bonus) : 0.0;
            // G3: Recovery, authored per FIVE seconds; the one conversion (HealthRegen.perSecondFromPerFiveSeconds), then the
            // one seam, exactly armor's scan's expression before it called here.
            case HEALTH_REGEN -> io.github.butterflysmp.rpg.core.combat.HealthRegen.boosts(bonus)
                    ? io.github.butterflysmp.rpg.core.combat.HealthRegen.contribution(
                            io.github.butterflysmp.rpg.core.combat.HealthRegen.perSecondFromPerFiveSeconds(bonus))
                    : 0.0;
            default -> throw new IllegalStateException(effect + " declares a wearer stat and has no seam here");
        };
    }
}
