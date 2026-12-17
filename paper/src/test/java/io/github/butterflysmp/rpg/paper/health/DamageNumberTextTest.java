package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The damage-number format is pure, so it is pinned here rather than boot-witnessed (the wire format
 * that carries it is the boot surface). Rounded integer, in one of TWO styles since crit. Each test
 * names the mutation it forces red.
 */
class DamageNumberTextTest {

    @Test
    void showsTheRoundedAmountInWhite() {
        TextComponent text = (TextComponent) DamageNumberText.of(8.0);
        assertEquals("8", text.content(), "an 8-damage hit reads '8'");
        assertEquals(NamedTextColor.WHITE, text.color(), "one colour this pass -- white");
        // Mutation: change the colour / append units / format the raw double -> reddens.
    }

    @Test
    void roundsFractionalDamageToAWholeNumber() {
        assertEquals("13", ((TextComponent) DamageNumberText.of(12.7)).content(),
                "12.7 rounds to 13 -- integer display, no decimals");
        assertEquals("12", ((TextComponent) DamageNumberText.of(12.4)).content(), "12.4 rounds to 12");
        // Mutation: truncate instead of round -> 12.7 -> "12" -> reddens.
    }

    @Test
    void largeCustomNumbersAreCapFree() {
        assertEquals("5000", ((TextComponent) DamageNumberText.of(5000)).content(),
                "custom damage is cap-free, like custom health");
        // Mutation: clamp to a vanilla-scale number -> reddens.
    }

    // --- Crit styling: the only in-game evidence that the roll fired ---

    @Test
    void aCritIsYellowAndTheNumberItselfIsUnchanged() {
        TextComponent text = (TextComponent) DamageNumberText.of(16.0, true);
        assertEquals("16", text.content(), "the number stays a number -- no marker, no decoration");
        assertEquals(NamedTextColor.YELLOW, text.color());
        // Mutation: leave the crit WHITE -> the popup stops distinguishing a crit at all, and since
        // the text is now identical between the two styles the colour is the only thing that can
        // say so -> reddens on the colour row.
    }

    @Test
    void aNormalHitIsUnchangedByTheCritBranchExisting() {
        TextComponent text = (TextComponent) DamageNumberText.of(8.0, false);
        assertEquals("8", text.content(), "no marker on a normal hit");
        assertEquals(NamedTextColor.WHITE, text.color());
        assertEquals(text.content(), ((TextComponent) DamageNumberText.of(8.0)).content(),
                "and the one-arg overload still means 'not a crit'");
        // Mutation: invert the branch -> every normal hit reads as a crit and the 15% signal becomes
        // meaningless noise -> reddens.
    }

    @Test
    void aCritRoundsTheSameWayANormalHitDoes() {
        assertEquals("13", ((TextComponent) DamageNumberText.of(12.7, true)).content());
        assertEquals(((TextComponent) DamageNumberText.of(12.7)).content(),
                ((TextComponent) DamageNumberText.of(12.7, true)).content(),
                "crit and normal differ ONLY by colour, so their text must be identical");
        // Mutation: format the crit's double raw while rounding the normal one -> "12.7" -> reddens.
    }

    // --- The glyph, and the two channels staying separate ----------------------------------------

    /** The glyph an element ships: a mark carrying its OWN colour, as fire.yml's damage_symbol does. */
    private static Component glyph() {
        return Component.text("*", NamedTextColor.GOLD);
    }

    private static Component firstChild(Component root) {
        return root.children().get(0);
    }

    private static Component lastChild(Component root) {
        return root.children().get(root.children().size() - 1);
    }

    @Test
    void theGLYPHKeepsItsOWNColourBesideAWHITENumberInTheSAMETree() {
        // THE ROW THE WHOLE THIRD-SHAPE DECISION RESTS ON, and it must assert BOTH colours in ONE
        // tree. Asserting them in two separate components would pass against an implementation that
        // colours the assembled root, because each piece is correct in isolation and only their
        // COMPOSITION is wrong.
        //
        // Adventure lets a child keep an explicit colour, so this works by inheritance rules -- which
        // is exactly why it is pinned. "Probably works by inheritance rules" is not a witness, and the
        // failure is silent: the glyph would simply turn yellow on every crit, undoing the reason the
        // glyph was chosen over colouring the number.
        Component root = DamageNumberText.of(28.0, false, glyph());

        assertNull(root.color(),
                "the ROOT wears no colour of its own -- that is what lets the children keep theirs");
        assertNull(root.font(),
                "AND NO FONT, for the same reason and against a failure that does not exist yet. A "
                        + "resource-pack glyph is reached either by a Private Use Area codepoint or by a "
                        + "<font:ns:id> tag in damage_symbol -- both pure content, no code change. Font "
                        + "inherits exactly as colour does, so a font landing on the assembled ROOT would "
                        + "draw THE DIGITS in the icon font: a damage number rendered as missing sprites, "
                        + "or as whatever art sits at those codepoints. Asserted before any pack exists, "
                        + "so the composition is proved rather than debugged against a live client");
        assertEquals(NamedTextColor.GOLD, firstChild(root).color(), "the glyph stays the ELEMENT's gold");
        assertEquals(NamedTextColor.WHITE, lastChild(root).color(), "the number stays white");
        assertEquals("28", ((TextComponent) lastChild(root)).content(), "and it is still the number");
        // Mutation: colour the assembled ROOT instead of the number child -> root.color() is no longer
        // null -> reddens. Mutation: set a font on the root -> root.font() is no longer null -> reddens
        // there and nowhere else. Old note:
        // root.color() is no longer null -> reddens on the first assertion, and the glyph would have
        // inherited it in game.
    }

