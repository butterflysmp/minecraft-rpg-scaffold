package io.github.butterflysmp.rpg.paper.build;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution.Equipped;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import io.github.butterflysmp.rpg.paper.content.ElementDefinition;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.PoolLoader;
import io.github.butterflysmp.rpg.paper.nexus.NexusItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The Ability Stone's name and lore (Ben, 2026-12-17): the Nexus Menu's gradient on its name, and each equipped ability
 * "in the same fashion abilities are on weapons".
 *
 * <p>Pure Adventure and plain-Java registries: no ItemStack, which throws without a running server (the limit
 * {@code StoneIdentityTest} records). So {@code mint} and {@code refreshLore} writing the name are pinned by reading
 * their source, as that test pins {@code isStone}.
 *
 * <p>Each line is serialised the way {@code GoldenLoreTest} does it: the text, the colour, and every decoration's
 * TRUE/FALSE/NOT_SET state, so a line that lost ITALIC=FALSE goes red.
 */
class StoneLoreTest {

    @TempDir
    Path dir;

    // ------------------------------------------------------------------ fixtures

    /** Tagged name (red), a two-line description and a mana cost: the full block. */
    private static final AbilityDefinition BOLT = new AbilityDefinition(
            "fixture_bolt", "<red>Fire Bolt</red>", "fire",
            60, new ResourceCost("mana", 40), new CastSpec.Projectile(1.6, 0.03, 100),
            List.of(new EffectSpec.Damage(12, "fire")),
            List.of("Hurl a bursting ember.", "It burns on landing."));

    /** Tagged name (dark purple), NO description, free: a header and a cadence only. */
    private static final AbilityDefinition STEP = new AbilityDefinition(
            "fixture_step", "<dark_purple>Void Step</dark_purple>", "void",
            100, ResourceCost.FREE, new CastSpec.Projectile(1.6, 0.03, 100),
            List.of(new EffectSpec.Damage(5, "void")), List.of());

    /** Untagged name, a strength cost: the ultimate. */
    private static final AbilityDefinition SUN = new AbilityDefinition(
            "fixture_sun", "Sunfall", "fire",
            7200, new ResourceCost("strength", 70), new CastSpec.Projectile(1.6, 0.03, 100),
            List.of(new EffectSpec.Damage(200, "fire")), List.of("The sky falls."));

    /** No aspect, no fragment: what {@code Stones.deriveFor} returns when nothing is slotted (its identity arm). */
    private static final UnaryOperator<AbilityDefinition> ID = UnaryOperator.identity();

    private static AbilityRegistry registry(AbilityDefinition... defs) {
        AbilityRegistry r = new AbilityRegistry();
        for (AbilityDefinition d : defs) r.register(d);
        return r;
    }

    private static List<String> describeAll(List<Component> lore) {
        return lore.stream().map(StoneLoreTest::describe).toList();
    }

    /** {@code GoldenLoreTest.describe}'s format, line for line. */
    private static String describe(Component c) {
        StringBuilder s = new StringBuilder();
        s.append('"').append(c instanceof TextComponent t ? t.content() : "").append('"');
        s.append(" color=").append(c.color() == null ? "-" : c.color().asHexString());
        for (TextDecoration d : TextDecoration.values()) {
            s.append(' ').append(d.name().charAt(0)).append('=');
            s.append(switch (c.decoration(d)) {
                case TRUE -> "T";
                case FALSE -> "F";
                case NOT_SET -> ".";
            });
        }
        if (!c.children().isEmpty()) {
            s.append(" [");
            for (Component child : c.children()) s.append(describe(child)).append(' ');
            s.append(']');
        }
        return s.toString();
    }

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    private static final String GOLD = "color=#FFAA00", YELLOW = "color=#FFFF55", GRAY = "color=#AAAAAA",
            DARK_GRAY = "color=#555555", RED = "color=#FF5555", OFF = " O=. B=. S=. U=. I=F";

    private static String line(String text, String color) {
        return "\"" + text + "\" " + color + OFF;
    }

    private static String header(String name, String nameColor, String label) {
        return line(name, nameColor) + " [" + line(" " + label, YELLOW) + " ]";
    }

