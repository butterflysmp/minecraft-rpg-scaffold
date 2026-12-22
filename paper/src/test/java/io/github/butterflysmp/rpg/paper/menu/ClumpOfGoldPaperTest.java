package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.accessory.OneOfUs;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.enchant.Growth;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses;
import io.github.butterflysmp.rpg.paper.accessory.OneOfUsGuard;
import io.github.butterflysmp.rpg.paper.adapter.AbilityAnger;
import io.github.butterflysmp.rpg.paper.adapter.MobTargets;
import io.github.butterflysmp.rpg.paper.adapter.TargetGuard;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.WearerStatEnchants;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hoglin;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.PigZombie;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.PiglinBrute;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.memory.MemoryKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CLUMP OF GOLD (2026-12-12: now the Piglin Belt, id still clump_of_gold), the paper half (the seat's brief, its amendment, and the rulings G2a to G2f, G5 extended, P1 to P6,
 * 2026-11-30). Every enchant number is the SHIPPED file's. Bukkit interfaces are {@link Proxy} stand-ins answering only what
 * each row reads, so the real guard, {@code MobTargets} and P1's kind test run with no server.
 */
class ClumpOfGoldPaperTest {

    @TempDir
    Path dir;

    private static EnchantRegistry shipped() {
        return ManaNecklaceContentTestAccess.shippedEnchants();
    }

