package io.github.butterflysmp.rpg.paper.packet;

import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.nbt.NBTString;
import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A3 AND A4 (the seat's brief, 2026-12-07): the rewrite's whole decision, over the values the packet carries. The
 * PacketEvents glue that reads them off a stack cannot run offline; its source pins are {@code AmmoTooltipSourceTest}.
 */
class AmmoTooltipRewriteTest {

    private static final String NS = "rpg";

    private static final AmmoTooltipSnapshot SNAPSHOT = AmmoTooltipSnapshot.of(AmmoRegistry.of(List.of(
            new AmmoDefinition("gold_nugget", List.of("gold_nugget"), Rarity.COMMON, 12, 0.75, 0, Optional.empty(), false),
            new AmmoDefinition("flint", List.of("flint"), Rarity.COMMON, 4, 2.0, 0, Optional.empty(), false))));

    private static List<Component> gold() {
        return SNAPSHOT.lines("gold_nugget").orElseThrow();
    }

    /** custom_data as the wire carries a Bukkit-keyed item: {"PublicBukkitValues": {"<key>": "x"}}. */
    private static NBTCompound keyed(String key) {
        NBTCompound bukkit = new NBTCompound();
        bukkit.setTag(key, new NBTString("x"));
        NBTCompound data = new NBTCompound();
        data.setTag("PublicBukkitValues", bukkit);
        return data;
    }

    private static Component line(String text) {
        return Component.text(text, NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false);
    }

    @Test
    void plainIsNoKeyInOurNamespace_overTheWiresCustomData() {
        assertTrue(AmmoTooltipRewrite.plain(null, NS), "no custom data");
        NBTCompound other = new NBTCompound();
        other.setTag("something", new NBTString("x"));
        assertTrue(AmmoTooltipRewrite.plain(other, NS), "custom data with no Bukkit compound");
        assertTrue(AmmoTooltipRewrite.plain(keyed("otherplugin:x"), NS), "another plugin's key");
        assertTrue(AmmoTooltipRewrite.plain(keyed("rpgx:x"), NS), "a namespace that only STARTS with ours");
        assertFalse(AmmoTooltipRewrite.plain(keyed("rpg:crit_chance_boost_temp"), NS), "the dev crit item's key");
        assertFalse(AmmoTooltipRewrite.plain(keyed("rpg:anything"), NS), "any key of ours");
    }

    @Test
    void aPlainAmmunitionStackGainsItsLines() {
        assertEquals(Optional.of(gold()), AmmoTooltipRewrite.decorated("minecraft:gold_nugget", null, List.of(), SNAPSHOT, NS));
    }

    @Test
    void theLinesAreAppendedAfterTheLoreItAlreadyHas() {
        List<Component> expected = new ArrayList<>(List.of(line("a"), line("b")));
        expected.addAll(gold());
        assertEquals(Optional.of(expected),
                AmmoTooltipRewrite.decorated("minecraft:gold_nugget", null, List.of(line("a"), line("b")), SNAPSHOT, NS));
    }

    @Test
    void aStackOfOursIsUntouched() {
        assertEquals(Optional.empty(),
                AmmoTooltipRewrite.decorated("minecraft:gold_nugget", keyed("rpg:crit_chance_boost_temp"), List.of(), SNAPSHOT, NS));
    }

    @Test
    void aStackThatIsNotAmmunitionIsUntouched() {
        assertEquals(Optional.empty(), AmmoTooltipRewrite.decorated("minecraft:stick", null, List.of(), SNAPSHOT, NS));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.decorated("other:gold_nugget", null, List.of(), SNAPSHOT, NS),
                "only the vanilla item is ammunition");
        assertEquals(Optional.empty(), AmmoTooltipRewrite.decorated("minecraft:gold_nugget", null, List.of(),
                AmmoTooltipSnapshot.EMPTY, NS));
    }

    /** A4: never twice. A stack whose lore already ends with exactly its lines is left as it is. */
    @Test
    void aStackAlreadyEndingWithItsLinesIsNotDecoratedAgain() {
        List<Component> once = new ArrayList<>(List.of(line("a")));
        once.addAll(gold());
        assertEquals(Optional.empty(), AmmoTooltipRewrite.decorated("minecraft:gold_nugget", null, once, SNAPSHOT, NS));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.decorated("minecraft:gold_nugget", null, gold(), SNAPSHOT, NS));
    }

    @Test
    void anotherAmmunitionsLinesAreNotItsOwn_soTheyDoNotStopIt() {
        List<Component> flint = SNAPSHOT.lines("flint").orElseThrow();
        Optional<List<Component>> d = AmmoTooltipRewrite.decorated("minecraft:gold_nugget", null, flint, SNAPSHOT, NS);
        assertTrue(d.isPresent());
        assertEquals(flint.size() + gold().size(), d.get().size());
    }

    /** What the client draws: the same runs in another tree shape compare equal; a colour or italic change does not. */
    @Test
    void endsWithComparesWhatIsDrawn_notTheTreeShape() {
        Component built = Component.text("+75%", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false)
                .append(Component.text(" Power", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        Component reshaped = Component.text().decoration(TextDecoration.ITALIC, false)
                .append(Component.text("+7", NamedTextColor.RED), Component.text("5%", NamedTextColor.RED),
                        Component.text(" Power", NamedTextColor.GRAY)).build();
        Component recoloured = Component.text("+75%", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false)
                .append(Component.text(" Power", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        Component italic = Component.text("+75%", NamedTextColor.RED)
                .append(Component.text(" Power", NamedTextColor.GRAY));
        assertTrue(AmmoTooltipRewrite.endsWith(List.of(line("x"), reshaped), List.of(built)));
        assertFalse(AmmoTooltipRewrite.endsWith(List.of(recoloured), List.of(built)));
        assertFalse(AmmoTooltipRewrite.endsWith(List.of(italic), List.of(built)), "italic unset is drawn italic");
        assertFalse(AmmoTooltipRewrite.endsWith(List.of(), List.of(built)));
        assertFalse(AmmoTooltipRewrite.endsWith(List.of(built), List.of()), "an empty tail never matches");
        assertFalse(AmmoTooltipRewrite.endsWith(List.of(built, line("x")), List.of(built)), "ENDS with, not contains");
    }

    /** A6: exactly the trailing lines go, and nothing else. */
    @Test
    void theStripRemovesExactlyTheTrailingLines() {
        List<Component> withLore = new ArrayList<>(List.of(line("a"), line("b")));
        withLore.addAll(gold());
        assertEquals(Optional.of(List.of(line("a"), line("b"))),
                AmmoTooltipRewrite.stripped("minecraft:gold_nugget", withLore, SNAPSHOT));
        assertEquals(Optional.of(List.of()), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", gold(), SNAPSHOT),
                "only our lines: nothing is left");
    }

    @Test
    void theStripNeverFiresUnlessTheLoreEndsThatWay() {
        List<Component> middle = new ArrayList<>(gold());
        middle.add(line("after"));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", middle, SNAPSHOT), "lines in the middle");
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", List.of(line("a")), SNAPSHOT));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", List.of(), SNAPSHOT));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:flint", gold(), SNAPSHOT),
                "another ammunition's lines are not this one's");
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:stick", gold(), SNAPSHOT));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("rpg:gold_nugget", gold(), SNAPSHOT));
        List<Component> partial = gold().subList(1, gold().size());
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", partial, SNAPSHOT),
                "a part of the lines is not the lines");
    }

    /**
     * B3 (the seat's ruling, 2026-12-07): the block now ENDS with a blank line and the footer, and the strip removes
     * exactly that whole block, its blank line included. A stack whose OWN lore ends with a blank line keeps it: alone,
     * nothing is stripped; with our block after it, only the block goes; and a tail that is only the ending, or the blank
     * line alone, is not the block.
     */
    @Test
    void theStripRemovesTheWholeBlockWithItsBlankLine_andAStacksOwnBlankLineStays() {
        int n = gold().size();
        assertEquals(Component.empty().decoration(TextDecoration.ITALIC, false), gold().get(n - 2), "the block's blank line");

        List<Component> ownBlank = List.of(line("a"), Component.empty());
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", ownBlank, SNAPSHOT),
                "its own trailing blank line alone: nothing stripped");

        List<Component> ownBlankThenOurs = new ArrayList<>(ownBlank);
        ownBlankThenOurs.addAll(gold());
        assertEquals(Optional.of(ownBlank), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", ownBlankThenOurs, SNAPSHOT),
                "only our block goes; its own blank line stays");

        List<Component> endingOnly = List.of(line("a"), gold().get(n - 2), gold().get(n - 1));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", endingOnly, SNAPSHOT),
                "the blank and the footer without the stats are not the block");
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget",
                List.of(line("a"), gold().get(n - 1)), SNAPSHOT), "the footer alone is not the block");

        List<Component> noBlank = new ArrayList<>(gold().subList(0, n - 2));
        noBlank.add(gold().get(n - 1));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", noBlank, SNAPSHOT),
                "the block without its blank line is not the block");
    }

    /** The round trip: what the rewrite adds, the strip takes away, whatever lore came before. */
    @Test
    void decorateThenStripIsTheLoreItStartedWith() {
        for (List<Component> start : List.of(List.<Component>of(), List.of(line("a")), List.of(line("a"), line("b")),
                List.of(line("a"), Component.empty()))) {
            List<Component> shown = AmmoTooltipRewrite.decorated("minecraft:gold_nugget", null, start, SNAPSHOT, NS).orElseThrow();
            assertEquals(Optional.of(start), AmmoTooltipRewrite.stripped("minecraft:gold_nugget", shown, SNAPSHOT));
        }
    }

    @Test
    void theBareVanillaIdOfAWireName() {
        assertEquals(Optional.of("gold_nugget"), AmmoTooltipRewrite.bareVanilla("minecraft:gold_nugget"));
        assertEquals(Optional.of("gold_nugget"), AmmoTooltipRewrite.bareVanilla("gold_nugget"));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.bareVanilla("rpg:gold_nugget"));
        assertEquals(Optional.empty(), AmmoTooltipRewrite.bareVanilla(null));
    }
}
