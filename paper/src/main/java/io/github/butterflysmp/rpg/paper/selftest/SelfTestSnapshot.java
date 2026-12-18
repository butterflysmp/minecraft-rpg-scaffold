package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.paper.health.MobNameplateManager;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import java.util.List;
import java.util.UUID;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Everything a run changes, captured before its first step and put back after its last (the seat's safety list:
 * XP, gamemode, inventory, position, level, gamerules, time -- plus the cell, mana, the trace and any blocks a
 * scenario saved).
 *
 * <p><b>The level is the XP</b>: a level is derived from lifetime XP, so restoring the XP restores it. That write
 * goes through {@code ProfileService.setLifetimeXp}, the one sanctioned lowering, and it WRITES TO DISK, as
 * {@code /rpg playerxp} does.
 *
 * <p><b>Every mob a scenario makes carries the scoreboard tag {@value #MOB_TAG}</b> (the YAML's summon and
 * {@code data merge} lines add it), and the restore removes every such mob near the player.
 *
 * <p><b>And every experience orb near the player</b> (the seat, 2026-11-06). A staged kill drops orbs, and an orb
 * picked up AFTER the restore is a Lifetime XP gain the restore never sees: GATE-selftest.md ST2's 38cc9903 reading
 * found the next run's snapshot at {@code xp=4}. An orb carries no tag to say who dropped it, so the restore takes
 * every orb in range; on the dev world that is the instrument's own.
 */
final class SelfTestSnapshot {

    static final String MOB_TAG = "selftest";

    /** What the restore removes: a tagged mob, or an experience orb. Never a player. Pure, so it is a unit row. */
    static boolean removedOnRestore(boolean isPlayer, boolean tagged, boolean experienceOrb, boolean orbOnPad) {
        // P3 (the seat, 2026-11-27): an XP orb only when a pad step has placed him AND it lies in the pad's region; a run
        // that ends before its pad step removes no orb of his ground. A tagged mob is tag-bound, as before.
        return !isPlayer && (tagged || (experienceOrb && orbOnPad));
    }

    /**
     * The tags a SPLIT CHILD takes from its parent (PLAN-dragon-mobs.md step R2): ALL of the parent's, when the
     * parent is one the instrument tagged; NONE otherwise. Pure, so it is a unit row.
     *
     * <p>Why: a row that kills a stage-5 Phage leaves two children, and the row-start clean and the restore remove
     * only what carries {@link #MOB_TAG}. Without this, the children would be untagged and leak into the next row and
     * out of the run. With it, they carry the row's own tags too, so the row can PROBE them by its tag. A mob the
     * instrument never tagged (any mob outside a run) passes nothing on, so production is untouched.
     */
    static java.util.Set<String> tagsForSplitChild(java.util.Set<String> parentTags) {
        return parentTags.contains(MOB_TAG) ? java.util.Set.copyOf(parentTags) : java.util.Set.of();
    }

    /**
     * The tags a PHALANX'S SHOT takes from its Phalanx (dragon-mobs step R7a), only when the instrument tagged the
     * Phalanx: {@code selftest} itself, so the row-start clean removes the shot, and every OTHER tag with
     * {@code _shot} added, so a row names the shot ({@code attack: sh2_shot}) and never confuses it with the Phalanx
     * ({@code sh2}). A Phalanx the instrument never tagged gives none: production, untouched. Pure, so it is a unit row.
     */
    static java.util.Set<String> tagsForShot(java.util.Set<String> ownerTags) {
        if (!ownerTags.contains(MOB_TAG)) return java.util.Set.of();
        java.util.Set<String> out = new java.util.TreeSet<>();
        out.add(MOB_TAG);
        for (String t : ownerTags) if (!t.equals(MOB_TAG)) out.add(t + "_shot");
        return java.util.Set.copyOf(out);
    }

