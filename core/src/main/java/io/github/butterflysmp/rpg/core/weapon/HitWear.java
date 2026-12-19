package io.github.butterflysmp.rpg.core.weapon;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * A LANDED HIT WEARS A WEAPON OF OURS ONCE, NOT TWICE (Ben, 2026-12-19, asked what one landed sword or spear hit should
 * cost: "1 a hit (Recommended)"; the seat's H1). Before this, a landed hit cost 2: one from our plugin
 * ({@code WeaponDurability.applyWearOnUse}, Unbreaking rolled) and one from the normal game ({@code ItemStack.postHurtEnemy}
 * -> {@code hurtAndBreak}, READ on the 26.3 server jar). Now, when OURS is charged for a hit, the game's own after-hit point
 * for that hit is cancelled, and the weapon costs exactly what ours charges.
 *
 * <p><b>THE DECISION</b> ({@link #decide}) is pure: a wear that is a landed hit's AND for which ours was charged is
 * cancelled; every other wear (an uncharged hit's, a block's) is {@link ToolWear#decideWeapon}'s answer exactly, the floor
 * of the seat's G2 and nothing else. So a landed hit costs one, from one side or the other, never two and never none.
 *
 * <p><b>THE WINDOW</b> (an instance, never a static) carries "ours was charged for this hit" from the damage event, where
 * ours is charged, to the item-damage event vanilla raises for the same hit. READ, javap on the 26.3 server jar: both are
 * raised synchronously inside ONE call, {@code Player.attack} (the hit at {@code hurtOrSimulate}, offset 349; the wear at
 * {@code itemAttackInteraction} -> {@code postHurtEnemy}, offset 433) or {@code Player.stabAttack} for a spear (199 and
 * 325, once per body struck), on the attacker's own thread. It is opened by our charge and closed by the FIRST of:
 * <ul>
 *   <li>the weapon's wear event, which {@link #take}s it (the normal end);</li>
 *   <li>the swing's own end: the {@code ATTACK} exhaustion both calls raise after the wear (offsets 457 and 349);</li>
 *   <li>a hit cancelled after ours was charged (no wear follows it);</li>
 *   <li>a block broken by the player (a block's wear follows its break event, so it can never meet an open window);</li>
 *   <li>the next swing's start ({@code PrePlayerAttackEntityEvent}, the first thing both calls raise);</li>
 *   <li>the tick moving on: an entry from an earlier tick is never taken, and goes at its next read;</li>
 *   <li>the player leaving.</li>
 * </ul>
 * Each closer is the paper wiring's call; this class only keeps the entries and answers.
 */
public final class HitWear {

    private HitWear() {}

    /**
     * Decide one vanilla wear on a weapon of ours.
     *
     * @param oursCharged ours was charged for the hit this wear belongs to
     * @param fromHit this wear is a landed hit's (not a block's)
     */
    public static ToolWear.Decision decide(boolean oursCharged, boolean fromHit, int currentDamage, int amount,
                                           int maxDurability) {
        if (oursCharged && fromHit) return new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false);
        return ToolWear.decideWeapon(currentDamage, amount, maxDurability);
    }

    /**
     * The open hit windows, one at most per player: the tick each was opened in. A {@code ConcurrentHashMap}, as
     * {@code MeleeHits} keeps its swings, so an attacker's quit on another thread cannot lose a write; every other read
     * and write is on the attacker's own thread, inside his swing.
     */
    public static final class Window {

        private final Map<UUID, Long> open = new ConcurrentHashMap<>();
        private final LongSupplier currentTick;

        public Window(LongSupplier currentTick) {
            this.currentTick = currentTick;
        }

        /** Ours was charged for this player's hit: the wear vanilla raises next for it is the hit's. */
        public void open(UUID player) {
            open.put(player, currentTick.getAsLong());
        }

        /** The window closes, whatever it held (the swing ended, a hit was cancelled, a block broke, a swing began, a quit). */
        public void close(UUID player) {
            open.remove(player);
        }

        /**
         * At a weapon of ours's wear event: was ours charged for the hit this wear belongs to? True only for a window opened
         * in this tick. The window closes either way, so a second wear can never be taken for one hit.
         */
        public boolean take(UUID player) {
            Long opened = open.remove(player);
            return opened != null && opened == currentTick.getAsLong();
        }

        /** Open windows, for a test or a trace; nothing decides on it. */
        public int openWindows() {
            return open.size();
        }
    }
}
