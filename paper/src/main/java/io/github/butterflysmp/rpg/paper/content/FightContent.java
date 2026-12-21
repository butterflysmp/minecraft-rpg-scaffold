package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.fight.ArenaShape;
import io.github.butterflysmp.rpg.core.fight.FightSettings;
import io.github.butterflysmp.rpg.core.fight.RingLook;

/**
 * One fight file, loaded ({@code content/fights/<id>.yml}): the fight's numbers, how its ring is drawn, the Mage and
 * the crystals (steps F6 + F7), the dev fixture's participant radius, and the fight's own world and arena (step F8b).
 *
 * @param id                       the file's name without {@code .yml}
 * @param settings                 every number the ring, the lightning and the Mage cycle run on
 * @param look                     how the ring is drawn
 * @param mageMob                  the mob file the fixture spawns as the Mage ({@code content/mobs/<id>.yml})
 * @param refusedCue               the sound at the Mage when a hit on him is refused
 * @param crystalRingRadiusBlocks  in an ordinary world, the crystals' spots lie evenly round a circle about C of this
 *                                 radius, blocks
 * @param crystalHeightBlocks      and this far above C's ground, blocks
 * @param litCue                   the sound at a crystal as it lights
 * @param participantRadiusBlocks  the ordinary-world fixture's reach about C, blocks
 * @param arena                    the fight's own world and its generated arena (step F8b)
 * @param dragon                   the arena fight's dragon (step F9)
 * @param mageLandingLightning     a lightning EFFECT at the Mage's landing spot on the landing tick (F9b, section 6;
 *                                 Ben: "Add a lightning strike to the mage landing"), both sites
 * @param waves                    the waves and the fodder (F10 part 2); nothing reads it yet but tests
 * @param reward                   F11 (2026-12-18): the win's reward, or empty when the file has no {@code reward:} key
 *                                 (a win then gives nothing, as before F11)
 */