    /**
     * Whether a SPLIT CHILD is born FROZEN (step R3; the seat's brief of 2026-11-16): only when its parent is one the
     * instrument tagged AND froze. Pure, so it is a unit row.
     *
     * <p>Why: from step R3 a live Phage within 3 blocks of the player swells and blows, and the rows that kill a frozen
     * stage 5 never asked for its children to be live. Why AT BIRTH, inside the child's pre-spawn consumer, and not by
     * a later step: a creeper's swell rises by its swell direction EVERY tick whatever its AI ({@code Creeper.tick},
     * read in the jar), and only its swell goal turns that direction up. NoAI stops the goals
     * ({@code Mob.isEffectiveAi}), so a child frozen before its first tick keeps the fresh direction, −1
     * ({@code Creeper.defineSynchedData}), and never swells; a child frozen after it began to swell keeps swelling and
     * still blows. A row that wants live children thaws them itself, in the blast gate (DS1R3). A mob the instrument
     * never tagged is untouched, so production is too.
     */
    static boolean freezeSplitChild(java.util.Set<String> parentTags, boolean parentHasAi) {
        return parentTags.contains(MOB_TAG) && !parentHasAi;
    }

    private final UUID id;
    private final long lifetimeXp;
    private final GameMode gameMode;
    private final ItemStack[] contents;
    /** W1 (the seat, 2026-11-25): his four armour slots and his off-hand, captured BY NAME and restored explicitly. */
    private final SelfTestWornSlots<ItemStack> worn;
    private final int heldSlot;
    private final Location location;
    private final Boolean spawnMobs;
    /**
     * In the restore set since 2026-11-23 (the pad's P7): READ from the server jar (build 74), {@code PhantomSpawner}
     * reads {@code GameRules.SPAWN_PHANTOMS} and {@code canSeeSky}, and NOT {@code spawn_mobs}, so a row at night under
     * open sky could meet a phantom; a setup that turns it off must not leave it off.
     */
    private final Boolean spawnPhantoms;
    /** In the restore set since SU8's death_rules (2026-11-10): a row sets both, and an aborted row must not leave them set. */
    private final Boolean keepInventory;
    private final Boolean immediateRespawn;
    /** In the restore set since GATE-solar-divergence (Amendment 2, 2026-12-17): its LF1 and AT1 set it, and an aborted row must not leave it set. */
    private final Boolean fallDamage;
    /** The world's difficulty at RUN START, put back by the one restore (GATE-dragon-fix.md, C5). */
    private final org.bukkit.Difficulty difficulty;
    private final long time;
    /** The seat's brief (2026-11-30): his world's WEATHER at capture, put back on the run's one restore with the time. */
    private final boolean storm;
    private final boolean thundering;
    private final int weatherDuration;
    private final int thunderDuration;
    private final int clearWeatherDuration;
    private final boolean trace;
    private final double mana;
    /**
     * His CUSTOM health at run start, or NaN when the store did not track him (2026-11-22, the seat's brief, PR 1).
     * Before this, a run that staged his level at 1 left him at his level-1 health out of his own maximum
     * ({@code GATE-knell-beam.md}, THE SEAT'S FOLLOW-UP a): the snapshot held no health at all.
     */
    private final double health;
    /**
     * His VANILLA experience at run start: level and progress (2026-11-23, GATE-unique-enchant-slot). The enchanting
     * table and the anvil charge THIS wallet ({@code XpCurve} over {@code getLevel}/{@code getExp}), and it is not the
     * Lifetime XP above. Before this, a row that staged vanilla XP to buy a candidate left his bar changed after the run.
     */
    private final int vanillaLevel;
    private final float vanillaProgress;
    /** His vanilla XpTotal (OWED by GATE-parties' notes: the restore put back level and bar only, and left it +36). */
    private final int vanillaTotal;
    /** K5 (the Catalogue, 2026-12-03): his discovered ids at capture; empty when his file was not loaded then. */
    private final java.util.Optional<java.util.List<String>> discoveries;
    private final java.util.Optional<io.github.butterflysmp.rpg.paper.catalogue.Catalogue> catalogue;
    private final String classId;
    private final String elementId;
    /** H15 (the seat, 2026-11-26): his four accessory slots, exactly; and the store they are read from and written to. */
    private final SelfTestAccessorySlots<io.github.butterflysmp.rpg.storage.PlayerAccessories> accessorySlots;
    private final SelfTestAccessorySlots.Port<io.github.butterflysmp.rpg.storage.PlayerAccessories> accessoryPort;
    private final java.util.function.Function<String, String> accessoryName;
    /** D2 (the seat, 2026-11-27): his stored builds, exactly; and the service they are read from and written through. */
    private final SelfTestBuilds builds;
    private final SelfTestBuilds.Port buildPort;
    /** His saturation at run start: the {@code saturation} verb stages it (his regeneration's tier), so it is put back. */
    private final float saturation;
    /** C1: the STORED max_summons base with its own captured flag (SelfTestSummonsBase): not captured is never written. */
    private final SelfTestSummonsBase maxSummonsBase;
    /** S5 (the seat, 2026-11-28): his STORED souls at run start, put back at its end; -1 when no souls service is bound. */
    private final int souls;
    private final java.util.Optional<io.github.butterflysmp.rpg.paper.souls.SoulsService> soulsService;
    /**
     * First-saved state per block, in save order; restored in reverse so an overlap ends at the oldest. Drained at
     * every unchained row start ({@link #restoreRowBlocks}), not only at the end of the run: run 2 of the
     * {@code 61e722f2} boot drowned its player because each Sunder row staged from the floor the last one left.
     */
    private final SelfTestStaging.RowBlocks<Location, BlockState> blocks = new SelfTestStaging.RowBlocks<>();