    private static final String BLANK = "\"\" color=-" + OFF;

    // ------------------------------------------------------------------ the lore, whole

    @Test
    void noLoadoutIsTheOneGrayLine() {
        assertEquals(List.of(line("Choose a class and an element to use it.", GRAY)),
                describeAll(StoneItems.lore(Optional.empty(), false, registry(), ID)));
    }

    @Test
    void aFullLoadoutIsThreeWeaponStyleBlocks() {
        Equipped equipped = new Equipped("fixture_sun", "fixture_bolt", "fixture_step", false);
        assertEquals(List.of(
                header("Fire Bolt", GOLD, "Left-Click"),
                line("Hurl a bursting ember.", GRAY),
                line("It burns on landing.", GRAY),
                line("Cooldown: 3.0s | Mana Cost: 40", DARK_GRAY),
                BLANK,
                header("Void Step", GOLD, "Right-Click"),
                line("Cooldown: 5.0s", DARK_GRAY),
                BLANK,
                header("Sunfall", GOLD, "Q"),
                line("The sky falls.", GRAY),
                line("Cooldown: 360.0s | Strength Cost: 70", DARK_GRAY)
        ), describeAll(StoneItems.lore(Optional.of(equipped), false, registry(BOLT, STEP, SUN), ID)));
    }

    @Test
    void anEmptySlotAndAnUnknownIdKeepTheirWordsWithTheLabel() {
        Equipped equipped = new Equipped("no_such_ability", null, "fixture_step", false);
        assertEquals(List.of(
                header("(empty)", DARK_GRAY, "Left-Click"),
                BLANK,
                header("Void Step", GOLD, "Right-Click"),
                line("Cooldown: 5.0s", DARK_GRAY),
                BLANK,
                header("no_such_ability", RED, "Q")
        ), describeAll(StoneItems.lore(Optional.of(equipped), false, registry(STEP), ID)));
    }

    @Test
    void anUnavailableStoreEndsWithABlankAndTheRedLine() {
        Equipped equipped = new Equipped("fixture_sun", "fixture_bolt", "fixture_step", true);
        List<String> lore = describeAll(StoneItems.lore(Optional.of(equipped), true, registry(BOLT, STEP, SUN), ID));
        assertEquals(List.of(BLANK, line("Build unavailable -- casting the default.", RED)),
                lore.subList(lore.size() - 2, lore.size()));
        assertEquals(13, lore.size(), String.join("\n", lore));
        // The same lore without the notice, as its first eleven lines: the notice adds and moves nothing.
        assertEquals(describeAll(StoneItems.lore(Optional.of(equipped), false, registry(BOLT, STEP, SUN), ID)),
                lore.subList(0, 11));
    }

    // ------------------------------------------------------------------ the anti-drift test

    private static final ElementRegistry ELEMENTS = elements();

    private static ElementRegistry elements() {
        ElementRegistry r = new ElementRegistry();
        r.register(new ElementDefinition("fire", "<red>Fire</red>"));
        return r;
    }

    /** {@code def} bound to a fixture weapon's right-click, its only trigger, so its block is the only ability block. */
    private static List<Component> weaponBlock(AbilityDefinition def) {
        WeaponDefinition weapon = new WeaponDefinition("fixture_staff", "Fixture Staff", "fire", Rarity.RARE,
                WeaponClass.MAGE, "blaze_rod", 0.0, 0.0, SweepShare.NONE,
                List.of(new TriggerBinding("right_click", def)), List.of());
        List<Component> lore = WeaponLore.build(weapon, ELEMENTS);
        int start = -1;
        for (int i = 0; i < lore.size(); i++) {
            if (plain(lore.get(i)).startsWith(plain(Component.text(def.displayName())) + " Right-Click")) start = i;
        }
        assertTrue(start >= 0, "the weapon renders no block for " + def.displayName() + ": " + describeAll(lore));
        List<Component> block = new ArrayList<>();
        for (int i = start; i < lore.size() && !plain(lore.get(i)).isEmpty(); i++) block.add(lore.get(i));
        // The damage line is the weapon's alone (the seat's L4): drop it, and require that it was there to drop.
        int before = block.size();
        block.removeIf(c -> plain(c).startsWith("Magic Damage: "));
        assertEquals(before - 1, block.size(), "the fixture's weapon block has exactly one damage line: " + describeAll(block));
        return block;
    }

