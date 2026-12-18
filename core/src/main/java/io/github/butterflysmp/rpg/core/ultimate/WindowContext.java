package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.ability.CastSpec;

/**
 * What a window was opened FROM: the ability's id and element, and its {@code type: window} cast (W1). Handed to every
 * {@link WindowHold} when the window opens. A record: an immutable value.
 */
public record WindowContext(String abilityId, String element, CastSpec.Window spec) {
}
