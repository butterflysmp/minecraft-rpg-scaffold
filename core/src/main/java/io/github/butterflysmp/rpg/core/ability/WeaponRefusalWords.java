package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;

import java.util.Optional;

/**
 * The words a refused weapon right-click earns in chat, and the only place they are decided. RpgListeners' weapon
 * right-click handler sends exactly what this returns (gray), and nothing when it is empty.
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

    public static Optional<String> of(CastResult result) {
        return switch (result) {
            case CastResult.Success ignored -> Optional.empty();   // already executed inside attempt()
            case CastResult.InsufficientResource lacking -> Optional.of(
                    "Not enough %s: %.0f needed, %.0f available".formatted(
                            lacking.resourceId(), lacking.required(), lacking.available()));
            case CastResult.OnCooldown ignored -> Optional.empty();   // Q1, Ben, 2026-12-11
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
