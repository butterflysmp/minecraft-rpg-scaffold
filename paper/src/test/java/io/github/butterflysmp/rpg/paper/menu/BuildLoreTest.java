package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.build.AspectApplication;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.AspectRegistry;
import io.github.butterflysmp.rpg.core.build.BuildFooter;
import io.github.butterflysmp.rpg.core.build.FragmentDefinition;
import io.github.butterflysmp.rpg.core.build.FragmentRegistry;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import io.github.butterflysmp.rpg.paper.content.AspectLoader;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.FragmentLoader;
import io.github.butterflysmp.rpg.paper.content.PoolLoader;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * THE BUILD SCREEN'S HOVER TEXT IN AN ITEM'S LAYOUT (Ben, 2026-12-21: "Full item layout (Recommended)", "Hover text only";
 * the seat's brief and its amendments 1 and 2). Every line's text AND colour, top to bottom, for SHIPPED content read by
 * the shipped loaders. Lists of {@code Component} need no server.
 *
 * <p>Each line is serialised the way {@code GoldenLoreTest} and {@code StoneLoreTest} do it: the text, the colour, every
 * decoration's TRUE/FALSE/NOT_SET state, then the children.
 */
class BuildLoreTest {

    // ------------------------------------------------------------------ the shipped content

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    record Shipped(AbilityRegistry abilities, AspectRegistry aspects, FragmentRegistry fragments, PoolRegistry pools,
                   ElementRegistry elements) {}

    static Shipped load() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        AbilityRegistry abilities = new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
        ElementRegistry elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        FragmentRegistry fragments = new FragmentLoader(log, name -> true).loadAll(new File(CONTENT, "fragments"));
        AspectRegistry aspects = new AspectLoader(log, id -> elements.find(id).isPresent()).loadAll(new File(CONTENT, "aspects"));
        PoolRegistry pools = new PoolLoader(log).loadAll(new File(CONTENT, "builds"),
                id -> abilities.find(id).isPresent(), id -> fragments.find(id).isPresent(),
                id -> aspects.find(id).map(AspectDefinition::target),
                id -> fragments.find(id).map(FragmentDefinition::target));
        assertTrue(abilities.size() > 0 && !aspects.all().isEmpty() && !fragments.all().isEmpty() && pools.size() > 0
                        && elements.size() > 0, "the shipped content loaded nothing: every walk below would prove nothing");
        return new Shipped(abilities, aspects, fragments, pools, elements);
    }

    private static final Shipped S = load();

    // ------------------------------------------------------------------ serialisation

    static List<String> describeAll(List<Component> lore) {
        return lore.stream().map(BuildLoreTest::describe).toList();
    }

    static String describe(Component c) {
        StringBuilder s = new StringBuilder();
        s.append('"').append(c instanceof TextComponent t ? t.content() : "").append('"');
        s.append(" color=").append(c.color() == null ? "-" : c.color().asHexString().toUpperCase(java.util.Locale.ROOT));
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

    static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    static final String GOLD = "color=#FFAA00", YELLOW = "color=#FFFF55", GRAY = "color=#AAAAAA",
            DARK_GRAY = "color=#555555", RED = "color=#FF5555", GREEN = "color=#55FF55", WHITE = "color=#FFFFFF",
            OFF = " O=. B=. S=. U=. I=F";

    static String line(String text, String color) {
        return "\"" + text + "\" " + color + OFF;
    }

    /** A gray label and a red value, as an item's stat line: "Cooldown: " then "12.0 s". */
    static String stat(String label, String value) {
        return line(label + ": ", GRAY) + " [" + line(value, RED) + " ]";
    }

    /** The same, with the base an aspect changed after it in dark gray. */
    static String stat(String label, String value, String base) {
        return line(label + ": ", GRAY) + " [" + line(value, RED) + " " + line("  (" + base + ")", DARK_GRAY) + " ]";
    }

    static final String BLANK = "\"\" color=-" + OFF;
    static final String CLICK_TO_CHANGE = line("Click to change.", DARK_GRAY);

    private static AbilityDefinition ability(String id) {
        return S.abilities().find(id).orElseThrow(() -> new AssertionError(id + " is not shipped"));
    }

    private static AspectDefinition aspect(String id) {
        return S.aspects().find(id).orElseThrow(() -> new AssertionError(id + " is not shipped"));
    }

    private static FragmentDefinition fragment(String id) {
        return S.fragments().find(id).orElseThrow(() -> new AssertionError(id + " is not shipped"));
    }

    // ------------------------------------------------------------------ T2 to T5: an Ultimate, an Active

    /** The Fire Mage's Smolder on its default loadout: numbers, description, footer with " -- the default", click. */
    @Test
    void anUltimateCellOnTheDefaultReadsAsAnItem() {
        AbilityDefinition smolder = ability("smolder");
        assertEquals(List.of(
                stat("Damage", "160"),
                stat("Cost", "80"),
                stat("Cooldown", "300.0 s"),
                BLANK,
                line("Four pulses, 1.5s apart, burst from your feet.", GRAY),
                line("Each deals 160 fire damage within 12 blocks and scorches.", GRAY),
                BLANK,
                line("Fire Mage Ultimate", RED) + " [" + line(" -- the default", DARK_GRAY) + " ]",
                CLICK_TO_CHANGE
        ), describeAll(BuildMenu.abilityCellLore(smolder, smolder, LoadoutSlot.ULTIMATE, S.pools(), S.elements(),
                true, false)));
        // T2: the name alone in its own colour, the key after it in yellow.
        assertEquals(line("Smolder", GOLD) + " [" + line(" Q", YELLOW) + " ]",
                describe(BuildLore.name(smolder.displayName(), "Q")));
    }

    /**
     * Sunder, Left, not the default (Ben, 2026-12-21: "Make it read as Kinetic"): its name WHITE, its bottom line
     * "Kinetic Melee Active" in Kinetic's white. Sunder authors no description, so that block is left out.
     */
    @Test
    void anActiveCellReadsAsAnItem_SunderIsKinetic() {
        AbilityDefinition sunder = ability("sunder");
        assertEquals(line("Sunder", WHITE) + " [" + line(" Left", YELLOW) + " ]",
                describe(BuildLore.name(sunder.displayName(), "Left")));
        assertEquals(List.of(
                stat("Cost", "30"),
                stat("Cooldown", "12.0 s"),
                BLANK,
                line("Kinetic Melee Active", WHITE),
                CLICK_TO_CHANGE
        ), describeAll(BuildMenu.abilityCellLore(sunder, sunder, LoadoutSlot.ACTIVE_1, S.pools(), S.elements(),
                false, false)));
    }

    /** Ben's two footers, word for word (amendment 2, ruling 3b). */
    @Test
    void sunderAndRecallReadKinetic() {
        assertEquals("Kinetic Melee Active", plain(BuildLore.footerLine(
                BuildMenu.footerOf(LoadoutSlot.ACTIVE_1, ability("sunder"), S.pools()), S.elements(), false)));
        assertEquals("Kinetic Ranger Active", plain(BuildLore.footerLine(
                BuildMenu.footerOf(LoadoutSlot.ACTIVE_2, ability("recall"), S.pools()), S.elements(), false)));
    }

    /** T4a: a number an aspect changed reads its value RED and the base after it DARK GRAY (Restless Quake, -240 ticks). */
    @Test
    void aNumberAnAspectChangedShowsItsBaseDarkGray() {
        AbilityDefinition base = ability("ultimate_placeholder_melee");
        AbilityDefinition derived = new AspectApplication().derive(base,
                AspectApplication.activeFor(base.id(), List.of(aspect("restless_quake")), Set.of(base.id())),
                AspectApplication.activeFragmentsFor(base.id(), List.of(), Set.of(base.id())));
        List<String> numbers = describeAll(BuildLore.abilityNumbers(base, derived));
        assertTrue(numbers.contains(stat("Cooldown", "48.0 s", "60.0 s")), String.join("\n", numbers));
        // The control: with no aspect the same line has no base.
        assertTrue(describeAll(BuildLore.abilityNumbers(base, base)).contains(stat("Cooldown", "60.0 s")));
    }

    /** The unavailable store's red line takes the click line's place, under the footer. */
    @Test
    void theUnavailableLineSitsUnderTheFooter() {
        AbilityDefinition sunder = ability("sunder");
        List<String> lore = describeAll(BuildMenu.abilityCellLore(sunder, sunder, LoadoutSlot.ACTIVE_1, S.pools(),
                S.elements(), false, true));
        assertEquals(List.of(line("Kinetic Melee Active", WHITE),
                line("Build unavailable -- changes cannot be saved.", RED)), lore.subList(lore.size() - 2, lore.size()));
    }

    // ------------------------------------------------------------------ an Aspect, active and inactive

    @Test
    void anActiveAspectCellReadsAsAnItem() {
        assertEquals(List.of(
                line("Changes Solar Lance", GOLD),
                line("Damage -25%", RED),
                line("Adds 2 effect(s) on hit", GREEN),
                BLANK,
                line("Solar Lance detonates on impact, and hits a little softer.", GRAY),
                BLANK,
                line("Fire Ranger Aspect", RED),
                CLICK_TO_CHANGE
        ), describeAll(BuildMenu.aspectCellLore(aspect("searing_lance"), S.abilities(), Set.of("solar_lance"), S.pools(),
                S.elements(), false)));
    }

    /** T3 (i): the red Inactive line first and alone (a block of its own, so the assembler's blank follows it). */
    @Test
    void anInactiveAspectCellOpensWithTheRedLine() {
        assertEquals(List.of(
                line("Inactive -- requires Solar Lance equipped", RED),
                BLANK,
                line("Changes Solar Lance", GOLD),
                line("Damage -25%", RED),
                line("Adds 2 effect(s) on hit", GREEN),
                BLANK,
                line("Solar Lance detonates on impact, and hits a little softer.", GRAY),
                BLANK,
                line("Fire Ranger Aspect", RED),
                CLICK_TO_CHANGE
        ), describeAll(BuildMenu.aspectCellLore(aspect("searing_lance"), S.abilities(), Set.of(), S.pools(),
                S.elements(), false)));
    }

    /**
     * RULING 1b and 1c, over EVERY shipped aspect: each change line by MEANING (Restless Quake's "Cooldown -240 ticks"
     * GREEN although its sign is minus; Searing Lance's "Damage -25%" RED; Keen Arc's "Damage +20%" GREEN), every line with
     * no direction GREEN, "Changes X" GOLD.
     */
    @Test
    void everyShippedAspectsLinesAreColouredByMeaning() {
        List<String> got = new ArrayList<>();
        for (AspectDefinition a : S.aspects().all().stream().sorted(Comparator.comparing(AspectDefinition::id)).toList()) {
            for (Component c : BuildLore.aspectNumbers(a, S.abilities())) got.add(a.id() + " " + describe(c));
        }
        assertEquals(List.of(
                "keen_arc " + line("Changes Melee Active (placeholder)", GOLD),
                "keen_arc " + line("Damage +20%", GREEN),
                "restless_quake " + line("Changes Melee Ultimate (placeholder)", GOLD),
                "restless_quake " + line("Cooldown -240 ticks", GREEN),
                "searing_lance " + line("Changes Solar Lance", GOLD),
                "searing_lance " + line("Damage -25%", RED),
                "searing_lance " + line("Adds 2 effect(s) on hit", GREEN),
                "second_step " + line("Changes Shatter Step", GOLD),
                "second_step " + line("Recast within 3s: Shatter Step", GREEN),
                "thrash " + line("Changes Sunder", GOLD),
                "thrash " + line("Cost becomes 20 souls", GREEN),
                "thrash " + line("Adds 2 effect(s) on landing", GREEN),
                // Joined 2026-12-22: + time_bomb (the Time Bomb piece, p, lands after this table was written), READ off this run.
                "time_bomb " + line("Changes Levitate", GOLD),
                "time_bomb " + line("Adds 2 effect(s) at the end", GREEN),
                "updraft " + line("Changes Recall", GOLD),
                "updraft " + line("Recast within 2.5s: Updraft Leap", GREEN)
        ), got);
    }

    // ------------------------------------------------------------------ two Fragments

    @Test
    void aModifierFragmentCellReadsAsAnItem() {
        assertEquals(List.of(
                line("+4 Max Health", GREEN),
                BLANK,
                line("Placeholder fragment.", GRAY),
                BLANK,
                line("Fragment", WHITE),
                CLICK_TO_CHANGE
        ), describeAll(BuildMenu.fragmentCellLore(fragment("fragment_vigor"), S.abilities(), Set.of(), S.pools(),
                S.elements(), false)));
    }

    @Test
    void aBehaviourFragmentCellReadsAsAnItem_inactiveThenActive() {
        FragmentDefinition step = fragment("fragment_ember_step");
        List<String> active = List.of(
                line("Changes Shatter Step", GOLD),
                line("Adds 1 effect(s) on hit", GREEN),
                BLANK,
                line("Shatter Step leaves a burning trail that Scorches.", GRAY),
                BLANK,
                line("Mage Fragment", WHITE),
                CLICK_TO_CHANGE);
        assertEquals(active, describeAll(BuildMenu.fragmentCellLore(step, S.abilities(), Set.of("shatter_step"),
                S.pools(), S.elements(), false)));
        List<String> inactive = new ArrayList<>(List.of(line("Inactive -- requires Shatter Step equipped", RED), BLANK));
        inactive.addAll(active);
        assertEquals(inactive, describeAll(BuildMenu.fragmentCellLore(step, S.abilities(), Set.of(), S.pools(),
                S.elements(), false)));
    }

    /** RULING 1a: every shipped fragment's modifier lines by the accessory's own rule (all shipped modifiers are bonuses). */
    @Test
    void everyShippedFragmentsLinesAreTheAccessorysColours() {
        List<String> got = new ArrayList<>();
        for (FragmentDefinition f : S.fragments().all().stream().sorted(Comparator.comparing(FragmentDefinition::id)).toList()) {
            for (Component c : BuildLore.fragmentNumbers(f, S.abilities())) got.add(f.id() + " " + describe(c));
        }
        assertEquals(List.of(
                "fragment_ember_cache " + line("Changes Recall", GOLD),
                "fragment_ember_cache " + line("Adds 1 effect(s) on hit", GREEN),
                "fragment_ember_step " + line("Changes Shatter Step", GOLD),
                "fragment_ember_step " + line("Adds 1 effect(s) on hit", GREEN),
                "fragment_focus " + line("+10 Max Mana", GREEN),
                "fragment_keen " + line("+2% Crit Chance", GREEN),
                "fragment_mending " + line("+0.25/5s Health Regen", GREEN),
                "fragment_reaper " + line("+1 Soul Harvesting", GREEN),
                "fragment_soul_vessel " + line("+20 Max Souls", GREEN),
                "fragment_vigor " + line("+4 Max Health", GREEN),
                "fragment_ward " + line("+1 Defense", GREEN)
        ), got);
        // THE RED ARM (a drawback) IS UNGUARDABLE, NOT UNGUARDED: FragmentDefinition refuses a modifier that is not above
        // zero ("fragments are positive-only (ruling 21)"), so no fragment can reach it. It is AccessoryLoreLines.isDrawback,
        // the accessory's own rule (ruling 1a), whose RED is AccessoryLore's and is that class's tests' to hold.
    }

    // ------------------------------------------------------------------ RULING 3 (amendment 2): the whole footer table

    /**
     * id | the name's authored colour | its own element | the footer (its words and colour), for EVERY shipped ability,
     * aspect and fragment. An ability in no pool is not on the Build screen. SEAT PLACEHOLDER 2026-12-21 except Sunder's
     * and Recall's footers, which are Ben's.
     */
    @Test
    void theWholeFooterTable() {
        List<String> table = footerTable();
        for (String row : table) System.out.println("BUILD-FOOTER " + row);
        assertEquals(List.of(
                "active_placeholder_melee | #FFAA00 | fire | Fire Melee Active #FF5555",
                // 2026-12-24 (u8/l-gunslinger): + gunslinger, READ off this run's BUILD-FOOTER line.
                "gunslinger | #FFFFFF | kinetic | Kinetic Ranger Active #FFFFFF",
                "harvester | #00AA00 | undead | Undead Melee Ultimate #00AA00",
                "hunger | #00AA00 | undead | Undead Melee Active #00AA00",
                // Joined 2026-12-22: + inferno (the Inferno piece, v, lands after this table was written), READ off this run's BUILD-FOOTER line.
                "inferno | #FFAA00 | fire | Fire Mage Ultimate #FF5555",
                // Joined 2026-12-22: + levitate (the Levitate piece, o, lands after this table was written), READ off this run's BUILD-FOOTER line.
                "levitate | #FFFFFF | kinetic | Kinetic Summoner Active #FFFFFF",
                "placeholder_active_a_fire | #FF5555 | fire | Fire Summoner Active #FF5555",
                "placeholder_active_a_nature | #55FF55 | nature | Nature Active #55FF55",
                "placeholder_active_a_undead | #00AA00 | undead | Undead Active #00AA00",
                "placeholder_active_a_void | #AA00AA | void | Void Active #AA00AA",
                "placeholder_active_a_water | #55FFFF | water | Water Active #55FFFF",
                "placeholder_active_a_wither | #555555 | wither | Wither Active #555555",
                "placeholder_active_b_fire | #FF5555 | fire | Fire Summoner Active #FF5555",
                "placeholder_active_b_nature | #55FF55 | nature | Nature Active #55FF55",
                "placeholder_active_b_undead | #00AA00 | undead | Undead Active #00AA00",
                "placeholder_active_b_void | #AA00AA | void | Void Active #AA00AA",
                "placeholder_active_b_water | #55FFFF | water | Water Active #55FFFF",
                "placeholder_active_b_wither | #555555 | wither | Wither Active #555555",
                "placeholder_ultimate_fire | #FF5555 | fire | Fire Summoner Ultimate #FF5555",
                "placeholder_ultimate_nature | #55FF55 | nature | Nature Ultimate #55FF55",
                "placeholder_ultimate_undead | #00AA00 | undead | Undead Ultimate #00AA00",
                "placeholder_ultimate_void | #AA00AA | void | Void Ultimate #AA00AA",
                "placeholder_ultimate_water | #55FFFF | water | Water Ultimate #55FFFF",
                "placeholder_ultimate_wither | #555555 | wither | Wither Ultimate #555555",
                "purify | #FFAA00 | fire | Fire Mage Active #FF5555",
                "recall | #FFFFFF | kinetic | Kinetic Ranger Active #FFFFFF",
                "recall_updraft | #FFAA00 | fire | (in no pool: not on the Build screen)",
                // RESTATED 2026-12-21 (Ben: "Yes, make it Kinetic"): Shatter Step is filed as kinetic; was "fire | Fire Mage Active #FF5555".
                "shatter_step | #FFFFFF | kinetic | Kinetic Mage Active #FFFFFF",
                "smolder | #FFAA00 | fire | Fire Mage Ultimate #FF5555",
                "solar_divergence | #FFAA00 | fire | Fire Melee Ultimate #FF5555",
                "solar_flare | #FFAA00 | fire | Fire Ranger Ultimate #FF5555",
                "solar_lance | #FFAA00 | fire | Fire Ranger Active #FF5555",
                "sunder | #FFFFFF | kinetic | Kinetic Melee Active #FFFFFF",
                "ultimate_placeholder_melee | #FFAA00 | fire | Fire Melee Ultimate #FF5555",
                "void_slash | #AA00AA | void | (in no pool: not on the Build screen)",
                "keen_arc | #FFAA00 | (target active_placeholder_melee) fire | Fire Melee Aspect #FF5555",
                "restless_quake | #FFAA00 | (target ultimate_placeholder_melee) fire | Fire Melee Aspect #FF5555",
                "searing_lance | #FFAA00 | (target solar_lance) fire | Fire Ranger Aspect #FF5555",
                // RESTATED 2026-12-21: its TARGET, Shatter Step, is kinetic now; was "fire | Fire Mage Aspect #FF5555".
                "second_step | #FFAA00 | (target shatter_step) kinetic | Kinetic Mage Aspect #FFFFFF",
                "thrash | #00AA00 | (target sunder) kinetic | Kinetic Melee Aspect #FFFFFF",
                // Joined 2026-12-22: + time_bomb (the Time Bomb piece, p), READ off this run's BUILD-FOOTER line: an aspect takes its target's element.
                // RESTATED 2026-12-22, Ben: "It is fire". Its file declares its OWN element, fire, and that wins over its target's
                // (SEAT PLACEHOLDER 2026-12-22, OPEN FOR BEN); was "Kinetic Summoner Aspect #FFFFFF".
                "time_bomb | #FFAA00 | (target levitate) kinetic | Fire Summoner Aspect #FF5555",
                "updraft | #FFAA00 | (target recall) kinetic | Kinetic Ranger Aspect #FFFFFF",
                "fragment_ember_cache | #FFAA00 | - | Ranger Fragment #FFFFFF",
                "fragment_ember_step | #FFAA00 | - | Mage Fragment #FFFFFF",
                "fragment_focus | #55FFFF | - | Fragment #FFFFFF",
                "fragment_keen | #FFFF55 | - | Fragment #FFFFFF",
                "fragment_mending | #55FF55 | - | Fragment #FFFFFF",
                "fragment_reaper | #00AA00 | - | Melee Fragment #FFFFFF",
                "fragment_soul_vessel | #00AA00 | - | Melee Fragment #FFFFFF",
                "fragment_vigor | #FF5555 | - | Fragment #FFFFFF",
                "fragment_ward | #AAAAAA | - | Fragment #FFFFFF"
        ), table);
    }

    static List<String> footerTable() {
        List<String> rows = new ArrayList<>();
        Set<String> ultimates = new TreeSet<>(), actives = new TreeSet<>();
        for (PoolDefinition pool : S.pools().all()) {
            ultimates.addAll(pool.ultimates());
            actives.addAll(pool.actives());
        }
        for (AbilityDefinition def : S.abilities().all().stream().sorted(Comparator.comparing(AbilityDefinition::id)).toList()) {
            List<String> footers = new ArrayList<>();
            if (ultimates.contains(def.id())) footers.add(footerText(BuildMenu.footerOf(LoadoutSlot.ULTIMATE, def, S.pools())));
            if (actives.contains(def.id())) footers.add(footerText(BuildMenu.footerOf(LoadoutSlot.ACTIVE_1, def, S.pools())));
            if (footers.isEmpty()) footers.add("(in no pool: not on the Build screen)");
            rows.add(def.id() + " | " + nameColor(def.displayName()) + " | " + def.element() + " | " + String.join(" / ", footers));
        }
        for (AspectDefinition a : S.aspects().all().stream().sorted(Comparator.comparing(AspectDefinition::id)).toList()) {
            String element = S.abilities().find(a.target()).map(AbilityDefinition::element).orElse("-");
            rows.add(a.id() + " | " + nameColor(a.displayName()) + " | (target " + a.target() + ") " + element + " | "
                    + footerText(BuildMenu.aspectFooter(a, S.abilities(), S.pools())));
        }
        for (FragmentDefinition f : S.fragments().all().stream().sorted(Comparator.comparing(FragmentDefinition::id)).toList()) {
            rows.add(f.id() + " | " + nameColor(f.displayName()) + " | - | "
                    + footerText(BuildMenu.fragmentFooter(f.id(), S.pools())));
        }
        return rows;
    }

    static String footerText(BuildFooter footer) {
        Component line = BuildLore.footerLine(footer, S.elements(), false);
        return plain(line) + " " + (line.color() == null ? "-" : line.color().asHexString().toUpperCase(java.util.Locale.ROOT));
    }

    static String nameColor(String displayName) {
        TextColor c = BuildLore.firstColor(MiniMessage.miniMessage().deserialize(displayName));
        return c == null ? "-" : c.asHexString().toUpperCase(java.util.Locale.ROOT);
    }

    // ------------------------------------------------------------------ T6: the picker reads as the cell does

    /**
     * For EVERY shipped ability in every role it is listed in, aspect and fragment: the picker option's lore equals the
     * filled cell's apart from the lines T6 names (the cell's click line, the option's click lines; the cell's
     * " -- the default", here off; the cell's Inactive line, here not present). So the picker shows the number block
     * the cell shows, "Cooldown: 12.0 s" in both, with Damage and Cost.
     */
    @Test
    void thePickerOptionReadsAsTheCellDoes() {
        int compared = 0;
        for (PoolDefinition pool : S.pools().all()) {
            for (LoadoutSlot slot : LoadoutSlot.values()) {
                List<String> ids = slot == LoadoutSlot.ULTIMATE ? pool.ultimates() : pool.actives();
                for (String id : ids) {
                    AbilityDefinition def = ability(id);
                    List<Component> cell = BuildMenu.abilityCellLore(def, def, slot, S.pools(), S.elements(), false, false);
                    List<Component> clicks = BuildPickerMenu.optionClicks(BuildPickerMenu.Kind.of(slot), false, true);
                    List<Component> option = BuildPickerMenu.abilityOptionLore(def, def, slot, S.pools(), S.elements(), clicks);
                    assertEquals(describeAll(cell.subList(0, cell.size() - 1)),
                            describeAll(option.subList(0, option.size() - clicks.size())), id + " in " + slot);
                    assertEquals(describeAll(clicks), describeAll(option.subList(option.size() - clicks.size(), option.size())));
                    compared++;
                }
            }
        }
        for (AspectDefinition a : S.aspects().all()) {
            List<Component> cell = BuildMenu.aspectCellLore(a, S.abilities(), Set.of(a.target()), S.pools(), S.elements(), false);
            List<Component> clicks = BuildPickerMenu.optionClicks(BuildPickerMenu.Kind.ASPECT, true, false);
            List<Component> option = BuildPickerMenu.aspectOptionLore(a, S.abilities(), S.pools(), S.elements(), clicks);
            assertEquals(describeAll(cell.subList(0, cell.size() - 1)), describeAll(option.subList(0, option.size() - 1)), a.id());
            compared++;
        }
        for (FragmentDefinition f : S.fragments().all()) {
            List<Component> cell = BuildMenu.fragmentCellLore(f, S.abilities(), Set.of(f.target() == null ? "" : f.target()),
                    S.pools(), S.elements(), false);
            List<Component> clicks = BuildPickerMenu.optionClicks(BuildPickerMenu.Kind.FRAGMENT, false, false);
            List<Component> option = BuildPickerMenu.fragmentOptionLore(f, S.abilities(), S.pools(), S.elements(), clicks);
            assertEquals(describeAll(cell.subList(0, cell.size() - 1)), describeAll(option.subList(0, option.size() - 1)), f.id());
            compared++;
        }
        assertTrue(compared > 40, "compared " + compared + ": the walk met the shipped content");
    }

    /** The picker's click lines: today's words, colours and order, directly under the footer. */
    @Test
    void thePickerOptionsClickLinesSitUnderTheFooter() {
        AbilityDefinition purify = ability("purify");
        List<Component> option = BuildPickerMenu.abilityOptionLore(purify, purify, LoadoutSlot.ACTIVE_2, S.pools(),
                S.elements(), BuildPickerMenu.optionClicks(BuildPickerMenu.Kind.ACTIVE_2, false, true));
        List<String> lore = describeAll(option);
        assertEquals(List.of(line("Fire Mage Active", RED),
                line("In Left now -- choosing it swaps the two.", YELLOW),
                line("Click to choose.", DARK_GRAY)), lore.subList(lore.size() - 3, lore.size()));
        assertEquals(List.of(line("Current", GREEN)),
                describeAll(BuildPickerMenu.optionClicks(BuildPickerMenu.Kind.ULTIMATE, true, false)));
    }

    // ------------------------------------------------------------------ T1: one assembler, no hand-placed blank

    private static final Path MENU_DIR = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "menu");
    private static final Path TOOLTIP = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "weapon", "Tooltip.java");

    /** The file's code lines, comment lines removed, so prose naming a call cannot stand in for the call. */
    private static List<String> code(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        assertTrue(lines.size() > 50, "read " + path + ": " + lines.size() + " lines");
        return lines.stream().filter(l -> !l.strip().startsWith("*") && !l.strip().startsWith("//")
                && !l.strip().startsWith("/*")).toList();
    }

    private static final Pattern BLANK_CALL = Pattern.compile("blank\\(\\)|Component\\.empty\\(\\)");

    /**
     * T1: no line of BuildMenu, BuildPickerMenu or BuildLore places a blank line itself: every blank on these four texts
     * is {@code Tooltip}'s. The control: the pattern finds Tooltip's own blank.
     */
    @Test
    void noBuildScreenFileAddsABlankLineItself() throws IOException {
        for (String file : List.of("BuildMenu.java", "BuildPickerMenu.java", "BuildLore.java")) {
            List<String> hits = code(MENU_DIR.resolve(file)).stream().filter(l -> BLANK_CALL.matcher(l).find()).toList();
            assertEquals(List.of(), hits, file + " places a blank itself");
        }
        assertTrue(code(TOOLTIP).stream().anyMatch(l -> BLANK_CALL.matcher(l).find()), "control: Tooltip's blank is found");
    }

    /** T1: the assembler leaves an absent block out, so a thing with no description has one blank, not two. */
    @Test
    void anAbsentBlockLeavesNoDoubleBlank() {
        List<String> lore = describeAll(BuildLore.assemble(List.of(), List.of(Component.text("n")), List.of(),
                Component.text("f"), List.of(Component.text("c"))));
        assertEquals(4, lore.size(), String.join("\n", lore));
        assertEquals(BLANK, lore.get(1));
    }

    // ------------------------------------------------------------------ RULING 2: the selftest names

    private static final Path SELFTEST = Path.of("src", "main", "resources", "selftest");

    /** The frozen scenarios that click a Build cell by its old name. */
    private static final List<String> FROZEN = List.of("GATE-recovery-chronos.yml", "GATE-revenant-repeater.yml",
            "GATE-sixth-update.yml", "GATE-smolder-2.yml", "GATE-smolder-3.yml", "GATE-smolder.yml",
            "GATE-solar-divergence.yml", "GATE-solar-flare-2.yml", "GATE-solar-flare-3.yml", "GATE-solar-flare.yml",
            "GATE-sunder.yml", "GATE-tomes-2.yml", "GATE-tomes.yml", "GATE-undead-melee.yml",
            "GATE-eighth-update.yml",   // 2026-12-24: as the seventh's below, it clicks an EMPTY cell by its label ("Left: ")
            "GATE-seventh-update.yml");   // 2026-12-22: written after #664, it clicks a Build cell by its label ("Left: ", "Q: ", "Aspect 1", "Fragment 1") because an EMPTY cell shows only that label, and BS3 reads the old name still clicking a filled one

    private static final Pattern CELL_CLICK = Pattern.compile("click: \"((?:Q|Left|Right): |Fragment [0-9]|Aspect [0-9])\"");

    /** Every argument a frozen scenario's {@code click:} gives a Build cell, read from the files themselves. */
    static Set<String> frozenCellClicks() throws IOException {
        Set<String> args = new TreeSet<>();
        int files = 0;
        try (var all = Files.list(SELFTEST)) {
            for (Path p : all.filter(x -> x.getFileName().toString().startsWith("GATE-")).toList()) {
                Matcher m = CELL_CLICK.matcher(Files.readString(p, StandardCharsets.UTF_8));
                boolean hit = false;
                while (m.find()) { args.add(m.group(1)); hit = true; }
                if (hit) {
                    files++;
                    assertTrue(FROZEN.contains(p.getFileName().toString()), p + " clicks a Build cell and is not listed");
                }
            }
        }
        assertEquals(FROZEN.size(), files, "the sixteen listed files each click a Build cell (fourteen frozen, GATE-seventh-update since 2026-12-22, GATE-eighth-update since 2026-12-24)");
        return args;
    }

    /** A filled cell's selftest name for the arg: the loadout cell's or the slot's, from shipped content. */
    private static List<String> selftestNamesFor(String arg) {
        List<String> names = new ArrayList<>();
        for (PoolDefinition pool : S.pools().all()) {
            var equipped = LoadoutResolution.resolve(pool, Optional.empty());
            for (LoadoutSlot slot : LoadoutSlot.values()) {
                equipped.idFor(slot).flatMap(S.abilities()::find).ifPresent(def ->
                        names.add(BuildLore.selftestName(BuildMenuLayout.inputLabel(slot), def.displayName())));
            }
            for (int i = 0; i < BuildMenuLayout.FRAGMENT_SLOTS.size(); i++) {
                for (String f : pool.fragments()) names.add(BuildLore.selftestName("Fragment " + (i + 1), fragment(f).displayName()));
            }
            for (int i = 0; i < BuildMenuLayout.ASPECT_SLOTS.size(); i++) {
                for (String a : pool.aspects()) names.add(BuildLore.selftestName("Aspect " + (i + 1), aspect(a).displayName()));
            }
        }
        return names.stream().filter(n -> n.startsWith(arg)).toList();
    }

    /**
     * RULING 2d: every frozen {@code click:} argument for a Build cell still starts a filled cell's selftest name, and the
     * control: no filled cell's NEW visible name starts with it, so without the selftest name the click would miss.
     */
    @Test
    void everyFrozenCellClickStillFindsAFilledCell() throws IOException {
        Set<String> args = frozenCellClicks();
        assertEquals(Set.of("Q: ", "Left: ", "Right: ", "Fragment 1", "Fragment 2", "Fragment 3", "Fragment 4",
                "Aspect 1", "Aspect 2"), args, "the arguments the frozen files give");
        for (String arg : args) {
            assertFalse(selftestNamesFor(arg).isEmpty(), "no filled cell's selftest name starts with \"" + arg + "\"");
        }
        for (AbilityDefinition def : S.abilities().all()) {
            for (LoadoutSlot slot : LoadoutSlot.values()) {
                String visible = plain(BuildLore.name(def.displayName(), BuildMenuLayout.inputLabel(slot)));
                for (String arg : args) assertFalse(visible.startsWith(arg), def.id() + "'s visible name \"" + visible + "\"");
            }
        }
    }

    /** The two cases named: GATE-smolder-2 SM1R's "Q: " on the Mage and Fire default, and GATE-sixth-update's "Fragment 1". */
    @Test
    void theTwoNamedFrozenClicks() {
        PoolDefinition mageFire = S.pools().find("mage", "fire").orElseThrow();
        String q = LoadoutResolution.resolve(mageFire, Optional.empty()).idFor(LoadoutSlot.ULTIMATE).orElseThrow();
        assertEquals("smolder", q);
        assertEquals("Q: Smolder", BuildLore.selftestName("Q", ability(q).displayName()));
        assertEquals("Smolder Q", plain(BuildLore.name(ability(q).displayName(), "Q")), "the visible name no longer starts \"Q: \"");
        assertEquals("Fragment 1: Ember Step", BuildLore.selftestName("Fragment 1", fragment("fragment_ember_step").displayName()));
        assertEquals("Ember Step", plain(BuildLore.name(fragment("fragment_ember_step").displayName(), null)));
    }

    /** RULING 2b: BuildMenu gives each FILLED cell kind its selftest name, at the slot it paints. */
    @Test
    void theBuildMenuNamesItsFilledCells() throws IOException {
        String menu = String.join("\n", code(MENU_DIR.resolve("BuildMenu.java")));
        assertTrue(menu.contains("selftestName(at, BuildLore.selftestName(input, def.displayName()));"), "the loadout cells");
        assertTrue(menu.contains("selftestName(BuildMenuLayout.FRAGMENT_SLOTS.get(index), BuildLore.selftestName(label, fragment.get().displayName()));"),
                "the fragment cells");
        assertTrue(menu.contains("selftestName(BuildMenuLayout.ASPECT_SLOTS.get(index), BuildLore.selftestName(label, aspect.get().displayName()));"),
                "the aspect cells");
        assertTrue(menu.contains("int at = BuildMenuLayout.slotOf(slot);"), "the loadout cell's slot is the slot it is painted at");
    }
}
