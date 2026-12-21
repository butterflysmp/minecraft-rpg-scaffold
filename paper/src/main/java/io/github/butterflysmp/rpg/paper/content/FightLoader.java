package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.fight.FightSettings;
import io.github.butterflysmp.rpg.core.fight.FodderSettings;
import io.github.butterflysmp.rpg.core.fight.RingLook;
import io.github.butterflysmp.rpg.core.fight.WaveGroup;
import io.github.butterflysmp.rpg.core.fight.WaveSettings;
import io.github.butterflysmp.rpg.core.mob.MobGearScore;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Loads {@code content/fights/} (PLAN-dragon-fight.md steps F4 to F7). It is the only class that knows the fight schema.
 *
 * <p><b>Every key is REQUIRED, never defaulted</b>, the shape of {@code MiningContentLoader}: a missing key would
 * otherwise read as 0, and a 0 radius or a 0 damage is a fight that silently does nothing. A file with any missing or
 * malformed key is REFUSED whole, with a {@code Refusing} warning naming the key, so R0c's pattern catches it at boot;
 * the range checks are the core records' ({@link FightSettings}, {@link RingLook}), and their message is the reason.
 * The Mage's mob must be a loaded mob file and every sound a known sound, asked of the two predicates the plugin gives.
 */
public final class FightLoader {

    static final String SUPPORTED_PARTICLE = "dust";

    private final Logger log;
    private final Predicate<String> mobKnown;
    private final Predicate<String> soundKnown;

    /**
     * The loaded mob files, for the waves' one-rule check (F10 part 3, part C): or {@code null} under the three-argument
     * constructor, which the tests written before part C use. Then a CONTENT member's spawn eligibility is not checked
     * (there is no file to read its {@code base_entity} from); the fodder's always is. The plugin passes them
     * ({@code RpgPlugin}, pinned by {@code FightWavesLoaderTest}).
     */
    private final java.util.function.Function<String, java.util.Optional<io.github.butterflysmp.rpg.core.mob.MobDefinition>> mobDefs;

    public FightLoader(Logger log, Predicate<String> mobKnown, Predicate<String> soundKnown) {
        this(log, mobKnown, soundKnown, null);
    }

    public FightLoader(Logger log, Predicate<String> mobKnown, Predicate<String> soundKnown,
                       java.util.function.Function<String, java.util.Optional<io.github.butterflysmp.rpg.core.mob.MobDefinition>> mobDefs) {
        this(log, mobKnown, soundKnown, mobDefs, null);
    }

    /**
     * F11 (2026-12-18): {@code rewardSources} answers a cascade source by id from the LOADED loot tables (the plugin's
     * own {@code loot} map, which {@code RpgPlugin} loads before the fights: no second registry). With it, a
     * {@code reward:} naming a source that is not loaded, is a dev source, or might give nothing is REFUSED by name. Under
     * the constructors above it is {@code null} and the reward's source is recorded UNCHECKED and unresolved (the tests
     * that predate F11 and load the shipped file without the cascade); the plugin always passes it.
     */
    public FightLoader(Logger log, Predicate<String> mobKnown, Predicate<String> soundKnown,
                       java.util.function.Function<String, java.util.Optional<io.github.butterflysmp.rpg.core.mob.MobDefinition>> mobDefs,
                       java.util.function.Function<String, java.util.Optional<LootContent.Source>> rewardSources) {
        this.log = log;
        this.mobKnown = mobKnown;
        this.soundKnown = soundKnown;
        this.mobDefs = mobDefs;
        this.rewardSources = rewardSources;
    }

    /** F11: the loaded cascade's sources by id, or {@code null} (unchecked; see the five-argument constructor). */
    private final java.util.function.Function<String, java.util.Optional<LootContent.Source>> rewardSources;

    /** Every {@code *.yml} in the directory, by file id. A refused file is absent and named. */
    public Map<String, FightContent> loadAll(File dir) {
        Map<String, FightContent> out = new LinkedHashMap<>();
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return out;
        Arrays.sort(files);
        for (File f : files) {
            String id = f.getName().substring(0, f.getName().length() - ".yml".length());
            try {
                FightContent fight = parse(id, YamlConfiguration.loadConfiguration(f));
                out.put(id, fight);
                log.info(loadedLine(fight));
            } catch (RuntimeException ex) {
                log.warning("Refusing fight '" + id + "' in " + f.getName() + ": " + ex.getMessage());
            }
        }
        return out;
    }

