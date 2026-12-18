package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.WeaponRefusalWords;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.hud.ActionBarHolds;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.TriggerNames;
import io.github.butterflysmp.rpg.paper.build.StoneNotice;
import io.github.butterflysmp.rpg.paper.hud.ActionBarNotices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * A WEAPON'S TWO ACTION-BAR REFUSALS (the cooldown-lines brief, the seat, 2026-12-12). Ben, 2026-12-12: "I want every
 * cooldown to show no matter how long it has left but only show for 0.5s and the timer should update while it occupies
 * the action bar"; and on the weapon's "Not enough mana" line moving from chat to the action bar: "Yes".
 *
 * <ul>
 *   <li>L3, {@link #onCooldown}: a NAMED trigger ({@link TriggerNames}) pressed on cooldown gets a COOLDOWN LINE,
 *       "&lt;name&gt; -- ready in &lt;s.s&gt;s", the name GOLD as the weapon's tooltip draws an ability's name, the rest
 *       gray (the colours a SEAT PLACEHOLDER 2026-12-12, OPEN FOR BEN). No threshold. A nameless trigger (L4: a basic
 *       attack, every crossbow's time between shots) sends nothing. Called from {@code WeaponFire}, the one seam every
 *       press passes, so every input that fires a trigger (right and left click, a bow's draw, a slingshot) has it.</li>
 *   <li>L5, {@link #notEnough}: the resource refusal's words, unchanged, on the action bar held
 *       {@code NoticeHolds.HOLD_TICKS} with fixed text, under a throttle of its own. Called from the right-click handler,
 *       the one place that said it before (in chat).</li>
 * </ul>
 */
public final class WeaponCooldownNotice {

    private WeaponCooldownNotice() {}

    /** L3: the weapon cooldown line's own throttle, 10 ticks, as the Stone's. */
    static final String COOLDOWN_KEY = "__weapon_cooldown_notice";
    /** L5: the resource line's throttle, a key of its own (it had none in chat), 10 ticks. */
    static final String RESOURCE_KEY = "__weapon_resource_notice";
    static final int THROTTLE_TICKS = 10;

    /** L3 and L4 for a FRESH press (not part of a held stream): exactly {@code onCooldown(..., false)}. */
    public static void onCooldown(Player player, TriggerBinding binding, CastResult result, CooldownTracker cooldowns,
                                  ActionBarNotices bar) {
        onCooldown(player, binding, result, cooldowns, bar, false);
    }

    /**
     * L3 and L4, for the trigger pressed and its result. Does nothing unless it is a named trigger on cooldown.
     *
     * <p>{@code held}: this press is part of a HELD stream ({@code HeldPress.press}, decided at {@code WeaponFire}'s
     * input seam). A held press starts no line: the seat's R1, a SEAT PLACEHOLDER 2026-12-17, OPEN FOR BEN. It does not
     * touch the throttle, and a line already on the bar runs out its hold as before.
     */
    public static void onCooldown(Player player, TriggerBinding binding, CastResult result, CooldownTracker cooldowns,
                                  ActionBarNotices bar, boolean held) {
        if (!(WeaponRefusalWords.line(TriggerNames.named(binding), binding.ability().displayName(), result)
                instanceof WeaponRefusalWords.Line.Cooldown line)) return;
        if (held) return;
        if (!throttled(player, cooldowns, COOLDOWN_KEY)) return;
        Component name = Component.text(line.name(), NamedTextColor.GOLD);
        UUID id = player.getUniqueId();
        String key = binding.ability().id();   // the key AbilityService checked the cooldown under
        bar.countdown(player, "weapon_cooldown", new ActionBarHolds.Countdown<>(
                tick -> cooldowns.ticksRemaining(id, key),
                remaining -> StoneNotice.readyIn(name, remaining)));
    }

    /** L5: the words of {@code WeaponRefusalWords.of}, gray, held 30 ticks, fixed. */
    public static void notEnough(Player player, String words, CooldownTracker cooldowns, ActionBarNotices bar) {
        if (!throttled(player, cooldowns, RESOURCE_KEY)) return;
        bar.notice(player, Component.text(words, NamedTextColor.GRAY), "weapon_not_enough");
    }

    private static boolean throttled(Player player, CooldownTracker cooldowns, String key) {
        if (!cooldowns.isReady(player.getUniqueId(), key)) return false;
        cooldowns.trigger(player.getUniqueId(), key, THROTTLE_TICKS);
        return true;
    }
}
