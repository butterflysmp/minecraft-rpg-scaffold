package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;

import java.util.List;
import java.util.Optional;

/**
 * HAZE'S DECISIONS (the seat's brief of 2026-12-23, H2 to H7), pure: the paper side reads the world into values and asks
 * here. BEN, 2026-12-23: "New elemental enchantment for Void Ranger weapons: Haze - Kills grant 2/3/4s of invisiblity.
 * (Attacking while invisibile removes the invisibility. Damage while invisibilty is increased by 30%)". Asked, he chose
 * "Mobs lose him", "The shot that breaks it" and "New weapons only".
 *
 * <h2>Three owners of one Invisibility (H3)</h2>
 *
 * The Blink, a decoy and Haze may each need his Invisibility at once, and none strips another's. Haze keeps the rule on its
 * own side, so what the Blink and a decoy do is unchanged:
 * <ul>
 *   <li>AT THE START ({@link #start}) the effect he shows may be another owner's, or an earlier haze's. That owner's OWN
 *       remembered effect is then what is truly his, so it is what Haze remembers. {@link #genuine} tells them apart by LOOK
 *       and LENGTH alone: an effect with the engine's look that runs no longer than a running owner still has is that owner's.
 *       THE KNOWN CASE IT CANNOT MEND: a Blink begun over a running decoy itself remembers the decoy's Invisibility as his
 *       (the Blink's own rule, older than Haze), so when that decoy ends early the Blink's end can leave him invisible with no
 *       owner. HazesTest's grid counts those runs apart: they go wrong at the same ticks without Haze.</li>
 *   <li>AT THE END ({@link #end}) the decision is the decoy's ({@link Decoys#atEnd}): ours comes off only if it is still
 *       ours, and the longer of his own remainder and what another running owner still needs is given back.</li>
 * </ul>
 */
public final class Hazes {

    private Hazes() {}

    // --- H2: THE KILL ---------------------------------------------------------------------------------------------------

    /** What a weapon's Haze is: the ACTIVE level (0 for none), the ticks at that level, and the bonus in percent. */
    public record Held(int level, int ticks, double damagePercent) {
        public static final Held NONE = new Held(0, 0, 0.0);

        /** The enchant at {@code level} from its authored {@code ticksByLevel}; level 0 is {@link #NONE}. Clamped as every curve is. */
        public static Held of(int level, List<Integer> ticksByLevel, double damagePercent) {
            if (level <= 0 || ticksByLevel == null || ticksByLevel.isEmpty()) return NONE;
            return new Held(level, ticksByLevel.get(Math.min(level, ticksByLevel.size()) - 1), damagePercent);
        }

        public boolean active() {
            return level > 0 && ticks > 0;
        }
    }

    /** Does this kill start (or refresh) a haze: one the souls' rule COUNTS, with Haze active in the hand at the kill. */
    public static boolean starts(SoulKillRule.Verdict verdict, Held held) {
        return verdict == SoulKillRule.Verdict.COUNTS && held != null && held.active();
    }

    // --- H3: THE INVISIBILITY, THREE OWNERS -------------------------------------------------------------------------------

    /**
     * Another state that is running and put its OWN Invisibility on him: when it began and expires, and his effect it
     * remembered at its start.
     */
    public record Owner(long startTick, long endTick, Optional<Blinks.Effect> prior) {}

    /** The engine's own look, the one the Blink, a decoy and Haze all apply ({@link Blinks#ours}). */
    private static boolean engineLook(Blinks.Effect e) {
        return !e.infinite() && e.amplifier() == 0 && !e.ambient() && !e.particles() && e.icon();
    }

    /** What is left of an effect {@code elapsed} ticks on; nothing at 0. A never-ending one is unchanged. */
    private static Optional<Blinks.Effect> aged(Optional<Blinks.Effect> effect, long elapsed) {
        return effect.flatMap(e -> {
            if (e.infinite()) return Optional.of(e);
            int left = (int) (e.durationTicks() - elapsed);
            return left <= 0 ? Optional.empty()
                    : Optional.of(new Blinks.Effect(left, e.amplifier(), e.ambient(), e.particles(), e.icon()));
        });
    }

    /**
     * HIS OWN Invisibility under what he shows at {@code now}. An effect with the engine's look that runs no longer than a
     * running owner still has is that owner's: what the owner remembered, aged to now, stands in its place, and is asked the
     * same question of the owners not used yet. Anything else is his.
     */
    static Optional<Blinks.Effect> genuine(Optional<Blinks.Effect> shown, long now, List<Owner> owners) {
        List<Owner> unused = new java.util.ArrayList<>(owners);
        Optional<Blinks.Effect> at = shown;
        while (at.isPresent() && engineLook(at.get())) {
            int ticks = at.get().durationTicks();
            Optional<Owner> of = unused.stream().filter(o -> ticks <= o.endTick() - now)
                    .min(java.util.Comparator.comparingLong(Owner::endTick));   // the closest fit first
            if (of.isEmpty()) return at;
            unused.remove(of.get());
            at = aged(of.get().prior(), now - of.get().startTick());
        }
        return at;
    }

    /** A start: the state to keep, and the Invisibility he is to show from now ({@code put}); empty leaves what he shows. */
    public record Start(HazedPlayers.State state, Optional<Blinks.Effect> put) {}