    /** The startup line, one per fight: every number, so a boot reads what was loaded rather than what was meant. */
    static String loadedLine(FightContent f) {
        FightSettings s = f.settings();
        RingLook l = f.look();
        return String.format(Locale.ROOT,
                "Loaded fight '%s': border %.1f, mage ring %.1f, v_fast %.2f, v_slow %.2f, e_kill %.2f, "
                        + "%d crystals every %d ticks, a strike every %d ticks from %.1f"
                        // Update 7 (2026-12-21): the band a random landing puts the Mage in, closing the settings part.
                        + ", the Mage lands %.1f to %.1f blocks from C"
                        + "; ring %s (%d,%d,%d) size %.2f "
                        + "every %.2f blocks at %s, row shift %.2f, turn %.2f/s %s, every %d ticks; mage '%s' refused %s, "
                        + "landing lightning %s; "
                        + "crystals at %.1f, %.1f up, lit %s; participants within %.1f; arena at (%d, %d) floor y %d, "
                        + "disc %d x %d, %d pillars %d wide on %.1f to +%d, time %d, entry (%.1f, %.1f), environment %s, all down %s; "
                        + "dragon '%s' "
                        + "Mages below %s, win return %d ticks, bar %s, bite %.1f, wing %.1f, breath %.1f/s, one contact hit per %d ticks; "
                        + "revive within %.2f blocks for %d s at %.2f of max, %s, label '%s'; %s",
                f.id(), s.borderRadiusBlocks(), s.mageRingRadiusBlocks(), s.fastCloseBlocksPerSecond(),
                s.slowCloseBlocksPerSecond(), s.killExpansionBlocks(), s.crystalCount(), s.crystalIntervalTicks(),
                s.strikeIntervalTicks(), s.firstStrikeDamage(), s.minLandingDistanceBlocks(),
                s.maxLandingDistanceBlocks(), l.particleKey(), l.red(), l.green(), l.blue(),
                l.dustSize(), l.pointSpacingBlocks(), l.heightOffsetsBlocks(), l.rowShiftBlocks(),
                l.turnBlocksPerSecond(), l.alternateTurns() ? "alternating" : "together", l.redrawPeriodTicks(),
                f.mageMob(), f.refusedCue().sound(), f.mageLandingLightning() ? "on" : "off",
                f.crystalRingRadiusBlocks(), f.crystalHeightBlocks(), f.litCue().sound(), f.participantRadiusBlocks(),
                f.arena().shape().centreX(), f.arena().shape().centreZ(), f.arena().shape().floorY(),
                f.arena().shape().discRadius(), f.arena().shape().discThickness(), f.arena().shape().pillarCount(),
                f.arena().shape().pillarWidth(), f.arena().shape().pillarRingRadius(),
                f.arena().shape().pillarTopAboveFloor(), f.arena().timeOfDayTicks(), f.arena().entryDxBlocks(),
                f.arena().entryDzBlocks(), f.arena().environment().fileName(),
                f.arena().allDownSeconds() + (f.arena().source() == FightContent.Source.TEMPLATE
                        ? " s, template '" + f.arena().templateFile() + "'" : " s"), f.dragon().mob(), f.dragon().mageThresholds(), f.dragon().winReturnTicks(),
                f.dragon().bossBarColor(), f.dragon().attacks().bite(), f.dragon().attacks().wing(),
                f.dragon().attacks().breathPerSecond(), f.dragon().attacks().contactHitIntervalTicks(),
                f.revive().radiusBlocks(), f.revive().seconds(), f.revive().healthFraction(),
                f.revive().maxRevives().isEmpty() ? "no limit" : "at most " + f.revive().maxRevives().getAsInt(),
                f.revive().label(), wavesClause(f.waves())) + rewardClause(f.reward());
    }

    /** F11 (2026-12-18): the loaded line's last clause, the win's reward source or none. */
    static String rewardClause(java.util.Optional<FightContent.Reward> reward) {
        return reward.map(r -> "; reward from '" + r.sourceId() + "'").orElse("; no reward");
    }

