package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.CombatWorld;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponLore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ROTTEN SCEPTER (the seat's brief of 2026-12-23, update 8, piece j). Ben, verbatim: "New Common Kinetic Mage Weapon,
 * Rotten Scepter: 26 Damage, 1.2s Cooldown, 4 Mana. Fires a slow moving bolt of light (White with very small ammounts of
 * cyan and light blue particles)". His answers: how slow the bolt flies, "14 blocks a second"; how far, "35 blocks"; its
 * look, "A stick"; how players get it, "No source yet (Recommended)".
 */
class RottenScepterContentTest {

    private static final String ID = "rotten_scepter";
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    // SEAT PLACEHOLDERS 2026-12-23: the three colours.
    private static final Color WHITE = Color.fromRGB(255, 255, 255);
    private static final Color CYAN = Color.fromRGB(22, 156, 156);
    private static final Color LIGHT_BLUE = Color.fromRGB(58, 179, 218);

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponDefinition weapon(String id) {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry all = new WeaponLoader(quiet(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
        WeaponDefinition w = all.find(id).orElseThrow(() -> new AssertionError(id + " did not load: " + warnings));
        assertEquals(List.of(), warnings.stream().filter(m -> m.contains(id)).toList());
        return w;
    }

    private static AbilityDefinition bolt() {
        return weapon(ID).trigger("right_click").orElseThrow().ability();
    }

    private static CastSpec.Projectile cast() {
        return assertInstanceOf(CastSpec.Projectile.class, bolt().cast());
    }

    /** Ben's words, key by key, and no loader warning naming it. */
    @Test
    void itLoadsWithBensNumbersAndNoWarning() {
        WeaponDefinition s = weapon(ID);
        assertEquals("Rotten Scepter", s.displayName());
        assertEquals(Rarity.COMMON, s.rarity(), "BEN: Common");
        assertEquals("kinetic", s.element(), "BEN: Kinetic");
        assertEquals(WeaponClass.MAGE, s.weaponClass(), "BEN: Mage");
        assertEquals("stick", s.material(), "BEN: \"A stick\"");
        assertEquals(List.of(), s.flavor(), "Ben gave no flair line, so none is authored");
        assertEquals(Optional.empty(), s.craftResult(), "no vanilla craft mints it");
        assertEquals(0.0, s.attackDamage(), "the damage is the bolt's alone");
        assertEquals(List.of("right_click"), s.triggers().stream().map(t -> t.input()).toList());

        AbilityDefinition a = bolt();
        assertEquals("Light Bolt", a.displayName(), "SEAT PLACEHOLDER 2026-12-23");
        assertEquals(24, a.cooldownTicks(), "BEN: 1.2s Cooldown, at 20 ticks a second");
        assertEquals("mana", a.cost().resourceId());
        assertEquals(4.0, a.cost().amount(), "BEN: 4 Mana");
        assertEquals(List.of(new EffectSpec.Visual("rotten_scepter_cast")), a.onCast());
        assertEquals(List.of(new EffectSpec.Visual("rotten_scepter_impact"), new EffectSpec.Damage(26, "kinetic")), a.onHit(),
                "BEN: 26 Damage, kinetic. The whole list: no knockback, nothing else");
    }

    /** The bolt: straight, slow, and LIGHT: no item and no body, as the Living Lantern's shot (R3). */
    @Test
    void itFiresAStraightSlowBoltWithNoFlyingItem() {
        CastSpec.Projectile p = cast();
        assertEquals(0.7, p.speed(), "BEN: \"14 blocks a second\", at 20 ticks a second");
        assertEquals(weapon("blast_fungus").triggers().getFirst().ability().cast() instanceof CastSpec.Projectile f ? f.speed() : -1,
                p.speed(), "the Blast Fungus's speed, as he was told");
        assertEquals(0.0, p.gravity());
        assertEquals(ProjectileFlight.NO_DRAG, p.drag());
        assertEquals(50, p.maxLifetimeTicks());
        assertNull(p.item(), "no flying item");
        assertNull(p.body(), "and no arrow or fireball");
        assertNull(p.homing());
        assertNull(p.spread());
        assertEquals("rotten_scepter_trail", p.trail());
        CastSpec.Projectile lantern = (CastSpec.Projectile) weapon("living_lantern").trigger("right_click").orElseThrow().ability().cast();
        assertNull(lantern.item(), "CONTROL: a shipped projectile with neither");
        assertNull(lantern.body());
        CastSpec.Projectile flint = (CastSpec.Projectile) weapon("flint_staff").trigger("right_click").orElseThrow().ability().cast();
        assertEquals("flint", flint.item(), "CONTROL: a shipped projectile that carries one");
    }

    /** How one flight over open ground ended: where, how many ticks after the launch, and where its trail was drawn. */
    private record Flown(double blocks, int ticks, List<Double> trailAt) {}

    /**
     * THE ENGINE'S OWN FLIGHT ({@link ProjectileFlight#launch}), EXECUTED on a world with nothing in it: every trace is
     * clear, and each scheduled step runs its asked delay later. {@code lifetime} is the only thing varied.
     */
    private static Flown fly(int lifetime) {
        CastSpec.Projectile p = cast();
        record Task(int at, Runnable run) {}
        ArrayDeque<Task> queue = new ArrayDeque<>();
        int[] now = {0};
        List<Double> trail = new ArrayList<>();
        CombatWorld empty = (CombatWorld) Proxy.newProxyInstance(CombatWorld.class.getClassLoader(), new Class<?>[]{CombatWorld.class},
                (self, m, args) -> switch (m.getName()) {
                    case "castRay" -> Optional.empty();
                    case "schedule" -> {
                        queue.add(new Task(now[0] + (int) args[1], (Runnable) args[2]));
                        yield null;
                    }
                    case "present" -> {
                        assertEquals("rotten_scepter_trail", args[1]);
                        trail.add(((Vec3) args[0]).x());
                        yield null;
                    }
                    default -> throw new AssertionError("the flight asked the world for " + m.getName());
                });
        List<Flown> ends = new ArrayList<>();
        Caster caster = new Caster(UUID.randomUUID(), 0, 0, 0, 1, 1, 0, 100, 100, null, true, List.of(), true);
        ProjectileFlight.launch(empty, caster, Vec3.ZERO, new Vec3(1, 0, 0).scale(p.speed()), p.gravity(), p.drag(), lifetime,
                new ProjectileFlight.Look(p.trail(), p.item(), p.body()), null, (target, point) -> {
                    assertNull(target);
                    ends.add(new Flown(point.x(), now[0], List.copyOf(trail)));
                });
        while (!queue.isEmpty()) {
            Task t = queue.poll();
            now[0] = t.at();
            t.run().run();
        }
        assertEquals(1, ends.size(), "it ends once");
        return ends.getFirst();
    }

    /**
     * R2, BEN: "35 blocks". Executed, not multiplied: the authored lifetime ends 35 blocks from the caster's eye, and one
     * tick less or more ends a step short or long. The first step is flown on the launch tick, so the flight lasts one tick
     * less than its lifetime.
     */
    @Test
    void itTravelsThirtyFiveBlocksAndThenFades() {
        int lifetime = cast().maxLifetimeTicks();
        assertEquals(35.0, fly(lifetime).blocks(), 1e-9);
        assertEquals(34.3, fly(lifetime - 1).blocks(), 1e-9);
        assertEquals(35.7, fly(lifetime + 1).blocks(), 1e-9);
        assertEquals(49, fly(lifetime).ticks());
    }

    /** R4: the trail is drawn once a tick, 0.7 blocks apart, never at his eye. */
    @Test
    void theTrailIsDrawnOnceATick() {
        List<Double> at = fly(cast().maxLifetimeTicks()).trailAt();
        assertEquals(49, at.size());
        assertEquals(0.7, at.getFirst(), 1e-9);
        for (int i = 1; i < at.size(); i++) assertEquals(0.7, at.get(i) - at.get(i - 1), 1e-9);
    }

    private static List<VisualSpec> steps(String id) {
        List<String> warnings = new ArrayList<>();
        VisualRegistry visuals = new VisualLoader(quiet(warnings)).loadAll(CONTENT.resolve("visuals").toFile());
        List<VisualSpec> steps = visuals.find(id).orElseThrow(() -> new AssertionError(id + " did not load: " + warnings)).steps();
        assertEquals(List.of(), warnings.stream().filter(m -> m.contains(ID)).toList());
        return steps;
    }

    private static int count(String id, Color color) {
        return steps(id).stream().filter(s -> s instanceof VisualSpec.Particles).map(s -> (VisualSpec.Particles) s)
                .filter(p -> p.dust().getColor().equals(color)).mapToInt(VisualSpec.Particles::count).sum();
    }

    /** BEN: "White with very small ammounts of cyan and light blue". Only dust, only those three, white over the two together. */
    @Test
    void theBoltIsWhiteWithALittleCyanAndLightBlue() {
        for (String id : List.of("rotten_scepter_trail", "rotten_scepter_impact")) {
            for (VisualSpec s : steps(id)) {
                if (!(s instanceof VisualSpec.Particles p)) continue;
                assertEquals(Particle.DUST, p.particle(), id);
                assertTrue(List.of(WHITE, CYAN, LIGHT_BLUE).contains(p.dust().getColor()), id + ": " + p.dust().getColor());
                assertTrue(p.longDistance(), id + ": sent past 32 blocks, or his own bolt goes dark before its 35");
            }
            assertTrue(count(id, CYAN) > 0 && count(id, LIGHT_BLUE) > 0, id + " shows both");
            assertTrue(count(id, WHITE) > count(id, CYAN) + count(id, LIGHT_BLUE), id + ": white dominates");
        }
        // SEAT PLACEHOLDERS 2026-12-23
        assertEquals(List.of(6, 1, 1), List.of(count("rotten_scepter_trail", WHITE), count("rotten_scepter_trail", CYAN), count("rotten_scepter_trail", LIGHT_BLUE)));
        assertEquals(List.of(12, 2, 2), List.of(count("rotten_scepter_impact", WHITE), count("rotten_scepter_impact", CYAN), count("rotten_scepter_impact", LIGHT_BLUE)));
        assertTrue(steps("rotten_scepter_trail").stream().noneMatch(s -> s instanceof VisualSpec.Sound), "a sound a tick would drone");
    }

    private static List<String> sounds(String id) {
        return steps(id).stream().filter(s -> s instanceof VisualSpec.Sound).map(s -> ((VisualSpec.Sound) s).key()).toList();
    }

    /** R5: one sound each, and each is a key another shipped visual already plays. */
    @Test
    void theCastAndTheImpactEachPlayOneShippedSound() {
        assertEquals(List.of("block.amethyst_block.chime"), sounds("rotten_scepter_cast"));
        assertTrue(sounds("crystal_cast").contains("block.amethyst_block.chime"), "where it came from");
        assertEquals(List.of("block.amethyst_block.break"), sounds("rotten_scepter_impact"));
        assertTrue(sounds("crystal_impact").contains("block.amethyst_block.break"), "where it came from");
    }

    private static List<String> tooltip(int score) {
        ElementRegistry elements = new ElementLoader(quiet(new ArrayList<>())).loadAll(CONTENT.resolve("elements").toFile());
        return WeaponLore.build(weapon(ID), elements, OptionalInt.empty(), OptionalInt.empty(), OptionalInt.of(score)).stream()
                .map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    /** The whole tooltip, at gear score 100 and 150. */
    @Test
    void itsTooltipReadsBensNumbers() {
        WeaponDefinition s = weapon(ID);
        assertTrue(GearScore.carriesScore(GearItems.gearClassOf(s), s.unscored()), "it carries a gear score");
        assertEquals(List.of("Gear Score: 100", "Kinetic", "", "Light Bolt Right-Click", "Fires a slow bolt of light.",
                "Magic Damage: 26", "Cooldown: 1.2s | Mana Cost: 4", "", "Common Magic Weapon"), tooltip(100));
        assertEquals("Magic Damage: 39", tooltip(150).get(5), "the damage scales with the score");
    }

    private static List<String> naming(String under, String id) throws IOException {
        List<String> hits = new ArrayList<>();
        try (Stream<Path> s = Files.walk(CONTENT.resolve(under))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".yml")).toList()) {
                if (Files.readString(p, StandardCharsets.UTF_8).contains(id)) hits.add(p.getFileName().toString());
            }
        }
        return hits;
    }

    /** BEN: "No source yet". CONTROLS: the same scans find a rule, a loot entry, a recipe and a fight reward that exist. */
    @Test
    void nothingInTheGameGivesIt() throws IOException {
        var rules = WorldDropFixtures.loader(WorldDropFixtures.capturing(new ArrayList<>()))
                .loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        assertEquals(2, rules.stream().filter(r -> r.item().equals("bone_club")).count(), "CONTROL");
        assertEquals(List.of(), rules.stream().filter(r -> r.item().equals(ID)).toList());
        assertFalse(naming("loot", "bone_club").isEmpty(), "CONTROL");
        assertFalse(naming("recipes", "flint_staff").isEmpty(), "CONTROL");
        assertFalse(naming("fights", "dragon_fight").isEmpty(), "CONTROL");
        assertFalse(naming("smithing.yml", "diamond_sword").isEmpty(), "CONTROL");
        for (String under : List.of("loot", "recipes", "fights", "smithing.yml", "enchants")) {
            assertEquals(List.of(), naming(under, ID), under);
        }
    }

    @Test
    void itIsNotADevItem() throws IOException {
        List<String> listed = CatalogueListing.of(CatalogueShippedContent.gear()).stream().map(e -> e.id()).toList();
        assertTrue(listed.contains("flint_staff"), "CONTROL");
        assertTrue(listed.contains(ID), "listed, so not a dev item");
        List<String> mages = listed.stream().filter(id -> new java.io.File(CONTENT.toFile(), "weapons/" + id + ".yml").isFile()
                && weapon(id).weaponClass() == WeaponClass.MAGE).toList();
        assertEquals(List.of("crystal_shard_staff", "flint_staff", "living_lantern", "rotten_scepter", "blast_fungus", "cursed_emerald",
                "lapis_staff", "knell_beam", "blaze_kings_staff"), mages, "its place in the Catalogue: the Magic entries in order, READ off the run");
        assertEquals(77, listed.indexOf(ID), "and its place among all, from 0");
        List<String> file = Files.readAllLines(CONTENT.resolve("weapons").resolve(ID + ".yml"), StandardCharsets.UTF_8);
        assertTrue(file.contains("id: " + ID), "CONTROL: the file was read");
        assertTrue(file.stream().noneMatch(l -> l.startsWith("dev_item:")));
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    /** Unique, Elemental, Common, as the roll sees them. */
    private static List<List<String>> pools(String id) {
        var roster = EnchantRollItems.roster(ManaNecklaceContentTest.shippedEnchants().all());
        WeaponDefinition w = weapon(id);
        EnchantRoll.Has has = ShippedDurability.has(w);
        GearClass c = GearItems.gearClassOf(w);
        return List.of(ids(EnchantRoll.weaponPoolFor(id, has, c, roster)), ids(EnchantRoll.uniquePoolFor(w.gearElement(), has, c, roster)),
                ids(EnchantRoll.normalPoolFor(has, c, roster)));
    }

    /** What rolls on it, and that it never wears. */
    @Test
    void itRollsTheFlintStaffsCommonsAndNeverWears() {
        assertEquals(List.of(List.of(), List.of("kinetic_tremors"), List.of("attunement", "looting", "mana_siphon")), pools(ID));
        assertEquals(pools("flint_staff").get(2), pools(ID).get(2), "the Common column is the Flint Staff's");
        assertEquals(pools("crystal_shard_staff").get(1), pools(ID).get(1), "the Elemental column is the other kinetic staff's");
        assertTrue(GearItems.unbreakable(weapon(ID)));
        assertEquals(0, ShippedDurability.maxOf(weapon(ID)));
    }
}
