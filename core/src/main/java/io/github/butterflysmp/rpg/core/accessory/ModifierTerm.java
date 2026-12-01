package io.github.butterflysmp.rpg.core.accessory;

/**
 * WHICH TERM OF AN ACCESSORY BEHAVIOUR A MODIFIER MOVES (the seat's T2, 2026-12-01, generalised for the Blink Tome's B1): a
 * declared property of the modifier's effect ({@code EnchantEffect.modifierTerm()}), never a list of ids. Each behaviour
 * owns its own enum of terms ({@link RadiantPulse.Term}, {@link Blinks.Term}); its one terms function reads only its own.
 *
 * <p>A marker interface (one line for a reader rusty at Java: it has no methods, it only lets two enums share a type).
 */
public interface ModifierTerm {}
