package io.github.butterflysmp.rpg.core.weapon;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * ONE KIND OF SLINGSHOT AMMUNITION (S2, the seat's brief, 2026-12-06). Ammunition is content: one file under
 * {@code content/ammo/}, and adding one is a new file and no code (Ben: "I'll have more ammo types later").
 *
 * <p>Ben, 2026-12-06: <i>"I want to give ammo both rarities and stats. The following stats: Damage, and Power"</i>,
 * <i>"Damage adds a flat damage rate"</i>, <i>"Power determines the velocity applied to the ammo when fired"</i>. The
 * seat's reading, which Ben has seen: the shot's speed is {@code power} times the plain Bow's full-force speed (so
 * {@code 1.0} is a full-drawn bow, Ben's "100% should be about a full drawn bow"), and the shot's amount is the
 * slingshot's base plus {@code damage}, through the existing hit sum.
 *
 * <p>(A {@code record} is a class whose fields are fixed at construction and whose accessors are generated:
 * {@code ammo.damage()} reads the field. The compact constructor below, with no parameter list, runs first and may
 * refuse or normalise them.)
 *
 * @param id          the file's name
 * @param materials   the vanilla items this entry covers: one, or many sharing one entry (the sixteen dyes). Tokens are
 *                    normalised to bare lower-case ids ({@code minecraft:} dropped), as {@link CraftResultToken} does
 * @param rarity      shown on the tooltip as "{@code <Rarity>} Ammo" (Ben: everything is common for now)
 * @param damage      the flat damage the ammunition adds to the slingshot's base; 0 means no damage event at all (S6)
 * @param power       a FRACTION of the plain Bow's full-force speed: Ben's "+75% Power" is {@code 0.75}, the same
 *                    convention {@code crit_chance} uses ({@code 0.05} is 5%)
 * @param critChance  a fraction added to THIS shot's crit chance only (the seat's reading of Ben's amethyst); 0 to 1
 * @param effect      what the shot does on landing beside its damage, if anything
 * @param offHandOnly picked only from the off hand, never from his storage (Ben: "Dyes should also only be shot when in
 *                    the off hand")
 * @param effectText  the sentence the tooltip prints for the effect, AUTHORED in Ben's words ({@code effect_text:}, the
 *                    seat's A1, 2026-12-07): the egg's "Has a chance to spawn a baby chicken", the dyes' "Can Dye Sheep".
 *                    Empty prints no line. Never derived from {@code effect}: the words are content, not code
 */
public record AmmoDefinition(String id, List<String> materials, Rarity rarity, double damage, double power,
                             double critChance, Optional<AmmoEffect> effect, boolean offHandOnly,
                             Optional<String> effectText) {

    /** The entry with no authored effect sentence: every caller written before {@code effect_text}. */
    public AmmoDefinition(String id, List<String> materials, Rarity rarity, double damage, double power,
                          double critChance, Optional<AmmoEffect> effect, boolean offHandOnly) {
        this(id, materials, rarity, damage, power, critChance, effect, offHandOnly, Optional.empty());
    }

    public AmmoDefinition {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("an ammunition entry needs an id");
        if (rarity == null) throw new IllegalArgumentException("ammo '" + id + "' needs a rarity");
        if (materials == null || materials.isEmpty()) {
            throw new IllegalArgumentException("ammo '" + id + "' names no material");
        }
        List<String> tokens = new ArrayList<>();
        for (String raw : materials) {
            String token = CraftResultToken.token(raw);
            if (token == null || token.isBlank()) throw new IllegalArgumentException("ammo '" + id + "' names a blank material");
            if (tokens.contains(token)) throw new IllegalArgumentException("ammo '" + id + "' names '" + token + "' twice");
            tokens.add(token);
        }
        materials = List.copyOf(tokens);
        if (!(damage >= 0)) throw new IllegalArgumentException("ammo '" + id + "' damage must be >= 0, got: " + damage);
        if (!(power > 0)) throw new IllegalArgumentException("ammo '" + id + "' power must be > 0, got: " + power);
        if (!(critChance >= 0 && critChance <= 1)) {
            throw new IllegalArgumentException("ammo '" + id + "' crit_chance must be 0 to 1 (0.1 is 10%), got: " + critChance);
        }
        effect = effect == null ? Optional.empty() : effect;
        effectText = effectText == null ? Optional.empty() : effectText;
        if (effectText.isPresent() && effectText.get().isBlank()) {
            throw new IllegalArgumentException("ammo '" + id + "' effect_text is blank");
        }
    }
}
