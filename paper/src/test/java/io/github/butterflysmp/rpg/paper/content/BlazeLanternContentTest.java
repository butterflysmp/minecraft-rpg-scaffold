package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.summon.SummonCap;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.ElementAccrual;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BLAZE LANTERN AS SHIPPED (the seat's brief M1, M6, M7 and addenda 1 and 2, 2026-12-01). Its file as loaded with
 * Ben's numbers; no recipe and no loot source, each absence with a control; the summon's visuals exist; the scaling by
 * the cast score, EXECUTED; Scorch by the element, the fire bolt scorching and the nature wolf not, both from the SHIPPED
 * elements; and the cap (D6, Ben's "B"): another weapon's summon alive at max 1 refuses the cast.
 */
class BlazeLanternContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("BlazeLanternContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponDefinition lantern(List<String> warnings) {
        return new WeaponLoader(quiet(warnings)).loadAll(new File(CONTENT, "weapons")).find("blaze_lantern")
                .orElseThrow(() -> new AssertionError("blaze_lantern did not load: " + warnings));
    }

    private static AbilityDefinition trigger(WeaponDefinition w, String input) {
        return w.triggers().stream().filter(t -> t.input().equals(input)).map(TriggerBinding::ability).findFirst()
                .orElseThrow(() -> new AssertionError("no " + input));
    }

    @Test
    void itLoadsWithBensNumbers_andNoWarning() {
        List<String> warnings = new ArrayList<>();
        WeaponDefinition w = lantern(warnings);
        assertEquals(List.of(), warnings.stream().filter(m -> m.contains("blaze_lantern")).toList());
        assertEquals("Blaze Lantern", w.displayName());
        assertEquals(WeaponClass.SUMMONER, w.weaponClass());
        assertEquals(Rarity.UNCOMMON, w.rarity(), "\"Same as before\": the old game's, read by the seat");
        assertEquals("fire", w.element(), "BEN");
        assertEquals("lantern", w.material(), "\"Same as before\"");
        assertEquals(0.0, w.attackDamage(), "a direct_summon weapon carries no attack (P-2)");
        AbilityDefinition right = trigger(w, "right_click");
        assertEquals(400, right.cooldownTicks(), "BEN: 20 s");
        assertEquals(0, right.cooldownTicks() % 4, "on the 4-tick grid");
        assertEquals("mana", right.cost().resourceId());
        assertEquals(60.0, right.cost().amount(), "BEN");
        assertEquals(new CastSpec.Summon("blaze_lantern_blaze"), right.cast());
        CastSpec.DirectSummon left = assertInstanceOf(CastSpec.DirectSummon.class, trigger(w, "left_click").cast());
        assertEquals(32.0, left.reach(), "SEAT PLACEHOLDER, the whistle's");
        assertEquals(2, w.triggers().size(), "a right and a left, nothing else");
    }

    @Test
    void itsDescription_promisesNothingAboutAnotherWeaponsSummon() throws IOException {
        // Addendum 2: the cap REFUSES with another weapon's summon alive (D6); the text must not say it replaces one.
        String file = Files.readString(new File(CONTENT, "weapons/blaze_lantern.yml").toPath(), StandardCharsets.UTF_8);
        List<String> description = file.lines().filter(l -> l.trim().startsWith("- \"")).toList();
        // RESTATED 2026-12-21 (the Summoner lore piece): 4 quoted lines now (the flair line, two descriptions, the Fireball's),
        // was ">= 5" while the descriptions carried the numbers.
        assertTrue(description.size() >= 4, "control: the quoted lines were read, " + description);
        for (String l : description) {
            assertFalse(l.toLowerCase().contains("replace"), l);
            assertFalse(l.toLowerCase().contains("wolf"), l);
        }
    }

    private static List<Path> files(String dir) throws IOException {
        try (Stream<Path> s = Files.list(new File(CONTENT, dir).toPath())) {
            return s.filter(p -> p.toString().endsWith(".yml")).toList();
        }
    }

    private static boolean names(Path file, String id) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8).contains(id);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** BEN: "Same as before minus the crafting recipe". The soul knife's form: no recipe, in no loot table. */
    @Test
    void itIsObtainedByNoRecipeAndNoLootSource() throws IOException {
        WeaponDefinition w = lantern(new ArrayList<>());
        assertEquals(Optional.empty(), w.craftResult(), "no vanilla craft mints it");
        List<Path> recipes = files("recipes");
        assertTrue(recipes.stream().anyMatch(p -> names(p, "bone_whistle")), "control: a recipe names the whistle");
        for (Path p : recipes) assertFalse(names(p, "blaze_lantern"), p.getFileName() + " names it");
        List<Path> loot = files("loot");
        assertTrue(loot.stream().anyMatch(p -> names(p, "flint_staff")), "control: the loot walk finds a pooled weapon");
        for (Path p : loot) assertFalse(names(p, "blaze_lantern"), p.getFileName() + " names it");
    }

    @Test
    void theSummonsVisualsExist_asShippedVisualFiles() {
        SummonDefinition.Sentry s = SummonLoaderSentryTest.shippedBlaze().sentry();
        for (String id : List.of(s.boltTrail(), s.shotVisual())) {
            assertTrue(new File(CONTENT, "visuals/" + id + ".yml").isFile(), id);
        }
        assertTrue(new File(CONTENT, "visuals/flint_trail.yml").isFile(), "control: the walk finds a shipped visual");
    }

    /** The SHIPPED summon file through the real loader (not {@link SummonLoaderSentryTest#shippedBlaze}'s copy). */
    private static SummonDefinition loadedBlaze() {
        Logger log = Logger.getLogger("BlazeLanternContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(new File(CONTENT, "summons")).find("blaze_lantern_blaze").orElseThrow();
    }

    /**
     * The seat's brief for the blaze's burst range (2026-12-19). BEN, verbatim: "change the range of the blaze lanterns 3
     * shot burst attack to 35 blocks". The SHIPPED file through the real loader: the sentry's range (its targeting and its
     * bolts' flight) is 35, and the ridden fireball's range stays 24, each read by name. The bolt's flight is EXECUTED.
     */
    @Test
    void theBurstReaches35_andTheFireballStill24() {
        SummonDefinition blaze = loadedBlaze();
        SummonDefinition.Sentry s = blaze.sentry();
        assertEquals(35.0, s.range(), 0.0, "BEN: the 3 shot burst's range");
        assertEquals(24.0, blaze.ride().orElseThrow().fireball().orElseThrow().range(), 0.0,
                "ride.fireball.range: SEAT PLACEHOLDER, unmoved");
        int ticks = s.boltLifetimeTicks();
        double flown = ticks * s.boltSpeed();
        System.out.println("burst range 35 at bolt_speed " + s.boltSpeed() + ": " + ticks + " ticks, " + flown + " blocks");
        assertEquals(20, ticks, "35 / 1.8 = " + (35 / 1.8) + ": a real remainder rounds up");
        assertEquals(36.0, flown, 1e-9, "the farthest a bolt flies");
        assertEquals(12.0, s.preferRadius(), 0.0, "prefer_radius unmoved (BEN)");
        assertEquals(16.0, s.teleportBack(), 0.0, "teleport_back unmoved");
    }

    /**
     * Amendment 1 to the Blaze Lantern's polish (the seat, 2026-12-19): the ridden fireball's three visual ids, READ from
     * the shipped file through the real loader, each name a shipped visual file, in the walk above's shape. Nothing else
     * checks them: a typo would show only in a running game.
     */
    @Test
    void theFireballsVisualsExist_asShippedVisualFiles() {
        SummonDefinition.Fireball f = loadedBlaze().ride().orElseThrow().fireball().orElseThrow();
        for (String id : List.of(f.trail(), f.castVisual(), f.burstVisual())) {
            assertTrue(new File(CONTENT, "visuals/" + id + ".yml").isFile(), id);
        }
        assertFalse(new File(CONTENT, "visuals/blaze_lantern_fireball_burts.yml").isFile(),
                "control: a misspelt id names no file");
    }

    /**
     * Amendment 1: the shipped {@code bolt_item} and {@code ride.fireball.item} resolve to a real item. The display marker
     * at runtime ({@code PaperCombatWorld.spawnDisplayMarker}) asks {@code Material.matchMaterial(id)} for non-null AND
     * {@code isItem()}; an unknown id falls back to blaze powder with one warning. Only the first half can run here:
     * {@code isItem()} reaches {@code Material.asItemType}, which needs a server's registry (EXECUTED 2026-12-19: an
     * {@code ExceptionInInitializerError}, "No RegistryAccess implementation found"). So the second half is pinned
     * against the Paper API's own {@code Material} constant, {@code FIRE_CHARGE}, an item in vanilla.
     */
    @Test
    void bothFireChargesResolveToARealItem_byTheMarkersOwnLookup() {
        SummonDefinition blaze = loadedBlaze();
        String bolt = blaze.sentry().boltBody().orElseThrow().item();
        String fireball = blaze.ride().orElseThrow().fireball().orElseThrow().item();
        for (String id : List.of(bolt, fireball)) {
            assertEquals(org.bukkit.Material.FIRE_CHARGE, org.bukkit.Material.matchMaterial(id),
                    "'" + id + "' resolves by spawnDisplayMarker's lookup, to the fire charge");
        }
        assertEquals(null, org.bukkit.Material.matchMaterial("fire_chrage"), "control: a made-up id does not resolve");
    }

    /** M7, EXECUTED: health and damage scale by the cast score / 100, the score read at the cast and fixed. */
    @Test
    void healthAndDamageScaleByTheCastScore() {
        SummonDefinition blaze = SummonLoaderSentryTest.shippedBlaze();
        UUID him = new UUID(1, 1), body = new UUID(1, 2);
        SummonStore.Summon at100 = SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 100, "fire");
        assertEquals(160.0, at100.health());
        assertEquals(30.0, at100.damage(), "PER SHOT");
        SummonStore.Summon at120 = SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 120, "fire");
        assertEquals(GearScore.scaledDamage(160, 120), at120.health());
        assertEquals(192.0, at120.health(), "EXECUTED: 160 x 120 / 100");
        assertEquals(36.0, at120.damage(), "EXECUTED: 30 x 120 / 100");
        assertEquals(30.0, at120.authoredDamage(), "the authored figure the hit line prints");
        assertEquals("fire", at120.element(), "the WEAPON's element (E1)");
    }

    /**
     * M6: Scorch by the element, from the SHIPPED elements and statuses, with the same accrual the hit passes. The
     * whistle's element is kinetic since 2026-12-08 (Ben: "Kinetic"; was nature); neither declares applies_status.
     */
    @Test
    void theFireBoltScorches_andTheKineticWolfDoesNot_bySameRoute() {
        var elements = new ElementLoader(quiet(new ArrayList<>())).loadAll(new File(CONTENT, "elements"));
        var statuses = new StatusLoader(quiet(new ArrayList<>())).loadAll(new File(CONTENT, "statuses"));
        var rule = HitAccrual.weapon().rule();
        assertTrue(ElementAccrual.accruesScorch(elements, statuses, "fire", rule), "the lantern's element: Scorch");
        assertFalse(ElementAccrual.accruesScorch(elements, statuses, "kinetic", rule), "the whistle's element: none");
        assertFalse(ElementAccrual.accruesScorch(elements, statuses, "fire", HitAccrual.inert().rule()),
                "control: the rule is read (an inert hit accrues nothing)");
    }

    /** Addendum 2, Ben's "B": D6 stands. At max 1, the other weapon's summon alive refuses; its own replaces. */
    @Test
    void theCap_refusesAcrossWeapons_andReplacesItsOwn() {
        OptionalInt one = OptionalInt.of(1);
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("blaze_lantern", Set.of("bone_whistle"), one));
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("bone_whistle", Set.of("blaze_lantern"), one));
        assertEquals(SummonCap.Verdict.REPLACE, SummonCap.decide("blaze_lantern", Set.of("blaze_lantern"), one));
        assertEquals(SummonCap.Verdict.NEW, SummonCap.decide("blaze_lantern", Set.of(), one));
    }
}
