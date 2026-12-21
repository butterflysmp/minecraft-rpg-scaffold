package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ORDER OF EVERY TOOLTIP (the seat's O1 and O4, 2026-12-12; BEN: "13. Rework the ordering of item lore: Name, GS,
 * Element, Enchant 1, Enchant 2, Enchant 3, Enchant 4, space, Ability 1, space, Ability 2, space, Flair line, space, Rarity
 * &amp; Class &amp; Type"). Executed over every shipped gear item, bare and enchanted ({@link GearTooltipFixtures}).
 *
 * <p>Each tooltip is cut at its blank lines into blocks, and each block is named by its FIRST line, read off the item and
 * not off the assembler: the footer is the last block and begins with the item's footer line; a Gear Score, Element or
 * enchant-name line opens the HEAD; an italic line opens FLAIR; "Set Bonus (" opens the SET BONUS; a gold name with a
 * yellow key ("Lapis Beam Right-Click", "Radiant Pulse Passive") opens an ABILITY; anything else is STATS.
 */
class TooltipOrderTest {

    enum Block { HEAD, STATS, ABILITY, SET_BONUS, FLAIR, FOOTER }

    private static TrueTooltipsConsistencyTest.Content content;

    private static TrueTooltipsConsistencyTest.Content content() {
        if (content == null) content = TrueTooltipsConsistencyTest.load();
        return content;
    }

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    private static boolean isBlank(Component c) {
        return plain(c).isEmpty();
    }

    /** The HEAD's lines this item can carry, in O1's order: Gear Score, Element, then the enchant names. */
    private static List<String> headLines(GearTooltipFixtures.Rendered r) {
        List<String> out = new ArrayList<>();
        // The Gear Score line where the item shows one: a scored weapon (GearScore.carriesScore), armour, a shield. Never
        // a tool or an accessory.
        boolean scored = switch (r.gear()) {
            case WeaponDefinition w -> io.github.butterflysmp.rpg.core.weapon.GearScore.carriesScore(GearItems.gearClassOf(w),
                    w.unscored());
            case io.github.butterflysmp.rpg.core.weapon.ArmorDefinition a -> !a.unscored();   // RESTATED 2026-12-19 (the elytra, BEN: "Enchants only"): an unscored piece shows none; was true
            case io.github.butterflysmp.rpg.core.weapon.ShieldDefinition s -> true;
            default -> false;
        };
        if (scored) out.add("Gear Score: 100");
        if (r.gear() instanceof WeaponDefinition w) {
            out.add(plain(io.github.butterflysmp.rpg.paper.weapon.WeaponLore.build(w, content().elements())
                    .getFirst()));
        }
        return out;
    }

    private static List<String> enchantNames(EnchantState state) {
        // The TEXT only: the class chooses the colour and nothing this test reads (null colours as a weapon).
        return EnchantLore.lines(state, content().enchants(), null).stream()
                .map(TooltipOrderTest::plain).toList();
    }

    private static Block name(List<Component> block, boolean last, GearTooltipFixtures.Rendered r, List<String> head,
                              List<String> enchants) {
        Component first = block.getFirst();
        String text = plain(first);
        if (last) {
            assertEquals(plain(GearLore.footerLine(r.gear())), text, r.label() + ": the last block opens with the footer");
            return Block.FOOTER;
        }
        if (text.startsWith("Gear Score: ") || head.contains(text) || enchants.contains(text)) return Block.HEAD;
        if (first.decoration(TextDecoration.ITALIC) == TextDecoration.State.TRUE) return Block.FLAIR;
        if (text.startsWith("Set Bonus (")) return Block.SET_BONUS;
        if (NamedTextColor.GOLD.equals(first.color()) && !first.children().isEmpty()
                && NamedTextColor.YELLOW.equals(first.children().getFirst().color())) {
            return Block.ABILITY;
        }
        return Block.STATS;
    }

    @Test
    void everyShippedTooltip_bareAndEnchanted_followsTheOrder() {
        List<GearTooltipFixtures.Rendered> all = GearTooltipFixtures.everyRendering();
        assertTrue(all.size() > 500, "CONTROL: the walk covered " + all.size() + " renderings");
        Set<Block> seen = EnumSet.noneOf(Block.class);
        int enchantedHeads = 0;
        int footerOnly = 0;
        List<String> failures = new ArrayList<>();
        for (GearTooltipFixtures.Rendered r : all) {
            List<Component> lore = r.lore();
            String label = r.label();
            if (lore.isEmpty()) {
                failures.add(label + ": empty lore");
                continue;
            }
            // Cut into blocks; two touching blanks, a trailing blank, or a leading blank are failures of their own.
            List<List<Component>> blocks = new ArrayList<>();
            List<Component> current = new ArrayList<>();
            boolean leadingBlank = isBlank(lore.getFirst());
            if (isBlank(lore.getLast())) failures.add(label + ": ends with a blank");
            for (int i = 0; i < lore.size(); i++) {
                if (isBlank(lore.get(i))) {
                    if (i > 0 && isBlank(lore.get(i - 1))) failures.add(label + ": two blanks touch at line " + i);
                    if (!current.isEmpty()) blocks.add(current);
                    current = new ArrayList<>();
                } else {
                    current.add(lore.get(i));
                }
            }
            if (!current.isEmpty()) blocks.add(current);
            if (leadingBlank && blocks.size() != 1) failures.add(label + ": starts with a blank and is not footer-only");
            if (!leadingBlank && blocks.size() == 1) failures.add(label + ": footer-only but no blank above the footer");
            if (blocks.size() == 1) footerOnly++;

            List<String> head = headLines(r);
            List<String> enchants = enchantNames(r.state());
            List<Block> named = new ArrayList<>();
            for (int b = 0; b < blocks.size(); b++) {
                named.add(name(blocks.get(b), b == blocks.size() - 1, r, head, enchants));
            }
            seen.addAll(named);
            for (int b = 1; b < named.size(); b++) {
                if (named.get(b).ordinal() < named.get(b - 1).ordinal()) {
                    failures.add(label + ": " + named.get(b) + " after " + named.get(b - 1) + " " + named);
                }
                if (named.get(b) == named.get(b - 1) && named.get(b) != Block.ABILITY) {
                    failures.add(label + ": two " + named.get(b) + " blocks " + named);
                }
            }
            // The HEAD, line by line: Gear Score, Element, then exactly the enchant names in EnchantLore's order.
            List<String> wantHead = new ArrayList<>(head);
            wantHead.addAll(enchants);
            List<String> gotHead = named.getFirst() == Block.HEAD
                    ? blocks.getFirst().stream().map(TooltipOrderTest::plain).toList() : List.of();
            if (!wantHead.equals(gotHead)) failures.add(label + ": head " + gotHead + ", want " + wantHead);
            if (!enchants.isEmpty()) enchantedHeads++;
        }
        assertEquals(List.of(), failures, failures.size() + " of " + all.size() + " renderings break the order");
        assertEquals(EnumSet.allOf(Block.class), seen, "CONTROL: the walk met every kind of block");
        assertTrue(enchantedHeads > 300, "CONTROL: enchanted heads were checked, " + enchantedHeads);
        assertTrue(footerOnly > 0, "CONTROL: the footer-only case (a bare tool) was met, " + footerOnly);
    }

    // ---- MOCK-UP 3, line for line, on the Bone Club ----

    @Test
    void mockUp3_theBoneClub_drummingBeatKineticTremorsSharpnessAtThree() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        WeaponDefinition club = c.weapons().stream().filter(w -> w.id().equals("bone_club")).findFirst().orElseThrow();
        EnchantState s = EnchantState.empty();
        String[] ids = {"drumming_beat", "kinetic_tremors", "sharpness"};
        for (int slot = 0; slot < ids.length; slot++) {
            s = s.addCandidate(slot, ids[slot]).withLevel(slot, 0, 3).withActive(slot, 0);
        }
        List<Component> lore = WeaponItems.tooltip(club, c.elements(), java.util.OptionalInt.empty(),
                java.util.OptionalInt.empty(), java.util.OptionalInt.of(100), s, c.enchants());
        List<String> got = lore.stream().map(TooltipOrderTest::plain).toList();
        List<String> description = club.triggers().stream()
                .filter(t -> t.input().equals(WeaponDefinition.JUMP_ATTACK)).findFirst().orElseThrow()
                .ability().description();
        List<String> want = new ArrayList<>(List.of(
                "Gear Score: 100",
                "Kinetic",
                "Drumming Beat III",
                "Kinetic Tremors III",
                "Sharpness III",
                "",
                "Melee Damage: 50.6",
                "Attack Speed: 0.8",
                "",
                "Fracture Jump Attack"));
        want.addAll(description);
        want.addAll(List.of(
                "Melee Damage: 75.9",
                "Strength Cost: 10",
                "",
                "Common Melee Weapon"));
        assertEquals(want, got, "MOCK-UP 3, Ben's yes");
        assertTrue(description.getFirst().startsWith("A falling strike: +50% damage, and it"),
                "CONTROL: the description is the one the mock-up abbreviates: " + description);
        // Colours, the HEAD's and one of each block's.
        assertEquals(NamedTextColor.GRAY, lore.get(0).color());
        assertEquals(NamedTextColor.AQUA, lore.get(0).children().getFirst().color());
        assertEquals(NamedTextColor.YELLOW, lore.get(2).color(), "an enchant name is its column's colour (2026-12-19): column 0, yellow");
        assertEquals(NamedTextColor.GOLD, lore.get(9).color());
        assertEquals(NamedTextColor.YELLOW, lore.get(9).children().getFirst().color());
        assertFalse(lore.stream().anyMatch(l -> l.decoration(TextDecoration.ITALIC) == TextDecoration.State.TRUE),
                "the Bone Club has no flair line, so nothing is italic");
    }

    // ---- O1's blanks, on the assembler alone ----

    @Test
    void theAssembler_oneBlankBetweenPresentBlocks_andAlwaysOneAboveTheFooter() {
        Component a = Component.text("a");
        Component b = Component.text("b");
        Component f = Component.text("footer");
        Tooltip t = new Tooltip(List.of(a), List.of(), List.of(List.of(b), List.of()), List.of(), List.of(), List.of(f));
        assertEquals(List.of("a", "", "b", "", "footer"), t.lines().stream().map(TooltipOrderTest::plain).toList());
        Tooltip footerOnly = new Tooltip(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(f));
        assertEquals(List.of("", "footer"), footerOnly.lines().stream().map(TooltipOrderTest::plain).toList());
        assertEquals(List.of("a", "e", "", "footer"),
                new Tooltip(List.of(a), List.of(), List.of(), List.of(), List.of(), List.of(f))
                        .withEnchants(List.of(Component.text("e"))).lines().stream().map(TooltipOrderTest::plain).toList(),
                "the enchant names close the HEAD, with no blank before them");
    }
}
