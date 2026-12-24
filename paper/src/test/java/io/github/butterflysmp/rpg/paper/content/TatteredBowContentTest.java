package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.combat.BowForce;
import io.github.butterflysmp.rpg.core.combat.DrawRelease;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.RoundStore;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.BowModels;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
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
import java.util.Optional;
import java.util.OptionalInt;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE TATTERED BOW (the seat's brief of 2026-12-23, update 8, piece i). Ben, verbatim: "New Kinetic Ranger Weapon: Tattered
 * Bow, 0.9s Draw Time, 20 Damage". His answers: its rarity, "Common (Recommended)"; how players get it, "No source yet
 * (Recommended)".
 */
class TatteredBowContentTest {

    private static final String ID = "tattered_bow";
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

    private static WeaponDefinition weapon(String id) {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry all = new WeaponLoader(quiet(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
        WeaponDefinition w = all.find(id).orElseThrow(() -> new AssertionError(id + " did not load: " + warnings));
        assertEquals(List.of(), warnings.stream().filter(m -> m.contains(id)).toList());
        return w;
    }

    /** Ben's words, key by key, and no loader warning naming it. */
    @Test
    void itLoadsWithBensNumbersAndNoWarning() {
        WeaponDefinition b = weapon(ID);
        assertEquals("Tattered Bow", b.displayName());
        assertEquals(Rarity.COMMON, b.rarity(), "BEN: Common");
        assertEquals("kinetic", b.element(), "BEN: Kinetic");
        assertEquals(WeaponClass.RANGER, b.weaponClass(), "BEN: Ranger");
        assertEquals(RangerType.BOW, b.ranger().orElseThrow().type());
        assertEquals(18, b.drawTicks(), "BEN: 0.9s Draw Time, at 20 ticks a second");
        assertFalse(b.chargeFan());
        assertEquals("bow", b.material());
        assertEquals(20.0, b.attackDamage(), "BEN: 20 Damage");
        assertEquals(List.of(), b.flavor(), "Ben gave no flair line, so none is authored");
        assertEquals(Optional.empty(), b.craftResult(), "no vanilla craft mints it");
        assertEquals(0, b.reloadTicks());
        assertFalse(b.hasReload());
        assertEquals(RoundStore.PLAYER_QUIVER, b.roundStore());
    }

    /** One trigger, the Short Bow's exactly: the arrow, then a kinetic weapon hit and knockback 0.1. */
    @Test
    void itShootsTheShortBowsArrow() {
        WeaponDefinition b = weapon(ID);
        assertEquals(List.of("draw"), b.triggers().stream().map(t -> t.input()).toList());
        var draw = b.trigger("draw").orElseThrow().ability();
        CastSpec.Projectile cast = assertInstanceOf(CastSpec.Projectile.class, draw.cast());
        assertEquals(3.0, cast.speed());
        assertEquals(0.05, cast.gravity());
        assertEquals(0.99, cast.drag());
        assertEquals(120, cast.maxLifetimeTicks());
        assertEquals("arrow", cast.body());
        assertEquals(List.of(new EffectSpec.WeaponDamage("kinetic"), new EffectSpec.Knockback(0.1)), draw.onHit());
        var shortBow = weapon("short_bow").trigger("draw").orElseThrow().ability();
        assertEquals(shortBow.cast(), draw.cast());
        assertEquals(shortBow.onHit(), draw.onHit());
    }

    /** T2: the engine's own rule, executed. Full force arrives at 18 ticks held: not at 17, and 19 adds nothing. */
    @Test
    void fullForceArrivesAtExactlyEighteenTicks() {
        int n = weapon(ID).drawTicks();
        assertTrue(BowForce.force(17, n) < 1.0f, "17 ticks: " + BowForce.force(17, n));
        assertEquals(1.0f, BowForce.force(18, n));
        assertEquals(1.0f, BowForce.force(19, n));
        assertEquals(new DrawRelease.Shot(1.0f, 0, 1), DrawRelease.decide(18, n, 24, false));
    }

    /** A1.3: it mints wearing its own pack definition, whose pull is scaled to its own 18 ticks. No picture of its own yet. */
    @Test
    void itWearsItsOwnDefinitionScaledToItsDraw() throws IOException {
        assertEquals("rpg:bow/tattered_bow", BowModels.modelOf(weapon(ID)).orElseThrow().asString());
        String json = Files.readString(Path.of("src", "main", "resources", "resourcepack", "assets", "rpg", "items", "bow", ID + ".json"),
                StandardCharsets.UTF_8);
        var scale = java.util.regex.Pattern.compile("\"scale\"\\s*:\\s*([0-9.]+)").matcher(json);
        assertTrue(scale.find(), "CONTROL: the definition has a scale");
        assertEquals(1.0, Double.parseDouble(scale.group(1)) * 18, 1e-9);
    }

    private static List<String> tooltip(WeaponDefinition w, int score) {
        ElementRegistry elements = new ElementLoader(quiet(new ArrayList<>())).loadAll(CONTENT.resolve("elements").toFile());
        return WeaponLore.build(w, elements, OptionalInt.empty(), OptionalInt.empty(), OptionalInt.of(score)).stream()
                .map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    @Test
    void itsTooltipReadsBensNumbers() {
        List<String> lines = tooltip(weapon(ID), 100);
        assertTrue(lines.stream().anyMatch(l -> l.contains("20") && l.contains("Damage")), lines.toString());
        assertTrue(lines.stream().anyMatch(l -> l.contains("Draw Time") && l.contains("0.9s")), lines.toString());
        assertEquals(List.of("Gear Score: 100", "Kinetic", "", "Ranged Damage: 20", "Draw Time: 0.9s", "",
                "Common Ranged Weapon"), lines, "the whole tooltip, READ off the run");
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

    /** BEN: "No source yet". CONTROLS: the same scans find a rule, a loot entry and a recipe that exist. */
    @Test
    void nothingInTheGameGivesIt() throws IOException {
        var rules = WorldDropFixtures.loader(WorldDropFixtures.capturing(new ArrayList<>()))
                .loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        assertEquals(2, rules.stream().filter(r -> r.item().equals("bone_club")).count(), "CONTROL");
        assertEquals(List.of(), rules.stream().filter(r -> r.item().equals(ID)).toList());
        assertFalse(naming("loot", "short_bow").isEmpty(), "CONTROL");
        assertFalse(naming("recipes", "flint_staff").isEmpty(), "CONTROL");
        assertFalse(naming("fights", "dragon_fight").isEmpty(), "CONTROL");
        for (String under : List.of("loot", "recipes", "fights", "smithing.yml")) {
            assertEquals(List.of(), naming(under, ID), under);
        }
    }

    @Test
    void itIsNotADevItem() throws IOException {
        List<String> listed = CatalogueListing.of(CatalogueShippedContent.gear()).stream().map(e -> e.id()).toList();
        assertTrue(listed.contains("short_bow"), "CONTROL");
        assertTrue(listed.contains(ID), "listed, so not a dev item");
        List<String> file = Files.readAllLines(CONTENT.resolve("weapons").resolve(ID + ".yml"), StandardCharsets.UTF_8);
        assertTrue(file.contains("id: " + ID), "CONTROL: the file was read");
        assertTrue(file.stream().noneMatch(l -> l.startsWith("dev_item:")));
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    private static List<List<String>> pools(String id) {
        var roster = EnchantRollItems.roster(ManaNecklaceContentTest.shippedEnchants().all());
        WeaponDefinition w = weapon(id);
        EnchantRoll.Has has = ShippedDurability.has(w);
        GearClass c = GearItems.gearClassOf(w);
        return List.of(ids(EnchantRoll.weaponPoolFor(id, has, c, roster)), ids(EnchantRoll.uniquePoolFor(w.gearElement(), has, c, roster)),
                ids(EnchantRoll.normalPoolFor(has, c, roster)));
    }

    /** What it rolls is what the Short Bow rolls, Deft Hands among it; and like every weapon it never wears. */
    @Test
    void itRollsWhatTheShortBowRollsAndNeverWears() {
        assertEquals(pools("short_bow"), pools(ID));
        assertTrue(pools(ID).get(2).contains("deft_hands"), pools(ID).toString());
        assertTrue(GearItems.unbreakable(weapon(ID)));
        assertEquals(0, ShippedDurability.maxOf(weapon(ID)));
        assertEquals(List.of(List.of(), List.of("kinetic_tremors"), List.of("deft_hands", "looting", "power")), pools(ID));
        // Ben: "Deft Hands on a bow: +1/2/3 arrows a second." The golden tooltips render no Deft Hands line, so it is read here.
        List<String> deft = new ArrayList<>();
        for (int level = 1; level <= 3; level++) {
            deft.add(EnchantEffectLine.bare(DeftHandsBowRefillTest.shipped(), level, GearItems.gearClassOf(weapon(ID)), id -> Optional.empty(),
                    weapon(ID).ranger().orElseThrow().type()));
        }
        assertEquals(List.of("+1 Arrow a Second", "+2 Arrows a Second", "+3 Arrows a Second"), deft);
    }
}