    @Test
    void aStoneBlockIsTheWeaponBlockLessItsDamageLine() {
        AbilityDefinition plainBolt = new AbilityDefinition(
                "fixture_bolt", "Fire Bolt", "fire",
                60, new ResourceCost("mana", 40), new CastSpec.Projectile(1.6, 0.03, 100),
                List.of(new EffectSpec.Damage(12, "fire")),
                List.of("Hurl a bursting ember.", "It burns on landing."));
        List<Component> stone = StoneItems.block("Right-Click", Optional.of("fixture_bolt"), registry(plainBolt), ID);
        assertEquals(weaponBlock(plainBolt), stone);
        assertEquals(4, stone.size(), "header, two description lines, cadence: " + describeAll(stone));
    }

    @Test
    void aTaggedStoneNameRendersAsTheWeaponRendersItsPlainText() {
        AbilityDefinition plainBolt = new AbilityDefinition(
                "fixture_bolt", "Fire Bolt", "fire",
                BOLT.cooldownTicks(), BOLT.cost(), BOLT.cast(), BOLT.onHit(), BOLT.description());
        List<Component> tagged = StoneItems.block("Right-Click", Optional.of("fixture_bolt"), registry(BOLT), ID);
        assertEquals(weaponBlock(plainBolt), tagged);
        assertEquals("Fire Bolt", ((TextComponent) tagged.get(0)).content(), "the tags are gone, the words kept");
    }

    // ------------------------------------------------------------------ shipped content