    private SelfTestSnapshot(Player p, ProfileService profiles, ResourcePool resources, MobNameplateManager nameplates,
                             CombatantStats stats, io.github.butterflysmp.rpg.paper.adapter.AdapterContext adapters,
                             java.util.Optional<io.github.butterflysmp.rpg.paper.souls.SoulsService> soulsService) {
        this.soulsService = soulsService;
        this.souls = soulsService.map(s -> s.capture(p.getUniqueId())).orElse(-1);
        this.accessoryPort = accessoryPort(p.getUniqueId(), adapters);
        this.accessoryName = stored -> accessoryName(stored, adapters);
        this.accessorySlots = SelfTestAccessorySlots.capture(accessoryPort);
        // D2 (the seat, 2026-11-27): his stored builds, whole, before any row can pick into one.
        this.buildPort = buildPort(p.getUniqueId(), adapters);
        this.builds = SelfTestBuilds.capture(buildPort);
        this.saturation = p.getSaturation();
        this.id = p.getUniqueId();
        this.health = stats.tracks(id) ? stats.current(id) : Double.NaN;
        this.vanillaLevel = p.getLevel();
        this.vanillaProgress = p.getExp();
        this.vanillaTotal = p.getTotalExperience();
        this.catalogue = adapters.catalogue().get();
        this.discoveries = catalogue.flatMap(c -> c.discoveries().discoveries(p.getUniqueId()))
                .map(io.github.butterflysmp.rpg.storage.PlayerDiscoveries::ids);
        PlayerProfile profile = profiles.profile(id).orElse(null);
        this.lifetimeXp = profile == null ? -1 : profile.lifetimeXp();
        this.classId = profile == null ? null : profile.archetypeId();
        this.elementId = profile == null ? null : profile.elementId();
        this.maxSummonsBase = SelfTestSummonsBase.capture(profile);
        this.gameMode = p.getGameMode();
        ItemStack[] raw = p.getInventory().getContents();
        this.contents = new ItemStack[raw.length];
        for (int i = 0; i < raw.length; i++) contents[i] = raw[i] == null ? null : raw[i].clone();
        this.worn = SelfTestWornSlots.capture(wornPort(p), ItemStack::clone, SelfTestSnapshot::emptyItem);
        this.heldSlot = p.getInventory().getHeldItemSlot();
        this.location = p.getLocation().clone();
        World world = p.getWorld();
        this.spawnMobs = world.getGameRuleValue(GameRules.SPAWN_MOBS);
        this.spawnPhantoms = world.getGameRuleValue(GameRules.SPAWN_PHANTOMS);
        this.keepInventory = world.getGameRuleValue(GameRules.KEEP_INVENTORY);
        this.immediateRespawn = world.getGameRuleValue(GameRules.IMMEDIATE_RESPAWN);
        this.fallDamage = world.getGameRuleValue(GameRules.FALL_DAMAGE);
        this.difficulty = world.getDifficulty();
        this.time = world.getTime();
        this.storm = world.hasStorm();
        this.thundering = world.isThundering();
        this.weatherDuration = world.getWeatherDuration();
        this.thunderDuration = world.getThunderDuration();
        this.clearWeatherDuration = world.getClearWeatherDuration();
        this.trace = nameplates.tracing();
        this.mana = resources.current(id, ResourceCost.DEFAULT_RESOURCE);
    }