    /** One drawn run of text: its characters and the font and colour it ends up drawn in, inherited from its parents. */
    private record Drawn(String text, Key font, TextColor color) {}

    /** Every non-empty text node in the tree, with the font and colour it INHERITS: what the client draws it in. */
    private static List<Drawn> drawn(Component root) {
        List<Drawn> out = new ArrayList<>();
        walk(root, null, null, out);
        return out;
    }

    private static void walk(Component c, Key font, TextColor color, List<Drawn> out) {
        Key f = c.font() != null ? c.font() : font;
        TextColor col = c.color() != null ? c.color() : color;
        if (c instanceof TextComponent t && !t.content().isEmpty()) out.add(new Drawn(t.content(), f, col));
        for (Component child : c.children()) walk(child, f, col, out);
    }

    /**
     * F3 (pack/a-fire-icon, 2026-12-13): THE SHIPPED FIRE MARK, read through the loader and the popup's own lookup, is
     * drawn in rpg:icons and in gold, and THE DIGITS ARE NOT. The row above proves the composition on a fixture glyph;
     * this one proves it on the glyph that ships, because the font now sits INSIDE fire's damage_symbol, where no fixture
     * reaches. Asserted on what each character INHERITS, since a font on any ancestor of the digits draws them in it.
     */
    @Test
    void theSHIPPEDFireMarkDrawsInTheIconFontAndTheDIGITSDoNot() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        ElementRegistry elements = new ElementLoader(log).loadAll(new File("src/main/resources/content/elements"));
        Component symbol = DamagePopupManager.symbolFor(elements, "fire");
        assertNotNull(symbol, "shipped fire is marked");

        for (boolean crit : new boolean[] {false, true}) {
            Component root = DamageNumberText.of(28.0, crit, symbol);
            assertNull(root.font(), "the assembled ROOT carries no font (crit=" + crit + ")");
            assertNull(root.color(), "nor a colour (crit=" + crit + ")");
            assertEquals(List.of(
                            new Drawn("\uE000", Key.key("rpg", "icons"), NamedTextColor.GOLD),
                            new Drawn(" ", null, null),
                            new Drawn("28", null, crit ? NamedTextColor.YELLOW : NamedTextColor.WHITE)),
                    drawn(root),
                    "the flame in rpg:icons and gold; the gap and the DIGITS in the default font (crit=" + crit + ")");
        }
        // Mutation: set a font on the assembled root in DamageNumberText.of -> root.font() is no longer null, and the gap
        // and the digits inherit rpg:icons -> reddens here and on the fixture row above.
    }

    @Test
    void aCRITTurnsTheNUMBERYellowAndLEAVESTheGLYPHAlone() {
        // The pair to the row above, and the one that proves the two channels are independent rather
        // than merely both present. Same glyph, only the crit differs -- so a mutation that couples
        // them cannot pass by accident of the fixture.
        Component root = DamageNumberText.of(56.0, true, glyph());

        assertEquals(NamedTextColor.GOLD, firstChild(root).color(),
                "a fire crit is still marked as FIRE -- the element does not vanish when it matters most");
        assertEquals(NamedTextColor.YELLOW, lastChild(root).color(), "and the number carries the crit");
        // Mutation: apply crit.isCrit() ? YELLOW : WHITE to the root -> the glyph reads yellow, this
        // row's first assertion reddens, and colour is back to meaning two things at once.
    }

    @Test
    void aNullGlyphRendersEXACTLYWhatItDidBeforeGlyphsExisted() {
        // Every elementless path -- a thorns reflect, fall damage, scorch's own burn tick -- and the
        // six shipped elements that have not been given a glyph yet. A bare number, no wrapper, no
        // leading space: the same component the two-argument form returns.
        Component bare = DamageNumberText.of(28.0, false, null);

        assertTrue(bare.children().isEmpty(), "no wrapper, no gap child -- just the number");
        assertEquals(NamedTextColor.WHITE, bare.color());
        assertEquals("28", ((TextComponent) bare).content());
        assertEquals(((TextComponent) DamageNumberText.of(28.0)).content(),
                ((TextComponent) bare).content(), "identical to the no-element form");
        // Mutation: always wrap, even with a null symbol -> children() is non-empty -> reddens, and
        // every non-elemental number in the game would gain a stray leading space.
    }
}