    private Path copyBundled(String folder) throws IOException, URISyntaxException {
        Path source = Path.of(getClass().getResource("/content/" + folder).toURI());
        Path target = dir.resolve(folder);
        Files.createDirectories(target);
        int copied = 0;
        try (Stream<Path> files = Files.list(source)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".yml")).toList()) {
                Files.copy(f, target.resolve(f.getFileName()));
                copied++;
            }
        }
        assertTrue(copied > 0, "no bundled " + folder + " found at " + source + ": the walk below would prove nothing");
        return target;
    }

    private static Logger quietLog() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private AbilityRegistry shippedAbilities() throws IOException, URISyntaxException {
        Path abilities = copyBundled("abilities");
        AbilityRegistry registry = new AbilityLoader(quietLog()).loadAll(abilities.toFile());
        long files;
        try (Stream<Path> s = Files.list(abilities)) { files = s.count(); }
        assertEquals(files, registry.size(), "every shipped ability loads");
        return registry;
    }

    private static Optional<String> targetLine(String folder, String id) {
        try (InputStream in = StoneLoreTest.class.getResourceAsStream("/content/" + folder + "/" + id + ".yml")) {
            if (in == null) return Optional.empty();
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (l.startsWith("target: ")) return Optional.of(l.substring("target: ".length()).strip());
            }
            return Optional.empty();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private PoolRegistry shippedPools() throws IOException, URISyntaxException {
        Path builds = copyBundled("builds");
        Function<String, Optional<String>> aspectTarget = id -> targetLine("aspects", id);
        Function<String, Optional<String>> fragmentTarget = id -> targetLine("fragments", id);
        PoolRegistry pools = new PoolLoader(quietLog()).loadAll(new File(builds.toString()),
                id -> StoneLoreTest.class.getResource("/content/abilities/" + id + ".yml") != null,
                id -> StoneLoreTest.class.getResource("/content/fragments/" + id + ".yml") != null,
                aspectTarget, fragmentTarget);
        assertTrue(pools.size() > 0, "no shipped pool loaded");
        return pools;
    }

    /** Ruling 1: no raw tag ever reaches a stone's lore, for every shipped ability's display_name. */
    @Test
    void everyShippedAbilityHeaderIsPlainWordsWithNoTag() throws Exception {
        AbilityRegistry abilities = shippedAbilities();
        int tagged = 0;
        for (AbilityDefinition def : abilities.all()) {
            if (def.displayName().contains("<")) tagged++;
            Component header = StoneItems.block("Q", Optional.of(def.id()), abilities, ID).get(0);
            String name = ((TextComponent) header).content();
            assertFalse(name.isBlank(), def.id() + ": empty header");
            assertFalse(name.contains("<") || name.contains(">"), def.id() + ": a tag reached the lore: " + name);
            assertEquals(TextColor.color(0xFFAA00), header.color(), def.id() + ": the name is gold");
        }
        // The control: the walk met tagged names, so its "no tag" is not a blind pass.
        assertTrue(tagged > 0, "no shipped ability carried a tag; the walk above tested nothing");
    }

    @Test
    void everyShippedBuildsDefaultStoneRenders() throws Exception {
        AbilityRegistry abilities = shippedAbilities();
        PoolRegistry pools = shippedPools();
        for (PoolDefinition pool : pools.all()) {
            Equipped equipped = LoadoutResolution.resolve(pool, Optional.empty());
            List<Component> lore = StoneItems.lore(Optional.of(equipped), false, abilities, ID);
            List<List<Component>> blocks = new ArrayList<>();
            List<Component> current = new ArrayList<>();
            for (Component c : lore) {
                if (plain(c).isEmpty()) { blocks.add(current); current = new ArrayList<>(); } else current.add(c);
            }
            blocks.add(current);
            String cell = pool.cell().classId() + "/" + pool.cell().elementId();
            assertEquals(3, blocks.size(), cell + ": three blocks\n" + String.join("\n", describeAll(lore)));
            String[] labels = {" Left-Click", " Right-Click", " Q"};
            List<Optional<String>> ids = List.of(equipped.idFor(LoadoutSlot.ACTIVE_1),
                    equipped.idFor(LoadoutSlot.ACTIVE_2), equipped.idFor(LoadoutSlot.ULTIMATE));
            for (int i = 0; i < 3; i++) {
                List<Component> block = blocks.get(i);
                assertFalse(block.isEmpty(), cell + " block " + i);
                assertTrue(plain(block.get(0)).endsWith(labels[i]), cell + " header " + i + ": " + plain(block.get(0)));
                if (ids.get(i).isPresent() && abilities.find(ids.get(i).get()).isPresent()) {
                    assertTrue(plain(block.get(block.size() - 1)).startsWith("Cooldown: "),
                            cell + " " + ids.get(i).get() + " has its cadence line: " + describeAll(block));
                }
            }
            if (cell.equals("melee/fire") || cell.equals("mage/fire")) {
                System.out.println("STONE-LORE " + cell + "\n  " + String.join("\n  ", lore.stream().map(StoneLoreTest::plain).toList()));
            }
        }
    }

    // ------------------------------------------------------------------ the derived definition (Amendment 2)

    private static String cadenceOf(List<Component> block) {
        return plain(block.get(block.size() - 1));
    }

    /** A derive that moves the cooldown and the cost: the block shows the DERIVED cadence; the identity, the authored. */
    @Test
    void theCadenceLineIsTheDerivedDefinitions() {
        UnaryOperator<AbilityDefinition> derive = def -> new AbilityDefinition(def.id(), def.displayName(), def.element(),
                def.cooldownTicks() + 40, new ResourceCost("souls", 20), def.cast(), def.onHit(), def.description());
        List<Component> derived = StoneItems.block("Left-Click", Optional.of("fixture_bolt"), registry(BOLT), derive);
        assertEquals("Cooldown: 5.0s | Souls Cost: 20", cadenceOf(derived));
        // The control: the identity derivation shows the authored numbers, so the two fixtures differ.
        assertEquals("Cooldown: 3.0s | Mana Cost: 40",
                cadenceOf(StoneItems.block("Left-Click", Optional.of("fixture_bolt"), registry(BOLT), ID)));
    }

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    /**
     * THE CAST-AGREEMENT TEST, over SHIPPED aspects: Restless Quake (-240 ticks on its ultimate's cooldown) and Thrash (Sunder's
     * cost replaced). The derive is built the way {@code Stones.deriveFor} builds it ({@code AspectApplication.derive}
     * over {@code activeFor} and {@code activeFragmentsFor}); {@code Stones} itself needs a running plugin for its
     * {@code Keys}, so it is not constructed here. The stone's cadence carries the DERIVED numbers (the object the cast is
     * handed), and they are the numbers the Build screen's number lines ({@code AspectLore.lines}, which
     * {@code BuildMenu.numberLines} wraps) print for the same derived definition.
     */
    // RESTATED 2026-12-20 (Shatter Step, update 6 piece two): Cinder Wake was removed on Ben's word; Restless Quake is the
    // shipped aspect that now moves a cooldown, as Cinder Wake did.
    // 2026-12-20 (the seat's S-A4): NO shipped aspect now moves a stone ACTIVE's cooldown, so no Active pair can be
    // restored. Read over every `field:` line of content/aspects/*.yml at u6/k-shatter-step: keen_arc damage.amount,
    // lingering_sun area and status duration, restless_quake cooldown_ticks (its target is the ULTIMATE placeholder), and
    // searing_lance damage.amount. Second Step holds the cooldown by its window and does not modify cooldown_ticks.
    @Test
    void theStoneTheCastAndTheBuildScreenAgreeUnderAShippedAspect() {
        Logger log = quietLog();
        AbilityRegistry abilities = new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
        var aspects = new io.github.butterflysmp.rpg.paper.content.AspectLoader(log).loadAll(new File(CONTENT, "aspects"));
        io.github.butterflysmp.rpg.core.build.AspectApplication application =
                new io.github.butterflysmp.rpg.core.build.AspectApplication();
        for (String[] pair : new String[][] {{"ultimate_placeholder_melee", "restless_quake"}, {"sunder", "thrash"}}) {
            String abilityId = pair[0];
            List<io.github.butterflysmp.rpg.core.build.AspectDefinition> slotted =
                    List.of(aspects.find(pair[1]).orElseThrow(() -> new AssertionError(pair[1] + " is not shipped")));
            java.util.Set<String> equipped = java.util.Set.of(abilityId);
            UnaryOperator<AbilityDefinition> derive = def -> application.derive(def,
                    io.github.butterflysmp.rpg.core.build.AspectApplication.activeFor(def.id(), slotted, equipped),
                    io.github.butterflysmp.rpg.core.build.AspectApplication.activeFragmentsFor(def.id(), List.of(), equipped));
            AbilityDefinition base = abilities.find(abilityId).orElseThrow();
            AbilityDefinition derived = derive.apply(base);

            String stone = cadenceOf(StoneItems.block("Left-Click", Optional.of(abilityId), abilities, derive));
            assertEquals(io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines.cadenceLine(
                    derived.cooldownTicks(), derived.cost()), stone, abilityId + " under " + pair[1]);
            // The control: the aspect moved something, so "equals the derived" is not "equals the authored".
            assertNotEquals(cadenceOf(StoneItems.block("Left-Click", Optional.of(abilityId), abilities, ID)), stone,
                    pair[1] + " changed nothing on " + abilityId);

            // The Build screen's numbers for the same derived definition.
            String cooldown = null, cost = null;
            for (var line : io.github.butterflysmp.rpg.core.build.AspectLore.lines(base, derived)) {
                if (line.label().equals("Cooldown")) cooldown = line.value();
                if (line.label().equals("Cost")) cost = line.value();
            }
            assertNotNull(cooldown);
            assertNotNull(cost);
            assertTrue(stone.contains("Cooldown: " + cooldown.replace(" s", "s")),
                    "stone '" + stone + "' vs Build screen cooldown '" + cooldown + "'");
            String amount = cost.split(" ")[0];
            assertTrue(stone.contains("Cost: " + amount), "stone '" + stone + "' vs Build screen cost '" + cost + "'");
            System.out.println("STONE-ASPECT " + abilityId + " + " + pair[1] + ": authored '"
                    + cadenceOf(StoneItems.block("Left-Click", Optional.of(abilityId), abilities, ID))
                    + "' -> derived '" + stone + "'; Build screen Cooldown=" + cooldown + " Cost=" + cost);
        }
    }

    private static final Path STONES_SOURCE = Path.of("src", "main", "java", "io", "github", "butterflysmp",
            "rpg", "paper", "build", "Stones.java");
    private static final Path PICKER_SOURCE = Path.of("src", "main", "java", "io", "github", "butterflysmp",
            "rpg", "paper", "menu", "BuildPickerMenu.java");

    /**
     * The WIRING, pinned by reading source (a {@code Stones} needs a running plugin): both stone writers hand the lore this
     * player's derive, and every build save in the picker (a class or element, an ability, a fragment, an aspect)
     * refreshes the stone, so a changed derive reaches the lore without a rejoin.
     */
    @Test
    void bothStoneWritersPassThePlayersDeriveAndEverySaveRefreshes() throws IOException {
        String stones = Files.readString(STONES_SOURCE, StandardCharsets.UTF_8);
        assertTrue(body(stones, "public LockedItem lockedItem(").contains("deriveFor(playerId, profile)"), "the mint");
        assertTrue(body(stones, "public void refreshLore(").contains("deriveFor(player.getUniqueId(), profile)"),
                "the refresh");
        String picker = Files.readString(PICKER_SOURCE, StandardCharsets.UTF_8);
        int saves = 0, refreshes = 0;
        for (int i = picker.indexOf("builds.save("); i >= 0; i = picker.indexOf("builds.save(", i + 1)) saves++;
        for (int i = picker.indexOf("adapters.stones().refreshLore("); i >= 0;
             i = picker.indexOf("adapters.stones().refreshLore(", i + 1)) refreshes++;
        assertEquals(3, saves, "the picker's build saves: an ability, a fragment, an aspect");
        // One per save, plus applyCell's (a class or element change).
        assertEquals(saves + 1, refreshes, "a build save that does not refresh the stone");
    }

    // ------------------------------------------------------------------ the name (N1, N2)

    /** The Nexus star's name, as it was before the gradient was shared: not one character moves. */
    @Test
    void theNexusMenuNameIsExactlyWhatItWas() {
        Component before = MiniMessage.miniMessage().deserialize("<gradient:#8be9fd:#bd93f9>Nexus Menu</gradient>")
                .decoration(TextDecoration.ITALIC, false);
        assertEquals(describe(before), describe(NexusItems.inNexusGradient("Nexus Menu")));
        // The control: the serialisation reaches the per-letter colours, so its equality is not two empty strings.
        assertTrue(describe(before).contains("\"N\" color=#8BE9FD"), describe(before));
        assertTrue(describe(before).contains("\"u\" color=#BD93F9"), describe(before));
    }

    @Test
    void theStoneNameWearsTheNexusGradient() {
        Component expected = MiniMessage.miniMessage().deserialize("<gradient:#8be9fd:#bd93f9>Ability Stone</gradient>")
                .decoration(TextDecoration.ITALIC, false);
        assertEquals(describe(expected), describe(StoneItems.name()));
        assertEquals("Ability Stone", plain(StoneItems.name()));
        // The two names open on the same colour, the gradient's first.
        assertEquals(firstColor(NexusItems.inNexusGradient("Nexus Menu")), firstColor(StoneItems.name()));
        assertEquals(TextColor.fromHexString("#8be9fd"), firstColor(StoneItems.name()));
    }

    private static TextColor firstColor(Component c) {
        if (c.color() != null && c instanceof TextComponent t && !t.content().isEmpty()) return c.color();
        for (Component child : c.children()) {
            TextColor found = firstColor(child);
            if (found != null) return found;
        }
        return null;
    }

    private static final Path STONE_ITEMS_SOURCE = Path.of("src", "main", "java", "io", "github", "butterflysmp",
            "rpg", "paper", "build", "StoneItems.java");

    private static String body(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start >= 0, signature + " is gone -- rename this test with it");
        return source.substring(start, source.indexOf("\n    }", start));
    }

    /** N2: a stone already in an inventory takes the new name at its next refresh, the same name a mint writes. */
    @Test
    void mintAndRefreshBothWriteTheName() throws IOException {
        String source = Files.readString(STONE_ITEMS_SOURCE, StandardCharsets.UTF_8);
        assertTrue(body(source, "public static ItemStack mint(").contains("meta.displayName(name());"), "mint");
        assertTrue(body(source, "public static void refreshLore(").contains("meta.displayName(name());"), "refresh");
    }
}