    static SelfTestSnapshot take(Player p, ProfileService profiles, ResourcePool resources, MobNameplateManager nameplates,
                                 CombatantStats stats, io.github.butterflysmp.rpg.paper.adapter.AdapterContext adapters,
                                 java.util.Optional<io.github.butterflysmp.rpg.paper.souls.SoulsService> souls) {
        return new SelfTestSnapshot(p, profiles, resources, nameplates, stats, adapters, souls);
    }

    /**
     * How long after the restore his health is put back. <b>Two passes of {@code PlayerHealthSystem}'s reconcile loop
     * (5 ticks each)</b>: the XP restore raises his max only on the loop's next pass, and a rise is HEADROOM (current
     * unchanged), so a write before that pass would be clamped to his level-1 max. One pass lands within 5 ticks;
     * the second is the margin. The HEALTH line the write logs carries the max it saw, so a write that came too soon
     * reads as {@code customHP=<m1>/<m1>} rather than passing as a restore.
     */
    static final int HEALTH_RESTORE_DELAY_TICKS = 10;

    /**
     * The health to write back, or NaN for no write. Pure, so it is a unit row. It puts back {@code min(saved, max)}
     * and only ever RAISES him: if regeneration (or anything else) has already put him at or above that, it writes
     * nothing, so the restore never deals him damage. NaN when nothing was saved (he was untracked at run start).
     */
    static double healthToRestore(double saved, double current, double max) {
        if (Double.isNaN(saved)) return Double.NaN;
        double target = Math.min(saved, max);
        return target > current ? target : Double.NaN;
    }

    /** His custom health at run start, or NaN when the store did not track him: the value the run HOLDS as saved (H6). */
    double health() {
        return health;
    }

    /** His mana at run start: the value the run HOLDS as saved (M6), and the value its restore writes back. */
    double mana() {
        return mana;
    }

    /**
     * Put his custom health back, {@link #HEALTH_RESTORE_DELAY_TICKS} after the restore, on his own thread, and log
     * {@code HEALTH saved=<s> customHP=<c>/<m> wrote=<w|none>} through {@code log}; then run {@code afterWrite} (H6: the
     * arrivals' release, so his saves carry his live health again).
     *
     * <p><b>AT A SERVER STOP OR A QUIT</b> the delayed task is REFUSED (the caller's NOT-RESTORED line names a stop). His
     * health IS saved with him since 2026-12-03 (H1), and what is saved is the value the run HELD from its start
     * ({@code HealthArrivals.hold}), never a mid-run wound: the release never ran, so the hold stands through the save.
     */
    void restoreHealthLater(Player p, CombatantStats stats, Scheduler scheduler, java.util.function.Consumer<String> log,
                            Runnable afterWrite) {
        scheduler.onEntityLater(p, () -> {
            if (!stats.tracks(id)) {
                log.accept("HEALTH saved=" + fmtHealth(health) + " untracked: nothing written");
                return;
            }
            double target = healthToRestore(health, stats.current(id), stats.max(id));
            if (!Double.isNaN(target)) stats.setCurrent(id, target, id, true);
            afterWrite.run();
            log.accept("HEALTH saved=" + fmtHealth(health) + " customHP=" + fmtHealth(stats.current(id)) + "/"
                    + fmtHealth(stats.max(id)) + " wrote=" + (Double.isNaN(target) ? "none" : fmtHealth(target)));
        }, HEALTH_RESTORE_DELAY_TICKS);
    }

    private static String fmtHealth(double v) {
        return Double.isNaN(v) ? "none" : String.format(java.util.Locale.ROOT, "%.3f", v);
    }

    boolean profileLoaded() {
        return lifetimeXp >= 0;
    }

    void saveBlock(BlockState state) {
        blocks.save(state.getLocation(), state);
    }

