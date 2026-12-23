package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EVERY WEAPON ID A SCENARIO NAMES RESOLVES AGAINST SHIPPED CONTENT (the seat's brief of 2026-11-21, ruling 3, written
 * for the deletion of the four dev weapons).
 *
 * <p>Before this test a scenario naming a weapon that no longer ships failed only at run time, on a server: the
 * {@code rpg give} replied "Unknown weapon ..." and the next {@code hold} skipped the row with "no hotbar slot holds
 * ...". Nothing in the build could see it.
 *
 * <p><b>WHAT IS CHECKED, by step:</b>
 * <ul>
 *   <li>{@code cmd: "rpg give <id>"}: a weapon id, or a shield or accessory id. Shields and accessories take their id
 *       from the FILE NAME ({@code ShieldLoader} and {@code AccessoryLoader}'s {@code idOf}, READ), weapons from their
 *       {@code id:} key. Armor and tools were NOT resolved here until 2026-11-23, when GATE-unique-enchant-slot gave
 *       iron_chestplate and the resolver was widened, deliberately, through ArmorLoader and ToolLoader.</li>
 *   <li>{@code hold: <id>}: a weapon id, except {@code stone} and {@code empty} ({@code SelfTestDrivers.hold}'s two
 *       non-weapon arms).</li>
 *   <li>{@code probe_inventory: <id>}: a weapon id ({@code SelfTestDrivers} matches it with
 *       {@code WeaponItems.weaponId}).</li>
 *   <li>{@code shift_click: "<top|bottom> <id>"}: the id is a weapon id.</li>
 * </ul>
 *
 * <p>Content is read from the SOURCE tree, never the classpath, so a stale copy left in a warm {@code target/} cannot
 * answer for a file that was deleted ({@code ContentFreshnessTest}'s hazard). The scenarios come from the classpath
 * ({@code ScenarioLoader}, as {@link SelfTestScenariosTest} reads them): a clean build is assumed for those.
 */
class SelfTestWeaponIdsTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final Pattern WEAPON_ID = Pattern.compile("(?m)^id:\\s*(\\S+)\\s*$");
    private static final Pattern GIVE = Pattern.compile("^rpg give (\\S+)");

    private static ScenarioLoader.Loaded shipped() {
        return ScenarioLoader.load(path -> SelfTestWeaponIdsTest.class.getClassLoader().getResourceAsStream(path));
    }

    private static List<Path> yaml(String kind) {
        try (Stream<Path> files = Files.list(CONTENT.resolve(kind))) {
            return files.filter(p -> p.toString().endsWith(".yml")).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Every shipped weapon's {@code id:}, at column 0. */
    static Set<String> weaponIds() {
        Set<String> ids = new TreeSet<>();
        for (Path p : yaml("weapons")) {
            try {
                Matcher m = WEAPON_ID.matcher(Files.readString(p, StandardCharsets.UTF_8));
                assertTrue(m.find(), p + " has no id: line -- the weapon id scan is blind to it");
                ids.add(m.group(1));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return ids;
    }

    /**
     * Shields and accessories: the file name is the id. AND, since 2026-11-23, ARMOR AND TOOLS, WIDENED DELIBERATELY as
     * this class's javadoc required the first time a scenario gave one (GATE-unique-enchant-slot US3 and US4 give
     * {@code iron_chestplate}). An armor file holds several pieces, each with its own id, so those ids are read through
     * the real {@code ArmorLoader} and {@code ToolLoader} rather than parsed here; {@link #armorAndToolIdsLoad} has the
     * control.
     */
    static Set<String> fileNamedGearIds() {
        Set<String> ids = new TreeSet<>();
        for (String kind : List.of("shields", "accessories", "keys")) {   // "keys" since 2026-12-22: GATE-seventh-update EY1 gives the Eye of Enderman, a key item whose file name is its id (RpgCommand.give resolves key items)
            for (Path p : yaml(kind)) {
                String name = p.getFileName().toString();
                ids.add(name.substring(0, name.length() - ".yml".length()));
            }
        }
        ids.addAll(armorAndToolIds());
        return ids;
    }

    /** Every shipped accessory's id: its file name. */
    static Set<String> accessoryIds() {
        Set<String> ids = new TreeSet<>();
        for (Path p : yaml("accessories")) {
            String name = p.getFileName().toString();
            ids.add(name.substring(0, name.length() - ".yml".length()));
        }
        return ids;
    }

    /** Every shipped tool's id, by the loader the server uses (a HOLD or PROBE_INVENTORY may name one, GATE-tools). */
    static Set<String> toolIds() {
        java.util.logging.Logger quiet = java.util.logging.Logger.getLogger("SelfTestWeaponIdsTest-tools-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        Set<String> ids = new TreeSet<>();
        new io.github.butterflysmp.rpg.paper.content.ToolLoader(quiet).loadAll(CONTENT.resolve("tools").toFile())
                .all().forEach(t -> ids.add(t.id()));
        return ids;
    }

    /** Every shipped armor piece's and tool's id, by the loaders the server uses. */
    static Set<String> armorAndToolIds() {
        java.util.logging.Logger quiet = java.util.logging.Logger.getLogger("SelfTestWeaponIdsTest-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        java.io.File content = Path.of("src", "main", "resources", "content").toFile();
        Set<String> ids = new TreeSet<>();
        new io.github.butterflysmp.rpg.paper.content.ArmorLoader(quiet).loadAll(new java.io.File(content, "armor"))
                .all().forEach(a -> ids.add(a.id()));
        new io.github.butterflysmp.rpg.paper.content.ToolLoader(quiet).loadAll(new java.io.File(content, "tools"))
                .all().forEach(t -> ids.add(t.id()));
        return ids;
    }

    /** The control for the widening: 28 armor pieces (2026-11-25: + copper) and 5 tools, and iron_chestplate among them. */
    @org.junit.jupiter.api.Test
    void armorAndToolIdsLoad() {
        Set<String> ids = armorAndToolIds();
        org.junit.jupiter.api.Assertions.assertEquals(66, ids.size(), ids.toString());   // RESTATED 2026-12-19 (the elytra): + elytra (37 armor + 29 tools), 65 -> 66; RESTATED 2026-12-19 (the Voidren set): + the four voidren pieces (36 armor + 29 tools), 61 -> 65; 2026-12-03: + the four wither_rot pieces (32 armor + 29 tools); 2026-12-02: + the twenty crafted tools and the four netherite tools (28 armor + 29 tools)
        org.junit.jupiter.api.Assertions.assertTrue(ids.contains("iron_chestplate"));
        org.junit.jupiter.api.Assertions.assertTrue(ids.contains("iron_pickaxe"));
    }

    /**
     * The weapon id a step names, or empty for a step that names none. {@code give} is reported with a {@code give }
     * prefix, because it resolves against the wider set.
     */
    static Optional<String> named(Scenario.Step step) {
        String a = step.arg().trim();
        return switch (step.verb()) {
            case CMD -> {
                Matcher m = GIVE.matcher(a);
                yield m.find() ? Optional.of("give " + m.group(1)) : Optional.empty();
            }
            case HOLD -> a.equals("stone") || a.equals("empty") ? Optional.empty() : Optional.of(a);
            case PROBE_INVENTORY -> Optional.of(a);
            case SHIFT_CLICK -> {
                String[] parts = a.split("\\s+");
                yield Optional.of(parts.length == 2 ? parts[1] : "<unparsed shift_click '" + a + "'>");
            }
            default -> Optional.empty();
        };
    }

    /** Every named id that does not resolve, as {@code gate#row id}. */
    static List<String> unresolved(Iterable<Scenario> scenarios, Set<String> weapons, Set<String> otherGear,
                                   List<String> seen) {
        List<String> bad = new ArrayList<>();
        for (Scenario s : scenarios) {
            for (Scenario.Step step : s.steps()) {
                Optional<String> id = named(step);
                if (id.isEmpty()) continue;
                String n = id.get();
                seen.add(s.gate() + "#" + s.row() + " " + n);
                boolean give = n.startsWith("give ");
                String bare = give ? n.substring("give ".length()) : n;
                // A SHIFT_CLICK may name armor too since 2026-11-25 (the driver matches armor_id, GATE-armor-sets AS13).
                boolean shift = step.verb() == Scenario.Verb.SHIFT_CLICK;
                // A HOLD may name an accessory since 2026-11-26 (the driver matches accessory_id, GATE-healing-tome).
                boolean holdAccessory = step.verb() == Scenario.Verb.HOLD && accessoryIds().contains(bare);
                // A HOLD or PROBE_INVENTORY may name a tool since 2026-12-02 (both drivers match tool_id, GATE-tools).
                boolean holdOrProbeTool = (step.verb() == Scenario.Verb.HOLD || step.verb() == Scenario.Verb.PROBE_INVENTORY)
                        && toolIds().contains(bare);
                boolean ok = weapons.contains(bare) || ((give || shift) && otherGear.contains(bare));
                ok = ok || holdAccessory || holdOrProbeTool;
                if (!ok) bad.add(s.gate() + "#" + s.row() + " " + step.verb() + " " + bare);
            }
        }
        return bad;
    }

    /**
     * THE ONE GATE ALLOWED TO NAME A WEAPON THAT DOES NOT SHIP, and only these ids: GATE-remove-dev-weapons.md reads,
     * on purpose, what a deleted id does (a held copy probed, a give refused). Pinned EXACTLY below, so a deleted id
     * cannot creep into any other gate, or into this one beyond the rows that read it.
     */
    static final String DELETION_GATE = "remove-dev-weapons";
    static final List<String> DELETION_GATE_STEPS = List.of(
            "remove-dev-weapons#DW1 PROBE_INVENTORY ironblade", "remove-dev-weapons#DW1 PROBE_INVENTORY emberblade",
            "remove-dev-weapons#DW1 PROBE_INVENTORY hunters_bow", "remove-dev-weapons#DW1 PROBE_INVENTORY quiver_stone",
            "remove-dev-weapons#DW2 CMD ironblade", "remove-dev-weapons#DW2 CMD emberblade",
            "remove-dev-weapons#DW2 CMD hunters_bow", "remove-dev-weapons#DW2 CMD quiver_stone");

    /**
     * THE SECOND, ADDED 2026-11-21 (feat/ember-staff-deleted): GATE-crystal-shard-staff.md's ES1 reads what the deleted
     * {@code ember_staff} does, exactly as DW1 and DW2 did for the four: a held copy probed, a give refused, the probe
     * again. Pinned EXACTLY, step by step, like the first.
     */
    static final String EMBER_STAFF_GATE = "crystal-shard-staff";
    static final List<String> EMBER_STAFF_GATE_STEPS = List.of(
            "crystal-shard-staff#ES1 PROBE_INVENTORY ember_staff", "crystal-shard-staff#ES1 CMD ember_staff",
            "crystal-shard-staff#ES1 PROBE_INVENTORY ember_staff");

    /**
     * THE THIRD, ADDED 2026-12-19 (the Voidren Eye weapon deleted; Ben: "This means the weapon will not exist anymore"):
     * GATE-fourth-update is FROZEN (its scenario and document are not edited), and its rows VE1, VE2 and VE3 give and
     * hold {@code voidren_eye}, read on its own head before the weapon was deleted. Pinned EXACTLY, step by step, like
     * the first two: VE3's {@code mount: voidren_eye} is no step this resolver reads ({@link #named}), so it is not here.
     * A server running those rows now gets "Unknown weapon" for the give and skips each row at the hold.
     */
    static final String VOIDREN_EYE_GATE = "fourth-update";
    static final List<String> VOIDREN_EYE_GATE_STEPS = List.of(
            "fourth-update#VE1 CMD voidren_eye", "fourth-update#VE1 HOLD voidren_eye",
            "fourth-update#VE2 CMD voidren_eye", "fourth-update#VE2 HOLD voidren_eye",
            "fourth-update#VE3 CMD voidren_eye", "fourth-update#VE3 HOLD voidren_eye");

    /**
     * THE FOURTH, ADDED 2026-12-20 (gate/fifth-update, the one gate of update 5): GATE-fifth-update.md's VS5 reads the
     * REFUSAL of {@code rpg give voidren_eye} (#614 deleted the weapon). Pinned EXACTLY, step by step, like the first
     * three: the one give, and nothing else unresolved in that gate.
     */
    static final String VOIDREN_EYE_REFUSAL_GATE = "fifth-update";
    static final List<String> VOIDREN_EYE_REFUSAL_GATE_STEPS = List.of("fifth-update#VS5 CMD voidren_eye");

    /**
     * Every breach, over the given gates: each unresolved step of a gate with no exemption, and each pinned gate whose
     * unresolved steps are not EXACTLY its pinned list. Empty when every id resolves or is pinned. (Extracted 2026-12-19
     * from {@link #everyWeaponIdAScenarioNamesShips} so a fixture can prove the pins are not a blanket.)
     */
    static List<String> breaches(Map<String, List<Scenario>> gates, Set<String> weapons, Set<String> other,
                                 List<String> seen) {
        List<String> bad = new ArrayList<>();
        List<String> deletionGate = new ArrayList<>();
        List<String> emberStaffGate = new ArrayList<>();
        List<String> voidrenEyeGate = new ArrayList<>();
        List<String> voidrenEyeRefusalGate = new ArrayList<>();
        for (var gate : gates.entrySet()) {
            List<String> found = unresolved(gate.getValue(), weapons, other, seen);
            if (gate.getKey().equals(DELETION_GATE)) deletionGate.addAll(found);
            else if (gate.getKey().equals(EMBER_STAFF_GATE)) emberStaffGate.addAll(found);
            else if (gate.getKey().equals(VOIDREN_EYE_GATE)) voidrenEyeGate.addAll(found);
            else if (gate.getKey().equals(VOIDREN_EYE_REFUSAL_GATE)) voidrenEyeRefusalGate.addAll(found);
            else bad.addAll(found);
        }
        if (gates.containsKey(DELETION_GATE) && !DELETION_GATE_STEPS.equals(deletionGate)) {
            bad.add("the deletion gate names the four deleted ids in exactly its two reading rows, and nothing else "
                    + "unresolved: " + deletionGate);
        }
        if (gates.containsKey(EMBER_STAFF_GATE) && !EMBER_STAFF_GATE_STEPS.equals(emberStaffGate)) {
            bad.add("the crystal staff gate names ember_staff in exactly its one reading row, and nothing else "
                    + "unresolved: " + emberStaffGate);
        }
        if (gates.containsKey(VOIDREN_EYE_GATE) && !VOIDREN_EYE_GATE_STEPS.equals(voidrenEyeGate)) {
            bad.add("the fourth update's gate names voidren_eye in exactly the give and hold of VE1 to VE3, and nothing "
                    + "else unresolved: " + voidrenEyeGate);
        }
        if (gates.containsKey(VOIDREN_EYE_REFUSAL_GATE) && !VOIDREN_EYE_REFUSAL_GATE_STEPS.equals(voidrenEyeRefusalGate)) {
            bad.add("the fifth update's gate names voidren_eye in exactly VS5's give, and nothing else unresolved: "
                    + voidrenEyeRefusalGate);
        }
        return bad;
    }

    @Test
    void everyWeaponIdAScenarioNamesShips() {
        Set<String> weapons = weaponIds();
        Set<String> other = fileNamedGearIds();
        List<String> seen = new ArrayList<>();
        Map<String, List<Scenario>> gates = shipped().gates();
        assertTrue(gates.keySet().containsAll(List.of(DELETION_GATE, EMBER_STAFF_GATE, VOIDREN_EYE_GATE,
                        VOIDREN_EYE_REFUSAL_GATE)),
                "CONTROL: the four pinned gates ship, so each pin is compared, not skipped: " + gates.keySet());
        assertEquals(List.of(), breaches(gates, weapons, other, seen), "scenario steps naming a weapon that does not "
                + "ship; each would fail on a server, not in the build");
        // THE POSITIVE CONTROL: the scan saw the steps. Every GIVE, HOLD (not stone/empty), PROBE_INVENTORY and
        // SHIFT_CLICK in the shipped scenarios, counted from the files on 2026-11-21 after the deletion:
        // grep -hE '^\s*- (hold|probe_inventory|shift_click):|rpg give ' paper/src/main/resources/selftest/*.yml
        // minus the 13 hold: stone and 1 hold: empty lines.
        assertTrue(seen.size() > 50, "the scan saw only " + seen.size() + " weapon-naming steps: " + seen);
        assertTrue(seen.stream().anyMatch(s -> s.endsWith(" give boltor")), "the control: a give of the Boltor is seen");
        assertTrue(seen.stream().anyMatch(s -> s.endsWith(" bottom boltor") || s.endsWith(" boltor")),
                "the control: a hold or probe of the Boltor is seen");
    }

    /** The resolver CAUSES the condition: a step naming a weapon that does not ship is reported, by verb. */
    @Test
    void aStepNamingAWeaponThatDoesNotShipIsReported() {
        Set<String> weapons = weaponIds();
        assertFalse(weapons.contains("emberblade"), "the fixture: emberblade no longer ships");
        assertTrue(weapons.contains("iron_sword"), "the control: iron_sword ships");
        Scenario s = new Scenario("probe", "X1", List.of(
                new Scenario.Step(Scenario.Verb.CMD, "rpg give emberblade"),
                new Scenario.Step(Scenario.Verb.HOLD, "emberblade"),
                new Scenario.Step(Scenario.Verb.PROBE_INVENTORY, "emberblade"),
                new Scenario.Step(Scenario.Verb.SHIFT_CLICK, "bottom emberblade"),
                new Scenario.Step(Scenario.Verb.CMD, "rpg give iron_sword"),
                new Scenario.Step(Scenario.Verb.HOLD, "iron_sword"),
                new Scenario.Step(Scenario.Verb.HOLD, "stone"),
                new Scenario.Step(Scenario.Verb.HOLD, "empty"),
                new Scenario.Step(Scenario.Verb.CMD, "rpg give shield"),
                new Scenario.Step(Scenario.Verb.CMD, "rpg give brawlers_gauntlet")));
        assertEquals(List.of("probe#X1 CMD emberblade", "probe#X1 HOLD emberblade", "probe#X1 PROBE_INVENTORY emberblade",
                        "probe#X1 SHIFT_CLICK emberblade"),
                unresolved(List.of(s), weapons, fileNamedGearIds(), new ArrayList<>()));
    }

    /**
     * 2026-12-19: THE FOURTH UPDATE'S PIN IS NOT A BLANKET. Fixtures, never the frozen scenario: (a) the shipped VE rows'
     * exact steps pass; (b) the same rows with ONE more missing id in VE1 are a breach; (c) a VE row's exact steps under
     * ANOTHER gate's name are a breach, step by step; (d) a fourth-update row other than VE1 to VE3 naming voidren_eye is
     * a breach.
     */
    @Test
    void theFourthUpdatePinIsStepByStep_notTheWholeScenario() {
        Set<String> weapons = weaponIds();
        Set<String> other = fileNamedGearIds();
        assertFalse(weapons.contains("voidren_eye"), "the fixture: voidren_eye no longer ships (deleted 2026-12-19)");
        List<Scenario> ve = new ArrayList<>();
        for (String row : List.of("VE1", "VE2", "VE3")) ve.add(veRow(VOIDREN_EYE_GATE, row));
        // (a) exactly the pinned steps: no breach.
        assertEquals(List.of(), breaches(Map.of(VOIDREN_EYE_GATE, ve), weapons, other, new ArrayList<>()));
        // (b) one more missing id in VE1's own steps.
        List<Scenario> plus = new ArrayList<>(ve);
        List<Scenario.Step> ve1 = new ArrayList<>(ve.getFirst().steps());
        ve1.add(new Scenario.Step(Scenario.Verb.HOLD, "emberblade"));
        plus.set(0, new Scenario(VOIDREN_EYE_GATE, "VE1", ve1));
        assertEquals(List.of("the fourth update's gate names voidren_eye in exactly the give and hold of VE1 to VE3, and "
                        + "nothing else unresolved: [fourth-update#VE1 CMD voidren_eye, fourth-update#VE1 HOLD voidren_eye, "
                        + "fourth-update#VE1 HOLD emberblade, fourth-update#VE2 CMD voidren_eye, fourth-update#VE2 HOLD "
                        + "voidren_eye, fourth-update#VE3 CMD voidren_eye, fourth-update#VE3 HOLD voidren_eye]"),
                breaches(Map.of(VOIDREN_EYE_GATE, plus), weapons, other, new ArrayList<>()));
        // (c) the same steps under another gate: every one reported.
        Map<String, List<Scenario>> two = new LinkedHashMap<>();
        two.put(VOIDREN_EYE_GATE, ve);
        two.put("some-other-gate", List.of(veRow("some-other-gate", "VE1")));
        assertEquals(List.of("some-other-gate#VE1 CMD voidren_eye", "some-other-gate#VE1 HOLD voidren_eye"),
                breaches(two, weapons, other, new ArrayList<>()));
        // (d) a fourth row in the pinned gate.
        List<Scenario> four = new ArrayList<>(ve);
        four.add(veRow(VOIDREN_EYE_GATE, "SP1"));
        assertEquals(1, breaches(Map.of(VOIDREN_EYE_GATE, four), weapons, other, new ArrayList<>()).size());
    }

    /** A VE row's two steps that name the weapon, as the frozen scenario authors them. */
    private static Scenario veRow(String gate, String row) {
        return new Scenario(gate, row, List.of(
                new Scenario.Step(Scenario.Verb.CMD, "rpg give voidren_eye"),
                new Scenario.Step(Scenario.Verb.HOLD, "voidren_eye"),
                new Scenario.Step(Scenario.Verb.CMD, "rpg give iron_sword")));
    }

    /** 2026-12-02 (GATE-tools): a HOLD or PROBE_INVENTORY may name a shipped tool; armor is still refused there. */
    @Test
    void aHoldOrProbeMayNameAToolButNotArmor() {
        Scenario s = new Scenario("probe", "X2", List.of(
                new Scenario.Step(Scenario.Verb.HOLD, "diamond_pickaxe"),
                new Scenario.Step(Scenario.Verb.PROBE_INVENTORY, "netherite_pickaxe"),
                new Scenario.Step(Scenario.Verb.HOLD, "diamond_helmet")));
        assertEquals(List.of("probe#X2 HOLD diamond_helmet"),
                unresolved(List.of(s), weaponIds(), fileNamedGearIds(), new ArrayList<>()));
        // Mutation: drop the tool arm from the resolver -> the two tool steps are reported -> reddens.
    }
}
