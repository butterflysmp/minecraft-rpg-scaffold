package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SUMMONER WEAPONS' TOOLTIPS, WHOLE (the Summoner lore piece, 2026-12-21, L2 to L6 and L9): executed through the real
 * {@link WeaponItems#tooltip} (what {@code applyLore} writes) on the real content, loaded as the server loads it
 * ({@link WeaponLoader#resolving}, the summons first), line by line, at score 100 and at 150.
 */
class SummonerLoreTest {

    private static final Logger LOG = Logger.getLogger("SummonerLoreTest");
    static final String CONTENT = "src/main/resources/content/";

    static TrueTooltipsConsistencyTest.Content content() {
        return TrueTooltipsConsistencyTest.load();
    }

    static List<String> tooltip(TrueTooltipsConsistencyTest.Content c, String id, int score, EnchantState state) {
        WeaponDefinition w = c.weapons().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
        return TrueTooltipsConsistencyTest.plain(WeaponItems.tooltip(w, c.elements(), OptionalInt.empty(),
                OptionalInt.empty(), OptionalInt.of(score), state, c.enchants()));
    }

    // RESTATED 2026-12-22 (the Fireball enchant, W7): the bare Lantern prints no Fireball block (it needs the enchant active,
    // SummonLoreLines.shows); the block, at the enchant's level II, is BLAZE_100_FIREBALL below. BLAZE_100 carried it.
    static final List<String> BLAZE_100 = List.of(
            "Gear Score: 100",
            "Fire",
            "",
            "Summon Health: 160",
            "Summon Damage: 30 x 3",
            "Attack Speed: 2.5s",
            "",
            "Kindle the Blaze Right-Click",
            "Summons a blaze that fights beside you.",
            "Cooldown: 20.0s | Mana Cost: 60",
            "",
            "Mark Left-Click",
            "Your blaze attacks the mob you point at.",
            "",
            "Something small and bright keeps watch inside.",
            "",
            "Uncommon Summoner Weapon");

    /** The Lantern at 100 with Fireball II active (its enchant line taken out): the riding block, the level's 60. */
    static final List<String> BLAZE_100_FIREBALL = withFireballBlock(BLAZE_100, "Summoner Damage: 60", "Cooldown: 5.0s");

    static List<String> withFireballBlock(List<String> base, String damage, String cooldown) {
        List<String> out = new ArrayList<>(base);
        out.addAll(out.indexOf("Something small and bright keeps watch inside."),
                List.of("Fireball Left Click (Riding)", "Hurls a fireball where you look.", damage, cooldown, ""));
        return out;
    }

    static final List<String> WHISTLE_100 = List.of(
            "Gear Score: 100",
            "Kinetic",
            "",
            "Summon Health: 160",
            "Summon Damage: 23",
            "Attack Speed: 2.0s",
            "",
            "Call the Wolf Right-Click",
            "Summons a wolf that fights beside you.",
            "Cooldown: 20.0s | Mana Cost: 40",
            "",
            "Sic Left-Click",
            "Your wolf attacks the mob you point at.",
            "",
            "Bite Left Click (Riding)",
            "Your wolf bites in front of it.",
            "",
            "Leap Jump (Riding)",
            "Your wolf leaps forward.",
            "",
            "Old bone, older loyalty.",
            "",
            "Common Summoner Weapon");

    static final List<String> GOLEM_100 = List.of(
            "Gear Score: 100",
            "Kinetic",
            "",
            "Summon Health: 320",
            "Summon Damage: 50",
            "Attack Speed: 1.0s",
            "Bolt Damage: 25",
            "Bolt Attack Speed: 3.0s",
            "",
            "Raise the Golem Right-Click",
            "Summons a small iron golem that fights beside you.",
            "Its strikes knock mobs into the air.",
            "Cooldown: 20.0s | Mana Cost: 45",
            "",
            "Charge Left-Click",
            "Sends your golem at the mob you point at.",
            "",
            "Plant iron, reap a guardian.",
            "",
            "Common Summoner Weapon");

    @Test
    void theThreeTooltipsAtScore100() {
        var c = content();
        assertEquals(BLAZE_100, tooltip(c, "blaze_lantern", 100, EnchantState.empty()));
        assertEquals(BLAZE_100_FIREBALL, withoutEnchantLines(tooltip(c, "blaze_lantern", 100,
                TrueTooltipsConsistencyTest.activeAt("fireball", 2))), "W7: Fireball II active, the block at 60");
        assertEquals(withFireballBlock(BLAZE_100, "Summoner Damage: 40", "Cooldown: 5.0s"), withoutEnchantLines(tooltip(c,
                "blaze_lantern", 100, TrueTooltipsConsistencyTest.activeAt("fireball", 1))), "W7: Fireball I, 40");
        assertEquals(withFireballBlock(BLAZE_100, "Summoner Damage: 80", "Cooldown: 5.0s"), withoutEnchantLines(tooltip(c,
                "blaze_lantern", 100, TrueTooltipsConsistencyTest.activeAt("fireball", 3))), "W7: Fireball III, 80");
        assertEquals(BLAZE_100, withoutEnchantLines(tooltip(c, "blaze_lantern", 100,
                EnchantState.empty().addCandidate(0, "fireball"))), "W7: offered and locked (level 0, not active): no block");
        assertEquals(WHISTLE_100, tooltip(c, "bone_whistle", 100, EnchantState.empty()));
        assertEquals(GOLEM_100, tooltip(c, "mini_golem_seeds", 100, EnchantState.empty()));
    }

    /** At 150 every health and damage figure is x 1.5 (Summon.cast's arithmetic); no speed and no text moves. */
    @Test
    void theThreeTooltipsAtScore150() {
        var c = content();
        // RESTATED 2026-12-22 (W7): the bare Lantern has no fireball row; with Fireball II it reads 60 x 1.5 = 90.
        assertEquals(swap(BLAZE_100, "Gear Score: 150", "Summon Health: 240", "Summon Damage: 45 x 3"),
                tooltip(c, "blaze_lantern", 150, EnchantState.empty()));
        assertEquals(swap(BLAZE_100_FIREBALL, "Gear Score: 150", "Summon Health: 240", "Summon Damage: 45 x 3",
                        "Summoner Damage: 90"),
                withoutEnchantLines(tooltip(c, "blaze_lantern", 150, TrueTooltipsConsistencyTest.activeAt("fireball", 2))));
        assertEquals(swap(WHISTLE_100, "Gear Score: 150", "Summon Health: 240", "Summon Damage: 34.5"),
                tooltip(c, "bone_whistle", 150, EnchantState.empty()));
        assertEquals(swap(GOLEM_100, "Gear Score: 150", "Summon Health: 480", "Summon Damage: 75", "Bolt Damage: 37.5"),
                tooltip(c, "mini_golem_seeds", 150, EnchantState.empty()));
    }

    /**
     * L4: the item's Empower and Thick Skin are in the figures as the cast puts them (SummonEnchantItems.atCast,
     * Summon.cast): Empower III (15%) on damage and the fireball, Thick Skin III (60%) on health.
     */
    @Test
    void empowerAndThickSkinAreInTheStatLines() {
        var c = content();
        // 30 x 1.15 = 34.5. RESTATED 2026-12-22 (W7): Empower alone shows no fireball row (no Fireball enchant); it read
        // swap(BLAZE_100, "Summon Damage: 34.5 x 3", "Summoner Damage: 69"). Fireball II with Empower III, 60 x 1.15 = 69:
        EnchantState both = new EnchantState(List.of(io.github.butterflysmp.rpg.core.enchant.EnchantSlot.empty(),
                io.github.butterflysmp.rpg.core.enchant.EnchantSlot.empty(), io.github.butterflysmp.rpg.core.enchant.EnchantSlot.empty()))
                .addCandidate(0, "fireball").withLevel(0, 0, 2).withActive(0, 0)
                .addCandidate(2, "empower").withLevel(2, 0, 3).withActive(2, 0);
        List<String> bothLore = tooltip(c, "blaze_lantern", 100, both);
        assertTrue(bothLore.contains("Summoner Damage: 69"), "W4/W7: Fireball II x Empower III: " + bothLore);
        assertTrue(bothLore.contains("Summon Damage: 34.5 x 3"), bothLore.toString());
        assertEquals(swap(BLAZE_100, "Summon Damage: 34.5 x 3"),
                withoutEnchantLines(tooltip(c, "blaze_lantern", 100, TrueTooltipsConsistencyTest.activeAt("empower", 3))));
        // 320 x 1.6 = 512.
        assertEquals(swap(GOLEM_100, "Summon Health: 512"),
                withoutEnchantLines(tooltip(c, "mini_golem_seeds", 100, TrueTooltipsConsistencyTest.activeAt("thick_skin", 3))));
    }

    /**
     * L3: no stat number is typed. The same weapon file, its summon file edited to other numbers, renders the edited
     * numbers: health 200, damage 40, a burst of 2 every 60 ticks, a fireball of 70 every 120.
     */
    @Test
    void theStatLinesAreTheSummonFilesNumbers() throws IOException {
        Path dir = Files.createTempDirectory("sl-summons");
        String yml = Files.readString(Path.of(CONTENT, "summons", "blaze_lantern_blaze.yml"), StandardCharsets.UTF_8);
        String edited = yml.replaceFirst("(?m)^health: 160 ", "health: 200 ").replaceFirst("(?m)^damage: 30 ", "damage: 40 ")
                .replaceFirst("(?m)^burst_shots: 3 ", "burst_shots: 2 ")
                .replaceFirst("(?m)^burst_every_ticks: 50 ", "burst_every_ticks: 60 ")
                .replaceFirst("(?m)^    cooldown_ticks: 100 ", "    cooldown_ticks: 120 ");
        // RESTATED 2026-12-22 (W2): five edits; the fireball's damage left the file (the enchant's level prices it). It was six,
        // with "    damage: 60 " -> "    damage: 70 " and "Summoner Damage: 70" below.
        assertEquals(5, countDiffering(yml, edited), "CONTROL: all five edits landed");
        Files.writeString(dir.resolve("blaze_lantern_blaze.yml"), edited, StandardCharsets.UTF_8);
        var summons = new SummonLoader(LOG, key -> true).loadAll(dir.toFile());
        var weapons = WeaponLoader.resolving(LOG, summons::find).loadAll(new File(CONTENT, "weapons"));
        WeaponDefinition w = weapons.find("blaze_lantern").orElseThrow();
        var c = content();
        List<String> lore = TrueTooltipsConsistencyTest.plain(WeaponItems.tooltip(w, c.elements(), OptionalInt.empty(),
                OptionalInt.empty(), OptionalInt.of(100), TrueTooltipsConsistencyTest.activeAt("fireball", 2), c.enchants()));
        assertEquals(swap(BLAZE_100_FIREBALL, "Summon Health: 200", "Summon Damage: 40 x 2", "Attack Speed: 3.0s",
                "Cooldown: 5.0s=>Cooldown: 6.0s"), withoutEnchantLines(lore));
    }

    /** L1: every weapon that is not a summoner's casts no summon and carries no riding block, so nothing here reaches it. */
    @Test
    void onlyTheSummonerWeaponsCarryASummonOrARidingBlock() {
        var c = content();
        List<String> summoners = new ArrayList<>();
        for (WeaponDefinition w : c.weapons()) {
            if (w.summon().isPresent() || !w.riding().isEmpty()) summoners.add(w.id());
            if (w.weaponClass() != WeaponClass.SUMMONER) {
                assertTrue(w.summon().isEmpty() && w.riding().isEmpty(), w.id() + " is not a summoner's weapon");
            }
        }
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_totem
        assertEquals(List.of("beehive", "blaze_lantern", "bone_whistle", "mini_golem_seeds", "overgrown_totem"), summoners.stream().sorted().toList());   // RESTATED 2026-12-22: + beehive
    }

    /** L6: the three flair blocks are byte-equal to the base's (b2a420fc), copied here verbatim. */
    @Test
    void theFlairLinesAreUntouched() throws IOException {
        assertEquals(List.of("flavor:", "  - \"Something small and bright keeps watch inside.\"   # SEAT PLACEHOLDER 2026-12-01"),
                flavorBlock("blaze_lantern"));
        assertEquals(List.of("flavor:", "  - \"Old bone, older loyalty.\"                      # SEAT PLACEHOLDER"),
                flavorBlock("bone_whistle"));
        assertEquals(List.of("flavor:", "  - \"Plant iron, reap a guardian.\"                  # SEAT PLACEHOLDER 2026-12-01"),
                flavorBlock("mini_golem_seeds"));
    }

    /** The {@code flavor:} line and every list line under it, as the file holds them. */
    static List<String> flavorBlock(String id) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(CONTENT, "weapons", id + ".yml"), StandardCharsets.UTF_8);
        List<String> out = new ArrayList<>();
        boolean in = false;
        for (String line : lines) {
            if (line.equals("flavor:")) {
                in = true;
                out.add(line);
            } else if (in && line.startsWith("  - ")) {
                out.add(line);
            } else if (in) {
                break;
            }
        }
        return out;
    }

    /** {@code base} with each replacement put where the line of the same label stands (the label is before ": "). */
    static List<String> swap(List<String> base, String... replacements) {
        List<String> out = new ArrayList<>(base);
        for (String r : replacements) {
            if (r.contains("=>")) {
                int i = out.indexOf(r.substring(0, r.indexOf("=>")));
                if (i < 0) throw new IllegalArgumentException("no line " + r);
                out.set(i, r.substring(r.indexOf("=>") + 2));
                continue;
            }
            String label = r.substring(0, r.indexOf(": ") + 2);
            int at = -1;
            for (int i = 0; i < out.size(); i++) if (out.get(i).startsWith(label)) at = at < 0 ? i : at;
            if (at < 0) throw new IllegalArgumentException("no line labelled " + label);
            out.set(at, r);
        }
        return out;
    }

    /** The tooltip with the enchant-name lines the HEAD adds dropped: the lines between the element and the first blank. */
    static List<String> withoutEnchantLines(List<String> lore) {
        List<String> out = new ArrayList<>(lore.subList(0, 2));
        int blank = lore.indexOf("");
        out.addAll(lore.subList(blank, lore.size()));
        return out;
    }

    static int countDiffering(String a, String b) {
        String[] x = a.split("\n", -1);
        String[] y = b.split("\n", -1);
        int n = 0;
        for (int i = 0; i < x.length; i++) if (!x[i].equals(y[i])) n++;
        return n;
    }
}
