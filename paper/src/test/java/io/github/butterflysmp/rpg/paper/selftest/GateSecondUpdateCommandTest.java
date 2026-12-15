package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-second-update (the seat's brief and its Amendment 1, 2026-12-15): typed ALONE; lint clean; every staged mob is
 * GATE-first-update's body, summoned by vanilla's {@code summon} (no mob_id of ours, M4e), placed by G1 one tick after its
 * summon and probed after; LT2's two add {@code DeathLootTable:"minecraft:empty"}; each row's hand is its own; his level
 * is READ, never staged; nothing aims at him; LT2 turns the force switch on and off in the row; ONE ask, the brief's
 * words, in its own last row; the parse table carries every command the gate sends.
 */
class GateSecondUpdateCommandTest {

    static final String GATE = "second-update";
    static final Path DOC = Path.of("..", "docs", "gates", "GATE-second-update.md");
    static final List<String> ROWS = List.of("HS1", "PI1", "SW1", "CL1", "PB1", "KO1", "LT1", "LT2", "SJ1", "SC1", "FI1",
            "ASK1");

    /** The brief's ask, word for word, after the mode word. */
    static final String ASK = "A moment ago your Flint Staff hit a zombie. Did the damage number show your flame in front"
            + " of it? Answer: flame, or box.";

    /** first-update's body (MW1's with NoAI:1b), with the tag and offset left open. */
    static String zombie(String tag, int east) {
        return "CMD summon zombie ~" + east + " ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:[\"" + tag
                + "\",\"selftest\"],attributes:[{id:\"minecraft:max_health\",base:200.0},{id:\"minecraft:attack_damage\","
                + "base:0.0},{id:\"minecraft:movement_speed\",base:0.0}],Health:200.0f}";
    }

    /** LT2's body: the same with no IsBaby (a skeleton or stray has none) and an empty vanilla loot table. */
    static String lootBody(String type, String tag) {
        return "CMD summon " + type + " ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,DeathLootTable:\"minecraft:empty\","
                + "Tags:[\"" + tag + "\",\"selftest\"],attributes:[{id:\"minecraft:max_health\",base:200.0},"
                + "{id:\"minecraft:attack_damage\",base:0.0},{id:\"minecraft:movement_speed\",base:0.0}],Health:200.0f}";
    }

    static ScenarioLoader.Loaded loaded() {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> GateSecondUpdateCommandTest.class.getClassLoader()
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

    static String doc() throws IOException {
        return Files.readString(DOC, StandardCharsets.UTF_8).replace("\r", "");
    }

    private static List<String> queue(String typed) {
        ScenarioLoader.Loaded l = loaded();
        var parsed = SelfTestGateList.parse(typed, l.gates());
        assertNull(parsed.refusal(), typed);
        var q = SelfTestGateList.queue(parsed, l.gates());
        assertNull(SelfTestGateList.padRefusal(q), typed);
        return q.stream().map(s -> s.gate() + "#" + s.row()).toList();
    }

    @Test
    void typedAlone_setupThenTheTwelveRows() {
        List<String> expected = new ArrayList<>(List.of(GATE + "#setup"));
        ROWS.forEach(r -> expected.add(GATE + "#" + r));
        assertEquals(expected, queue(GATE));
    }

    /** Lint clean, every rule; the setup is the pad, night, clear, normal, traced, no spawns, and preflights SC1's run. */
    @Test
    void lintClean_andTheSetupIsNightClearNormalTraced() {
        assertEquals(List.of(), ScenarioLint.lint(GATE, loaded().gates().get(GATE)).stream().map(ScenarioLint.Finding::line)
                .toList());
        List<String> setup = loaded().gates().get(GATE).getFirst().steps().stream().map(s -> s.verb() + " " + s.arg()).toList();
        assertEquals("PAD ", setup.getFirst());
        assertTrue(setup.contains("PREFLIGHT -2 -4 42 4"), "the box reaches c1's column, 40, and past it");
        assertTrue(setup.contains("TRACE true") && setup.contains("DIFFICULTY normal"), setup.toString());
        assertTrue(setup.contains("CMD time set 18000") && setup.contains("CMD weather clear"), setup.toString());
        assertTrue(setup.contains("CMD gamerule spawn_mobs false"), setup.toString());
    }

    /** G1: every summon is placed one tick after it by its own tag, then probed (health and place) after the placing. */
    @Test
    void everyBody_isFirstUpdatesBody_placedByG1_probedAfter() {
        Map<String, List<String>> bodies = Map.of(
                "HS1", List.of(zombie("h1", 4)),
                "PI1", List.of(zombie("q1", 3), zombie("q2", 5), zombie("q3", 7)),
                "LT2", List.of(lootBody("skeleton", "k1"), lootBody("stray", "k2")),
                "SJ1", List.of(zombie("j1", 3)),
                "SC1", List.of(zombie("c1", 40)),
                "FI1", List.of(zombie("f1", 4)));
        for (String row : ROWS) {
            List<String> st = steps(row);
            List<String> summons = st.stream().filter(s -> s.startsWith("CMD summon ")).toList();
            assertEquals(bodies.getOrDefault(row, List.of()), summons, row);
        }
        for (var e : bodies.entrySet()) {
            List<String> st = steps(e.getKey());
            for (String body : e.getValue()) {
                String tag = body.replaceAll("(?s).*Tags:\\[\"([a-z0-9]+)\".*", "$1");
                String east = body.replaceAll("^CMD summon [a-z]+ ~(\\d+) .*", "$1");
                String place = "CMD execute align xz positioned ~" + east + ".5 ~ ~0.5 run tp @e[tag=" + tag + ",distance=.."
                        + (tag.equals("c1") ? 48 : 16) + ",limit=1] ~ ~ ~ 90 0";
                int i = st.indexOf(place);
                assertTrue(i > st.indexOf(body), e.getKey() + " " + tag + ": placed after its summon");
                assertTrue(st.indexOf("PROBE_AT " + tag) > i, e.getKey() + " " + tag + ": its place read after the placing");
                assertFalse(body.contains("mob_id"), "no mob_id of ours (M4e)");
            }
        }
        for (var e : bodies.entrySet()) {
            List<String> st = steps(e.getKey());
            for (String body : e.getValue()) {
                if (e.getKey().equals("PI1") && !body.contains("\"q1\"")) continue;   // q2, q3 follow q1 at once
                assertEquals("CMD execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0", st.get(st.indexOf(body) - 1),
                        e.getKey() + ": his stand first");
            }
        }
    }

    /** The hands: HS1 and PI1 each one enchant alone at its level; every hit row clears the enchants and sets 100. */
    @Test
    void eachHandIsStagedInTheRow() {
        assertEquals(List.of("CMD rpg enchant clear", "CMD rpg enchant candidate 0 heavy_shots", "CMD rpg enchant level 0 0 3",
                "CMD rpg enchant active 0 0"), steps("HS1").stream().filter(s -> s.startsWith("CMD rpg enchant ") && !s.endsWith("show")).toList());
        assertEquals(List.of("CMD rpg enchant clear", "CMD rpg enchant candidate 0 piercing", "CMD rpg enchant level 0 0 1",
                "CMD rpg enchant active 0 0"), steps("PI1").stream().filter(s -> s.startsWith("CMD rpg enchant ") && !s.endsWith("show")).toList());
        for (String row : List.of("HS1", "PI1", "CL1", "LT2", "SJ1", "SC1", "FI1")) {
            List<String> st = steps(row);
            assertTrue(st.indexOf("CMD rpg enchant clear") >= 0 && st.contains("CMD rpg gearscore set 100"), row);
            assertTrue(st.indexOf("CMD rpg enchant clear") < st.indexOf("CMD rpg gearscore set 100"), row);
        }
        for (String row : List.of("HS1", "PI1")) {
            List<String> st = steps(row);
            assertTrue(st.indexOf("CMD rpg rounds 1") < st.indexOf("USE "), row + ": one round, then the press");
            assertEquals(1, st.stream().filter(s -> s.startsWith("USE ")).count(), row + ": one bolt");
            assertTrue(st.contains("ACCESSORY clear"), row + ": no class term");
        }
        for (String row : ROWS) {
            if (row.equals("ASK1")) continue;
            List<String> st = steps(row);
            int clear = st.indexOf("CLEAR_INVENTORY ");
            assertTrue(clear >= 0 && clear <= 2, row);
            assertEquals("CLEAR_STATE ", st.get(clear + 1), row);
        }
        assertTrue(all().stream().noneMatch(s -> s.contains("playerxp")), "his level is READ (50), never staged");
    }

    /** SW1 (M3): the repair read before the one shot, the damage read after it. */
    @Test
    void sw1_repairBefore_damageAfter_oneShot() {
        List<String> st = steps("SW1");
        int repair = st.indexOf("CMD rpg durability repair 1");
        int release = st.indexOf("RELEASE 12");
        int damage = st.indexOf("CMD rpg durability damage 1");
        assertTrue(repair > 0 && repair < release && release < damage, st.toString());
        assertEquals(1, st.stream().filter(s -> s.startsWith("RELEASE ")).count());
        assertTrue(st.indexOf("CMD rpg enchant clear") < repair, "no Unbreaking");
    }

    /** CL1 (M2): two presses of the staff, the second on its cooldown; a wait for the hold's end after. */
    @Test
    void cl1_twoPresses_theWaitAfter() {
        List<String> st = steps("CL1");
        assertEquals(2, st.stream().filter(s -> s.startsWith("USE ")).count());
        assertEquals("WAIT 40", st.getLast());
    }

    /** KO1: mounted by RW4R2's steps; the refused vanilla dismount, read before and after; then his Shift, driven. */
    @Test
    void ko1_mounted_theCommandDismount_thenTheShift() {
        List<String> st = steps("KO1");
        int mount = st.indexOf("MOUNT bone_whistle");
        int ride = st.indexOf("CMD ride @s dismount");
        int sneak = st.indexOf("SNEAK on");
        assertTrue(mount > 0 && mount < ride && ride < sneak, st.toString());
        assertEquals("PROBE_RIDE bone_whistle", st.get(ride - 1));
        assertEquals("PROBE_RIDE bone_whistle", st.get(ride + 2), "read after the refusal");
        assertTrue(st.lastIndexOf("PROBE_RIDE bone_whistle") > sneak, "read after the Shift");
    }

    /** LT1 (M1): the seats staged and probed before the band is read; the land; each item held and its show read. */
    @Test
    void lt1_seatsStaged_thenTheLand_thenEachItemsShow() {
        List<String> st = steps("LT1");
        int firstGive = st.indexOf("CMD rpg give iron_sword");
        for (String slot : List.of("armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand")) {
            int i = st.indexOf("CMD item replace entity @s " + slot + " with minecraft:air");
            assertTrue(i > 0 && i < firstGive, slot);
        }
        int land = st.indexOf("CMD rpg loot land chest desert_pyramid");
        int band = st.indexOf("CMD rpg gearscore show");
        assertTrue(st.indexOf("CMD rpg gearscore set 400") < band && st.indexOf("CMD rpg gearscore set 350") < band);
        assertTrue(st.indexOf("PROBE_ARMOR ") < band && band < land);
        int knife = st.indexOf("HOLD soul_knife");
        int necklace = st.indexOf("HOLD mana_necklace");
        assertTrue(land < knife && knife < necklace);
        assertEquals(3, st.stream().filter("CMD rpg gearscore show"::equals).count());
        assertTrue(st.subList(knife, necklace).contains("CMD rpg gearscore show"));
        assertEquals("CMD rpg gearscore show", st.get(st.size() - 2));
    }

    /** LT2 (M4): force on first, off last; each body pre-wounded by mobdamage while aimed, then ONE sword attack. */
    @Test
    void lt2_forceOnThenOff_eachBodyPrewoundedThenOneAttack() {
        List<String> st = steps("LT2");
        assertEquals(1, st.stream().filter("CMD rpg loot force on"::equals).count());
        assertEquals(1, st.stream().filter("CMD rpg loot force off"::equals).count());
        assertTrue(st.indexOf("CMD rpg loot force on") < st.indexOf(lootBody("skeleton", "k1")));
        assertEquals("WAIT 2", st.getLast());
        assertEquals("CMD rpg loot force off", st.get(st.size() - 2));
        for (String tag : List.of("k1", "k2")) {
            int attack = st.indexOf("ATTACK " + tag);
            int wound = st.subList(0, attack).lastIndexOf("CMD rpg mobdamage 990");
            assertTrue(wound > st.indexOf("PROBE_AT " + tag), tag);
            assertEquals("AIM " + tag, st.get(wound - 2), tag + ": he looks at it for the wound");
            assertEquals("AIM " + tag, st.get(attack - 2), tag);
            assertEquals("WAIT 1", st.get(attack - 1), tag);
            assertEquals(1, st.stream().filter(("ATTACK " + tag)::equals).count(), tag + ": one hit");
        }
        assertEquals(2, st.stream().filter("PROBE_ENTITIES item 8"::equals).count());
        assertEquals(2, st.stream().filter("CMD execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]"::equals)
                .count(), "the bounded cleanup, after each read");
    }

    /** SJ1, SC1: real hands, each with a tell and a generous wait; no driver presses for him there. */
    @Test
    void sj1_sc1_realHands_aTellAndAGenerousWait_noDrivenPress() {
        for (String row : List.of("SJ1", "SC1")) {
            List<String> st = steps(row);
            int tell = st.indexOf(st.stream().filter(s -> s.startsWith("TELL ")).findFirst().orElseThrow());
            assertTrue(st.get(tell + 1).startsWith("WAIT "), row);
            assertTrue(Long.parseLong(st.get(tell + 1).substring(5)) >= 600, row + ": a generous wait");
            assertTrue(st.stream().noneMatch(s -> s.startsWith("ATTACK ") || s.startsWith("USE ") || s.startsWith("SWING ")),
                    row + ": his own hands");
        }
    }

    /** Amendment 2's F4a: SC1's tell, exactly. */
    static final String SC1_TELL = "Your turn now. A zombie stands far ahead of you, at the end of the pad. Press and hold"
            + " right click with the spear and start sprinting straight at it in the same moment. Keep holding until you run"
            + " into it. The charge only counts for about ten seconds after you press, so if nothing happens, let go and try"
            + " once more. Then take your hands off until the next message.";

    /** Amendment 2's F5: FI1's tell, exactly. */
    static final String FI1_TELL = "Hands off, and watch the zombie in front of you. Your Flint Staff is about to hit it:"
            + " look at the damage number that pops up.";

    /** F2: the skeleton's inventory read follows its item read; the stray's does not get one. No new command. */
    @Test
    void f2_lt2ReadsTheBoneClubInHisInventoryAfterTheSkeletonsItems() {
        List<String> st = steps("LT2");
        int items = st.indexOf("PROBE_ENTITIES item 8");
        assertEquals("PROBE_INVENTORY bone_club", st.get(items + 1));
        assertTrue(items < st.indexOf(lootBody("stray", "k2")), "the skeleton's");
        assertEquals(1, st.stream().filter("PROBE_INVENTORY bone_club"::equals).count());
    }

    /** F4a: SC1's tell is the seat's words. */
    @Test
    void f4_sc1sTellIsTheSeatsWords() {
        assertEquals(List.of("TELL " + SC1_TELL), steps("SC1").stream().filter(s -> s.startsWith("TELL ")).toList());
    }

    /** F5: FI1 tells him to watch after the place read, waits 60, then the aim, one tick and the one press, as before. */
    @Test
    void f5_fi1TellsHimToWatch_thenWaits60_thenAimsAndPresses() {
        List<String> st = steps("FI1");
        int tell = st.indexOf("TELL " + FI1_TELL);
        assertEquals("PROBE_AT f1", st.get(tell - 1));
        assertEquals(List.of("WAIT 60", "AIM f1", "WAIT 1", "USE "), st.subList(tell + 1, tell + 5));
        assertEquals(1, st.stream().filter(s -> s.startsWith("USE ")).count());
    }

    /** Nothing aims a hit at him; ONE ask, in ASK1, the last row, the brief's words. */
    @Test
    void safety_nothingAimsAtHim_oneAskLast() {
        for (String s : all()) {
            assertFalse(s.startsWith("CMD damage") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s"), s);
        }
        assertEquals(1, all().stream().filter(s -> s.startsWith("ASK ")).count());
        assertEquals(List.of("ASK 1 " + SelfTestAsk.DO_FIRST_TICKS + " words " + ASK), steps("ASK1"));
        assertEquals("ASK1", loaded().gates().get(GATE).getLast().row());
        assertEquals("FI1", loaded().gates().get(GATE).get(loaded().gates().get(GATE).size() - 2).row(), "the fire hit just before");
    }

    @Test
    void everyCommandTheGateSendsIsInTheParseCheckTable_verbatim() throws IOException {
        String md = doc();
        int from = md.indexOf("<!-- PARSE-TABLE-BEGIN -->");
        int to = md.indexOf("<!-- PARSE-TABLE-END -->");
        assertTrue(from > 0 && to > from);
        String table = md.substring(from, to);
        TreeSet<String> sent = new TreeSet<>();
        for (Scenario s : loaded().gates().get(GATE)) {
            for (Scenario.Step st : s.steps()) if (st.verb() == Scenario.Verb.CMD) sent.add(st.arg().trim());
        }
        Matcher m = Pattern.compile("THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS \\((\\d+)\\)").matcher(md);
        assertTrue(m.find());
        assertEquals(Integer.parseInt(m.group(1)), sent.size());
        assertEquals(List.of(), sent.stream().filter(c -> !table.contains("`" + c + "`")).toList());
        assertEquals(List.of(), sent.stream().filter(c -> !c.startsWith("rpg "))
                .filter(c -> !table.contains("`execute if entity @s run " + c + "`")).toList());
        assertTrue(table.contains("kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]"), "the control row");
    }
}
