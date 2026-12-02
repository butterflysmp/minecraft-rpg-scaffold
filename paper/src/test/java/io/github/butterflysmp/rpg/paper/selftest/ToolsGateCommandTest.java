package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-tools (the seat's brief of 2026-12-02): typed ALONE; lint clean; every row self-staged; SAFETY 0.000's shape (no
 * wound but MG8R's one hit on his golem; every mob NoAI); NO ask and nothing asked of his hands; the crafts through the
 * Recipe Book at a staged level 3; the smithing table only through the driver's own view (nothing taken); the view set
 * one tick before every press and no probe in a press's own tick; the parse table.
 */
class ToolsGateCommandTest {

    static final String GATE = "tools";
    static final List<String> ROWS = List.of("TL1A", "TL1B", "TL2", "TL3", "TL4", "TL5", "TL6", "BL3RAR", "MG8R");
    static final List<String> PRESS_ROWS = List.of("BL3RAR", "MG8R");

    /** MG8R's one hit: a NoAI zombie's mob_attack on HIS GOLEM, by type and within 8 of him (ruling D). */
    static final String GOLEM_WOUND = "CMD damage @e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest] 1"
            + " minecraft:mob_attack by @e[tag=k8,limit=1]";

    /** TL2's old form: a vanilla iron pickaxe carrying our tool_id and the four lore lines it was minted with. */
    static final String OLD_FORM = "CMD give @s minecraft:iron_pickaxe[custom_data={PublicBukkitValues:{\"rpg:tool_id\":"
            + "\"iron_pickaxe\"}},lore=[\"\",\"Bites stone like it owes it money.\",\"\",\"Common Pickaxe\"]]";

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> ToolsGateCommandTest.class.getClassLoader()
                .getResourceAsStream(path));
        assertEquals(List.of(), l.refusals());
        return l;
    }

    static List<String> steps(String row) {
        return loaded().gates().get(GATE).stream().filter(s -> s.row().equals(row)).findFirst().orElseThrow().steps()
                .stream().map(st -> st.verb() + " " + st.arg()).toList();
    }

    static List<String> all() {
        return loaded().gates().get(GATE).stream().flatMap(s -> s.steps().stream()).map(st -> st.verb() + " " + st.arg())
                .toList();
    }

    @Test
    void typedAlone_theRowsInOrder() {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(GATE, l.gates());
        assertNull(parsed.refusal());
        List<String> queue = SelfTestGateList.queue(parsed, l.gates()).stream().map(s -> s.gate() + "#" + s.row()).toList();
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue);
        assertNull(SelfTestGateList.padRefusal(SelfTestGateList.queue(parsed, l.gates())));
    }

    @Test
    void lintClean_everyRowSelfStaged() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        for (String r : ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CLEAR_INVENTORY ") && st.contains("ACCESSORY clear") && st.contains("CLEAR_STATE "), r);
            assertTrue(st.getFirst().startsWith("CMD rpg playerxp set @s "), r + ": his level, staged first");
            assertTrue(st.stream().noneMatch(x -> x.startsWith("AFTER ")), r);
        }
        for (String r : PRESS_ROWS) {
            List<String> st = steps(r);
            assertTrue(st.contains("CLASS mage") && st.contains("CMD rpg maxsummons reset"), r);
            assertTrue(st.indexOf("CMD rpg gearscore set 120") < st.indexOf("USE "), r + ": scored before the cast");
        }
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -13 45 13") && setup.contains("PREFLIGHT_VOID -28 -28 48 28 -8 8"));
        assertTrue(setup.contains("CMD weather clear") && setup.contains("CMD time set 18000") && setup.contains("DIFFICULTY normal"));
    }

    /** SAFETY 0.000's shape: no wound but MG8R's one hit on his golem; every mob NoAI; every kill tagged; no ask, no tell. */
    @Test
    void safety_noWound_everyMobNoAI_noAsk_nothingOfHisHands() {
        List<String> all = all();
        for (String c : all) {
            if (c.equals(GOLEM_WOUND)) continue;
            assertFalse(c.startsWith("CMD rpg damage") || c.startsWith("CMD kill @s") || c.startsWith("CMD damage "), c);
            if (c.startsWith("CMD summon ")) {
                assertTrue(c.contains("NoAI:1b") && c.contains("\"selftest\"]"), "NoAI and tagged: " + c);
            }
            if (c.contains("kill @e[")) {
                assertTrue(c.matches("CMD kill @e\\[tag=[a-z0-9]+,distance=\\.\\.\\d+]")
                        || c.matches("CMD kill @e\\[type=minecraft:(zombie|skeleton|spider|creeper),distance=\\.\\.64,tag=!selftest]"), c);
            }
        }
        assertEquals(1, all.stream().filter(c -> c.startsWith("CMD damage ")).count(), "MG8R's one hit, and no other");
        assertTrue(all.stream().noneMatch(c -> c.startsWith("ASK ") || c.startsWith("TELL ")), "no ask and no tell");
        assertEquals(2, all.stream().filter(c -> c.startsWith("CMD summon ")).count(), "BL3RAR's b3a and MG8R's k8 alone");
    }

    /** The crafts: level 3 staged before /recipes (LEVEL_GATED_MENU); the click is the minted tool's own name. */
    @Test
    void theCrafts_throughTheRecipeBook_atAStagedLevel3() {
        for (String[] r : new String[][] {{"TL1A", "Stone Pickaxe", "stone_pickaxe"}, {"TL1B", "Diamond Pickaxe", "diamond_pickaxe"}}) {
            List<String> st = steps(r[0]);
            assertEquals("CMD rpg playerxp set @s 3 levels", st.getFirst(), r[0]);
            int recipes = st.indexOf("CMD recipes");
            int click = st.indexOf("CLICK " + r[1]);
            assertTrue(recipes > 0 && click > recipes, r[0]);
            assertEquals("DUMP menu", st.get(click - 1), r[0] + ": the menu read before the click");
            assertTrue(st.indexOf("PROBE_INVENTORY " + r[2]) < recipes && st.lastIndexOf("PROBE_INVENTORY " + r[2]) > click, r[0]);
            assertEquals(List.of("HOLD " + r[2], "WAIT 2", "DUMP held"), st.subList(st.size() - 3, st.size()), r[0]);
        }
    }

    /** TL2: the minted iron pickaxe read, then the old form given into an empty hand, read, refreshed, read again. */
    @Test
    void tl2_theIronPickaxe_thenTheOldFormRefreshed() {
        List<String> st = steps("TL2");
        int give = st.indexOf(OLD_FORM);
        assertTrue(give > 0, st.toString());
        assertEquals(List.of("CLEAR_INVENTORY ", "HOLD empty"), st.subList(give - 2, give), "the old form lands in his hand");
        assertEquals(List.of("WAIT 2", "DUMP held", "CMD rpg refresh", "WAIT 2", "DUMP held"), st.subList(give + 1, give + 6));
        assertTrue(st.indexOf("DUMP held") < give, "the minted one read first");
    }

    /** TL3, TL4: the smithing table only through the driver's view; the base held and staged before; nothing taken. */
    @Test
    void theSmithingRows_throughTheDriversViewOnly() {
        List<String> t3 = steps("TL3");
        int held = t3.indexOf("VANILLA_USE netherite held");
        assertEquals("VANILLA_USE netherite plain", t3.get(held + 1), "the unminted control, the same tick");
        assertTrue(t3.indexOf("HOLD diamond_pickaxe") < t3.indexOf("CMD rpg enchant clear"));
        assertTrue(t3.indexOf("CMD rpg durability set 137") < held && t3.indexOf("DUMP held") < held);
        assertEquals(List.of("PROBE_INVENTORY diamond_pickaxe", "PROBE_INVENTORY netherite_pickaxe"),
                t3.subList(t3.size() - 2, t3.size()), "nothing taken, nothing handed back");
        List<String> t4 = steps("TL4");
        assertEquals("VANILLA_USE netherite held", t4.getLast());
        assertTrue(t4.indexOf("HOLD diamond_sword") < t4.indexOf("CMD rpg durability set 211"));
        assertTrue(all().stream().noneMatch(c -> c.startsWith("CLICK ") && c.toLowerCase().contains("netherite")),
                "no click takes a smithing result");
    }

    /** TL5 (RULING A): the armor base given into his empty hand, staged, offered, its control; still his after. */
    @Test
    void tl5_theArmorsOffer_throughTheDriversViewOnly() {
        List<String> t5 = steps("TL5");
        int give = t5.indexOf("CMD rpg give diamond_chestplate");
        assertEquals("HOLD empty", t5.get(give - 1), "the chestplate lands in his empty hand (AS14's form)");
        int held = t5.indexOf("VANILLA_USE netherite held");
        assertEquals("VANILLA_USE netherite plain", t5.get(held + 1), "the unminted control, the same tick");
        assertTrue(t5.indexOf("CMD rpg durability set 173") < held && t5.indexOf("DUMP held") < held);
        assertEquals("DUMP held", t5.getLast(), "nothing taken: still in his hand");
    }

    /** TL6 (RULING P): a plain netherite tool, then a plain netherite chestplate, each given into an empty hand and read. */
    @Test
    void tl6_aPlainNetheritePieceArrives_twice() {
        List<String> t6 = steps("TL6");
        int pick = t6.indexOf("CMD give @s minecraft:netherite_pickaxe 1");
        int chest = t6.indexOf("CMD give @s minecraft:netherite_chestplate 1");
        assertEquals("HOLD empty", t6.get(pick - 1));
        assertEquals("HOLD empty", t6.get(chest - 1));
        assertEquals(List.of("WAIT 3", "PROBE_INVENTORY netherite_pickaxe", "DUMP held"), t6.subList(pick + 1, pick + 4),
                "read after the next tick, when the conversion lands");
        assertEquals(List.of("WAIT 3", "DUMP held"), t6.subList(chest + 1, chest + 3));
    }

    /** The view set one tick before every press; no probe in a press's own tick. */
    @Test
    void everyPress_viewSetOneTickBefore_andNoReadInItsTick() {
        for (String r : PRESS_ROWS) {
            List<String> st = steps(r);
            int i = st.indexOf("USE ");
            assertEquals(List.of("CMD tp @s ~ ~ ~ -90 0", "WAIT 1"), st.subList(i - 2, i), r);
            assertFalse(st.get(i + 1).startsWith("PROBE"), r + ": no probe in a press's own tick");
            assertEquals(1, st.stream().filter(s -> s.equals("USE ")).count(), r + ": one press");
        }
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = Files.readString(Path.of("..", "docs", "gates", "GATE-tools.md"), StandardCharsets.UTF_8)
                .replace("\r", "");
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from);
        String table = md.substring(from, to);
        TreeSet<String> sent = sentCommands();
        Matcher m = Pattern.compile("THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS \\((\\d+)\\)").matcher(md);
        assertTrue(m.find());
        assertEquals(Integer.parseInt(m.group(1)), sent.size());
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("`" + c + "`")).toList());
        assertEquals(List.of(), sent.stream().filter(c -> !MiniGolemGateCommandTest.isOurs(c))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }

    static TreeSet<String> sentCommands() {
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        return sent;
    }
}