    /** Puts back the blocks the last chain of rows saved, newest first, and READS THEM BACK (2026-11-26). */
    RowRestore restoreRowBlocks() {
        List<BlockState> newestFirst = blocks.drainNewestFirst();
        for (BlockState state : newestFirst) state.update(true, false);
        return new RowRestore(newestFirst.size(), SelfTestStaging.readBack(newestFirst, SelfTestSnapshot::holdsAgain));
    }

    /** How many blocks a restore put back, and how many of them the world holds again when read straight after. */
    record RowRestore(int restored, int readBack) {}

    /** Does the world hold this saved state again? Its block's data equals the state's. */
    private static boolean holdsAgain(BlockState saved) {
        return saved.getBlock().getBlockData().equals(saved.getBlockData());
    }

    /** Where the player stood when the run began: every unchained row is staged from here again. */
    Location start() {
        return location.clone();
    }

    /** The inventory and held slot the run began with, put back at every gate boundary (DH1's full hotbar). */
    String restoreInventory(Player p) {
        ItemStack[] copy = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) copy[i] = contents[i] == null ? null : contents[i].clone();
        p.getInventory().setContents(copy);
        p.getInventory().setHeldItemSlot(heldSlot);
        return restoreWorn(p);   // W1: the five slots by name, then read back
    }

    /** W1: the CAPTURED line's fields, {@code armour=<n> offhand=<0|1>}. */
    String capturedFields() {
        return worn.fields() + " class=" + classId + " accessories=" + accessorySlots.fields(accessoryPort, accessoryName)
                + " discoveries=" + SelfTestDiscoveries.field(discoveries) + " vanilla_total=" + vanillaTotal
                + " builds=" + builds.fields() + " souls=" + soulsField(souls)
                + " time=" + time + " weather=" + weatherField(storm, thundering);
    }

    /** The weather field both lines print: {@code thunder}, {@code rain} (a storm without thunder) or {@code clear}. */
    static String weatherField(boolean storm, boolean thundering) {
        return storm && thundering ? "thunder" : storm ? "rain" : "clear";
    }

    /** S5: the souls field as both lines print it: the whole number, or {@code none} when no service was bound. */
    static String soulsField(int souls) {
        return souls < 0 ? "none" : Integer.toString(souls);
    }

    /**
     * W1: write his four armour slots and off-hand back BY NAME (a copy, or empty where the capture was empty), read each
     * back, and return {@code armour=<n> offhand=<0|1>}, with {@code NOT-RESTORED=<slots>} when any slot does not read
     * back as captured (ItemStack's own equality, see {@link SelfTestWornSlots}).
     */
    private String restoreWorn(Player p) {
        java.util.List<SelfTestWornSlots.Slot> differ = worn.restore(wornPort(p), ItemStack::clone,
                SelfTestSnapshot::emptyItem, java.util.Objects::equals);
        String not = SelfTestWornSlots.notRestored(differ);
        return worn.fields() + (not.isEmpty() ? "" : " " + not);
    }

    /**
     * H15: his accessory store through the service's own functions ({@code accessories} to read, {@code replace} to put a
     * whole record back), never the file. The write's completion is not awaited: the cache it reads back is set by the
     * call itself, and the save rides the storage queue that the plugin's disable drains last (READ, {@code onDisable}).
     */
    private static SelfTestAccessorySlots.Port<io.github.butterflysmp.rpg.storage.PlayerAccessories> accessoryPort(
            UUID id, io.github.butterflysmp.rpg.paper.adapter.AdapterContext adapters) {
        io.github.butterflysmp.rpg.paper.accessory.AccessoryService service = adapters.accessories().service();
        return new SelfTestAccessorySlots.Port<>() {
            @Override public java.util.Optional<io.github.butterflysmp.rpg.storage.PlayerAccessories> read() {
                return service.accessories(id);
            }
            @Override public boolean write(io.github.butterflysmp.rpg.storage.PlayerAccessories record) {
                return service.replace(id, record, ok -> { });
            }
            @Override public List<String> slots(io.github.butterflysmp.rpg.storage.PlayerAccessories record) {
                List<String> out = SelfTestAccessorySlots.emptySlots(io.github.butterflysmp.rpg.core.accessory.AccessorySlots.COUNT);
                for (int s = 0; s < out.size(); s++) out.set(s, record.item(s).orElse(null));
                return out;
            }
        };
    }

    /**
     * D2: his build store through the service's own functions ({@code build} to read, {@code restore} to write the whole
     * record, the write a save makes). The disk write settles on the storage queue; its result is logged when it does,
     * as the accessory write's is.
     */
    private static SelfTestBuilds.Port buildPort(java.util.UUID id, io.github.butterflysmp.rpg.paper.adapter.AdapterContext adapters) {
        io.github.butterflysmp.rpg.paper.build.BuildService service = adapters.stones().builds();
        return new SelfTestBuilds.Port() {
            @Override public java.util.Optional<io.github.butterflysmp.rpg.storage.PlayerBuild> read() {
                return service.build(id);
            }
            @Override public boolean write(io.github.butterflysmp.rpg.storage.PlayerBuild whole) {
                return service.restore(id, whole, ok -> service.log().info("BUILDS restore write settled ok=" + ok
                        + " player=" + id));
            }
        };
    }

    /**
     * A stored slot's accessory id, or {@code unreadable} when its text does not decode to one of ours. An ENCHANTABLE
     * accessory's id carries its stored level (the seat's E6, 2026-11-30: "the run's CAPTURED and RESTORED lines carry
     * it"): {@code mana_necklace(mana_bank=3)}, the level the worn read honours ({@code AccessoryItems.honoured}). Every
     * other accessory prints its bare id, as before.
     */
    static String accessoryName(String stored, io.github.butterflysmp.rpg.paper.adapter.AdapterContext adapters) {
        java.util.Optional<ItemStack> item = io.github.butterflysmp.rpg.paper.vault.VaultCodec.decode(stored);
        java.util.Optional<String> id = item.flatMap(
                i -> io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.accessoryId(i, adapters.keys()));
        if (id.isEmpty()) return "unreadable";
        java.util.List<io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant> declared = adapters.accessories()
                .registry().find(id.get()).map(io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition::enchants)
                .orElse(java.util.List.of());
        if (declared.isEmpty()) return id.get();
        io.github.butterflysmp.rpg.core.enchant.EnchantState honoured = io.github.butterflysmp.rpg.paper.weapon.AccessoryItems
                .honoured(declared, io.github.butterflysmp.rpg.paper.weapon.EnchantItems.read(item.get(), adapters.keys()),
                        adapters);
        // M7 (2026-11-30): EVERY declared enchant, in column order, a locked one at 0 ("mana_bank=3,mana_battery=0").
        java.util.List<String> ids = new java.util.ArrayList<>();
        java.util.List<Integer> levels = new java.util.ArrayList<>();
        for (io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant e : declared) {
            ids.add(e.enchantId());
            levels.add(honoured.activeLevel(e.enchantId()));
        }
        return enchantedName(id.get(), ids, levels);
    }

    /** {@code mana_necklace(mana_bank=3)}: the pure half of {@link #accessoryName} for one enchant, pinned by a unit row. */
    static String enchantedName(String accessoryId, String enchantId, int level) {
        return enchantedName(accessoryId, java.util.List.of(enchantId), java.util.List.of(level));
    }

    /** {@code mana_necklace(mana_bank=3,mana_battery=0)}: every declared enchant and its level, in column order. */
    static String enchantedName(String accessoryId, java.util.List<String> enchantIds, java.util.List<Integer> levels) {
        java.util.StringJoiner each = new java.util.StringJoiner(",", accessoryId + "(", ")");
        for (int i = 0; i < enchantIds.size(); i++) each.add(enchantIds.get(i) + "=" + levels.get(i));
        return each.toString();
    }

    private static boolean emptyItem(ItemStack item) {
        return item == null || item.isEmpty();
    }

    /** His five slots through the Bukkit inventory's own named accessors (getHelmet ... getItemInOffHand). */
    private static SelfTestWornSlots.Port<ItemStack> wornPort(Player p) {
        org.bukkit.inventory.PlayerInventory inv = p.getInventory();
        return new SelfTestWornSlots.Port<>() {
            @Override public ItemStack get(SelfTestWornSlots.Slot s) {
                return switch (s) {
                    case HEAD -> inv.getHelmet();
                    case CHEST -> inv.getChestplate();
                    case LEGS -> inv.getLeggings();
                    case FEET -> inv.getBoots();
                    case OFF_HAND -> inv.getItemInOffHand();
                };
            }
            @Override public void set(SelfTestWornSlots.Slot s, ItemStack item) {
                switch (s) {
                    case HEAD -> inv.setHelmet(item);
                    case CHEST -> inv.setChestplate(item);
                    case LEGS -> inv.setLeggings(item);
                    case FEET -> inv.setBoots(item);
                    case OFF_HAND -> inv.setItemInOffHand(item);
                }
            }
        };
    }

    /** Removes, without a death animation, every entity the instrument tagged near the player. Returns how many. */
    int removeTagged(Player p, Scheduler scheduler) {
        int n = 0;
        for (Entity e : p.getNearbyEntities(48, 48, 48)) {
            if (!SelfTestStaging.removedAtRowStart(e instanceof Player, e.getScoreboardTags().contains(MOB_TAG))) continue;
            scheduler.onEntity(e, e::remove);
            n++;
        }
        return n;
    }

    /**
     * Put it all back. Runs on the player's own thread (a continuation, the stop command, or the quit event, whose
     * writes persist: the save runs after it). Returns the line that says what was restored.
     *
     * <p>{@code now} is the PLUGIN DISABLE's restore (a server stop mid-run): the scheduler is then an
     * {@code InlineScheduler}, so every task below runs at once, and the teleport is synchronous, because
     * {@code teleportAsync} would complete after the world save it must precede.
     */
    String restore(Player p, ProfileService profiles, ResourcePool resources, MobNameplateManager nameplates,
                   Scheduler scheduler, boolean now, SelfTestPadShape.Stand pad) {
        p.closeInventory();
        int mobs = 0;
        int orbs = 0;
        for (Entity e : p.getNearbyEntities(48, 48, 48)) {
            boolean orb = e instanceof ExperienceOrb;
            boolean orbOnPad = orb && pad != null && SelfTestPadShape.inRegion(pad, e.getLocation().getX(), e.getLocation().getY(), e.getLocation().getZ());
            if (!removedOnRestore(e instanceof Player, e.getScoreboardTags().contains(MOB_TAG), orb, orbOnPad)) continue;
            scheduler.onEntity(e, e::remove);
            if (orb) orbs++; else mobs++;
        }
        List<BlockState> lastChain = blocks.drainNewestFirst();   // the last chain's, read back (2026-11-26)
        for (BlockState state : lastChain) state.update(true, false);
        String blocksBack = SelfTestStaging.readBackField(SelfTestStaging.readBack(lastChain, SelfTestSnapshot::holdsAgain),
                lastChain.size());

        p.getInventory().setContents(contents);
        p.getInventory().setHeldItemSlot(heldSlot);
        String wornLine = restoreWorn(p);   // W1: the five slots by name, then read back
        p.setGameMode(gameMode);
        if (now) p.teleport(location); else p.teleportAsync(location);

        boolean xp = profileLoaded() && profiles.setLifetimeXp(id, lifetimeXp);
        // The vanilla wallet, written back as the table writes it (setLevel then setExp), never through giveExp.
        p.setLevel(vanillaLevel);
        p.setExp(vanillaProgress);
        // And his XpTotal, LAST (READ, the 26.1.2 jar: CraftPlayer.setTotalExperience writes ServerPlayer.totalExperience
        // and nothing else, so it moves neither the level nor the bar written above). Read back onto the line.
        p.setTotalExperience(vanillaTotal);
        String totalLine = SelfTestDiscoveries.totalField(vanillaTotal, p.getTotalExperience());
        // K5: his discoveries, whole, through the service; then READ BACK. After the inventory, so any slot change the
        // restored contents cause is already queued behind this write and discovers only what he held at capture.
        boolean discoveriesWritten = discoveries.isPresent() && catalogue.isPresent()
                && catalogue.get().discoveries().replace(id, discoveries.get(), ok -> { });
        java.util.Optional<String> discoveriesNot = SelfTestDiscoveries.notRestored(discoveries, discoveriesWritten,
                catalogue.flatMap(c -> c.discoveries().discoveries(id))
                        .map(io.github.butterflysmp.rpg.storage.PlayerDiscoveries::ids));
        boolean cell = classId == null || profiles.setCell(id, classId, elementId);
        boolean summons = maxSummonsBase.writes() && profiles.setMaxSummonsBase(id, maxSummonsBase.base());
        // H15: his accessory slots, whole, through the service; then READ BACK. After the cell, so his class is his own again.
        java.util.Optional<String> accessoriesNot = accessorySlots.restore(accessoryPort);
        String accessoriesLine = " accessories=" + accessorySlots.fields(accessoryPort, accessoryName)
                + accessoriesNot.map(why -> " NOT-RESTORED=" + why).orElse("");
        // D2: his stored builds, whole, through the build service's write; then READ BACK. A pick a row saved is undone.
        java.util.Optional<String> buildsNot = builds.restore(buildPort);
        accessoriesLine += " builds=" + builds.fields() + buildsNot.map(why -> " NOT-RESTORED=" + why).orElse("");
        p.setSaturation(saturation);
        resources.setCurrent(id, ResourceCost.DEFAULT_RESOURCE, mana);
        // S5: his souls back, through the souls service: the profile cache now, the pool re-seeded from it on the loop's
        // next pass against the max his restored armour gives (SoulsService.restore). Not captured: never written.
        boolean soulsBack = souls >= 0 && soulsService.map(s -> s.restore(id, souls)).orElse(false);
        // No setter for the trace: toggle until it reads what it read before (at most once).
        if (nameplates.tracing() != trace) nameplates.toggleTrace();

        World world = location.getWorld();
        scheduler.onGlobal(() -> {
            if (spawnMobs != null) world.setGameRule(GameRules.SPAWN_MOBS, spawnMobs);
            if (spawnPhantoms != null) world.setGameRule(GameRules.SPAWN_PHANTOMS, spawnPhantoms);
            if (keepInventory != null) world.setGameRule(GameRules.KEEP_INVENTORY, keepInventory);
            if (immediateRespawn != null) world.setGameRule(GameRules.IMMEDIATE_RESPAWN, immediateRespawn);
            if (fallDamage != null) world.setGameRule(GameRules.FALL_DAMAGE, fallDamage);
            world.setTime(time);
            world.setStorm(storm);
            world.setThundering(thundering);
            world.setWeatherDuration(weatherDuration);
            world.setThunderDuration(thunderDuration);
            world.setClearWeatherDuration(clearWeatherDuration);
            if (difficulty != null) world.setDifficulty(difficulty);
        });
        return "RESTORED xp=" + (xp ? lifetimeXp : "NOT-RESTORED") + " cell=" + (cell ? classId + "/" + elementId : "NOT-RESTORED")
                + " gamemode=" + gameMode + " held=" + heldSlot + " mana=" + String.format("%.1f", mana)
                + " trace=" + nameplates.tracing() + " spawn_mobs=" + spawnMobs + " time=" + time + " weather=" + weatherField(storm, thundering)
                + " blocks=" + blocks.total() + " " + blocksBack + " mobsRemoved=" + mobs + " orbsRemoved=" + orbs
                + " keep_inventory=" + keepInventory + " immediate_respawn=" + immediateRespawn
                + " difficulty=" + difficulty + " health=" + fmtHealth(health)
                + " vanilla_xp=" + vanillaLevel + "+" + String.format(java.util.Locale.ROOT, "%.3f", vanillaProgress)
                + " spawn_phantoms=" + spawnPhantoms
                + " max_summons_base=" + (summons ? String.valueOf(maxSummonsBase.base()) : "NOT-RESTORED")
                + " saturation=" + String.format(java.util.Locale.ROOT, "%.1f", saturation)
                + " souls=" + (soulsBack ? soulsField(souls) : "NOT-RESTORED")
                + " " + totalLine
                + " discoveries=" + SelfTestDiscoveries.field(discoveries)
                + discoveriesNot.map(why -> " NOT-RESTORED=discoveries(" + why + ")").orElse("")
                + accessoriesLine
                + " " + wornLine;
    }
}
