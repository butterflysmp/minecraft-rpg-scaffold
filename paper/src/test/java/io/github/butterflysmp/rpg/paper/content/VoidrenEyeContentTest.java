package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonRide;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.summon.RideableWeapons;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * THE VOIDREN EYE, AS SHIPPED (the seat's brief R2, 2026-12-18). Ben: "I also want to bring the Voidren Eye set bonus from
 * the Voidren set into it's own summoner weapon. 1. Not ridable 2. Small about an 8th of a block tall". Every number is
 * read through the REAL loaders on the shipped files; the summon's own numbers are {@code SummonLoaderWatcherTest}'s, its
 * decisions core's ({@code SummonWatcherTest}).
 */
class VoidrenEyeContentTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final String EYE = "voidren_eye";
    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getLogger("VoidrenEyeContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static SummonRegistry summons() {
        List<String> warnings = new ArrayList<>();
        SummonRegistry r = new SummonLoader(capturing(warnings), Set.of("wolf", "blaze", "iron_golem", "guardian")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
        assertEquals(List.of(), warnings, "the shipped summons load clean");
        return r;
    }

    private static WeaponRegistry weapons() {
        List<String> warnings = new ArrayList<>();
        SummonRegistry s = summons();
        WeaponRegistry w = new WeaponLoader(capturing(warnings), id -> s.find(id).isPresent())
                .loadAll(CONTENT.resolve("weapons").toFile());
        assertEquals(List.of(), warnings, "the shipped weapons load clean, every summon id they name known");
        return w;
    }

    private static WeaponDefinition eye() {
        return weapons().find(EYE).orElseThrow();
    }

    /** Every authored value of the weapon file. Mutation: any one of them moved in the file. */
    @Test
    void theWeaponAsAuthored() {
        WeaponDefinition w = eye();
        assertEquals("Voidren Eye", w.displayName());
        // RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3, "A quick fix for update 4, Voidren Eye should be
        // Epic rarity."): was RARE, "SEAT PLACEHOLDER 2026-12-18: the old set's rarity".
        assertEquals(Rarity.EPIC, w.rarity(), "Ben's ruling, 2026-12-18");
        assertEquals("void", w.element());
        assertEquals(WeaponClass.SUMMONER, w.weaponClass());
        assertEquals("popped_chorus_fruit", w.material(), "SEAT PLACEHOLDER 2026-12-18");
        assertEquals(List.of(), w.flavor(), "FLAIR LINES ARE BEN'S ALONE: none");
        assertEquals(Optional.empty(), w.craftResult(), "not craftable");
        assertEquals(List.of("right_click"), w.triggers().stream().map(t -> t.input()).toList(),
                "a right click alone: NO left_click, no Mark (Ben: 'Only mobs attacking me')");
        AbilityDefinition a = w.triggers().getFirst().ability();
        assertEquals("Summon Voidren Eye", a.displayName(), "SEAT PLACEHOLDER 2026-12-18");
        assertEquals(400, a.cooldownTicks(), "the Blaze Lantern's");
        assertEquals("mana", a.cost().resourceId());
        assertEquals(60.0, a.cost().amount(), 0.0, "the Blaze Lantern's");
        assertEquals(new CastSpec.Summon("voidren_eye_guardian"), a.cast());
        assertEquals(List.of(
                "Summons a small eye that circles you: 160 health.",
                "Every 3s it beams the closest mob attacking you or",
                "your party for 44 void damage (x gear score / 100)",
                "and throws it back. Recast to summon it anew."), a.description(), "SEAT PLACEHOLDERS 2026-12-18");
    }

    /** The tooltip's numbers are the summon file's: 160 health, 44 damage, 60 ticks = 3s. */
    @Test
    void theDescriptionsNumbersAreTheSummonFiles() {
        SummonDefinition s = summons().find("voidren_eye_guardian").orElseThrow();
        assertEquals(160.0, s.health(), 0.0);
        assertEquals(44.0, s.damage(), 0.0);
        assertEquals(60, s.watcher().beamEveryTicks());
        assertEquals(3.0, s.watcher().beamEveryTicks() / 20.0, 0.0, "3s");
    }

    /** NOT RIDABLE: no ride, so the empty-hand right click on it has no verdict at all (no mount, no line). */
    @Test
    void notRidable_theEmptyHandRightClickHasNoVerdict_andTheWeaponDoesNotRide() {
        SummonRegistry s = summons();
        SummonDefinition def = s.find("voidren_eye_guardian").orElseThrow();
        assertEquals(Optional.empty(), SummonRide.rideOf(def));
        SummonRide.Ask best = new SummonRide.Ask(true, true, false, false, false, true, false);
        assertEquals(Optional.empty(), SummonRide.verdict(SummonRide.rideOf(def), best),
                "the owner, an empty hand, standing, the body free and alive: still no verdict");
        assertTrue(SummonRide.verdict(SummonRide.rideOf(s.find("bone_whistle_wolf").orElseThrow()), best).isPresent(),
                "CONTROL: the same ask on the wolf has a verdict");
        assertFalse(RideableWeapons.rides(eye(), s::find), "the weapon does not ride");
        assertTrue(RideableWeapons.rides(weapons().find("bone_whistle").orElseThrow(), s::find), "CONTROL: the whistle rides");
    }

    /**
     * Over every slot of the Eye, with production's ride quantity ({@code ShippedRides}): Soul Bond is never offered;
     * Empower and Thick Skin are; Unbreaking is not (popped chorus fruit has no durability).
     */
    @Test
    void soulBondCannotRoll_empowerAndThickSkinCan() {
        WeaponDefinition w = eye();
        var rides = ShippedRides.over(weapons());
        List<String> ws = new ArrayList<>();
        var roster = EnchantRollItems.roster(
                EnchantLoader.withWeapons(capturing(ws), ELEMENTS::contains, weapons()::find, false)
                        .withTools(ShippedTools.ids()).loadAll(CONTENT.resolve("enchants").toFile()).all());
        Set<String> offered = new TreeSet<>();
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(), ShippedDurability.has(w, rides),
                    GearClass.of(w.weaponClass()), roster).forEach(r -> offered.add(r.enchantId()));
        }
        assertEquals(new TreeSet<>(List.of("empower", "thick_skin")), offered);
        Set<String> whistle = new TreeSet<>();
        WeaponDefinition bw = weapons().find("bone_whistle").orElseThrow();
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(bw), bw.gearElement(), ShippedDurability.has(bw, rides),
                    GearClass.of(bw.weaponClass()), roster).forEach(r -> whistle.add(r.enchantId()));
        }
        assertTrue(whistle.contains("soul_bond"), "CONTROL: the same walk offers Soul Bond on the whistle: " + whistle);
    }

    /**
     * No recipe names it, and it joins EXACTLY the dragon's source and no other. RESTATED 2026-12-18 (F11, the reward):
     * was "no loot file, and no recipe, names it" (assertFalse over every loot and recipe file's whole text); Ben gave it
     * as a reward item in his own words, so it now joins the dragon_fight source's rare pool, exact to exact.
     * RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): the rare pool became the epic pool; was the line
     * "rare: [voidren_eye]".
     */
    @Test
    void itIsInNoLootPoolAndNoRecipe() throws IOException {
        assertEquals(List.of("epic: [knell_beam, whisper_of_the_void, voidren_eye, skreel_spear]"),   // RESTATED 2026-12-18 (K1: + skreel_spear)
                ShippedLootPools.nonCommentLinesNaming("loot", EYE), "one loot line names it: the dragon's epic pool");
        assertEquals(List.of("dragon_fight"), ShippedLootPools.sourcesNaming(EYE),
                "it joins exactly the dragon's source and no other, dev sources counted");
        int read = 0;
        for (String dir : List.of("recipes")) {
            Path root = CONTENT.resolve(dir);
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> files = Files.walk(root)) {
                for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                    read++;
                    assertFalse(Files.readString(p, StandardCharsets.UTF_8).contains(EYE), p.toString());
                }
            }
        }
        assertTrue(read > 0, "CONTROL: the walk read some loot or recipe file");
        assertTrue(Files.readString(CONTENT.resolve("loot").resolve("cascade.yml"), StandardCharsets.UTF_8).contains("bow"),
                "CONTROL: the needle finds a weapon a loot file does name");
    }

    /** Its material is no other item's: popped_chorus_fruit appears in its own file alone, across all content. */
    @Test
    void itsMaterialIsNoOtherItems() throws IOException {
        List<String> naming = new ArrayList<>();
        int read = 0;
        try (Stream<Path> files = Files.walk(CONTENT)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                read++;
                if (Files.readString(p, StandardCharsets.UTF_8).contains("popped_chorus_fruit")) naming.add(p.getFileName().toString());
            }
        }
        assertTrue(read > 100, "CONTROL: the walk read the content");
        assertEquals(List.of("voidren_eye.yml"), naming);
    }

    /** A weapon is a single item at the SOURCE: the mint caps every weapon at 1, and nothing here bypasses it. */
    @Test
    void theMintCapsItAtOne() throws IOException {
        String mint = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon",
                "WeaponItems.java"), StandardCharsets.UTF_8);
        assertTrue(mint.contains("            meta.setMaxStackSize(1);"), "WeaponItems.mint caps every weapon, this one included");
    }
}