public record FightContent(String id, FightSettings settings, RingLook look, String mageMob, Cue refusedCue,
                           double crystalRingRadiusBlocks, double crystalHeightBlocks, Cue litCue,
                           double participantRadiusBlocks, Arena arena, Dragon dragon, boolean mageLandingLightning,
                           Revive revive, Waves waves, java.util.Optional<Reward> reward) {

    /**
     * THE WIN'S REWARD (step F11, the seat's brief, 2026-12-18): one item per entrant, each his own roll of a cascade
     * source.
     *
     * @param sourceId the cascade source's id ({@code reward.source}; shipped {@code dragon_fight})
     * @param source   that source as LOADED, checked by {@code FightLoader} to always give an item; {@code null} ONLY
     *                 under a loader built without the cascade (the tests that predate F11), where it is unchecked. The
     *                 plugin always passes the cascade ({@code FightRewardWiringSourceTest} pins it), and a fight whose
     *                 reward is unresolved pays nothing and says so at the win.
     */
    public record Reward(String sourceId, LootContent.Source source) {}

    /**
     * THE WAVES AND THE FODDER (step F10 part 2, the seat's brief W2, 2026-12-18): core's two records, and the two values
     * only the paper side needs. Loaded and read by tests only: the fight reads it from part 3 on.
     *
     * @param start     when the first group is rolled ({@code start}; SEAT PLACEHOLDER {@code first_slow_close})
     * @param gearScore every wave and fodder body's gear score ({@code gear_score}; SEAT PLACEHOLDER 100), 1 to 500
     * @param settings  the table, the fraction, the wave cap, the gap, the radius and the fodder mob
     * @param fodder    the trickle and the one fodder cap
     * @param huntRecheckTicks  update 7 (W3): how often a group body with no target is given one
     *                          ({@code hunt_recheck_ticks}; SEAT PLACEHOLDER 2026-12-21, 20), 1 or more
     * @param stageAtSpawn      update 7 (W5): the stage a staged member spawns at ({@code stage_at_spawn}; Ben's
     *                          "Phages should spawn at their largest size": {@code last})
     * @param followRangeBlocks update 7 (the seat's R2): the FOLLOW_RANGE a group body is given, NOT a key: derived at load
     *                          as {@code spawn_radius_blocks + settings.border_radius_blocks}
     *                          ({@link io.github.butterflysmp.rpg.core.fight.WaveHunt#followRangeBlocks})
     */
    public record Waves(WavesStart start, int gearScore, io.github.butterflysmp.rpg.core.fight.WaveSettings settings,
                        io.github.butterflysmp.rpg.core.fight.FodderSettings fodder, int huntRecheckTicks,
                        io.github.butterflysmp.rpg.core.fight.SpawnStage stageAtSpawn, double followRangeBlocks) {}

    /** When the first group is rolled: {@code first_slow_close} or {@code fight_start} in the file. */
    public enum WavesStart {
        FIRST_SLOW_CLOSE, FIGHT_START;

        public String fileName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    /**
     * THE REVIVE (step F9e; Ben, PLAN-dragon-fight.md section 1, 0d and 0e).
     *
     * @param radiusBlocks   how near his copy a reviver must sneak ({@code revive_radius_blocks}; SEAT PLACEHOLDER 1.5,
     *                       Ben's "on top of")
     * @param seconds        how long, without a break ({@code revive_seconds}; Ben's "3 seconds")
     * @param healthFraction his health on revive, of his maximum ({@code revive_health_fraction}; Ben's "50% health")
     * @param maxRevives     revives per player per fight; empty (the key absent) is unlimited (Ben: "No")
     * @param label          the line above the copy (SEAT PLACEHOLDER wording); {@code {player}} and {@code {seconds}}
     *                       are filled in
     */
    public record Revive(double radiusBlocks, int seconds, double healthFraction, java.util.OptionalInt maxRevives,
                         String label) {}

    /**
     * THE ARENA FIGHT'S DRAGON (step F9).
     *
     * @param mob             the mob file it is spawned from ({@code content/mobs/<id>.yml}), at gear score 350 (2026-12-21; was 100)
     * @param mageThresholds  Ben's fractions of its maximum, strictly falling: each one it falls strictly below lands a
     *                        Mage (the queue is core's {@code DragonCrossings})
     * @param winReturnTicks  its death is the win; the arena's normal end follows this many ticks later
     * @param bossBarColor    the boss bar's colour, an Adventure colour name ({@code purple})
     */
    public record Dragon(String mob, java.util.List<Double> mageThresholds, int winReturnTicks, String bossBarColor,
                         io.github.butterflysmp.rpg.core.fight.DragonAttacks attacks) {}

    /** A sound: its key ({@code item.shield.block}), volume and pitch. */
    public record Cue(String sound, float volume, float pitch) {}

    /**
     * THE FIGHT'S OWN WORLD AND ITS GENERATED STAND-IN ARENA (the F8 brief, section 4 a and b; SEAT PLACEHOLDERS).
     *
     * @param shape          the disc and the pillars; crystal spot n on pillar n
     * @param timeOfDayTicks the world's fixed time (18000 is midnight; the seat's placeholder for the sky)
     * @param entryDxBlocks  where an entering player stands, blocks from the arena's centre, x
     * @param entryDzBlocks  and z
     */
    /**
     * @param environment F9c (Ben, 2026-11-19: "yes let's try it", plan 6.9 option a): the fight world's environment.
     *                    END gives the End's sky; vanilla's own dragon fight is made inert by a per-world Paper switch
     *                    and checked after creation. NORMAL is the night-sky arena of F8b.
     * @param allDownSeconds F9d c (SEAT PLACEHOLDER): seconds between ALL DOWN (no participant alive inside, at least
     *                    one down) and everyone's return home; 0 or more
     */
    public record Arena(ArenaShape shape, long timeOfDayTicks, double entryDxBlocks, double entryDzBlocks,
                        Environment environment, int allDownSeconds, Source source, String templateFile) {}

    /**
     * Where the arena comes from (PLAN-dragon-mobs.md C3; the seat's queue, item 2): {@code generated} (the stand-in,
     * the shipped choice) or {@code template} with {@code template_file: <name>}, a saved structure in the plugin's
     * {@code arenas/<name>.nbt}. A missing or malformed template is refused by name when the fight starts, and the
     * generated arena is built instead.
     */
    public enum Source {
        GENERATED, TEMPLATE;

        public String fileName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    /** The fight world's environment: {@code end} or {@code normal} in the file. */
    public enum Environment {
        END, NORMAL;

        public String fileName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
}
