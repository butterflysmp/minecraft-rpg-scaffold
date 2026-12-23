package io.github.butterflysmp.rpg.paper.fight;

import io.github.butterflysmp.rpg.core.fight.DragonAttacks;
import io.github.butterflysmp.rpg.core.mob.MobDefinition;
import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.paper.content.FightContent;
import io.github.butterflysmp.rpg.paper.content.FightLoader;
import io.github.butterflysmp.rpg.paper.content.MobLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * UPDATE 7, N (2026-12-21; a pure number change). Ben: "The dragon fight mobs are intened to be gear score 350", asked
 * which, "All of them": the wave mobs, the Endermen, the Mage and the dragon. And, playing a build without it: "The mobs
 * inside the dragon fight are still gearscore 100".
 *
 * <p>Two sites carry the number: the SHIPPED {@code dragon.yml}'s {@code waves.gear_score} (the wave group mobs and the
 * Endermen, through {@code FightWaves}' one {@code MobSpawner.spawn(..., content.gearScore(), ...)}) and
 * {@link FightInstance#MAGE_GEAR_SCORE} (stamped on the Mage and on the dragon; {@code priceAttack} reads it). Every
 * figure below is EXECUTED through the production loaders and {@link MobScaling}, not restated by hand.
 */
class FightGearScoreTest {

    private static final int BEN = 350;
    private static final File CONTENT = new File("src/main/resources/content");

    private static FightContent shippedFight() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        Map<String, FightContent> fights = new FightLoader(log, id -> shippedMobs().find(id).isPresent(), s -> true)
                .loadAll(new File(CONTENT, "fights"));
        return fights.get("dragon");
    }

    private static MobRegistry shippedMobs() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return new MobLoader(log, s -> true, s -> true, m -> true).loadAll(new File(CONTENT, "mobs"));
    }

    /** N1, on the SHIPPED file through the production loader. */
    @Test
    void theShippedWavesAreGearScore350() {
        assertEquals(BEN, shippedFight().waves().gearScore(), "Ben, 2026-12-21: \"gear score 350\", all of them");
    }

    /** N2, on the constant: the Mage and the dragon are stamped with it. */
    @Test
    void theMageAndTheDragonAreStampedAt350() {
        assertEquals(BEN, FightInstance.MAGE_GEAR_SCORE);
        assertEquals(shippedFight().waves().gearScore(), FightInstance.MAGE_GEAR_SCORE,
                "one number for the whole fight, at two sites");
    }

    /** The Mage's and the dragon's maximum health, priced by the production scaling at the stamped score. */
    @Test
    void theMageAndTheDragonMaxHealthAt350() {
        MobRegistry mobs = shippedMobs();
        MobDefinition mage = mobs.find("dark_mage").orElseThrow();
        MobDefinition dragon = mobs.find("ender_dragon").orElseThrow();
        assertEquals(6000.0, mage.maxHealth(), 0.0);
        assertEquals(20000.0, dragon.maxHealth(), 0.0);
        assertEquals(21000.0, MobScaling.maxHealth(mage.maxHealth(), true, true, FightInstance.MAGE_GEAR_SCORE), 1e-9);
        assertEquals(70000.0, MobScaling.maxHealth(dragon.maxHealth(), true, true, FightInstance.MAGE_GEAR_SCORE), 1e-9);
    }

    /** The dragon's three attacks, priced as FightInstance.priceAttack prices them (custom, hostile, the stamp). */
    @Test
    void theDragonsAttacksAt350() {
        DragonAttacks a = shippedFight().dragon().attacks();
        int gs = FightInstance.MAGE_GEAR_SCORE;
        assertEquals(280.0, MobScaling.attackDamage(a.bite(), true, true, gs), 1e-9);
        assertEquals(140.0, MobScaling.attackDamage(a.wing(), true, true, gs), 1e-9);
        assertEquals(105.0, MobScaling.attackDamage(a.breathPerSecond(), true, true, gs), 1e-9);
    }

    /** One wave mob (a Knell) and an Enderman at the shipped wave score. */
    @Test
    void aKnellAndAnEndermanAt350() {
        int gs = shippedFight().waves().gearScore();
        MobDefinition knell = shippedMobs().find("knell").orElseThrow();
        assertEquals(360.0, knell.maxHealth(), 0.0);
        assertEquals(1260.0, MobScaling.maxHealth(knell.maxHealth(), true, true, gs), 1e-9);
        // A vanilla Enderman (no mob file): vanilla 40 health and 7 attack, x5 vanilla, x 350/100.
        assertEquals(700.0, MobScaling.maxHealth(40.0, false, true, gs), 1e-9);
        assertEquals(122.5, MobScaling.attackDamage(7.0, false, true, gs), 1e-9);
    }
}
