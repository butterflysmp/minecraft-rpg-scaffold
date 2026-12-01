package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions.EnchantedSlot;
import io.github.butterflysmp.rpg.core.accessory.AccessoryRefusals;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RADIANT PULSE'S CLOCK, RUN (the seat's T2, T4 and T5, 2026-12-01), and the book's guards (H12). The REAL
 * {@link TomePulses} on a tick-ordered fake scheduler, the real {@link CombatantStats}, the real {@link SummonStore} and the
 * SHIPPED enchant files; the wearer, his summon, a cow and a zombie are {@link Proxy} stand-ins answering only what the
 * pulse reads. Every expected line is written out whole.
 */
class TomePulsesWiringTest {

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";

    private static String source(String file) throws IOException {
        return Files.readString(Path.of(P + file), StandardCharsets.UTF_8).replace("\r", "");
    }

    private static String body(String file, String signature) throws IOException {
        String src = source(file);
        int at = src.indexOf(signature);
        assertTrue(at > 0, file + ": '" + signature + "' is not found -- the scan is blind");
        int end = src.indexOf("\n    }\n", at);
        assertTrue(end > at, file + ": no closing brace after '" + signature + "'");
        return src.substring(at, end);
    }

    private static String annotationOf(String file, String signature) throws IOException {
        String src = source(file);
        int at = src.indexOf(signature);
        assertTrue(at > 0, signature + " is not found");
        return src.substring(src.lastIndexOf("@EventHandler", at), at);
    }

    // ---- the harness ----

    /** A scheduler that runs a later task at its due tick, in order: the clock the pulse's steps are read on. */
    private static final class Clock implements Scheduler {
        int now = 0;
        private long seq = 0;
        private final PriorityQueue<Object[]> queue = new PriorityQueue<>((a, b) -> {
            int c = Long.compare((long) a[0], (long) b[0]);
            return c != 0 ? c : Long.compare((long) a[1], (long) b[1]);
        });

        void advanceTo(int tick) {
            while (!queue.isEmpty() && (long) queue.peek()[0] <= tick) {
                Object[] next = queue.poll();
                now = (int) (long) next[0];
                ((Runnable) next[2]).run();
            }
            now = tick;
        }

        int pending() {
            return queue.size();
        }

        @Override public void onEntity(Entity e, Runnable t) { t.run(); }
        @Override public void onEntityLater(Entity e, Runnable t, long d) { queue.add(new Object[]{now + d, seq++, t}); }
        @Override public void onRegion(Location l, Runnable t) { t.run(); }
        @Override public void onRegionLater(Location l, Runnable t, long d) { queue.add(new Object[]{now + d, seq++, t}); }
        @Override public void onGlobal(Runnable t) { t.run(); }
        @Override public void onGlobalLater(Runnable t, long d) { queue.add(new Object[]{now + d, seq++, t}); }
        @Override public void async(Runnable t) { t.run(); }
    }

    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID WOLF = UUID.fromString("00000000-0000-0000-0000-00000000000f");
    private static final UUID COW = UUID.fromString("00000000-0000-0000-0000-00000000000c");
    private static final UUID ZOMBIE = UUID.fromString("00000000-0000-0000-0000-00000000000d");

    private final Clock clock = new Clock();
    private final CombatantStats stats = new CombatantStats();
    private final SummonStore summons = new SummonStore();
    private final EnchantRegistry enchants = ManaNecklaceContentTestAccess.shippedEnchants();
    private final List<String> lines = new ArrayList<>();
    private final List<Entity> nearby = new ArrayList<>();
    /** What the worn tome holds now, by id; empty = not worn. */
    private final Map<String, Integer> worn = new LinkedHashMap<>();
    private World world;

