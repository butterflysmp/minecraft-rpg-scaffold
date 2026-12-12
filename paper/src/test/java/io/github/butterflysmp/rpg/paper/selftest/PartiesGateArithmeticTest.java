package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.hud.Sidebar;
import io.github.butterflysmp.rpg.core.party.Allegiance;
import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.menu.MenuIcons;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-parties: every BINDING figure EXECUTED, on the shipped classes and on the scenario's own literals (never typed from a
 * table). The date is fixed here at 2026-12-02 noon UTC; the boot's own date is read at the boot (carried state).
 */
class PartiesGateArithmeticTest {

    private static final Clock DEC_2 = Clock.fixed(Instant.parse("2026-12-02T17:00:00Z"), ZoneOffset.UTC);
    private static final String HIM = "BaronVonYeetus";

    private static String yml() throws IOException {
        return Files.readString(Path.of("src", "main", "resources", "selftest", "GATE-parties.yml"),
                StandardCharsets.UTF_8).replace("\r", "");
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    // ---- SB1

    /** The staged lifetime 21214 is level 13's threshold plus 1234, read off the scenario's own command. */
    @Test
    void sb1_theStagedLevel_isLevel13Plus1234() throws IOException {
        long staged = PlayerLevel.totalForLevel(13) + 1234;
        assertEquals(21214, staged);
        assertTrue(yml().contains("  - cmd: \"rpg playerxp set @s " + staged + " xp\"\n"));
        assertEquals(13, PlayerLevel.effectiveLevel(staged));
        assertEquals(1234, PlayerLevel.intoCurrentLevel(staged));
        assertEquals(2770, PlayerLevel.intoCurrentLevel(staged) + PlayerLevel.xpToNextEffectiveLevel(staged).getAsLong());
        assertEquals(4, 10 * 1234 / 2770, "the bar: floor(10 x 1234 / 2770)");
    }

    /** His vanilla XP, staged 5 levels and 0 points: 55, through the sidebar's own reading (XpCurve.totalPoints). */
    @Test
    void sb1_theVanillaXp_is55() throws IOException {
        assertEquals(55, XpCurve.totalPoints(5, 0.0));
        assertTrue(yml().contains("  - cmd: \"xp set @s 5 levels\"\n  - cmd: \"xp set @s 0 points\"\n"));
    }

    /** Nothing worn or held that carries a score: every seat EMPTY, so 0 (six slots when SB1 was written; five seats since 2026-12-12). */
    @Test
    void sb1_theGearScore_is0() {
        assertEquals(0, GearScore.averageOf(GearScore.bestFive(java.util.List.of())));
    }

    /** SB1's whole SIDEBAR line, as probe_sidebar writes it, at the fixed date. */
    @Test
    void sb1_theWholeLine() {
        var lines = Sidebar.lines(new Sidebar.Input(DEC_2, 21214, 0, 55, Optional.empty()));
        assertEquals("SIDEBAR lines=9"
                + " l0=\"Dec 2, 2026\" [gray]"
                + " l1=\"\" []"
                + " l2=\"Level\" [white bold]"
                + " l3=\"Lv: 13 1,234/2,770\" [aqua, gray]"
                + " l4=\"■■■■■■■■■■\" [aqua, dark_gray]"
                + " l5=\"Gear Score: 0\" [light_purple, white]"
                + " l6=\"\" []"
                + " l7=\"Resources\" [white bold]"
                + " l8=\"XP: 55\" [white, green]", SelfTestDrivers.sidebarLine(Optional.of(lines)));
        assertEquals("■■■■", lines.get(4).spans().get(0).text(), "four aqua");
    }

    // ---- SB2

    /**
     * One weapon held at score 100, nothing else: 100 / 5 = 20 since 2026-12-12 (five seats). GATE-parties predicted 16 for SB2, which
     * was 100 / 6 over six slots: that prediction belongs to the build it was made for, and a re-run now reads 20.
     */
    @Test
    void sb2_aHeldWeaponAt100_is20SinceTheFiveSeats() throws IOException {
        assertEquals(20, GearScore.averageOf(GearScore.bestFive(java.util.List.of(new GearScore.Carried(
                GearScore.Kind.WEAPON, null, false, java.util.OptionalInt.of(100))))));
        assertTrue(yml().contains("  - hold: boltor\n  - cmd: \"rpg gearscore set 100\"\n"));
    }

    /** 36 points from level 5 at 0 lands at level 7 exactly (5 -> 6 costs 17, 6 -> 7 costs 19): 91 = 55 + 36. */
    @Test
    void sb2_36PointsMore_is91() throws IOException {
        assertEquals(17 + 19, 36);
        assertEquals(91, XpCurve.totalPoints(7, 0.0));
        assertEquals(91, 55 + 36);
        assertEquals(7, XpCurve.levelFor(91));
        assertTrue(yml().contains("  - cmd: \"xp add @s 36 points\"\n"));
    }

    /** Each change moves exactly one row: the Gear Score's (5), then the XP's (8). */
    @Test
    void sb2_eachChangeMovesOneRow() {
        var a = Sidebar.lines(new Sidebar.Input(DEC_2, 21214, 0, 55, Optional.empty()));
        var b = Sidebar.lines(new Sidebar.Input(DEC_2, 21214, 16, 55, Optional.empty()));
        var c = Sidebar.lines(new Sidebar.Input(DEC_2, 21214, 16, 91, Optional.empty()));
        assertEquals(List.of(5), io.github.butterflysmp.rpg.core.hud.SidebarDiff.changed(a, b));
        assertEquals(List.of(8), io.github.butterflysmp.rpg.core.hud.SidebarDiff.changed(b, c));
    }

    // ---- PT1, PT2

    /** His max at level 1, naked: the store's player base plus the level's bonus, 100 + 0. Healed: 100/100. */
    @Test
    void pt1_hisHealth_isFull100() {
        assertEquals(0.0, LevelBonus.forLifetimeXp(PlayerLevel.totalForLevel(1)).maxHealth());
        assertEquals(100.0, CombatantStats.DEFAULT_PLAYER_BASE);
    }

    /** PT1's lines after the create: the Party section, his line in OUR health, at level 1 with 55 vanilla points. */
    @Test
    void pt1_theLineAfterTheCreate() {
        var lines = Sidebar.lines(new Sidebar.Input(DEC_2, 0, 0, 55,
                Optional.of(List.of(new Sidebar.Member(HIM, true, true, 100, 100)))));
        assertEquals(12, lines.size());
        assertEquals("Lv: 1 0/1,000", lines.get(3).plain());
        assertEquals("SIDEBAR lines=12 l0=\"Dec 2, 2026\" [gray] l1=\"\" [] l2=\"Level\" [white bold]"
                + " l3=\"Lv: 1 0/1,000\" [aqua, gray] l4=\"■■■■■■■■■■\" [dark_gray]"
                + " l5=\"Gear Score: 0\" [light_purple, white] l6=\"\" [] l7=\"Resources\" [white bold]"
                + " l8=\"XP: 55\" [white, green] l9=\"\" [] l10=\"Party\" [white bold]"
                + " l11=\"★ BaronVonYeetus ❤100/100\" [gold, white, red, white]",
                SelfTestDrivers.sidebarLine(Optional.of(lines)));
        var before = Sidebar.lines(new Sidebar.Input(DEC_2, 0, 0, 55, Optional.empty()));
        assertEquals(List.of(9, 10, 11), io.github.butterflysmp.rpg.core.hud.SidebarDiff.changed(before, lines),
                "the create moves exactly the three party rows");
    }

    // ---- PT3

    /** S-1, THE ONE WOUND: rpg damage 15 (RpgCommand.damageSelf: stats.damage(id, 15, id, true)) at level 1, naked. */
    @Test
    void safety_theOneWound_15() {
        List<HealthChange> changes = new ArrayList<>();
        CombatantStats stats = new CombatantStats(changes::add);
        UUID him = UUID.randomUUID();
        stats.register(him, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.damage(him, 15, him, true);
        assertEquals("before=15.000 after=15.000", "before=" + f(changes.getLast().beforeDefense()) + " after="
                + f(changes.getLast().amount()));
        assertEquals("85.000/100.000", f(stats.current(him)) + "/" + f(stats.max(him)));
    }

    /** THE SAFETY SUM: one rpg damage of 15, and no other wound step in the file. */
    @Test
    void safety_theSum_is15() throws IOException {
        String y = yml();
        // Counted on the COMMAND's own line form: the file's header names "rpg damage 15" in prose too.
        assertEquals(1, y.split("\n  - cmd: \"rpg damage ", -1).length - 1, "one rpg damage COMMAND");
        assertTrue(y.contains("  - cmd: \"rpg damage 15\"\n"));
        assertTrue(15.0 <= 20.0);
    }

    /**
     * A PARTY OF ONE CHANGES NOTHING the pulse decides (A5): in a party of one, with his wolf hurt to 50 and he hurt to 85,
     * the pulse at level I (ally 10, self 10, as TH3 and TH4) heals both by 10; the same as with no party.
     */
    @Test
    void pt3_aPartyOfOne_thePulseHealsHimAndHisWolfAsBefore() {
        UUID him = UUID.nameUUIDFromBytes("him".getBytes()), wolf = UUID.nameUUIDFromBytes("wolf".getBytes());
        PartyBook book = new PartyBook(() -> 0, n -> 0, c -> { });
        Allegiance port = Allegiance.of(book, id -> id.equals(wolf) ? Optional.of(him) : Optional.empty());
        List<RadiantPulse.Candidate> near = List.of(
                new RadiantPulse.Candidate(him, HIM, RadiantPulse.Kind.PLAYER, "world", new io.github.butterflysmp.rpg.core.Vec3(0, 1, 0), true, false, 85, 100),
                new RadiantPulse.Candidate(wolf, HIM + "'s Wolf", RadiantPulse.Kind.SUMMON, "world", new io.github.butterflysmp.rpg.core.Vec3(1, 1, 1), true, false, 50, 100));
        var terms = RadiantPulse.terms(240, List.of(10, 20, 30), 1, List.of()).orElseThrow();
        assertEquals(new RadiantPulse.Terms(240, 10, 10), terms, "radiant_pulse.yml's interval 240 and curve, level I");
        List<String> none = heals(RadiantPulse.decide(terms, 8, him, "world", new io.github.butterflysmp.rpg.core.Vec3(0, 1, 0), port, near));
        book.create(him);
        List<String> one = heals(RadiantPulse.decide(terms, 8, him, "world", new io.github.butterflysmp.rpg.core.Vec3(0, 1, 0), port, near));
        assertEquals(List.of("self 10.000 85.000->95.000", "summon 10.000 50.000->60.000"), one);
        assertEquals(none, one, "a party of one changes nothing");
    }

    private static List<String> heals(RadiantPulse.Decision d) {
        return d.heals().stream().map(h -> h.kind().token() + " " + f(h.amount()) + " " + f(h.before()) + "->" + f(h.after()))
                .toList();
    }

    /** The shipped curve and interval the terms above take, read from radiant_pulse.yml. */
    @Test
    void pt3_theTermsAreTheShippedFile() {
        var y = TomesGateArithmeticTest.content("enchants/radiant_pulse.yml");
        assertEquals(List.of(10, 20, 30), y.getIntegerList("value_by_level"));
        assertEquals(240, y.getInt("radiant_pulse.interval_ticks"));
        assertEquals(8.0, y.getDouble("radiant_pulse.radius"));
    }

    /** PT3's heal waits are TH4's exactly (equip, 10, the wound, 245): so TH4's band for his before carries over. */
    @Test
    void pt3_theHealWaitsAreTh4s() throws IOException {
        assertTrue(yml().contains("  - accessory: \"equip 0\"\n  - wait: 10\n  - cmd: \"rpg damage 15\"\n"
                + "  - probe_regen: \"\"\n  - wait: 245\n  - probe_regen: \"\"\n"));
    }

    // ---- TL1AR

    /**
     * The Recipe Book's preview of the stone pickaxe, its lore's tail EXECUTED through MenuIcons.chromeOver on the minted
     * lore GATE-tools TL1A read (["" []; "Common Pickaxe" [white]]): ONE blank before the footer (RULING L, #403).
     */
    @Test
    void tl1ar_theSlotsTail_oneBlank() {
        List<Component> minted = List.of(MenuIcons.blank(), Component.text("Common Pickaxe"));
        List<Component> chrome = List.of(Component.text("Uses items from your inventory"));
        List<String> lore = MenuIcons.chromeOver(chrome, minted).stream()
                .map(PlainTextComponentSerializer.plainText()::serialize).toList();
        assertEquals(List.of("Uses items from your inventory", "", "Common Pickaxe"), lore);
    }

    // ---- THE CLOCK

    /** The gate's total waits, summed from the file: 666; each row's as the gate states. */
    @Test
    void theTotalTicks_666() throws IOException {
        int total = 0;
        java.util.Map<String, Integer> per = new java.util.LinkedHashMap<>();
        String row = null;
        for (String line : yml().split("\n")) {
            if (line.matches("^[A-Za-z0-9]+:$")) row = line.substring(0, line.length() - 1);
            if (line.startsWith("  - wait: ")) {
                int w = Integer.parseInt(line.substring(10).trim());
                total += w;
                per.merge(row, w, Integer::sum);
            }
        }
        assertEquals(666, total);
        assertEquals(java.util.Map.of("setup", 40, "SB1", 40, "SB2", 84, "PT1", 46, "PT2", 50, "TL1AR", 52, "PT3", 354), per);
    }
}
