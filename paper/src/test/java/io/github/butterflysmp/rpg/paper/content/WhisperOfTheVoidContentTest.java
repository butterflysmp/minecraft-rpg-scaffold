package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.VoidPulls;
import io.github.butterflysmp.rpg.core.shape.Implosion;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * THE WHISPER OF THE VOID AND VOIDPIERCER, AS SHIPPED (the seat's brief R1, 2026-12-18). Ben: "Default the void pull is 4
 * blocks and every 4th shot. Level 1 is 5 blocks, level 2 is 6 blocks and 3rd shot, level 3 is 7 blocks and 2nd shot",
 * and "Pull only". Every number is read through the REAL loaders on the shipped files; the shot itself is core's
 * ({@code WhisperVoidPullShotTest}), the victim rule core's ({@code DragVictimsTest}).
 */
class WhisperOfTheVoidContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final String WHISPER = "whisper_of_the_void";

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getLogger("WhisperOfTheVoidContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponRegistry weapons() {
        List<String> warnings = new ArrayList<>();
        var weapons = new WeaponLoader(capturing(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
        assertTrue(weapons.find(WHISPER).isPresent(), "CONTROL: the Whisper loaded: " + warnings);
        return weapons;
    }

    private static EnchantRegistry enchants(File dir, WeaponRegistry weapons, List<String> warnings) {
        return EnchantLoader.withWeapons(capturing(warnings), ELEMENTS::contains, weapons::find, false)
                .withTools(ShippedTools.ids()).loadAll(dir);
    }

    private static EnchantRegistry shipped() {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(CONTENT.resolve("enchants").toFile(), weapons(), warnings);
        assertTrue(r.find("voidpiercer").isPresent(), "voidpiercer loaded: " + warnings);
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("voidpiercer") || w.contains(WHISPER)).toList());
        return r;
    }

    private static WeaponDefinition whisper() {
        return weapons().find(WHISPER).orElseThrow();
    }

    // ========================================================================= THE WEAPON, NUMBER BY NUMBER

    /** Every authored number of the weapon file. Mutation: any one of them moved in the file. */
    @Test
    void theWeaponAsAuthored() {
        WeaponDefinition w = whisper();
        assertEquals("Whisper of the Void", w.displayName());
        assertEquals(Rarity.EPIC, w.rarity());
        assertEquals("void", w.element());
        assertEquals(WeaponClass.RANGER, w.weaponClass());
        assertEquals("BOW", w.ranger().orElseThrow().type().name());
        assertEquals("bow", w.material());
        assertEquals(40.0, w.attackDamage(), "SEAT PLACEHOLDER 2026-12-18: round(23 x 50 / 28.5) = round(40.3508...)");
        assertEquals(20, w.drawTicks());
        assertEquals(0, w.reloadTicks(), "RESTATED 2026-12-23 (Ben: \"Bows no longer reload.\"): it was 160");
        assertEquals(0, w.quiverSize(), "a bow: the player's quiver pays");
        assertEquals(List.of(), w.flavor(), "FLAIR LINES ARE BEN'S ALONE: none");
        assertEquals(java.util.Optional.empty(), w.craftResult(), "not craftable");
        assertEquals(List.of("draw"), w.triggers().stream().map(t -> t.input()).toList());
        var draw = w.triggers().getFirst().ability();
        assertEquals("whisper_of_the_void/draw", draw.id(), "the source VoidPulls.inForce matches a level's weapon by");
        CastSpec.Projectile p = assertInstanceOf(CastSpec.Projectile.class, draw.cast());
        assertEquals(3.0, p.speed());
        assertEquals(0.05, p.gravity());
        assertEquals(0.99, p.drag());
        assertEquals(120, p.maxLifetimeTicks());
        assertEquals("arrow", p.body());
        assertEquals(List.of(
                new EffectSpec.WeaponDamage("void", 1.0),
                new EffectSpec.Knockback(0.1),
                new EffectSpec.ShotPull(4, new Implosion(4.0, Implosion.Falloff.VANILLA_EXPLOSION, 0.0, 0.0,
                        Implosion.Resistance.EXPLOSION_KNOCKBACK, 20, 0.33), "void_implosion")), draw.onHit());
    }

    /** Its draw, flight, store and reload are the plain Bow's, line for line (the brief: "exactly as bow.yml"). */
    @Test
    void theDrawAndFlightAreThePlainBows() {
        WeaponRegistry all = weapons();
        WeaponDefinition bow = all.find("bow").orElseThrow();
        WeaponDefinition w = all.find(WHISPER).orElseThrow();
        assertEquals(bow.triggers().getFirst().ability().cast(), w.triggers().getFirst().ability().cast());
        assertEquals(bow.drawTicks(), w.drawTicks());
        assertEquals(bow.reloadTicks(), w.reloadTicks());   // 0 on both since 2026-12-23
        assertEquals(bow.roundStore(), w.roundStore());
        assertEquals(bow.triggers().getFirst().ability().onHit().get(1), w.triggers().getFirst().ability().onHit().get(1),
                "the knockback: the Bow's 0.1");
    }

    // ========================================================================= THE ENCHANT, AND BEN'S TABLE

    /** Voidpiercer as authored. Mutation: a list entry moved, the weapon renamed, guaranteed dropped. */
    @Test
    void theEnchantAsAuthored() {
        EnchantDefinition d = shipped().find("voidpiercer").orElseThrow();
        assertEquals("Voidpiercer", d.displayName());
        assertEquals(EnchantEffect.VOID_PULL, d.effect());
        assertEquals(WHISPER, d.weapon());
        assertEquals(List.of(WHISPER), d.weapons());
        assertTrue(d.guaranteed());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(), d.valueByLevel(), "a behaviour: no top-level curve");
        assertEquals(new EnchantBehaviour.VoidPull(WHISPER, List.of(5.0, 6.0, 7.0), List.of(4, 3, 2)), d.behaviour());
    }

    /**
     * BEN'S TABLE, CELL BY CELL, through the real loaders and the ONE place that picks the row (VoidPulls.inForce): none
     * 4 / 4th, I 5 / 4th, II 6 / 3rd, III 7 / 2nd. Mutation: the default row ignored; a level's reach read one row off.
     */
    @Test
    void bensTableThroughTheShippedFiles() {
        WeaponDefinition w = whisper();
        var draw = w.triggers().getFirst().ability();
        EffectSpec.ShotPull authored = VoidPulls.authored(draw.onHit()).orElseThrow();
        EnchantDefinition d = shipped().find("voidpiercer").orElseThrow();
        List<String> rows = new ArrayList<>();
        rows.add(row(VoidPulls.inForce(authored, draw.id(), List.of())));
        for (int level = 1; level <= 3; level++) {
            rows.add(row(VoidPulls.inForce(authored, draw.id(), List.of(new ActiveBehaviour(d.id(), level, d.behaviour())))));
        }
        assertEquals(List.of("level 0: reach 4.0 every 4", "level 1: reach 5.0 every 4", "level 2: reach 6.0 every 3",
                "level 3: reach 7.0 every 2"), rows);
    }

    private static String row(VoidPulls.InForce f) {
        return "level " + f.level() + ": reach " + f.reach() + " every " + f.every();
    }

    /** The player's line at each level, exactly. WORDING: SEAT PLACEHOLDER 2026-12-18. */
    @Test
    void itsLineAtEachLevel() {
        EnchantDefinition d = shipped().find("voidpiercer").orElseThrow();
        assertEquals("Every 4th arrow places a void pull at its target's feet, reaching 5 blocks",
                EnchantEffectLine.bare(d, 1, GearClass.RANGER));
        assertEquals("Every 3rd arrow places a void pull at its target's feet, reaching 6 blocks",
                EnchantEffectLine.bare(d, 2, GearClass.RANGER));
        assertEquals("Every 2nd arrow places a void pull at its target's feet, reaching 7 blocks",
                EnchantEffectLine.bare(d, 3, GearClass.RANGER));
    }

    // ========================================================================= WHERE IT CAN ROLL, AND WHERE THE BOW COMES FROM

    /** Over EVERY shipped weapon and every slot: Voidpiercer is offered on the Whisper's weapon slot, and nowhere else. */
    @Test
    void itRollsOnTheWhisperAloneInTheWeaponSlot() {
        var roster = EnchantRollItems.roster(shipped().all());
        Set<String> rolls = new TreeSet<>();
        int asked = 0;
        WeaponRegistry all = weapons();
        for (WeaponDefinition w : all.all()) {
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                asked++;
                boolean in = EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster)
                        .stream().anyMatch(r -> r.enchantId().equals("voidpiercer"));
                if (in) {
                    assertEquals(EnchantRoll.WEAPON_SLOT, slot, w.id() + " offers it outside the weapon slot");
                    rolls.add(w.id());
                }
            }
        }
        assertEquals(Set.of(WHISPER), rolls);
        assertEquals(all.size() * EnchantRoll.SLOTS, asked, "CONTROL: every shipped weapon's every slot was asked");
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49
        assertEquals(49, all.size(), "ls content/weapons/*.yml | wc -l = 49 (RESTATED 2026-12-22: 44 -> 45, + beehive; RESTATED 2026-12-19: 45 -> 44, - voidren_eye, deleted; RESTATED 2026-12-18, K1: 44 -> 45, + skreel_spear; RESTATED 2026-12-18, R2: 43 -> 44, + voidren_eye)");
    }

    /**
     * No recipe names it, and it joins EXACTLY the dragon's source and no other. RESTATED 2026-12-18 (F11, the reward):
     * was "no loot file, and no recipe, names it" (assertFalse over every loot and recipe file's whole text); Ben gave it
     * as a reward item in his own words, so it now joins the dragon_fight source's epic pool, exact to exact.
     */
    @Test
    void itIsInNoLootPoolAndNoRecipe() throws IOException {
        int read = 0;
        for (String dir : List.of("recipes")) {
            Path root = CONTENT.resolve(dir);
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> files = Files.walk(root)) {
                for (Path p : files.filter(f -> f.toString().endsWith(".yml")).toList()) {
                    read++;
                    assertFalse(Files.readString(p, StandardCharsets.UTF_8).contains(WHISPER), p.toString());
                }
            }
        }
        assertTrue(read > 0, "CONTROL: the walk read some recipe file");
        // RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): the Eye joined this epic pool; was
        // "epic: [knell_beam, whisper_of_the_void]".
        assertEquals(List.of("epic: [knell_beam, whisper_of_the_void, skreel_spear]"),   // RESTATED 2026-12-18 (K1: + skreel_spear); RESTATED 2026-12-19: - voidren_eye, deleted
                ShippedLootPools.nonCommentLinesNaming("loot", WHISPER), "one loot line names it: the dragon's epic pool");
        assertEquals(List.of("dragon_fight"), ShippedLootPools.sourcesNaming(WHISPER),
                "it joins exactly the dragon's source and no other, dev sources counted");
        assertTrue(Files.readString(CONTENT.resolve("loot").resolve("cascade.yml"), StandardCharsets.UTF_8).contains("bow"),
                "CONTROL: the needle finds a weapon a loot file does name");
    }

    /** A weapon is a single item at the SOURCE: the mint caps every weapon at 1, and nothing here bypasses it. */
    @Test
    void theMintCapsItAtOne() throws IOException {
        String mint = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon",
                "WeaponItems.java"), StandardCharsets.UTF_8);
        assertTrue(mint.contains("            meta.setMaxStackSize(1);"), "WeaponItems.mint caps every weapon, this one included");
    }

    // ========================================================================= THE LOADER'S REFUSALS, BY NAME

    @Test
    void theEnchantLoaderRefusesByName() throws IOException {
        Path dir = Files.createTempDirectory("voidpull");
        String base = "display_name: \"X\"\nmax_level: 3\neffect: void_pull\nclass: ranger\n";
        String good = "void_pull:\n  reach_by_level: [5, 6, 7]\n  every_by_level: [4, 3, 2]\n";
        Files.writeString(dir.resolve("ok.yml"), base + "weapon: " + WHISPER + "\n" + good);                         // CONTROL
        Files.writeString(dir.resolve("noweapon.yml"), base + good);
        Files.writeString(dir.resolve("short.yml"), base + "weapon: " + WHISPER
                + "\nvoid_pull:\n  reach_by_level: [5, 6]\n  every_by_level: [4, 3]\n");
        Files.writeString(dir.resolve("uneven.yml"), base + "weapon: " + WHISPER
                + "\nvoid_pull:\n  reach_by_level: [5, 6, 7]\n  every_by_level: [4, 3]\n");
        Files.writeString(dir.resolve("zeroreach.yml"), base + "weapon: " + WHISPER
                + "\nvoid_pull:\n  reach_by_level: [5, 0, 7]\n  every_by_level: [4, 3, 2]\n");
        Files.writeString(dir.resolve("zeroevery.yml"), base + "weapon: " + WHISPER
                + "\nvoid_pull:\n  reach_by_level: [5, 6, 7]\n  every_by_level: [4, 3, 0]\n");
        Files.writeString(dir.resolve("fraction.yml"), base + "weapon: " + WHISPER
                + "\nvoid_pull:\n  reach_by_level: [5, 6, 7]\n  every_by_level: [4, 2.5, 2]\n");
        Files.writeString(dir.resolve("nopull.yml"), base + "weapon: bow\n" + good);   // a weapon that authors no void_pull
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = enchants(dir.toFile(), weapons(), warnings);
        warnings.forEach(w -> System.out.println("VOIDPULL REFUSAL " + w));
        assertTrue(r.find("ok").isPresent(), "CONTROL: the well-formed file loads: " + warnings);
        for (String refused : List.of("noweapon", "short", "uneven", "zeroreach", "zeroevery", "fraction", "nopull")) {
            assertTrue(r.find(refused).isEmpty(), refused + " was refused: " + warnings);
        }
        assertHas(warnings, "enchant 'noweapon' void_pull: changes one weapon's void pull, so the enchant must declare weapon: <id>");
        assertHas(warnings, "enchant 'short' declares max_level 3 but its void_pull: block has 2 levels; they must match");
        assertHas(warnings, "void_pull reach_by_level has 3 entries and every_by_level 2; one each per level");
        assertHas(warnings, "reach_by_level at level 2 must be above 0, was 0.0");
        assertHas(warnings, "every_by_level at level 3 must be 1 or more (every Nth arrow), was 0");
        assertHas(warnings, "'every_by_level' holds 2.5, which is not a whole number");
        assertHas(warnings, "enchant 'nopull' void_pull: weapon 'bow' authors no void_pull in its on_hit, so there is no pull"
                + " for a level to change");
    }

    private static void assertHas(List<String> warnings, String needle) {
        assertTrue(warnings.stream().anyMatch(w -> w.contains(needle)), "no warning holds '" + needle + "': " + warnings);
    }

    /** The weapon side's refusals: affects and damage by name, every below 1, a nested void_pull. */
    @Test
    void theWeaponLoaderRefusesByName() throws IOException {
        String shipped = Files.readString(CONTENT.resolve("weapons").resolve(WHISPER + ".yml"), StandardCharsets.UTF_8)
                .replace("\r", "");
        String needle = "        every: 4 ";
        assertEquals(1, shipped.split(needle, -1).length - 1, "CONTROL: the needle is in the shipped file once");
        Path dir = Files.createTempDirectory("whisper");
        Files.writeString(dir.resolve("ok.yml"), shipped.replace("id: " + WHISPER, "id: ok"));
        Files.writeString(dir.resolve("affects.yml"), shipped.replace("id: " + WHISPER, "id: affects")
                .replace(needle, "        affects: mobs\n" + needle));
        Files.writeString(dir.resolve("damage.yml"), shipped.replace("id: " + WHISPER, "id: damage")
                .replace(needle, "        damage: { amount: 2, element: void }\n" + needle));
        Files.writeString(dir.resolve("zero.yml"), shipped.replace("id: " + WHISPER, "id: zero").replace(needle, "        every: 0 "));
        List<String> warnings = new ArrayList<>();
        var r = new WeaponLoader(capturing(warnings)).loadAll(dir.toFile());
        warnings.forEach(w -> System.out.println("VOIDPULL WEAPON REFUSAL " + w));
        assertTrue(r.find("ok").isPresent(), "CONTROL: the shipped file, renamed, loads: " + warnings);
        assertTrue(r.find("affects").isEmpty() && r.find("damage").isEmpty() && r.find("zero").isEmpty(), warnings.toString());
        assertHas(warnings, "Effect 'void_pull' may not declare 'affects': it pulls hostile mobs only and deals no damage");
        assertHas(warnings, "Effect 'void_pull' may not declare 'damage': it pulls hostile mobs only and deals no damage");
        assertHas(warnings, "Effect 'void_pull' every must be 1 or more, got: 0");
    }

    /**
     * B3 (amendment 1 to R1, 2026-12-18): three more weapon-side refusals, each by its EXACT message (asserted as the
     * whole text after the loader's file prefix, with each message's token counted once). {@code every: 2.5} (the parser's
     * whole-number rule); a {@code void_pull} nested inside a burst (the parser's nesting rule); a {@code reach} of 0 and
     * of -1 (READ: the {@code Implosion} record refuses both, and that is the message; nothing new was written for it).
     */
    @Test
    void theWeaponLoaderRefusesAFractionANestingAndANonPositiveReach() throws IOException {
        String shipped = Files.readString(CONTENT.resolve("weapons").resolve(WHISPER + ".yml"), StandardCharsets.UTF_8)
                .replace("\r", "");
        String every = "        every: 4 ";
        String reach = "        reach: 4 ";
        String block = "      - type: void_pull\n";
        for (String needle : List.of(every, reach, block)) {
            assertEquals(1, shipped.split(java.util.regex.Pattern.quote(needle), -1).length - 1,
                    "CONTROL: '" + needle + "' is in the shipped file once");
        }
        int at = shipped.indexOf(block);
        assertEquals(shipped.length(), shipped.indexOf("\n", shipped.lastIndexOf("visual: void_implosion")) + 1,
                "CONTROL: the void_pull block is the file's last, so re-indenting its tail moves only it");
        String nested = shipped.substring(0, at) + "      - type: burst\n        radius: 2\n        effects:\n          - type: void_pull\n"
                + shipped.substring(at + block.length()).replaceAll("(?m)^(?=.)", "    ");
        Path dir = Files.createTempDirectory("whisper-b3");
        Files.writeString(dir.resolve("ok.yml"), shipped.replace("id: " + WHISPER, "id: ok"));
        Files.writeString(dir.resolve("fraction.yml"), shipped.replace("id: " + WHISPER, "id: fraction")
                .replace(every, "        every: 2.5 "));
        Files.writeString(dir.resolve("nested.yml"), nested.replace("id: " + WHISPER, "id: nested"));
        Files.writeString(dir.resolve("zeroreach.yml"), shipped.replace("id: " + WHISPER, "id: zeroreach")
                .replace(reach, "        reach: 0 "));
        Files.writeString(dir.resolve("negreach.yml"), shipped.replace("id: " + WHISPER, "id: negreach")
                .replace(reach, "        reach: -1 "));
        List<String> warnings = new ArrayList<>();
        var r = new WeaponLoader(capturing(warnings)).loadAll(dir.toFile());
        warnings.forEach(w -> System.out.println("VOIDPULL B3 REFUSAL " + w));
        assertTrue(r.find("ok").isPresent(), "CONTROL: the shipped file, renamed, loads: " + warnings);
        for (String refused : List.of("fraction", "nested", "zeroreach", "negreach")) {
            assertTrue(r.find(refused).isEmpty(), refused + " was refused: " + warnings);
        }
        assertEquals(5, warnings.size(), "one warning per refused file, the loader's summary, none for the control: "
                + warnings);
        assertTrue(warnings.contains("4 weapon file(s) were skipped. The server is still running, but that weapon is not"
                + " loaded."), warnings.toString());
        assertEndsWith(warnings, "fraction", "Effect 'void_pull' field 'every' must be a whole number, got: 2.5");
        assertEndsWith(warnings, "nested", "Effect 'void_pull' cannot be nested inside burst; it rides a weapon's own"
                + " projectile on_hit");
        assertEndsWith(warnings, "zeroreach", "implosion reach must be a positive number of blocks, was 0.0");
        assertEndsWith(warnings, "negreach", "implosion reach must be a positive number of blocks, was -1.0");
    }

    /** The one warning naming {@code file} ends with {@code message}, whole. */
    private static void assertEndsWith(List<String> warnings, String file, String message) {
        List<String> mine = warnings.stream().filter(w -> w.contains(file + ".yml")).toList();
        assertEquals(1, mine.size(), "exactly one warning names " + file + ".yml: " + warnings);
        assertTrue(mine.get(0).endsWith(message), "'" + mine.get(0) + "' ends with '" + message + "'");
    }
}