    @SuppressWarnings("unchecked")
    private <T> T fake(Class<T> type, Map<String, Object> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> {
            if (answers.containsKey(m.getName())) {
                Object v = answers.get(m.getName());
                return v instanceof java.util.function.Supplier<?> s ? s.get() : v;
            }
            if (m.getName().equals("equals")) return p == a[0];
            if (m.getName().equals("hashCode")) return System.identityHashCode(p);
            Class<?> r = m.getReturnType();
            if (r == boolean.class) return false;
            if (r == int.class || r == long.class || r == double.class || r == float.class) return 0;
            return null;
        });
    }

    private <T extends LivingEntity> T body(Class<T> type, UUID id, String name, double x) {
        return fake(type, Map.of("getUniqueId", id, "getName", name, "isValid", true, "isDead", false,
                "getWorld", (java.util.function.Supplier<World>) () -> world,
                "getLocation", (java.util.function.Supplier<Location>) () -> new Location(world, x, 64, 0),
                "getGameMode", GameMode.SURVIVAL));
    }

    private Player ben;

    private TomePulses pulses() {
        world = fake(World.class, Map.of("getName", "world",
                "getNearbyEntities", (java.util.function.Supplier<List<Entity>>) () -> List.copyOf(nearby)));
        ben = body(Player.class, BEN, "Ben", 0);
        stats.register(BEN, 100, true);
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return new TomePulses(clock, stats, summons, enchants::find, log, () -> true, () -> clock.now, id -> contributions());
    }

    private AccessoryContributions contributions() {
        List<EnchantedSlot> slots = worn.isEmpty() ? List.of() : List.of(new EnchantedSlot(0, "healing_tome", worn));
        return new AccessoryContributions(Map.of(), Map.of(), List.of(), Map.of(), slots);
    }

    private void wear(int radiant, int pulsar, int overflow, int refund) {
        worn.clear();
        worn.put("radiant_pulse", radiant);
        if (pulsar > 0) worn.put("pulsar", pulsar);
        if (overflow > 0) worn.put("overflow", overflow);
        if (refund > 0) worn.put("refund", refund);
    }

    /** His summon, owned in the store, its health in the same store as his, at {@code health} of 40. */
    private Wolf wolf(double health) {
        Wolf w = body(Wolf.class, WOLF, "Ben's Wolf", 3);
        summons.place(new SummonStore.Summon(BEN, "bone_whistle", WOLF, "wolf", 100, 40, 5, 5, "kinetic"));
        stats.register(WOLF, 40, false);
        stats.damage(WOLF, 40 - health, BEN, true);
        return w;
    }

    private List<String> pulseLines() {
        return lines.stream().filter(l -> l.startsWith("PULSE fire") || l.startsWith("PULSE heal")).toList();
    }

    private List<Integer> fireTicks() {
        return lines.stream().filter(l -> l.startsWith("PULSE fire"))
                .map(l -> Integer.parseInt(l.substring(l.lastIndexOf("tick=") + 5))).toList();
    }

    // ---- T4 and T5, run ----

    @Test
    void t4_levelI_hisSummonHurt_healedTen_heUnhurtGainsNothing_aCowAndAZombieNever() {
        TomePulses p = pulses();
        nearby.add(wolf(25));
        Cow cow = body(Cow.class, COW, "Cow", 2);
        stats.register(COW, 10, false);
        stats.damage(COW, 7, BEN, true);
        Zombie zombie = body(Zombie.class, ZOMBIE, "Zombie", 2);
        stats.register(ZOMBIE, 100, false);
        stats.damage(ZOMBIE, 50, BEN, true);
        nearby.add(cow);
        nearby.add(zombie);
        wear(1, 0, 0, 0);
        p.reconcile(ben, contributions().enchantedSlots());
        clock.advanceTo(239);
        assertEquals(List.of(), pulseLines(), "nothing before one interval");
        clock.advanceTo(240);
        assertEquals(List.of("PULSE fire player=Ben interval=240 ally=10 self=10 healed=1 tick=240",
                "PULSE heal target=Ben's Wolf kind=summon amount=10.000 before=25.000 after=35.000 tick=240"), pulseLines());
        assertEquals(35.0, stats.current(WOLF));
        assertEquals(100.0, stats.current(BEN), "he, unhurt, gains nothing");
        assertEquals(3.0, stats.current(COW), "a cow is never healed");
        assertEquals(50.0, stats.current(ZOMBIE), "a zombie is never healed");
        clock.advanceTo(480);
        assertEquals("PULSE heal target=Ben's Wolf kind=summon amount=5.000 before=35.000 after=40.000 tick=480",
                pulseLines().getLast(), "to its max, never past it");
        clock.advanceTo(240 * 5);
        assertEquals(List.of(240, 480), fireTicks(), "full again: no further fire");
    }

    @Test
    void t5_nobodyHurt_noLine_overSeveralIntervals_andTheFirstHealComesAtTheNextStep() {
        TomePulses p = pulses();
        nearby.add(wolf(40));
        wear(1, 0, 0, 0);
        p.reconcile(ben, contributions().enchantedSlots());
        clock.advanceTo(240 * 3);
        assertEquals(List.of(), pulseLines(), "three steps, nobody hurt");
        assertTrue(p.runs(BEN) && clock.pending() == 1, "the clock still runs: one step pending");
        stats.damage(BEN, 30, BEN, true);   // hurt at tick 720 + 30
        clock.advanceTo(750);
        assertEquals(List.of(), pulseLines(), "hurt between steps: nothing yet");
        clock.advanceTo(960);
        assertEquals(List.of("PULSE fire player=Ben interval=240 ally=10 self=10 healed=1 tick=960",
                "PULSE heal target=Ben kind=self amount=10.000 before=70.000 after=80.000 tick=960"), pulseLines(),
                "the next step of the SAME clock: never re-anchored by the wound");
    }

    @Test
    void t3t4_allAtIII_heHealsSixty_theSummonFortyFive_and180Apart() {
        TomePulses p = pulses();
        nearby.add(wolf(1));                        // 1 of 40
        stats.damage(BEN, 90, BEN, true);           // 10 of 100
        wear(3, 3, 3, 3);
        p.reconcile(ben, contributions().enchantedSlots());
        clock.advanceTo(360);
        assertEquals(List.of("PULSE fire player=Ben interval=180 ally=45 self=60 healed=2 tick=180",
                        "PULSE heal target=Ben kind=self amount=60.000 before=10.000 after=70.000 tick=180",
                        "PULSE heal target=Ben's Wolf kind=summon amount=39.000 before=1.000 after=40.000 tick=180",
                        "PULSE fire player=Ben interval=180 ally=45 self=60 healed=1 tick=360",
                        "PULSE heal target=Ben kind=self amount=30.000 before=70.000 after=100.000 tick=360"),
                pulseLines());
    }

    @Test
    void t3_eachModifierAloneMovesOnlyItsOwnTerm() {
        record Row(int p, int o, int r, String fire) {}
        for (Row row : List.of(new Row(1, 0, 0, "interval=220 ally=10 self=10"), new Row(0, 1, 0, "interval=240 ally=15 self=15"),
                new Row(0, 0, 1, "interval=240 ally=10 self=15"))) {
            lines.clear();
            Clock fresh = new Clock();
            TomePulses p = new TomePulses(fresh, stats, summons, enchants::find, quietLog(), () -> true, () -> fresh.now,
                    id -> contributions());
            world = fake(World.class, Map.of("getName", "world", "getNearbyEntities",
                    (java.util.function.Supplier<List<Entity>>) () -> List.copyOf(nearby)));
            ben = body(Player.class, BEN, "Ben", 0);
            stats.register(BEN, 100, true);
            stats.damage(BEN, 50, BEN, true);
            wear(1, row.p(), row.o(), row.r());
            p.reconcile(ben, contributions().enchantedSlots());
            fresh.advanceTo(240);
            assertEquals(1, pulseLines().stream().filter(l -> l.startsWith("PULSE fire") && l.contains(row.fire())).count(),
                    row.fire() + " in " + lines);
        }
    }

    private Logger quietLog() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    /** T5, CC'S CALL: a changed interval applies from the step after the one already due; no step doubled, none skipped. */
    @Test
    void t5_pulsarRaisedMidInterval_theDueStepKeepsItsTick_thenTheNewInterval() {
        TomePulses p = pulses();
        stats.damage(BEN, 95, BEN, true);   // hurt for every pulse below
        wear(1, 0, 0, 0);
        p.reconcile(ben, contributions().enchantedSlots());
        clock.advanceTo(100);
        wear(1, 1, 0, 0);                    // Pulsar I: 220
        p.reconcile(ben, contributions().enchantedSlots());
        clock.advanceTo(1000);
        assertEquals(List.of(240, 460, 680, 900), fireTicks());
        // T2: the levels are read from the worn item AT THE MOMENT IT FIRES, so the step due at 240 already carries Pulsar.
        assertEquals("PULSE fire player=Ben interval=220 ally=10 self=10 healed=1 tick=240", pulseLines().get(0));
        assertTrue(lines.contains("PULSE stop player=Ben reason=interval tick=240"), "" + lines);
        assertTrue(lines.contains("PULSE start player=Ben accessory=healing_tome slot=0 interval=220 tick=240"), "" + lines);
        assertEquals(1, clock.pending(), "one clock, never two");
        // And back down: Pulsar locked again at 1000, the step due at 1120 keeps its tick, then 240 apart.
        wear(1, 0, 0, 0);
        clock.advanceTo(1700);
        assertEquals(List.of(240, 460, 680, 900, 1120, 1360, 1600), fireTicks());
        assertEquals(1, clock.pending());
    }

    @Test
    void t5_takenOff_noPulse_andTheClockStops() {
        TomePulses p = pulses();
        stats.damage(BEN, 50, BEN, true);
        wear(1, 0, 0, 0);
        p.reconcile(ben, contributions().enchantedSlots());
        clock.advanceTo(100);
        worn.clear();
        clock.advanceTo(1000);
        assertEquals(List.of(), fireTicks(), "the step re-checks and finds no Radiant Pulse");
        assertFalse(p.runs(BEN));
        assertEquals(0, clock.pending());
        assertTrue(lines.contains("PULSE stop player=Ben reason=ended tick=240"), "" + lines);
        // A tome whose Radiant Pulse is absent (only a modifier) never starts.
        worn.put("pulsar", 3);
        p.reconcile(ben, contributions().enchantedSlots());
        assertFalse(p.runs(BEN));
    }

    @Test
    void t4_aSummonTheStoreNoLongerOwns_isNotHealed() {
        TomePulses p = pulses();
        nearby.add(wolf(20));
        summons.remove(WOLF);                // an orphan: tagged, unowned
        wear(1, 0, 0, 0);
        p.reconcile(ben, contributions().enchantedSlots());
        clock.advanceTo(480);
        assertEquals(List.of(), pulseLines());
        assertEquals(20.0, stats.current(WOLF));
    }

    // ---- the wiring: the reconcile's ONE reading, and no mana ----

    @Test
    void theClockReadsTheReconcilesOwnReading_neverTheSlot() throws IOException {
        String loop = body("health/PlayerHealthSystem.java", "private void startReconcileLoop(Player player) {");
        int reading = loop.indexOf("AccessoryContributions fromAccessories = accessoryContributions(id);");
        int clockAt = loop.indexOf("tomePulses.reconcile(player, fromAccessories.enchantedSlots());");
        assertTrue(reading > 0 && clockAt > reading, "the clock reads the pass's own reading, after it is taken");
        assertTrue(body("health/PlayerHealthSystem.java", "public AccessoryContributions accessoryContributionsFor(UUID id) {")
                .contains("return accessoryContributions(id);"), "the re-check is the same function");
        String tome = source("accessory/TomePulses.java");
        assertTrue(tome.contains("pulseOf(contributions.apply(id).enchantedSlots(), enchants)"), "the pulse-time re-check");
        for (String forbidden : List.of(".service()", ".worn(", "accessories(", "VaultCodec", "AccessorySlots.contributes",
                "resources", "CooldownReduction", "PlayerLevel", "GearScore")) {
            assertFalse(tome.contains(forbidden), "TomePulses must not read: " + forbidden);
        }
        assertTrue(source("RpgPlugin.java").contains("healthSystem::accessoryContributionsFor"), "bound to that function");
        assertTrue(body("health/PlayerHealthSystem.java", "public void onQuit(UUID id) {").contains("tomePulses.onQuit(id);"));
    }

    @Test
    void theTraceLines() {
        assertEquals("PULSE fire player=Ben interval=180 ally=45 self=60 healed=2 tick=7",
                TomePulses.fireLine("Ben", new RadiantPulse.Terms(180, 45, 60), 2, 7));
        assertEquals("PULSE heal target=Wolf kind=summon amount=10.000 before=30.000 after=40.000 tick=8",
                TomePulses.healLine("Wolf", RadiantPulse.HealKind.SUMMON, 10, 30, 40, 8));
    }

    /** H12: the three guards are registered, run first, and refuse with the words. */
    @Test
    void theBookGuardsAreWired() throws IOException {
        String l = "listener/RpgListeners.java";
        String trade = "public void onAccessoryTrade(io.papermc.paper.event.player.PlayerPurchaseEvent event) {";
        assertTrue(annotationOf(l, trade).contains("priority = EventPriority.LOWEST"));
        assertTrue(body(l, trade).contains("AccessoryVanillaUses.refusesTrade("));
        assertTrue(body(l, trade).contains("event.setCancelled(true);"));
        assertTrue(body(l, trade).contains("m.getItem(0)") && body(l, trade).contains("m.getItem(1)"), "both cost slots");
        String shelf = "public void onAccessoryShelved(PlayerInteractEvent event) {";
        assertTrue(annotationOf(l, shelf).contains("priority = EventPriority.LOWEST"));
        assertTrue(body(l, shelf).contains("org.bukkit.Material.CHISELED_BOOKSHELF"));
        assertTrue(body(l, shelf).contains("event.setCancelled(true);"));
        String hopper = "public void onAccessoryHoppered(org.bukkit.event.inventory.InventoryMoveItemEvent event) {";
        assertTrue(body(l, hopper).contains("InventoryType.CHISELED_BOOKSHELF"));
        assertTrue(body(l, hopper).contains("event.setCancelled(true);"));
        assertEquals("Accessories cannot be traded.", AccessoryRefusals.TRADE);
        assertEquals("Accessories cannot be shelved.", AccessoryRefusals.SHELF);
    }

    /** H12's rules, as rows: our accessory is refused; a plain book is not. */
    @Test
    void theGuardRows() {
        assertTrue(AccessoryVanillaUses.refusesTrade(true, false));
        assertTrue(AccessoryVanillaUses.refusesTrade(false, true), "the second cost slot too");
        assertFalse(AccessoryVanillaUses.refusesTrade(false, false), "a plain book trades");
        assertTrue(AccessoryVanillaUses.refusesShelf(true, true));
        assertFalse(AccessoryVanillaUses.refusesShelf(true, false), "a plain book shelves");
        assertFalse(AccessoryVanillaUses.refusesShelf(false, true), "any other block is not this guard's");
    }

    /** H13: A4 holds for every accessory, the tome included, with the existing words. */
    @Test
    void a4sWordsAreUnchanged() {
        assertEquals("Accessories cannot be enchanted.", AccessoryRefusals.ENCHANT);
        assertEquals("Accessories cannot be worked at the anvil.", AccessoryRefusals.ANVIL);
        assertEquals("Accessories have nothing to grind off.", AccessoryRefusals.GRINDSTONE);
        assertEquals("Accessories carry no gear score.", AccessoryRefusals.GEAR_SCORE);
        assertEquals("Accessories do not wear out.", AccessoryRefusals.DURABILITY);
    }
}
