package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.PlayerHurtSound;
import org.bukkit.Location;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.LivingEntity;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;

/**
 * PLAYS VANILLA'S OWN HURT SOUND for a hit through our door that {@link PlayerHurtSound#sounds} says sounds (Ben,
 * 2026-12-18: "Bug, when a knell hits a player, there is no hit sound"; SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN).
 *
 * <p><b>Vanilla's sound, as vanilla plays it</b> (READ, javap, the pinned 26.3 server and paper-api):
 * {@code LivingEntity.playHurtSound} is {@code makeSound(getHurtSound(source))}, which plays at
 * {@code getSoundVolume()} and {@code getVoicePitch()}, in the player's {@code getSoundSource()}, PLAYERS. The API reaches
 * each: {@code getHurtSound()} is vanilla's for the generic source ({@code entity.player.hurt} for a player; null-guarded,
 * since the API says it can be null), {@code getSoundVolume()} is vanilla's (1.0), {@code getSoundPitch()} IS vanilla's
 * {@code getVoicePitch()} with its own random draw ({@code (r1 - r2) * 0.2 + 1.0}), and {@code getSoundCategory()} is
 * PLAYERS. No NMS, no reflection, no packet.
 *
 * <p><b>Who hears it.</b> {@code World.playSound(Location, Sound, SoundCategory, float, float)} sends with no excluded
 * player ({@code playSeededSound(null, ...)}), so the victim hears it and so does everyone in range. Vanilla's own
 * {@code Player.playSound} excludes the player himself, because his client plays it from the damage event our door never
 * sends: that call would leave him deaf to his own hit.
 *
 * <p>On the victim's own thread: called from {@code BukkitCombatant}'s {@code applyNow}, inside its {@code onEntity} task.
 */
public final class PlayerHurtSounds {

    private PlayerHurtSounds() {}

    /** A sound's key as the server names it; Sound.getKey() is deprecated for removal in the pinned API. */
    public static final Function<Sound, String> REGISTRY_KEY = s -> String.valueOf(Registry.SOUND_EVENT.getKey(s));

    /** Where the sound goes: the victim's world in the game, a recorder in a test (a Sound cannot be made off-server). */
    @FunctionalInterface
    interface Out<S> {
        void play(Location at, S sound, SoundCategory category, float volume, float pitch);
    }

    /**
     * Play {@code victim}'s hurt sound at him, through his world, and write one {@code HURTSOUND} line while
     * {@code trace} is on. Nothing, and no line, when the entity has no hurt sound. True when a sound was sent.
     */
    public static boolean play(LivingEntity victim, Function<Sound, String> keyOf, BooleanSupplier trace,
                               Consumer<String> log, LongSupplier tick) {
        return play(victim, victim.getHurtSound(), victim.getWorld()::playSound, keyOf, trace, log, tick);
    }

    /** The body of {@link #play(LivingEntity, Function, BooleanSupplier, Consumer, LongSupplier)}, over any sound type. */
    static <S> boolean play(LivingEntity victim, S hurt, Out<S> out, Function<S, String> keyOf, BooleanSupplier trace,
                            Consumer<String> log, LongSupplier tick) {
        if (hurt == null) return false;
        Location at = victim.getLocation();
        SoundCategory category = victim.getSoundCategory();
        float volume = victim.getSoundVolume();
        float pitch = victim.getSoundPitch();
        out.play(at, hurt, category, volume, pitch);
        if (trace.getAsBoolean()) {
            log.accept(PlayerHurtSound.line(victim.getName(), victim.getUniqueId(), keyOf.apply(hurt), category.name(),
                    volume, pitch, tick.getAsLong()));
        }
        return true;
    }
}
