package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.combat.KnockbackPush;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.shape.Implosion;
import io.github.butterflysmp.rpg.core.summon.SummonCap;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.summon.RideableWeapons;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponLore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE OVERGROWN TOTEM AND ITS GOLEM, AS SHIPPED (the seat's brief of 2026-12-23, update 8, piece k). Ben, verbatim: "New
 * Common Kinetic Summoner Weapon: Overgrown Totem - Summons an Overgrown Golem that has 200 HP and deals 25 Damage every
 * 1.5s. Not ridable." His answers: "30 mana, 20 seconds"; "Melee but it knocks back and up a bit (half block)"; "Half
 * size"; "Something non reactive. I will put my own art over it later".
 */
class OvergrownTotemContentTest {

    private static final String ID = "overgrown_totem";
    private static final String GOLEM = "overgrown_golem";
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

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

    private static SummonRegistry summons() {
        List<String> warnings = new ArrayList<>();
        SummonRegistry all = new SummonLoader(quiet(warnings), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
        assertEquals(List.of(), warnings);
        return all;
    }

    private static SummonDefinition golem() {
        return summons().find(GOLEM).orElseThrow();
    }

    /** Resolved over the shipped summons, as the plugin loads them: a weapon naming an unknown summon would not load. */
    private static WeaponDefinition weapon(String id) {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry all = WeaponLoader.resolving(quiet(warnings), summons()::find).loadAll(CONTENT.resolve("weapons").toFile());
        WeaponDefinition w = all.find(id).orElseThrow(() -> new AssertionError(id + " did not load: " + warnings));
        assertEquals(List.of(), warnings.stream().filter(m -> m.contains(id)).toList());
        return w;
    }

    // ------------------------------------------------------------------------------------------------ the golem

    /** Ben's words, figure by figure; every other radius and window the Mini Golem's own. */
    @Test
    void theGolemLoadsWithBensNumbers() {
        SummonDefinition d = golem();
        assertEquals("iron_golem", d.entity());
        assertEquals("{owner}'s Overgrown Golem", d.name(), "SEAT PLACEHOLDER 2026-12-23");
        assertEquals(200.0, d.health(), "BEN: 200 HP");
        assertEquals(25.0, d.damage(), "BEN: 25 Damage");
        assertEquals(OptionalDouble.of(0.5), d.scale(), "BEN: \"Half size\"");
        assertFalse(d.silent());
        SummonDefinition.Vanguard v = d.vanguard();
        assertEquals(30, v.meleeCadenceTicks(), "BEN: every 1.5s, at 20 ticks a second");
        SummonDefinition mini = summons().find("mini_golem").orElseThrow();
        SummonDefinition.Vanguard m = mini.vanguard();
        assertEquals(mini.scale(), d.scale(), "the Mini Golem's size");
        assertEquals(List.of(m.guardRadius(), m.meleeRadius(), m.meleeLeaveRadius(), m.screenDistance(), m.threatRadius(),
                        m.giveUpRange(), m.teleportBack(), m.damagedWindowTicks()),
                List.of(v.guardRadius(), v.meleeRadius(), v.meleeLeaveRadius(), v.screenDistance(), v.threatRadius(),
                        v.giveUpRange(), v.teleportBack(), v.damagedWindowTicks()), "SEAT PLACEHOLDERS: the Mini Golem's");
        assertEquals(0.33, v.knockUp(), "SEAT PLACEHOLDER 2026-12-23");
        assertEquals(OptionalDouble.of(0.11), v.knockBack(), "SEAT PLACEHOLDER 2026-12-23");
        // 2026-12-24: the literal core's VanguardLeavesItsPostTest flies as "the shipped golem" is this file, whole
        assertEquals(new SummonDefinition(GOLEM, "iron_golem", "{owner}'s Overgrown Golem", 200, 25, OptionalDouble.of(0.5),
                new SummonDefinition.Vanguard(8, 12, 14, 6, 20, Optional.empty(), 30, 32, 24, 100, 0.33, OptionalDouble.of(0.11))), d);
    }

    /** BEN: "Melee". It has no bolt, and none is planned over a minute in which the Mini Golem plans twenty. */
    @Test
    void itThrowsNothing() {
        assertTrue(summons().find("mini_golem").orElseThrow().vanguard().bolt().isPresent(), "CONTROL");
        assertEquals(Optional.empty(), golem().vanguard().bolt());
        assertEquals(20, bolts(summons().find("mini_golem").orElseThrow().vanguard()), "CONTROL");
        assertEquals(0, bolts(golem().vanguard()));
    }

    private static int bolts(SummonDefinition.Vanguard v) {
        int n = 0;
        long last = SummonVanguard.NEVER;
        for (long t = 1; t <= 1200; t++) {
            if (SummonVanguard.bolt(v, SummonVanguard.Stance.SCREEN, 15, true, last, t)) {
                n++;
                last = t;
            }
        }
        return n;
    }

    /** BEN: "Not ridable": no ride, so no riding ability, and the roll does not see a rideable weapon. */
    @Test
    void nobodyCanRideIt() {
        assertTrue(summons().find("bone_whistle_wolf").orElseThrow().ride().isPresent(), "CONTROL");
        assertEquals(Optional.empty(), golem().ride());
        assertEquals(List.of(), weapon(ID).riding());
        assertTrue(RideableWeapons.rides(weapon("bone_whistle"), summons()::find), "CONTROL");
        assertFalse(RideableWeapons.rides(weapon(ID), summons()::find));
    }

    /** How high and how far a mob standing still on level ground goes: {rise, carry}, in blocks. */
    private static double[] knocked(double up, double back) {
        Vec3 standing = new Vec3(0, (0 - Implosion.GRAVITY) * Implosion.VERTICAL_DRAG, 0);   // what a resting body carries
        Vec3 v = KnockbackPush.added(KnockbackPush.added(standing, new Vec3(0, 1, 0), up), new Vec3(1, 0, 0), back);
        return new double[] {Implosion.apex(v.y()),
                v.x() * Implosion.travelFactor(v.y(), true, Implosion.DEFAULT_BLOCK_FRICTION)};
    }

    /**
     * BEN: "back and up a bit (half block)". The files' keys are PUSHES; the blocks are read here off the shipped sum
     * ({@link KnockbackPush}) and the pull's model of vanilla's movement ({@link Implosion}, its constants read from the
     * server jar). Each value is the nearest to half a block that two decimals can give: its neighbours are both further off.
     * NOT MEASURED IN GAME: a walking mob keeps its own speed, and its own steps after the hit are not in the model.
     */
    @Test
    void theTwoPushesAreEachAboutHalfABlock() {
        double up = golem().vanguard().knockUp(), back = golem().vanguard().knockBack().getAsDouble();
        double[] at = knocked(up, back);
        String read = String.format(Locale.ROOT, "up %.2f/%.2f/%.2f rise %.4f/%.4f/%.4f; back %.2f/%.2f/%.2f carry %.4f/%.4f/%.4f",
                up - 0.01, up, up + 0.01, knocked(up - 0.01, back)[0], at[0], knocked(up + 0.01, back)[0],
                back - 0.01, back, back + 0.01, knocked(up, back - 0.01)[1], at[1], knocked(up, back + 0.01)[1]);
        System.out.println("K5 OUTPUT " + read);
        assertEquals("up 0.32/0.33/0.34 rise 0.4768/0.5124/0.5513; back 0.10/0.11/0.12 carry 0.4553/0.5008/0.5464", read);
        for (double step : new double[] {-0.01, 0.01}) {
            assertTrue(Math.abs(at[0] - 0.5) < Math.abs(knocked(up + step, back)[0] - 0.5), "the rise, " + step);
            assertTrue(Math.abs(at[1] - 0.5) < Math.abs(knocked(up, back + step)[1] - 0.5), "the carry, " + step);
        }
    }

    // ------------------------------------------------------------------------------------------------ the totem

    @Test
    void theTotemLoadsWithBensNumbersAndNoWarning() {
        WeaponDefinition w = weapon(ID);
        assertEquals("Overgrown Totem", w.displayName());
        assertEquals(Rarity.COMMON, w.rarity(), "BEN: Common");
        assertEquals("kinetic", w.element(), "BEN: Kinetic");
        assertEquals(WeaponClass.SUMMONER, w.weaponClass(), "BEN: Summoner");
        assertEquals("nautilus_shell", w.material(), "SEAT PLACEHOLDER 2026-12-23, BEN: \"Something non reactive\"");
        assertEquals(List.of(), w.flavor(), "Ben gave no flair line, so none is authored");
        assertEquals(Optional.empty(), w.craftResult(), "no vanilla craft mints it");
        assertEquals(0.0, w.attackDamage());
        assertEquals(golem(), w.summon().orElseThrow(), "it casts the golem above");
        assertEquals(List.of("right_click", "left_click"), w.triggers().stream().map(t -> t.input()).toList());

        AbilityDefinition right = w.trigger("right_click").orElseThrow().ability();
        assertEquals("Raise the Overgrown Golem", right.displayName(), "SEAT PLACEHOLDER 2026-12-23");
        assertEquals(400, right.cooldownTicks(), "BEN: \"20 seconds\"");
        assertEquals("mana", right.cost().resourceId());
        assertEquals(30.0, right.cost().amount(), "BEN: \"30 mana\"");
        assertEquals(new CastSpec.Summon(GOLEM), right.cast());

        AbilityDefinition left = w.trigger("left_click").orElseThrow().ability();
        assertEquals("Charge", left.displayName(), "SEAT PLACEHOLDER 2026-12-23");
        assertEquals(new CastSpec.DirectSummon(32), left.cast(), "SEAT PLACEHOLDER 2026-12-23");
        assertEquals(weapon("mini_golem_seeds").trigger("left_click").orElseThrow().ability().cast(), left.cast(), "the Seeds' order");
    }

    private static List<String> tooltip(String id, int score) {
        ElementRegistry elements = new ElementLoader(quiet(new ArrayList<>())).loadAll(CONTENT.resolve("elements").toFile());
        return WeaponLore.build(weapon(id), elements, OptionalInt.empty(), OptionalInt.empty(), OptionalInt.of(score)).stream()
                .map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    /** The whole tooltip, at gear score 100 and 150: no line speaks of a bolt, and no figure of the knock. */
    @Test
    void itsTooltipReadsBensNumbers() {
        assertTrue(GearScore.carriesScore(GearItems.gearClassOf(weapon(ID)), weapon(ID).unscored()), "it carries a gear score");
        assertEquals(List.of("Gear Score: 100", "Kinetic", "", "Summon Health: 200", "Summon Damage: 25", "Attack Speed: 1.5s", "",
                "Raise the Overgrown Golem Right-Click", "Summons a small overgrown golem that fights beside you.",
                "Its strikes knock mobs back and up a little.", "Cooldown: 20.0s | Mana Cost: 30", "", "Charge Left-Click",
                "Sends your golem at the mob you point at.", "", "Common Summoner Weapon"), tooltip(ID, 100));
        assertEquals(List.of("Summon Health: 300", "Summon Damage: 37.5", "Attack Speed: 1.5s"), tooltip(ID, 150).subList(3, 6));
        assertTrue(tooltip("mini_golem_seeds", 100).contains("Bolt Damage: 25"), "CONTROL: a golem with a bolt says so");
        assertTrue(tooltip(ID, 100).stream().noneMatch(l -> l.contains("Bolt")));
    }

    // ------------------------------------------------------------------------------------------------ where it comes from

    private static List<String> naming(String under, String id) throws IOException {
        List<String> hits = new ArrayList<>();
        try (Stream<Path> s = Files.walk(CONTENT.resolve(under))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".yml")).toList()) {
                if (Files.readString(p, StandardCharsets.UTF_8).contains(id)) hits.add(p.getFileName().toString());
            }
        }
        return hits;
    }

    /** NO SOURCE. CONTROLS: the same scans find a rule, a loot entry, a recipe and a fight reward that exist. */
    @Test
    void nothingInTheGameGivesIt() throws IOException {
        var rules = WorldDropFixtures.loader(WorldDropFixtures.capturing(new ArrayList<>()))
                .loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        assertEquals(2, rules.stream().filter(r -> r.item().equals("bone_club")).count(), "CONTROL");
        assertEquals(List.of(), rules.stream().filter(r -> r.item().equals(ID)).toList());
        assertFalse(naming("loot", "bone_club").isEmpty(), "CONTROL");
        assertFalse(naming("recipes", "mini_golem_seeds").isEmpty(), "CONTROL");
        assertFalse(naming("fights", "dragon_fight").isEmpty(), "CONTROL");
        assertFalse(naming("smithing.yml", "diamond_sword").isEmpty(), "CONTROL");
        for (String under : List.of("loot", "recipes", "fights", "smithing.yml", "enchants")) {
            assertEquals(List.of(), naming(under, ID), under);
        }
    }

    @Test
    void itIsNotADevItem() throws IOException {
        List<String> listed = CatalogueListing.of(CatalogueShippedContent.gear()).stream().map(e -> e.id()).toList();
        assertTrue(listed.contains("mini_golem_seeds"), "CONTROL");
        assertTrue(listed.contains(ID), "listed, so not a dev item");
        List<String> summoners = listed.stream().filter(id -> CONTENT.resolve("weapons").resolve(id + ".yml").toFile().isFile()
                && weapon(id).weaponClass() == WeaponClass.SUMMONER).toList();
        assertEquals(List.of("bone_whistle", "mini_golem_seeds", "overgrown_totem", "beehive", "blaze_lantern"), summoners, "its place in the Catalogue: the Summoner entries in order, READ off the run");
        assertEquals(85, listed.indexOf(ID), "and its place among all, from 0");
        List<String> file = Files.readAllLines(CONTENT.resolve("weapons").resolve(ID + ".yml"), StandardCharsets.UTF_8);
        assertTrue(file.stream().anyMatch(l -> l.startsWith("id: " + ID)), "CONTROL: the file was read");
        assertTrue(file.stream().noneMatch(l -> l.startsWith("dev_item:") || l.startsWith("flavor:") || l.startsWith("riding:")));
    }

    // ------------------------------------------------------------------------------------------------ what it inherits

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    /** Unique, Elemental, Common, as the roll sees them, the ride read off the shipped summons. */
    private static List<List<String>> pools(String id) {
        var roster = EnchantRollItems.roster(ManaNecklaceContentTest.shippedEnchants().all());
        WeaponDefinition w = weapon(id);
        EnchantRoll.Has has = ShippedDurability.has(w, x -> RideableWeapons.rides(weapon(x), summons()::find));
        GearClass c = GearItems.gearClassOf(w);
        return List.of(ids(EnchantRoll.weaponPoolFor(id, has, c, roster)), ids(EnchantRoll.uniquePoolFor(w.gearElement(), has, c, roster)),
                ids(EnchantRoll.normalPoolFor(has, c, roster)));
    }

    /** The Mini Golem Seeds' enchants exactly; Soul Bond is not among them, because nobody can ride it. It never wears. */
    @Test
    void itRollsTheMiniGolemSeedsEnchantsAndNeverWears() {
        assertEquals(List.of(List.of(), List.of(), List.of("arcane_battery", "empower", "looting", "mark", "thick_skin")), pools(ID));
        assertEquals(pools("mini_golem_seeds"), pools(ID));
        assertTrue(pools("bone_whistle").get(2).contains("soul_bond"), "CONTROL: a ridden summon's weapon rolls it");
        assertTrue(GearItems.unbreakable(weapon(ID)));
        assertEquals(0, ShippedDurability.maxOf(weapon(ID)));
    }

    /** The cap, EXECUTED: at 1 summon a Mini Golem alive refuses this cast, and the reverse; at 2 both stand. */
    @Test
    void theCapIsEverySummonersCap() {
        String seeds = "mini_golem_seeds";
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide(ID, Set.of(seeds), OptionalInt.of(1)));
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide(seeds, Set.of(ID), OptionalInt.of(1)));
        assertEquals(SummonCap.Verdict.REPLACE, SummonCap.decide(ID, Set.of(ID), OptionalInt.of(1)), "a recast replaces its own");
        assertEquals(SummonCap.Verdict.NEW, SummonCap.decide(ID, Set.of(seeds), OptionalInt.of(2)), "with room, the two stand together");
    }
}
