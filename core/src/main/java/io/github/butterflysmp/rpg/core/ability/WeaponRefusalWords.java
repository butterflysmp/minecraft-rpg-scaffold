package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;

import java.util.Optional;

/**
 * The words a refused weapon right-click earns, and the only place they are decided. RpgListeners' weapon right-click
 * handler sends exactly what this returns (gray), and nothing when it is empty. SINCE 2026-12-12 (the cooldown-lines
 * brief, L5; Ben: "Yes") ON THE ACTION BAR, held 30 ticks, throttled 10 under a key of its own; no longer in chat.
 *
 * <p><b>ON COOLDOWN SAYS NOTHING.</b> Ben, 2026-12-11: <i>"the cooldown message for mage weapons is very annoying and
 * it doesn't need a chat message"</i>. The seat's brief (Q1) makes it the handler's rule, so it holds for every weapon
 * and class. Until then this arm returned {@code "On cooldown for %.1fs"}. {@code /rpg cast}'s reply to an op is a
 * command's answer and keeps that line; it does not come through here.
 *
 * <p>{@code Optional} is a box that holds one value or none; {@code Optional.empty()} is "say nothing".
 */
public final class WeaponRefusalWords {

    private WeaponRefusalWords() {
    }

    /**
     * WHAT A PRESSED WEAPON TRIGGER'S REFUSAL PUTS ON THE ACTION BAR (the cooldown-lines brief, the seat, 2026-12-12).
     * Ben, 2026-12-12: "I want every cooldown to show no matter how long it has left"; and, asked whether the weapon's "Not
     * enough mana" line should move from chat to the action bar: "Yes".
     */
    public sealed interface Line permits Line.Cooldown, Line.Fixed, Line.Silent {
        /** L3: a named trigger on cooldown: "&lt;name&gt; -- ready in &lt;s.s&gt;s", counting down. No threshold. */
        record Cooldown(String name, long ticksRemaining) implements Line { }
        /** L5: the resource refusal's words ({@link #of}), held 30 ticks, fixed. */
        record Fixed(String words) implements Line { }
        /** Nothing: a nameless trigger (L4, a basic attack), or a result answered elsewhere or never by this. */
        record Silent() implements Line { }
    }

    /**
     * L3 to L5: {@code named} is {@code TriggerNames.named} of the trigger pressed. A nameless trigger says nothing,
     * whatever its refusal (L4; a basic attack's silence, as before). A named one on cooldown gets its cooldown line;
     * short of its resource, the fixed line of {@link #of}. Every other result is {@link Line.Silent} here.
     */
    public static Line line(boolean named, String name, CastResult result) {
        if (!named) return new Line.Silent();
        if (result instanceof CastResult.OnCooldown cooldown) return new Line.Cooldown(name, cooldown.ticksRemaining());
        return of(result).<Line>map(Line.Fixed::new).orElseGet(Line.Silent::new);
    }

    public static Optional<String> of(CastResult result) {
        return switch (result) {
            case CastResult.Success ignored -> Optional.empty();   // already executed inside attempt()
            case CastResult.InsufficientResource lacking -> Optional.of(
                    "Not enough %s: %.0f needed, %.0f available".formatted(
                            lacking.resourceId(), lacking.required(), lacking.available()));
            // Q1, Ben, 2026-12-11: no CHAT line. Since 2026-12-12 a NAMED trigger's cooldown is an action-bar cooldown line
            // ({@link #line}, L3), sent by WeaponFire at the one seam every press passes; it has no fixed words.
            case CastResult.OnCooldown ignored -> Optional.empty();
            // A weapon touches neither the ability registry nor the archetype gate, so these cannot occur, but the
            // switch stays exhaustive over CastResult.
            case CastResult.UnknownAbility ignored -> Optional.empty();
            case CastResult.Locked ignored -> Optional.empty();
            // Answered by the handler ahead of the basic-attack silence, so the bow reports too: nothing more here.
            case CastResult.Broken ignored -> Optional.empty();
            case CastResult.Empty ignored -> Optional.empty();
            case CastResult.Reloading ignored -> Optional.empty();
            case CastResult.SummonRefused ignored -> Optional.empty();
        };
    }
}