    /**
     * THE START OR THE REFRESH. An earlier haze's effect is taken off first by its own end ({@link #end}), so a refresh is
     * decided over what lies UNDER it (his own, or another owner's), never over ours. Then the Blink's own rule ({@link
     * Decoys#atStart}): an effect that lasts the whole haze (or forever) is NEVER touched and ours is not applied;
     * otherwise ours replaces it.
     *
     * <p>A KILL NEVER SHORTENS A RUNNING HAZE (the seat's A1.1; SEAT PLACEHOLDER 2026-12-23, OPEN FOR BEN): the new end is
     * the LATER of the running one's end and now plus this weapon's ticks. It never adds.
     *
     * @param before the haze already running, if any
     * @param others every OTHER running owner that put its own effect on him (the Blink, a decoy)
     * @param otherNeedsTicks what the longest other running owner still needs, as {@link #end} takes it
     */
    public static Start start(Held held, long now, Optional<Blinks.Effect> shown, Optional<HazedPlayers.State> before,
                              List<Owner> others, int otherNeedsTicks) {
        Optional<Blinks.Effect> under = shown;
        boolean undone = false;
        if (before.isPresent()) {
            Blinks.InvisibilityAtEnd undo = end(before.get(), (int) (now - before.get().startTick()), shown, otherNeedsTicks);
            undone = undo.action() != Blinks.EndAction.NOTHING;
            if (undone) under = undo.restore();
        }
        // The earlier haze counts even if it put none of its own on him (A1.2, 2026-12-23): another owner's end may have left
        // him what it needed, and that is not his own.
        List<Owner> owners = new java.util.ArrayList<>(others);
        before.ifPresent(b -> owners.add(new Owner(b.startTick(), b.endTick(), b.prior())));
        long endTick = Math.max(now + held.ticks(), before.map(HazedPlayers.State::endTick).orElse(0L));
        int ticks = (int) (endTick - now);
        boolean apply = Decoys.atStart(ticks, 0, under).apply();
        var state = new HazedPlayers.State(now, endTick, held.level(), apply, genuine(under, now, owners));
        return new Start(state, apply ? Optional.of(Decoys.ours(ticks, 0)) : undone ? under : Optional.empty());
    }

    /**
     * THE END, {@code elapsed} ticks after the start: the decoy's decision, with {@code otherNeedsTicks} what the longest
     * other running owner still needs (0 when none). An effect Haze did not apply but which another owner's end left for it
     * ({@code DecoyService.blinkNeeds}) has the engine's look and runs no longer than the haze has left: it is ours too.
     */
    public static Blinks.InvisibilityAtEnd end(HazedPlayers.State state, int elapsed, Optional<Blinks.Effect> shown,
                                               int otherNeedsTicks) {
        boolean ours = state.applied()
                || shown.filter(e -> engineLook(e) && e.durationTicks() <= state.ticks() - elapsed).isPresent();
        return Decoys.atEnd(state.ticks(), 0, new Decoys.AtStart(ours, state.prior()), elapsed, shown, otherNeedsTicks);
    }

    // --- H4: THE ATTACK -------------------------------------------------------------------------------------------------

    /** One firing as it leaves: the bonus it carries in percent (0 for none), and the shooter's snapshot with it added. */
    public record Armed(double bonusPercent, CombatantSnapshot caster) {}

    /**
     * DOES THIS FIRING CARRY THE BONUS. Asked at the firing, BEFORE the same firing ends the haze (its accept tells the
     * attack sink), and never at the hit: he is not hazed by then. It READS the haze and never ends it.
     *
     * <p>When he is hazed and the weapon firing carries Haze ACTIVE, the percent joins the snapshot's enchant damage percent,
     * where every percent damage enchant already is: they SUM (Power III's 15 and Haze's 30 are 45; SEAT PLACEHOLDER
     * 2026-12-23, OPEN FOR BEN), and every projectile of the firing carries that one snapshot to its hits. A weapon without
     * Haze gets no bonus (SEAT PLACEHOLDER 2026-12-23, OPEN FOR BEN); its attack still ends the haze.
     */
    public static Armed arm(HazedPlayers hazed, Held firing, CombatantSnapshot caster) {
        if (!hazed.isHazed(caster.id()) || firing == null || !firing.active()) return new Armed(0.0, caster);
        return new Armed(firing.damagePercent(), caster.plusEnchantDamage(firing.damagePercent()));
    }

    // --- H7: THE LINES ----------------------------------------------------------------------------------------------------

    /** Why a haze ended, as its line says it: a cast and a melee hit are both his attack. */
    public static String reason(Blinks.EndReason why) {
        return switch (why) {
            case CAST, MELEE -> "attack";
            case EXPIRED, DEATH, QUIT, CLEARED -> why.token();
        };
    }

    public static String startLine(String player, long tick, int level, int ticks, int forgot, boolean refreshed) {
        return "HAZE start player=" + player + " t=" + tick + " level=" + level + " ticks=" + ticks + " forgot=" + forgot
                + " refreshed=" + refreshed;
    }

    public static String bonusLine(String player, long tick, String weapon, double percent) {
        return "HAZE bonus player=" + player + " t=" + tick + " weapon=" + weapon + " percent="
                + java.math.BigDecimal.valueOf(percent).stripTrailingZeros().toPlainString();
    }

    public static String endLine(String player, long tick, Blinks.EndReason why, int elapsed) {
        return "HAZE end player=" + player + " t=" + tick + " reason=" + reason(why) + " elapsed=" + elapsed;
    }
}
