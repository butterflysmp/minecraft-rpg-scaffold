package io.github.butterflysmp.rpg.paper.content;

import org.bukkit.Particle;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * BEN, 2026-12-12: "Add a noise to the bone whistle bite attack". The seat's S1 to S4: the shipped
 * {@code bone_whistle_bite} visual gains ONE {@code type: sound} step -- a wolf's growl, a SEAT
 * PLACEHOLDER open for Ben -- and its particle step does not move.
 *
 * <p>Loaded through the real {@link VisualLoader} over the shipped folder, as
 * {@code BoltorSoundFlintTextTest} loads the Boltor's, so a step the loader refuses or drops is red here.
 */
class BoneWhistleBiteSoundTest {

    private static VisualDefinition bite() {
        Logger log = Logger.getLogger("BoneWhistleBiteSoundTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return new VisualLoader(log).loadAll(new File("src/main/resources/content/visuals"))
                .find("bone_whistle_bite").orElseThrow();
    }

    /** Exactly two steps: the particle as it shipped on 2026-12-08, then one sound. */
    @Test
    void theBiteHasExactlyOneSoundStepAndItsParticleUnchanged() {
        List<VisualSpec> steps = bite().steps();
        assertEquals(2, steps.size(), steps.toString());
        assertEquals(1, steps.stream().filter(s -> s instanceof VisualSpec.Sound).count(), "ONE sound step");

        VisualSpec.Particles particle = (VisualSpec.Particles) steps.get(0);
        assertEquals(Particle.SWEEP_ATTACK, particle.particle());
        assertEquals(1, particle.count());
        assertEquals(0.0, particle.spread());
        assertEquals(0.0, particle.speed());
        assertEquals(null, particle.dust());
        assertEquals(VisualSpec.DEFAULT_SAMPLES_PER_BLOCK, particle.samplesPerBlock());
        assertEquals(null, particle.trail());
        assertEquals(false, particle.longDistance());

        VisualSpec.Sound sound = (VisualSpec.Sound) steps.get(1);
        // RESTATED 2026-12-17 (W4, Ben: "we need a different sound for the Bite attack", naming none): the key is
        // entity.evoker_fangs.attack, a SEAT PLACEHOLDER open for Ben. Was entity.wolf.growl (SEAT PLACEHOLDER
        // 2026-12-12), which moved to the leap (SummonLeapWiringTest). Volume and pitch did not move. 2026-12-19
        // (Ben: "small change, remove the sound from the bone whistle jump"): the leap's growl is removed; this is not.
        assertEquals("entity.evoker_fangs.attack", sound.key(), "SEAT PLACEHOLDER 2026-12-17, open for Ben");
        assertEquals("minecraft:entity.evoker_fangs.attack", sound.namespacedKey().toString());
        assertEquals(1.0f, sound.volume(), "SEAT PLACEHOLDER 2026-12-12");
        assertEquals(1.0f, sound.pitch(), "SEAT PLACEHOLDER 2026-12-12");
    }
}