    /**
     * {@code reward:} (step F11, the seat's brief, 2026-12-18). OPTIONAL: absent, empty (a win gives nothing). Present, it
     * needs {@code source:}, a cascade source's id that is not a dev source ({@code dev_}); and, when the loader was
     * given the cascade, a source that is LOADED and ALWAYS GIVES an item (its last tier guaranteed and that tier's pool
     * not empty, core's {@code FightRewards.alwaysGives}). Each refusal names the key and the reason, so a reward that
     * could roll nothing is found at load, never at a win.
     */
    private java.util.Optional<FightContent.Reward> reward(ConfigurationSection root) {
        if (!root.contains("reward")) return java.util.Optional.empty();
        ConfigurationSection r = section(root, "reward");
        String source = r.getString("source");
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("reward needs 'source:', a cascade source's id (content/loot/)"
                    + (r.contains("source") ? ", got '" + r.get("source") + "'" : ", and it is missing"));
        }
        if (source.startsWith(LootLoader.DEV_PREFIX)) {
            throw new IllegalArgumentException("reward.source '" + source + "' is a dev source (it starts '"
                    + LootLoader.DEV_PREFIX + "'): a fight's reward must name a real source");
        }
        if (rewardSources == null) return java.util.Optional.of(new FightContent.Reward(source, null));
        LootContent.Source s = rewardSources.apply(source).orElseThrow(() -> new IllegalArgumentException(
                "reward.source '" + source + "' names no source in the loaded cascade (content/loot/, sources:)"));
        if (!s.table().guaranteed()) {
            io.github.butterflysmp.rpg.core.loot.CascadeTable.Tier last = s.table().tiers().getLast();
            throw new IllegalArgumentException("reward.source '" + source + "' is not guaranteed: its last tier, "
                    + last.rarity().name().toLowerCase(Locale.ROOT) + " at " + last.chance()
                    + ", may miss, and a fight's reward must always give one item");
        }
        if (!io.github.butterflysmp.rpg.core.fight.FightRewards.alwaysGives(s.table(), s.pools())) {
            throw new IllegalArgumentException("reward.source '" + source + "' has no pool for its guaranteed tier "
                    + s.table().tiers().getLast().rarity().name().toLowerCase(Locale.ROOT)
                    + ", so a roll may give nothing, and a fight's reward must always give one item");
        }
        return java.util.Optional.of(new FightContent.Reward(source, s));
    }

    /**
     * The loaded line's waves (F10 part 2): when they start, the gear score, each group in the roll's order with its
     * counting members of all its members, the fraction as written, the wave cap, the gap, the radius; then the fodder.
     */
    static String wavesClause(FightContent.Waves waves) {
        WaveSettings w = waves.settings();
        StringBuilder groups = new StringBuilder();
        for (WaveGroup g : w.groups()) {
            if (!groups.isEmpty()) groups.append(", ");
            groups.append(g.id()).append(' ').append(w.countingSize(g)).append('/').append(g.totalCount());
        }
        return String.format(Locale.ROOT,
                "waves from %s at GS %d: %d groups [%s] (counting/all), the next at %s left, at most %d alive, "
                        + "%d ticks apart, within %.1f blocks; fodder %s, %d every %d ticks, at most %d alive"
                        // Update 7 (2026-12-21): the hunt and the spawn stage, appended.
                        + "; hunt every %d ticks holding %.1f blocks, staged members at their %s stage",
                waves.start().fileName(), waves.gearScore(), w.groups().size(), groups, w.nextGroupAtFractionLeft(),
                w.maxAlive(), w.minTicksBetweenGroups(), w.spawnRadiusBlocks(), w.fodderMobId(),
                waves.fodder().tricklePerSpawn(), waves.fodder().trickleIntervalTicks(),
                waves.fodder().maxAliveAllFodder(), waves.huntRecheckTicks(), waves.followRangeBlocks(),
                waves.stageAtSpawn().fileName());
    }

    FightContent parse(String id, ConfigurationSection root) {
        ConfigurationSection s = section(root, "settings");
        FightSettings settings = new FightSettings(
                number(s, "border_radius_blocks"),
                number(s, "mage_ring_radius_blocks"),
                number(s, "fast_close_blocks_per_second"),
                number(s, "slow_close_blocks_per_second"),
                number(s, "kill_expansion_blocks"),
                whole(s, "crystal_count"),
                whole(s, "crystal_interval_ticks"),
                whole(s, "strike_interval_ticks"),
                number(s, "first_strike_damage"),
                // Update 7 (2026-12-21): REQUIRED. Core refuses it negative or not below border - mage ring.
                number(s, "mage_min_landing_distance_blocks"));
        ConfigurationSection r = section(root, "ring_look");
        String particle = r.getString("particle");
        if (particle == null) throw new IllegalArgumentException("ring_look has no 'particle:'");
        if (!SUPPORTED_PARTICLE.equals(particle)) {
            throw new IllegalArgumentException("ring_look.particle '" + particle + "' is not supported; only '"
                    + SUPPORTED_PARTICLE + "' is");
        }
        List<?> colour = r.getList("color");
        if (colour == null || colour.size() != 3 || !colour.stream().allMatch(c -> c instanceof Integer)) {
            throw new IllegalArgumentException("ring_look needs 'color:' as three whole numbers [r, g, b]"
                    + (r.contains("color") ? ", got '" + r.get("color") + "'" : ", and it is missing"));
        }
        List<?> heights = r.getList("height_offsets_blocks");
        if (heights == null || heights.isEmpty() || !heights.stream().allMatch(h -> h instanceof Number)) {
            throw new IllegalArgumentException("ring_look needs 'height_offsets_blocks:' as a list of numbers"
                    + (r.contains("height_offsets_blocks") ? ", got '" + r.get("height_offsets_blocks") + "'"
                    : ", and it is missing"));
        }
        RingLook look = new RingLook(particle,
                (Integer) colour.get(0), (Integer) colour.get(1), (Integer) colour.get(2),
                number(r, "dust_size"),
                number(r, "point_spacing_blocks"),
                heights.stream().map(h -> ((Number) h).doubleValue()).toList(),
                number(r, "row_shift_blocks"),
                number(r, "turn_blocks_per_second"),
                flag(r, "alternate_turns"),
                whole(r, "redraw_period_ticks"));
        ConfigurationSection m = section(root, "mage");
        String mob = m.getString("mob");
        if (mob == null) throw new IllegalArgumentException("mage has no 'mob:'");
        if (!mobKnown.test(mob)) {
            throw new IllegalArgumentException("mage.mob '" + mob + "' names no loaded mob file (content/mobs/)");
        }
        FightContent.Cue refused = cue(m, "refused");
        boolean landingLightning = flag(m, "landing_lightning");
        ConfigurationSection c = section(root, "crystals");
        double crystalRadius = positive(c, "ring_radius_blocks");
        double crystalHeight = number(c, "height_above_ground_blocks");
        if (!Double.isFinite(crystalHeight)) {
            throw new IllegalArgumentException("crystals.height_above_ground_blocks must be finite: " + crystalHeight);
        }
        FightContent.Cue lit = cue(c, "lit");
        ConfigurationSection fx = section(root, "fixture");
        double reach = positive(fx, "participant_radius_blocks");
        return new FightContent(id, settings, look, mob, refused, crystalRadius, crystalHeight, lit, reach,
                arena(section(root, "arena"), settings), dragon(section(root, "dragon")), landingLightning,
                revive(section(root, "revive")),
                waves(section(root, "waves"), section(root, "fodder"), settings.borderRadiusBlocks()), reward(root));
    }

    /**
     * Every vanilla entity key that names a LIVING type other than {@code player}: the ids {@code /rpg spawn} accepts
     * with no mob file ({@code MobSpawner.spawn}'s first refusal). Read from {@link org.bukkit.entity.EntityType}, the
     * enum the pinned API ships, as {@code StatusLoader.KNOWN_ENTITY_TYPES} is (which {@code MobElementLoader} asks), so
     * the loader needs no running server: {@code isAlive()} reads a field the enum's constructor sets from the type's
     * class (READ, {@code javap -c} on paper-api 26.3 build 273). {@code UNKNOWN} has no key and is skipped.
     */
    static final java.util.Set<String> LIVING_VANILLA_TYPES = java.util.Arrays.stream(
                    org.bukkit.entity.EntityType.values())
            .filter(t -> t != org.bukkit.entity.EntityType.UNKNOWN && t != org.bukkit.entity.EntityType.PLAYER)
            .filter(org.bukkit.entity.EntityType::isAlive)
            .map(t -> t.getKey().getKey())
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    /**
     * {@code waves:} and {@code fodder:} (step F10 part 2, the seat's brief W2). EVERY KEY REQUIRED. The ranges are the
     * core records' ({@link WaveSettings}, {@link WaveGroup}, {@link FodderSettings}): their message is the reason, under
     * {@code waves:} or {@code fodder:}. The paper side checks only what core cannot know: {@code start}'s two values,
     * {@code gear_score} inside {@link MobGearScore}'s stored range, the {@code fodder_mob} a living vanilla type
     * ({@link #LIVING_VANILLA_TYPES}), and every member a loaded mob file or the {@code fodder_mob}.
     *
     * <p><b>THE GROUPS' ORDER IS THE FILE'S</b>, because the director's roll indexes the list and a seed must reproduce:
     * {@code getKeys(false)} is a {@code LinkedHashSet} over the section's {@code LinkedHashMap} (READ, {@code javap -c}
     * on {@code MemorySection}), and {@code FightLoaderTest} proves it on an order no sort produces.
     *
     * <p><b>UPDATE 7 (2026-12-21):</b> {@code hunt_recheck_ticks} (W3), a whole number of 1 or more; {@code stage_at_spawn}
     * (W5), exactly {@code first} or {@code last}. Both REQUIRED, refused by name as every other key here. The follow
     * range a group body is given is NOT a key (the seat's R2): it is derived here from {@code spawn_radius_blocks} and
     * the border's radius ({@code borderRadiusBlocks}, {@code settings.border_radius_blocks}).
     */
    private FightContent.Waves waves(ConfigurationSection w, ConfigurationSection f, double borderRadiusBlocks) {
        String startKey = w.getString("start");
        FightContent.WavesStart start;
        if ("first_slow_close".equals(startKey)) start = FightContent.WavesStart.FIRST_SLOW_CLOSE;
        else if ("fight_start".equals(startKey)) start = FightContent.WavesStart.FIGHT_START;
        else throw new IllegalArgumentException("waves.start must be 'first_slow_close' or 'fight_start'"
                + (startKey == null ? ", and it is missing" : ", got '" + startKey + "'"));
        double fraction = number(w, "next_group_at_fraction_left");
        int maxAlive = whole(w, "max_alive");
        int gap = whole(w, "min_ticks_between_groups");
        double radius = number(w, "spawn_radius_blocks");
        int gearScore = whole(w, "gear_score");
        if (!MobGearScore.isValidStored(gearScore)) {
            throw new IllegalArgumentException("waves.gear_score must be " + MobGearScore.MIN + " to " + MobGearScore.CAP
                    + ", got " + gearScore);
        }
        String fodderMob = w.getString("fodder_mob");
        if (fodderMob == null) throw new IllegalArgumentException("waves has no 'fodder_mob:'");
        if (!LIVING_VANILLA_TYPES.contains(fodderMob)) {
            throw new IllegalArgumentException("waves.fodder_mob '" + fodderMob + "' names no living vanilla entity type"
                    + " (a bare key like enderman; it has no mob file)");
        }
        // F10 part 3, part C: the loader treats the fodder as VANILLA, but the seam looks a mob file up first and would
        // spawn the content mob instead. So an id that is both is refused by name.
        if (mobKnown.test(fodderMob)) {
            throw new IllegalArgumentException("waves.fodder_mob '" + fodderMob + "' is also a loaded mob file"
                    + " (content/mobs/): the fodder is a vanilla type, and the spawn seam would spawn the mob file instead");
        }
        // ...and the seam's own pre-spawn checks at the waves' gear score: a passive vanilla type is refused on every
        // spawn (PASSIVE_GEAR_SCORE), so it is refused here, by the SAME rule (MobSpawner.refusal).
        seamRefusal("waves.fodder_mob '" + fodderMob + "'", fodderMob, id -> java.util.Optional.empty(), gearScore);
        ConfigurationSection g = section(w, "groups");
        List<WaveGroup> groups = new java.util.ArrayList<>();
        for (String groupId : g.getKeys(false)) {
            ConfigurationSection members = g.getConfigurationSection(groupId);
            if (members == null) {
                throw new IllegalArgumentException("waves.groups." + groupId + " needs its members as mob: count, got '"
                        + g.get(groupId) + "'");
            }
            List<WaveGroup.Member> list = new java.util.ArrayList<>();
            for (String mobId : members.getKeys(false)) {
                if (!mobId.equals(fodderMob) && !mobKnown.test(mobId)) {
                    throw new IllegalArgumentException("waves.groups." + groupId + " names '" + mobId + "', which is"
                            + " neither a loaded mob file (content/mobs/) nor the fodder_mob '" + fodderMob + "'");
                }
                if (!mobId.equals(fodderMob) && mobDefs != null) {
                    seamRefusal("waves.groups." + groupId + "." + mobId, mobId, mobDefs, gearScore);
                }
                if (!members.isInt(mobId)) {
                    throw new IllegalArgumentException("waves.groups." + groupId + "." + mobId
                            + " must be a whole number, got '" + members.get(mobId) + "'");
                }
                list.add(member(groupId, mobId, members.getInt(mobId)));
            }
            groups.add(group(groupId, list));
        }
        WaveSettings settings;
        try {
            settings = new WaveSettings(groups, fraction, maxAlive, gap, radius, fodderMob);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("waves: " + ex.getMessage());
        }
        int interval = whole(f, "trickle_interval_ticks");
        int perSpawn = whole(f, "trickle_per_spawn");
        int fodderCap = whole(f, "max_alive_all_fodder");
        FodderSettings fodder;
        try {
            fodder = new FodderSettings(interval, perSpawn, fodderCap);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("fodder: " + ex.getMessage());
        }
        int recheck = whole(w, "hunt_recheck_ticks");
        if (recheck < 1) {
            throw new IllegalArgumentException("waves.hunt_recheck_ticks must be 1 or more, got " + recheck);
        }
        String stageKey = w.getString("stage_at_spawn");
        io.github.butterflysmp.rpg.core.fight.SpawnStage stage = io.github.butterflysmp.rpg.core.fight.SpawnStage
                .of(stageKey).orElseThrow(() -> new IllegalArgumentException(
                        "waves.stage_at_spawn must be 'first' or 'last'"
                                + (stageKey == null ? ", and it is missing" : ", got '" + stageKey + "'")));
        double followRange = io.github.butterflysmp.rpg.core.fight.WaveHunt.followRangeBlocks(
                settings.spawnRadiusBlocks(), borderRadiusBlocks);
        return new FightContent.Waves(start, gearScore, settings, fodder, recheck, stage, followRange);
    }

    /**
     * F10 part 3, part C: THE SEAM'S OWN PRE-SPAWN CHECKS ({@code MobSpawner.refusal}), asked with no server of
     * {@code mobId} at the waves' {@code gearScore} and no stage, as the fight will spawn it. A refusal refuses the
     * file, naming the key and the seam's reason.
     */
    private static void seamRefusal(String what, String mobId,
                                    java.util.function.Function<String, java.util.Optional<io.github.butterflysmp.rpg.core.mob.MobDefinition>> defs,
                                    int gearScore) {
        java.util.Optional<io.github.butterflysmp.rpg.paper.health.MobSpawner.Refused> r =
                io.github.butterflysmp.rpg.paper.health.MobSpawner.refusal(mobId, defs,
                        io.github.butterflysmp.rpg.paper.health.MobSpawner.ENUM_TYPES, gearScore, null);
        if (r.isPresent()) {
            throw new IllegalArgumentException(what + " would be refused by the spawn seam on every spawn at gear score "
                    + gearScore + ": " + r.get().why() + (r.get().why()
                    == io.github.butterflysmp.rpg.paper.health.MobSpawner.Refusal.PASSIVE_GEAR_SCORE
                    ? " (not an Enemy type; waves always carry a gear score)" : ""));
        }
    }

    private static WaveGroup.Member member(String groupId, String mobId, int count) {
        try {
            return new WaveGroup.Member(mobId, count);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("waves.groups." + groupId + ": " + ex.getMessage());
        }
    }

    private static WaveGroup group(String groupId, List<WaveGroup.Member> members) {
        try {
            return new WaveGroup(groupId, members);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("waves.groups: " + ex.getMessage());
        }
    }

    /**
     * {@code revive:} (step F9e). The radius above 0; the seconds a whole number of at least 1; the fraction above 0
     * and at most 1; {@code max_revives} optional (absent is unlimited), a whole number of 0 or more when present; the
     * label a non-blank string.
     */
    private FightContent.Revive revive(ConfigurationSection r) {
        double radius = positive(r, "revive_radius_blocks");
        int seconds = whole(r, "revive_seconds");
        if (seconds < 1) throw new IllegalArgumentException("revive.revive_seconds must be 1 or more, got " + seconds);
        double fraction = number(r, "revive_health_fraction");
        if (!(fraction > 0.0) || fraction > 1.0) {
            throw new IllegalArgumentException("revive.revive_health_fraction must be above 0 and at most 1, got "
                    + fraction);
        }
        java.util.OptionalInt max = java.util.OptionalInt.empty();
        if (r.contains("max_revives")) {
            int m = whole(r, "max_revives");
            if (m < 0) throw new IllegalArgumentException("revive.max_revives must be 0 or more, got " + m);
            max = java.util.OptionalInt.of(m);
        }
        String label = r.getString("label");
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("revive needs a 'label:'" + (r.contains("label") ? ", got a blank one"
                    : ", and it is missing"));
        }
        return new FightContent.Revive(radius, seconds, fraction, max, label);
    }

    /**
     * {@code dragon:}, the arena fight's dragon (step F9). Its mob must be a loaded mob file; its thresholds are checked
     * by the queue that will run them ({@code DragonCrossings}), so the file and the fight cannot disagree about what is
     * legal; the win's delay is a whole number of ticks, 0 or more; the boss bar's colour an Adventure colour name.
     */
    private FightContent.Dragon dragon(ConfigurationSection d) {
        String mob = d.getString("mob");
        if (mob == null) throw new IllegalArgumentException("dragon has no 'mob:'");
        if (!mobKnown.test(mob)) {
            throw new IllegalArgumentException("dragon.mob '" + mob + "' names no loaded mob file (content/mobs/)");
        }
        List<?> raw = d.getList("mage_thresholds");
        if (raw == null || !raw.stream().allMatch(t -> t instanceof Number)) {
            throw new IllegalArgumentException("dragon needs 'mage_thresholds:' as a list of numbers"
                    + (d.contains("mage_thresholds") ? ", got '" + d.get("mage_thresholds") + "'" : ", and it is missing"));
        }
        List<Double> thresholds = raw.stream().map(t -> ((Number) t).doubleValue()).toList();
        try {
            new io.github.butterflysmp.rpg.core.fight.DragonCrossings(thresholds);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("dragon.mage_thresholds " + thresholds + ": " + ex.getMessage());
        }
        int win = whole(d, "win_return_ticks");
        if (win < 0) throw new IllegalArgumentException("dragon.win_return_ticks must be 0 or more: " + win);
        String colour = d.getString("boss_bar_color");
        if (colour == null || net.kyori.adventure.bossbar.BossBar.Color.NAMES.value(colour) == null) {
            throw new IllegalArgumentException("dragon.boss_bar_color must be one of "
                    + net.kyori.adventure.bossbar.BossBar.Color.NAMES.keys() + ", got '" + colour + "'");
        }
        io.github.butterflysmp.rpg.core.fight.DragonAttacks attacks;
        try {
            attacks = new io.github.butterflysmp.rpg.core.fight.DragonAttacks(
                    number(d, "bite"), number(d, "wing"), number(d, "breath_per_second"), whole(d, "contact_hit_interval_ticks"));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("dragon attacks: " + ex.getMessage());
        }
        return new FightContent.Dragon(mob, thresholds, win, colour, attacks);
    }

    /**
     * {@code arena:}, the fight's own world and its generated stand-in arena (step F8b). The shape's own checks are the
     * range checks (a pillar off the disc is refused with its reason). Crystal spot n stands on pillar n, so the
     * crystal count must be the pillar count.
     */
    private static FightContent.Arena arena(ConfigurationSection a, FightSettings settings) {
        io.github.butterflysmp.rpg.core.fight.ArenaShape shape = new io.github.butterflysmp.rpg.core.fight.ArenaShape(
                whole(a, "centre_x"), whole(a, "centre_z"), whole(a, "floor_y"),
                whole(a, "disc_radius_blocks"), whole(a, "disc_thickness_blocks"), whole(a, "pillar_count"),
                positive(a, "pillar_ring_radius_blocks"), whole(a, "pillar_width_blocks"),
                whole(a, "pillar_top_above_floor_blocks"));
        if (shape.pillarCount() != settings.crystalCount()) {
            throw new IllegalArgumentException("arena: crystal spot n stands on pillar n, but crystal_count "
                    + settings.crystalCount() + " is not pillar_count " + shape.pillarCount());
        }
        int time = whole(a, "time_of_day_ticks");
        if (time < 0 || time >= 24000) {
            throw new IllegalArgumentException("arena.time_of_day_ticks must be 0 to 23999: " + time);
        }
        List<?> entry = a.getList("entry_offset_blocks");
        if (entry == null || entry.size() != 2 || !entry.stream().allMatch(e -> e instanceof Number)) {
            throw new IllegalArgumentException("arena needs 'entry_offset_blocks:' as [dx, dz]"
                    + (a.contains("entry_offset_blocks") ? ", got '" + a.get("entry_offset_blocks") + "'"
                    : ", and it is missing"));
        }
        double dx = ((Number) entry.get(0)).doubleValue();
        double dz = ((Number) entry.get(1)).doubleValue();
        if (!shape.isFloorColumn(shape.centreX() + (int) Math.floor(dx), shape.centreZ() + (int) Math.floor(dz))) {
            throw new IllegalArgumentException("arena.entry_offset_blocks [" + dx + ", " + dz + "] is off the disc");
        }
        String env = a.getString("environment");
        FightContent.Environment environment;
        if ("end".equals(env)) environment = FightContent.Environment.END;
        else if ("normal".equals(env)) environment = FightContent.Environment.NORMAL;
        else throw new IllegalArgumentException("arena.environment must be 'end' or 'normal'"
                + (env == null ? ", and it is missing" : ", got '" + env + "'"));
        int allDown = whole(a, "all_down_seconds");
        if (allDown < 0) throw new IllegalArgumentException("arena.all_down_seconds must be 0 or more, got " + allDown);
        String src = a.getString("source");
        FightContent.Source source;
        if ("generated".equals(src)) source = FightContent.Source.GENERATED;
        else if ("template".equals(src)) source = FightContent.Source.TEMPLATE;
        else throw new IllegalArgumentException("arena.source must be 'generated' or 'template'"
                + (src == null ? ", and it is missing" : ", got '" + src + "'"));
        String template = null;
        if (source == FightContent.Source.TEMPLATE) {
            template = a.getString("template_file");
            if (template == null || !template.matches("[a-z0-9_]{1,64}")) {
                throw new IllegalArgumentException("arena.source template needs 'template_file:' a name of a-z, 0-9 and _"
                        + (template == null ? ", and it is missing" : ", got '" + template + "'"));
            }
        }
        return new FightContent.Arena(shape, time, dx, dz, environment, allDown, source, template);
    }

    /** {@code <prefix>_sound}, {@code <prefix>_volume}, {@code <prefix>_pitch}; the sound must be known. */
    private FightContent.Cue cue(ConfigurationSection s, String prefix) {
        String sound = s.getString(prefix + "_sound");
        if (sound == null) throw new IllegalArgumentException(s.getName() + " has no '" + prefix + "_sound:'");
        if (!soundKnown.test(sound)) {
            throw new IllegalArgumentException(s.getName() + "." + prefix + "_sound '" + sound + "' is not a known sound");
        }
        double volume = positive(s, prefix + "_volume");
        double pitch = positive(s, prefix + "_pitch");
        return new FightContent.Cue(sound, (float) volume, (float) pitch);
    }

    private static ConfigurationSection section(ConfigurationSection s, String key) {
        ConfigurationSection out = s.getConfigurationSection(key);
        if (out == null) {
            throw new IllegalArgumentException("no '" + key + ":' section"
                    + (s.contains(key) ? " (it is a scalar; it needs indented keys)" : ""));
        }
        return out;
    }

    private static double positive(ConfigurationSection s, String key) {
        double v = number(s, key);
        if (!(v > 0.0) || Double.isInfinite(v)) {
            throw new IllegalArgumentException(s.getName() + "." + key + " must be finite and > 0: " + v);
        }
        return v;
    }

    /** A required number, whole or not; refused by name when missing or not a number. */
    private static double number(ConfigurationSection s, String key) {
        Object v = s.get(key);
        if (!(v instanceof Number n)) {
            throw new IllegalArgumentException(s.getName() + " needs a number '" + key + ":'"
                    + (s.contains(key) ? ", got '" + v + "'" : ", and it is missing"));
        }
        return n.doubleValue();
    }

    /** A required {@code true} or {@code false}; refused by name when missing or anything else. */
    private static boolean flag(ConfigurationSection s, String key) {
        if (!s.isBoolean(key)) {
            throw new IllegalArgumentException(s.getName() + " needs 'true' or 'false' for '" + key + ":'"
                    + (s.contains(key) ? ", got '" + s.get(key) + "'" : ", and it is missing"));
        }
        return s.getBoolean(key);
    }

    /** A required whole number; refused by name when missing or not an integer. */
    private static int whole(ConfigurationSection s, String key) {
        if (!s.isInt(key)) {
            throw new IllegalArgumentException(s.getName() + " needs a whole number '" + key + ":'"
                    + (s.contains(key) ? ", got '" + s.get(key) + "'" : ", and it is missing"));
        }
        return s.getInt(key);
    }
}
