package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.HazedPlayers;
import io.github.butterflysmp.rpg.core.combat.Hazes;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.enchant.BaseDamageEnchants;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.haze.HazeItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HAZE ON SHIPPED CONTENT (the seat's brief of 2026-12-23, H1, H4, H5 and H6), as the production loader reads it. */
class HazeContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("HazeContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static File dir(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private static WeaponRegistry weapons() {
        return new WeaponLoader(quiet(new ArrayList<>())).loadAll(dir("weapons"));
    }

    private static EnchantRegistry enchants(WeaponRegistry weapons, File from, List<String> warnings) {
        return EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons::find, false).loadAll(from);
    }

    private static EnchantRegistry shipped() {
        return enchants(weapons(), dir("enchants"), new ArrayList<>());
    }

    private static EnchantState one(int level, int active) {
        return new EnchantState(List.of(new EnchantSlot(List.of(new EnchantCandidate("haze", level)), active)));
    }

    // --- H1 -----------------------------------------------------------------------------------------------------------------

    @Test
    void h1_theFileLoadsAsWritten() throws IOException {
        EnchantDefinition d = shipped().find("haze").orElseThrow();
        assertEquals("Haze", d.displayName());
        assertEquals(EnchantEffect.HAZE, d.effect());
        assertEquals(GearClass.RANGER, d.gearClass());
        assertEquals("void", d.element());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(40, 60, 80), d.valueByLevel());
        assertEquals(new EnchantBehaviour.Haze(30), d.behaviour());
        assertTrue(d.weapons().isEmpty(), "an Elemental enchant names no weapon");
        int icons = 0;
        try (var files = Files.list(dir("enchants").toPath())) {
            for (Path f : files.toList()) {
                for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    if (line.matches("^icon:\\s*" + d.icon() + "(\\s.*)?$")) icons++;
                }
            }
        }
        assertEquals(1, icons, "the icon is a material no other enchant file uses");
    }

    /** ELIGIBILITY: the Elemental pool of exactly the two void ranger bows is [haze]; the void mage weapon's is unchanged. */
    @Test
    void h1_exactlyTheTwoVoidRangerWeaponsRollIt() {
        var roster = EnchantRollItems.roster(shipped().all());
        List<String> rolls = new ArrayList<>();
        int read = 0;
        for (WeaponDefinition w : weapons().all()) {
            read++;
            GearClass c = GearClass.of(w.weaponClass());
            for (int column = 0; column < 4; column++) {
                List<String> pool = EnchantRoll.poolForSlot(column, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        ShippedDurability.has(w), c, roster).stream().map(EnchantRoll.Rollable::enchantId).toList();
                if (w.id().equals("knell_beam") && column == 1) assertEquals(List.of(), pool, "knell_beam: unchanged");
                if (!pool.contains("haze")) continue;
                assertEquals(1, column, w.id() + ": the Elemental column");
                assertEquals(List.of("haze"), pool, w.id());
                rolls.add(w.id());
            }
        }
        assertEquals(List.of("dragons_plume", "whisper_of_the_void"), rolls.stream().sorted().toList());
        assertTrue(read > 40, "CONTROL: the shipped weapons were read: " + read);
    }

    /** One bad file in a folder of its own, through the production loader: refused, and the warning names it and the fault. */
    private static String refusal(Path tmp, String from, String to) throws IOException {
        String good = Files.readString(dir("enchants").toPath().resolve("haze.yml"), StandardCharsets.UTF_8).replace("\r", "");
        String body = good.lines().filter(l -> !l.startsWith("#")).map(l -> l.replaceAll("\\s+#.*", ""))
                .collect(java.util.stream.Collectors.joining("\n")) + "\n";
        assertTrue(body.contains(from), "the edit finds its line: " + from);
        Files.writeString(tmp.resolve("haze.yml"), body);
        List<String> none = new ArrayList<>();
        assertTrue(enchants(weapons(), tmp.toFile(), none).find("haze").isPresent(), "CONTROL: unedited, it loads: " + none);
        Files.writeString(tmp.resolve("haze.yml"), body.replace(from, to));
        List<String> warnings = new ArrayList<>();
        assertFalse(enchants(weapons(), tmp.toFile(), warnings).find("haze").isPresent(), "refused");
        return String.join("\n", warnings);
    }

    @Test
    void h1_refusedWithoutItsBlock(@TempDir Path tmp) throws IOException {
        String w = refusal(tmp, "haze:\n  damage_percent: 30\n", "");
        assertTrue(w.contains("enchant 'haze'") && w.contains("requires its haze: block"), w);
    }

    @Test
    void h1_refusedWhenTheBonusIsNotAboveZero(@TempDir Path tmp) throws IOException {
        for (String bad : List.of("0", "-30")) {
            String w = refusal(tmp, "damage_percent: 30", "damage_percent: " + bad);
            assertTrue(w.contains("haze damage_percent must be above 0"), w);
        }
    }

    @Test
    void h1_refusedWhenAnyLevelsTicksAreNotAboveZero(@TempDir Path tmp) throws IOException {
        String zero = refusal(tmp, "[40, 60, 80]", "[40, 0, 80]");
        assertTrue(zero.contains("enchant 'haze'") && zero.contains("must be above 0, was 0 at level 2"), zero);
        String negative = refusal(tmp, "[40, 60, 80]", "[-1, 60, 80]");
        assertTrue(negative.contains("enchant 'haze'") && negative.contains("at level 1"), negative);
    }

    // --- H2 and H4: the item read, and the figures ------------------------------------------------------------------------------

    @Test
    void h2_theItemReadTakesTheActiveLevelOnly() {
        EnchantRegistry enchants = shipped();
        for (int level = 1; level <= 3; level++) {
            assertEquals(new Hazes.Held(level, 20 + 20 * level, 30), HazeItems.heldFrom(one(level, 0), enchants));
        }
        assertEquals(Hazes.Held.NONE, HazeItems.heldFrom(one(0, EnchantSlot.NONE), enchants), "locked");
        assertEquals(Hazes.Held.NONE, HazeItems.heldFrom(one(3, EnchantSlot.NONE), enchants), "bought, not active");
        assertEquals(Hazes.Held.NONE, HazeItems.heldFrom(EnchantState.empty(), enchants));
    }

    /**
     * haze.yml's and the PR body's figures, EXECUTED at gear score 100 through the functions a hit is priced by: one arrow at
     * full draw, bare, with the 30, and with Power III beside it (15 + 30 = 45, summed).
     */
    @Test
    void h1_theWeaponDamageOfOneArrow_withAndWithoutTheThirty() {
        double power = shipped().find("power").orElseThrow().valueByLevel().get(2);
        assertEquals(15.0, power);
        StringBuilder read = new StringBuilder();
        for (String id : List.of("whisper_of_the_void", "dragons_plume")) {
            WeaponDefinition w = weapons().find(id).orElseThrow();
            double base = BaseDamageEnchants.scaledBase(w.attackDamage(), 0, 100);
            UUID him = new UUID(0, 3);
            HazedPlayers hazed = new HazedPlayers();
            hazed.begin(him, Hazes.start(Hazes.Held.of(3, List.of(40, 60, 80), 30), 0, Optional.empty(), Optional.empty(),
                    List.of(), 0).state());
            Hazes.Held held = HazeItems.heldFrom(one(3, 0), shipped());
            read.append(id).append(' ').append(arrow(base, 0)).append(' ')
                    .append(arrow(base, Hazes.arm(hazed, held, shooter(him, base, 0)).caster().enchantDamagePercent())).append(' ')
                    .append(arrow(base, Hazes.arm(hazed, held, shooter(him, base, power)).caster().enchantDamagePercent()))
                    .append('\n');
        }
        assertEquals("whisper_of_the_void 40.0 52.0 58.0\ndragons_plume 34.0 44.2 49.3\n", read.toString());
    }

    private static double arrow(double base, double percent) {
        return HitDamage.dealt(HitDamage.hitBase(base, percent, 0.0), 1.0, 1.0);
    }

    private static CombatantSnapshot shooter(UUID id, double base, double percent) {
        return new CombatantSnapshot(id, Vec3.ZERO, 1.62, true, MobHostility.Side.PLAYER, 1.0, base, 0.0, percent, 1.0);
    }

    // --- H5 -----------------------------------------------------------------------------------------------------------------

    /**
     * BEN, 2026-12-23, asked whether copies players already hold gain Haze: "New weapons only". A held void ranger weapon at
     * the ladder's current step passes unchanged; and no EARLIER step adds it either (step 2 fills an empty Elemental column
     * by NAME, with Soul Siphon alone), whatever its real column pools now offer.
     */
    @Test
    void h5_aHeldPlumeOrWhisperNeverGainsHaze() {
        assertEquals(6, EnchantConversion.CURRENT_STEP, "the ladder is not extended");
        var roster = EnchantRollItems.roster(shipped().all());
        EnchantState held = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                new EnchantSlot(List.of(new EnchantCandidate("power", 2)), 0), EnchantSlot.empty()));
        for (String id : List.of("dragons_plume", "whisper_of_the_void")) {
            WeaponDefinition w = weapons().find(id).orElseThrow();
            // unbreakable = TRUE, as a real bow is (Ben, 2026-12-20): false would pass step 2 by and prove nothing.
            var gear = new EnchantConversion.Gear(false, true,
                    column -> EnchantRoll.poolForSlot(column, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                            ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster).stream()
                            .map(EnchantRoll.Rollable::enchantId).toList(), () -> 0.0);
            assertEquals(List.of("haze"), gear.poolOf().apply(1), "CONTROL: the pool does offer it");
            var now = EnchantConversion.convert(EnchantConversion.CURRENT_STEP, held, gear, () -> null);
            assertEquals(held, now.state(), id + " at the current step");
            assertFalse(now.changed(), id);
            for (int step = 1; step < EnchantConversion.CURRENT_STEP; step++) {
                assertEquals(EnchantSlot.empty(), EnchantConversion.convert(step, held, gear, () -> null).state().slots().get(1),
                        id + " from step " + step + ": its Elemental column stays empty");
            }
        }
    }

    // --- H6 -----------------------------------------------------------------------------------------------------------------

    @Test
    void h6_whatThePlayerReads() {
        EnchantDefinition d = shipped().find("haze").orElseThrow();
        for (int level = 1; level <= 3; level++) {
            assertEquals("Kills grant " + (level + 1) + "s of invisibility. Attacking ends it; that attack deals +30% damage.",
                    EnchantEffectLine.bare(d, level, GearClass.RANGER));
        }
    }
}
