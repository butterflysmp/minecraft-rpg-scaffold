package io.github.butterflysmp.rpg.paper.adapter;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HURT SOUND AT THE FLASH'S SITE (Ben, 2026-12-18: "Bug, when a knell hits a player, there is no hit sound"; SEAT
 * PLACEHOLDER 2026-12-18, OPEN FOR BEN). The RULE is core's {@code PlayerHurtSound} ({@code PlayerHurtSoundTest}, its
 * whole grid). Here: the CALL, over proxies that record what was sent and throw on anything else, and the WIRING, as
 * source-text pins ({@code CreativeExemptionWiringTest}'s form), because {@code applyNow} needs a live server.
 */
class PlayerHurtSoundWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private final List<Object[]> played = new ArrayList<>();
    private final List<String> lines = new ArrayList<>();

    private final World world = (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class},
            (p, m, a) -> switch (m.getName()) {
                case "playSound" -> {
                    played.add(a);
                    yield null;
                }
                case "hashCode" -> 7;
                case "equals" -> p == a[0];
                default -> throw new UnsupportedOperationException(m.getName());
            });

    /** The sender's recorder: a {@code Sound} cannot be made off-server, so the body runs over a String sound. */
    private final PlayerHurtSounds.Out<String> out = (at, sound, category, volume, pitch) ->
            played.add(new Object[]{at, sound, category, volume, pitch});

    private LivingEntity victim(Sound hurt) {
        Location at = new Location(world, 1.5, 64.0, -2.5);
        return (LivingEntity) Proxy.newProxyInstance(LivingEntity.class.getClassLoader(), new Class<?>[]{LivingEntity.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getHurtSound" -> hurt;
                    case "getLocation" -> at;
                    case "getWorld" -> world;
                    case "getSoundVolume" -> 1.0f;
                    case "getSoundPitch" -> 0.93f;
                    case "getSoundCategory" -> SoundCategory.PLAYERS;
                    case "getName" -> "Ben";
                    case "getUniqueId" -> ID;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    /** H3: at him, with his own sound, category, volume and pitch; one line naming them. */
    @Test
    void theSoundIsHisOwnAtHimWithOneLine() {
        assertTrue(PlayerHurtSounds.play(victim(null), "hurt", out, s -> "minecraft:entity.player." + s, () -> true,
                lines::add, () -> 4521L));
        assertEquals(1, played.size(), "one sound");
        Object[] a = played.get(0);
        assertEquals(new Location(world, 1.5, 64.0, -2.5), a[0]);
        assertEquals("hurt", a[1], "his own hurt sound");
        assertEquals(SoundCategory.PLAYERS, a[2]);
        assertEquals(1.0f, a[3]);
        assertEquals(0.93f, a[4]);
        assertEquals(List.of("HURTSOUND victim=Ben id=00000000-0000-0000-0000-00000000000b key=minecraft:entity.player.hurt"
                + " category=PLAYERS volume=1.00 pitch=0.93 tick=4521"), lines);
    }

    /** The trace switch off: the sound still plays, and no line. */
    @Test
    void theTraceIsBehindTheSwitch() {
        assertTrue(PlayerHurtSounds.play(victim(null), "hurt", out, s -> "k", () -> false, lines::add, () -> 1L));
        assertEquals(1, played.size());
        assertEquals(List.of(), lines);
    }

    /** No hurt sound (the API's null), through the real entry point and the real World call: no sound and no line. */
    @Test
    void noHurtSoundPlaysNothing() {
        assertFalse(PlayerHurtSounds.play(victim(null), s -> "k", () -> true, lines::add, () -> 1L));
        assertEquals(List.of(), played);
        assertEquals(List.of(), lines);
    }

    /** The entry point: his own hurt sound, sent through his own World's (Location, Sound, ...) form, no one excluded. */
    @Test
    void theEntryPointSendsHisHurtSoundThroughHisWorld() throws IOException {
        String h = flat(PAPER.resolve(Path.of("adapter", "PlayerHurtSounds.java")));
        assertTrue(h.contains("return play(victim, victim.getHurtSound(), victim.getWorld()::playSound, keyOf, trace, log, tick);"), h);
        assertTrue(h.contains("void play(Location at, S sound, SoundCategory category, float volume, float pitch);"), h);
        assertTrue(h.contains("if (hurt == null) return false;"), h);
        assertTrue(h.contains("SoundCategory category = victim.getSoundCategory(); float volume = victim.getSoundVolume();"
                + " float pitch = victim.getSoundPitch(); out.play(at, hurt, category, volume, pitch);"), h);
    }

    // --- the wiring, from the source ----------------------------------------------------------------------------

    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static String body(String code, String head) {
        int at = code.indexOf(head);
        assertTrue(at >= 0, "not found: " + head);
        int depth = 0;
        for (int i = code.indexOf('{', at); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(at, i + 1);
        }
        throw new AssertionError("unbalanced: " + head);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    private static final String FLASH = "if (entity.getNoDamageTicks() == 0) { entity.playHurtAnimation(0f); }";
    private static final String DECISION = "if (io.github.butterflysmp.rpg.core.combat.PlayerHurtSound.sounds("
            + " entity instanceof Player, entity.getNoDamageTicks() == 0, outcome.dealt())) {";
    private static final String CALL = "PlayerHurtSounds.play(entity, PlayerHurtSounds.REGISTRY_KEY, ctx.mobTrace(),"
            + " ctx.log()::info, Bukkit::getCurrentTick); }";

    /**
     * The sound is decided at the flash's site, right after the flash (left as it was), on the same three facts: a
     * player, the flash's own gate, something dealt; and played only inside that decision. Once each, in applyNow only.
     */
    @Test
    void theSoundIsDecidedAtTheFlashOnItsGateForAPlayerThatTookDamage() throws IOException {
        String c = flat(PAPER.resolve(Path.of("adapter", "BukkitCombatant.java")));
        String now = body(c, "private DamageOutcome applyNow(");
        int flash = now.indexOf(FLASH);
        int decision = now.indexOf(DECISION);
        int call = now.indexOf(CALL);
        int ret = now.lastIndexOf("return outcome;");
        assertTrue(flash > 0, "the flash, unchanged: " + now);
        assertTrue(decision > flash, "the decision after the flash");
        assertTrue(call == decision + DECISION.length() + 1, "the call is the decision's whole body");
        assertTrue(ret > call, "before the return");
        assertTrue(now.indexOf("outcome = ctx.stats().damage(") < flash, "after the store");
        assertEquals(1, count(c, "PlayerHurtSound.sounds("), "one decision in the adapter");
        assertEquals(1, count(c, "PlayerHurtSounds.play("), "one call in the adapter");
        assertEquals(1, count(c, "playHurtAnimation("), "one flash");
    }

    /** The paper module plays the hurt sound from this one site only. */
    @Test
    void theSoundHasOneCaller() throws IOException {
        StringBuilder all = new StringBuilder();
        try (var files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) all.append(flat(p)).append('\n');
        }
        assertEquals(1, count(all.toString(), "PlayerHurtSounds.play("));
        assertEquals(1, count(all.toString(), "PlayerHurtSound.sounds("));
        assertEquals(1, count(all.toString(), "getHurtSound("), "only PlayerHurtSounds reads the hurt sound");
    }
}