    private static AccessoryDefinition clump() {
        return ManaNecklaceContentTestAccess.shippedAccessory("clump_of_gold");
    }

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    /** A stand-in for a Bukkit interface: {@code answers} by method name; everything else null, false or 0. */
    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, Map<String, Object> answers, List<String> calls) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, args) -> {
            calls.add(m.getName());
            if (answers.containsKey(m.getName())) {
                Object a = answers.get(m.getName());
                return a instanceof java.util.function.Function<?, ?> f ? ((java.util.function.Function<Object, Object>) f)
                        .apply(args == null ? null : args[0]) : a;
            }
            if (m.getName().equals("equals")) return p == args[0];
            if (m.getName().equals("hashCode")) return System.identityHashCode(p);
            Class<?> r = m.getReturnType();
            if (r == boolean.class) return false;
            if (r == int.class || r == long.class || r == double.class || r == float.class) return 0;
            return null;
        });
    }

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static Player him() {
        return fake(Player.class, Map.of("getUniqueId", HIM, "getName", "Ben"), new ArrayList<>());
    }

    /** A mob of {@code type} whose ANGRY_AT is {@code angryAt} and UNIVERSAL_ANGER {@code universal}. */
    private static <T extends Mob> T mob(Class<T> type, UUID angryAt, boolean universal) {
        java.util.function.Function<Object, Object> memory = k -> k == MemoryKey.ANGRY_AT ? angryAt
                : k == MemoryKey.UNIVERSAL_ANGER ? (universal ? Boolean.TRUE : null) : null;
        return fake(type, Map.of("getMemory", memory, "getUniqueId", UUID.randomUUID()), new ArrayList<>());
    }

    private static OneOfUsGuard guardAtLevel(int level) {
        Map<EnchantEffect, Integer> levels = new EnumMap<>(EnchantEffect.class);
        if (level > 0) levels.put(EnchantEffect.ONE_OF_US, level);
        AccessoryContributions c = new AccessoryContributions(Map.of(), Map.of(), levels);
        return new OneOfUsGuard(id -> c, Logger.getAnonymousLogger(), () -> false, () -> 0);
    }

    // ---- G1: an accessory enchant may be a behaviour; accessory-only ----

    @Test
    void g1_oneOfUsLoadsAsClassAccessory_andIsInNoRollPool() {
        EnchantDefinition one = shipped().find("one_of_us").orElseThrow();
        assertEquals(EnchantEffect.ONE_OF_US, one.effect());
        assertEquals(GearClass.ACCESSORY, one.gearClass(), "the declared accessory class");
        assertEquals(3, one.maxLevel());
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(shipped().all());
        assertTrue(roster.stream().anyMatch(r -> r.enchantId().equals("one_of_us")), "control: it is in the roster");
        for (GearClass c : GearClass.values()) {
            assertFalse(EnchantRoll.normalPoolFor(EnchantRoll.Has.EVERY, c, roster).stream()
                    .anyMatch(r -> r.enchantId().equals("one_of_us")), "never offered on " + c);
        }
        // Mutation: one_of_us.yml class: armor -> refused by the ACCESSORY_ONLY gate (the next row), so it would not load.
    }

    private List<String> loadEnchant(String yaml) throws IOException {
        Files.writeString(dir.resolve("probe.yml"), yaml, StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        EnchantLoader.withWeapons(log, e -> true, w -> java.util.Optional.empty(), false).loadAll(dir.toFile());
        return warnings;
    }

    @Test
    void g1_oneOfUsOnAnyOtherClassIsRefusedByName_andNoOtherEffectMayBeClassAccessory() throws IOException {
        List<String> armor = loadEnchant("display_name: \"P\"\nmax_level: 3\neffect: one_of_us\nclass: armor\n");
        assertTrue(armor.stream().anyMatch(w -> w.contains("must be class: accessory")), "" + armor);
        List<String> mana = loadEnchant("display_name: \"P\"\nmax_level: 3\neffect: max_mana\nclass: accessory\n"
                + "value_by_level: [1, 2, 3]\n");
        assertTrue(mana.stream().anyMatch(w -> w.contains("probe")) && mana.stream().noneMatch(w -> w.contains("loaded")),
                "a stat effect with class: accessory is still refused (ruling A4): " + mana);
        // Mutation: the loader's G1 exception admits every effect -> the second row's file loads (A4 broken).
    }

    // ---- G2: One of Us, the guard ----

    @Test
    void g2_levelI_aPiglinsStartIsRefused_unprovoked_andAllowedWhenAngryAtHimOrUniversal() {
        OneOfUsGuard g = guardAtLevel(1);
        assertTrue(g.refuses(mob(Piglin.class, null, false), him()), "level I: a piglin's start refused");
        assertFalse(g.refuses(mob(Piglin.class, HIM, false), him()), "provoked: ANGRY_AT is him");
        assertFalse(g.refuses(mob(Piglin.class, null, true), him()), "provoked: universal anger");
        assertTrue(g.refuses(mob(Piglin.class, OTHER, false), him()), "angry at someone else: still refused for him");
        assertFalse(g.refuses(mob(PiglinBrute.class, null, false), him()), "a brute DOES choose him at I");
    }

    @Test
    void g2_levelII_aBruteStillChoosesHim() {
        OneOfUsGuard g = guardAtLevel(2);
        assertTrue(g.refuses(mob(Piglin.class, null, false), him()));
        assertFalse(g.refuses(mob(PiglinBrute.class, null, false), him()), "Ben's amendment: a brute STILL attacks at II");
    }

    @Test
    void g2_levelIII_aBrutesStartIsRefused_unprovoked_andAllowedOnceProvoked() {
        OneOfUsGuard g = guardAtLevel(3);
        assertTrue(g.refuses(mob(PiglinBrute.class, null, false), him()), "level III: a brute's start refused");
        assertFalse(g.refuses(mob(PiglinBrute.class, HIM, false), him()), "his hit wrote ANGRY_AT: allowed");
        // Mutation (II and III swapped back, OneOfUs.BRUTES_FROM = 2): g2_levelII reddens by name.
    }

    @Test
    void g2_lockedOrAbsent_nothingIsRefused_andOtherKindsAreNeverTouched() {
        assertFalse(guardAtLevel(0).refuses(mob(Piglin.class, null, false), him()), "no Clump: vanilla");
        OneOfUsGuard g = guardAtLevel(3);
        assertFalse(g.refuses(mob(PigZombie.class, null, false), him()), "not zombified piglins");
        assertFalse(g.refuses(mob(Hoglin.class, null, false), him()), "not hoglins");
        assertFalse(g.refuses(mob(Zombie.class, null, false), him()));
        Mob piglin = mob(Piglin.class, null, false);
        assertFalse(g.refuses(piglin, fake(LivingEntity.class, Map.of(), new ArrayList<>())), "only a player target");
        assertFalse(g.hides(him()), "it never HIDES him: our own mob abilities still choose him");
    }

    @Test
    void g2a_theOneGuardAsksEveryNamedRule_andTheOneListenerAsksTheGuard() throws IOException {
        TargetGuard refuseAll = new TargetGuard() {
            @Override public boolean hides(Entity e) { return false; }
            @Override public boolean refuses(Entity m, LivingEntity t) { return true; }
        };
        TargetGuard none = new TargetGuard() {
            @Override public boolean hides(Entity e) { return false; }
            @Override public boolean refuses(Entity m, LivingEntity t) { return false; }
        };
        assertTrue(TargetGuard.all(none, refuseAll).refuses(null, null), "any rule refusing refuses");
        assertFalse(TargetGuard.all(none, none).refuses(null, null));
        String plugin = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/RpgPlugin.java"));
        // RESTATED 2026-12-19 (the Voidren set, V5): a third named rule, unhurtableSummons; was "...TargetGuard.all(blinkTomes, oneOfUs));".
        // RESTATED 2026-12-21 (Levitate, update 7 piece o): a fourth named rule, decoys; was "...unhurtableSummons(adapters.summons())));".
        assertTrue(plugin.replaceAll("\\s+", " ").contains("adapters.targetGuard().bind(io.github.butterflysmp.rpg.paper.adapter.TargetGuard.all(blinkTomes, oneOfUs, io.github.butterflysmp.rpg.paper.adapter.TargetGuard.unhurtableSummons(adapters.summons()), decoys));"));
        String listeners = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/listener/RpgListeners.java"));
        assertEquals(1, listeners.split("targetGuard\\(\\)\\.refuses\\(", -1).length - 1,
                "one listener asks the one guard: no second listener for the same event");
    }

    // ---- P1: an ability hit records the vanilla provocation, at the one targeting seam ----

    @Test
    void p1_recordsAngerOnlyOnPiglinsAndBrutes() {
        assertTrue(AbilityAnger.recordsAnger(mob(Piglin.class, null, false)));
        assertTrue(AbilityAnger.recordsAnger(mob(PiglinBrute.class, null, false)));
        assertFalse(AbilityAnger.recordsAnger(mob(PigZombie.class, null, false)), "not widened");
        assertFalse(AbilityAnger.recordsAnger(mob(Hoglin.class, null, false)), "not widened to a brain mob not read");
        assertFalse(AbilityAnger.recordsAnger(mob(Zombie.class, null, false)));
    }

    @Test
    void p1_theHitFormRecordsTheProvocationBeforeTheGuardIsAsked() {
        List<String> order = new ArrayList<>();
        TargetGuard guard = new TargetGuard() {
            @Override public boolean hides(Entity e) { return false; }
            @Override public boolean refuses(Entity m, LivingEntity t) { order.add("guard"); return false; }
        };
        Mob piglin = mob(Piglin.class, null, false);
        MobTargets.set(piglin, him(), guard, (m, p) -> order.add("provoked"));
        assertEquals(List.of("provoked", "guard"), order, "so the guard's reading of provoked sees the hit");
        order.clear();
        MobTargets.set(piglin, him(), guard);
        assertEquals(List.of("guard"), order, "the staging form records nothing");
        // Mutation: the hit form calls set(...) before provoked(...) -> reddens.
    }

    @Test
    void p1_aHiddenAttackerRecordsNoProvocation() {
        List<String> told = new ArrayList<>();
        TargetGuard hidesAll = new TargetGuard() {
            @Override public boolean hides(Entity e) { return true; }
            @Override public boolean refuses(Entity m, LivingEntity t) { return true; }
        };
        MobTargets.set(mob(Piglin.class, null, false), him(), hidesAll, (m, p) -> told.add("provoked"));
        assertEquals(List.of(), told);
    }

    @Test
    void p1_everyHitOfOurDamagePathComesThroughTheHitForm() throws IOException {
        String combatant = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/adapter/BukkitCombatant.java"));
        assertTrue(combatant.contains("MobTargets.set(mob, attacker, ctx.targetGuard(), ctx.provocation());"));
        String scorch = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/adapter/EntityScorchSink.java"));
        assertTrue(scorch.contains(".applyDamage(amount, applierId,"), "a Scorch tick lands through applyDamage (and so here)");
    }

    // ---- G3: Growth and Recovery as wearer stats, one function with armor ----

    @Test
    void g3_theOneFunctionGivesArmorsNumbers_atEachLevel() {
        EnchantRegistry r = shipped();
        for (int level = 1; level <= 3; level++) {
            double growth = WearerStatEnchants.contribution(EnchantState.guaranteed("growth", level), r, EnchantEffect.MAX_HEALTH);
            assertEquals(Growth.contribution(10.0 * level), growth, "Growth " + level + ": armor's expression, executed");
            double recovery = WearerStatEnchants.contribution(EnchantState.guaranteed("recovery", level), r,
                    EnchantEffect.HEALTH_REGEN);
            assertEquals(HealthRegen.contribution(HealthRegen.perSecondFromPerFiveSeconds(level)), recovery,
                    "Recovery " + level + ": the one conversion, executed");
        }
        assertEquals(0.0, WearerStatEnchants.contribution(EnchantState.empty(), r, EnchantEffect.MAX_HEALTH));
        // Mutation: the HEALTH_REGEN arm skips the conversion -> reddens.
    }

    @Test
    void g3_armorsGrowthAndRecoveryScansCallTheOneFunction_andNeitherCopiesItsSeam() throws IOException {
        for (String scan : List.of("GrowthModifierItems", "RecoveryModifierItems")) {
            String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/health/" + scan + ".java"));
            assertTrue(src.contains("WearerStatEnchants.contribution("), scan);
            assertFalse(src.contains("EnchantValues.totalFor("), scan + ": nor its sum");
            assertFalse(src.contains("perSecondFromPerFiveSeconds("), scan + ": nor its conversion");
            assertFalse(src.contains("Growth.contribution("), scan + ": nor Growth's seam");
        }
    }

    // ---- G4: the Clump ----

    @Test
    void g4_theShippedClump() {
        AccessoryDefinition c = clump();
        // RESTATED 2026-12-12 (the Piglin Belt, N1): "Clump of Gold" -> "Piglin Belt". BEN 2026-12-12: "Just remove the flair lines and change the name".
        assertEquals("Piglin Belt", c.displayName(), "Ben, 2026-12-12: \"I want to change the Clump of Gold to the Piglin Belt\"");
        assertEquals("raw_gold", c.material(), "Ben: \"Raw Gold\"");
        assertEquals(io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind.ACCESSORY, c.slot(), "Ben: \"Any slot\"");
        assertEquals(Rarity.UNCOMMON, c.rarity(), "Ben, 2026-12-01: \"increase the rarity of the Clump of Gold to Uncommon\"");
        assertEquals(List.of(new AccessoryEnchant("one_of_us", 1), new AccessoryEnchant("growth", 0),
                new AccessoryEnchant("recovery", 0)), c.enchants(), "Ben: One of Us, Growth, Recovery, in that order");
        assertEquals(Map.of(), c.modifiers());
    }

    @Test
    void g4_theTooltip_atMint_andRaised() {
        EnchantRegistry r = shipped();
        AccessoryDefinition c = clump();
        List<String> mint = plain(AccessoryLore.build(c, GuaranteedEnchant.minted(c.enchants()), r));
        // RESTATED 2026-12-12 (N2): the flair block ("A lump of gold still in its rock.", "Piglins know their own." and
        // its blank) is gone. BEN 2026-12-12: "Just remove the flair lines and change the name".
        assertEquals(List.of("One of Us I", "", "Piglins are neutral", "", "Uncommon Accessory"), mint);   // 2026-12-20, Artifacts: was "Uncommon Universal Accessory"
        EnchantState top = GuaranteedEnchant.minted(c.enchants()).withLevel(0, 0, 3)
                .withLevel(1, 0, 3).withActive(1, 0).withLevel(2, 0, 3).withActive(2, 0);
        assertEquals(List.of("One of Us III", "Growth III", "Recovery III", "", "Piglins are neutral",
                        "Fire Resistance near Piglins", "Piglin Brutes are neutral", "Health: +30", "Health Regen: +3/5s",
                        "", "Uncommon Accessory"),   // RESTATED 2026-12-12 (N2): the flair block and its blank, gone (2026-12-20, Artifacts: was "Uncommon Universal Accessory")
                plain(AccessoryLore.build(c, top, r)));
    }

    /** N2 and N4 (2026-12-12): the Piglin Belt keeps its id and its file, clump_of_gold, and carries no flair line. */
    @Test
    void n2_n4_theBeltKeepsTheIdClumpOfGold_andCarriesNoFlairLine() {
        AccessoryDefinition c = clump();
        assertEquals("clump_of_gold", c.id(), "the seat's ruling: frozen scenarios name it and minted items carry it");
        assertEquals(List.of(), c.flavor(), "N2: Ben removed the flair lines");
        assertTrue(Files.isRegularFile(Path.of("src/main/resources/content/accessories/clump_of_gold.yml")));
        assertFalse(Files.exists(Path.of("src/main/resources/content/accessories/piglin_belt.yml")), "the id is not renamed");
    }

    @Test
    void g4_theWornClump_contributesItsStats_andItsOneOfUsLevel_andTheSheetNamesEach() {
        EnchantRegistry r = shipped();
        List<AccessoryEnchant> d = clump().enchants();
        Accessories.WornEnchants fresh = Accessories.wornEnchants(d, GuaranteedEnchant.minted(d), r);
        assertEquals(Map.of(), fresh.stats(), "locked Growth and Recovery: no health, no regen");
        assertEquals(Map.of(EnchantEffect.ONE_OF_US, 1), fresh.behaviours());
        assertEquals(List.of(List.of("One of Us I", "Piglins are neutral")), fresh.sheetParts());
        EnchantState top = GuaranteedEnchant.minted(d).withLevel(0, 0, 2)
                .withLevel(1, 0, 2).withActive(1, 0).withLevel(2, 0, 1).withActive(2, 0);
        Accessories.WornEnchants raised = Accessories.wornEnchants(d, top, r);
        assertEquals(Map.of(AccessoryStat.MAX_HEALTH, 20.0, AccessoryStat.HEALTH_REGEN,
                HealthRegen.contribution(HealthRegen.perSecondFromPerFiveSeconds(1))), raised.stats());
        assertEquals(Map.of(EnchantEffect.ONE_OF_US, 2), raised.behaviours());
        assertEquals(3, raised.sheetParts().size(), "one sheet line per active enchant");
        // Mutation: the behaviour arm does not record the level -> the behaviours rows redden.
    }

    // ---- G5: raw gold is not inert ----

    @Test
    void g5_theRules_noMobPicksUpAnAccessory_noFurnaceTakesOne_plainItemsUntouched() {
        assertTrue(AccessoryVanillaUses.refusesPickup(false, true), "a piglin or zombie: refused");
        assertFalse(AccessoryVanillaUses.refusesPickup(true, true), "a player picks one up");
        assertFalse(AccessoryVanillaUses.refusesPickup(false, false), "control: a plain raw gold is still picked up");
        assertTrue(AccessoryVanillaUses.refusesFurnace(true));
        assertFalse(AccessoryVanillaUses.refusesFurnace(false), "control: a plain raw gold still smelts");
    }

    @Test
    void g5_theListenersAskTheRules() throws IOException {
        String l = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/listener/RpgListeners.java"));
        assertTrue(l.contains("public void onAccessoryPickedUp(org.bukkit.event.entity.EntityPickupItemEvent event)"));
        assertTrue(l.contains("public void onAccessoryFurnaceBurn(org.bukkit.event.inventory.FurnaceBurnEvent event)"));
        assertTrue(l.contains("public void onAccessoryFurnaceSmelt(org.bukkit.event.inventory.FurnaceSmeltEvent event)"));
        assertEquals(3, l.split("AccessoryVanillaUses\\.refuses(Pickup|Furnace)\\(", -1).length - 1);
    }

    // ---- G6: prices and the table, unchanged paths ----

    @Test
    void g6_eachColumnByItsOwnClick_atTheExistingPrices() {
        EnchantRegistry r = shipped();
        EnchantState mint = GuaranteedEnchant.minted(clump().enchants());
        assertEquals(EnchantClickIntent.LEVEL_UP, EnchantClickIntent.of(mint.slots().get(0), 0, r.find("one_of_us").orElseThrow()));
        assertEquals(EnchantClickIntent.UNLOCK, EnchantClickIntent.of(mint.slots().get(1), 0, r.find("growth").orElseThrow()));
        assertEquals(EnchantClickIntent.UNLOCK, EnchantClickIntent.of(mint.slots().get(2), 0, r.find("recovery").orElseThrow()));
        assertEquals(List.of(352, 910, 2920), List.of(EnchantCost.xpPoints(1, 0), EnchantCost.xpPoints(2, 0),
                EnchantCost.xpPoints(3, 0)), "unlock to I, then II, then III, at power 0");
        assertEquals(3, mint.slots().size(), "three columns: One of Us, Growth, Recovery");
        for (int slot = 0; slot < 3; slot++) assertFalse(mint.slots().get(slot).candidates().isEmpty(), "no empty marker");
        for (int level = 1; level <= 3; level++) {
            EnchantState s = mint.withLevel(1, 0, 1).withActive(1, 0);
            assertEquals(s, io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.honoured(clump().enchants(), s, r),
                    "an unlocked column is kept by the read (M5)");
        }
        assertEquals("Piglins are neutral, Fire Resistance near Piglins",
                EnchantEffectLine.bare(r.find("one_of_us").orElseThrow(), 2, GearClass.ACCESSORY), "the cell at II");
    }
}
