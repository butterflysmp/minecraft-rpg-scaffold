package io.github.butterflysmp.rpg.paper.packet;

import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.content.AmmoLoader;
import io.github.butterflysmp.rpg.paper.weapon.GearLore;
import io.github.butterflysmp.rpg.paper.selftest.SelfTestLines;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A1 AND A2 ON THE SHIPPED CONTENT (the seat's brief, 2026-12-07): the eight ammunition files, loaded by the real
 * loader, rendered by the real snapshot, against a golden file written by hand from Ben's list
 * ({@code src/test/resources/ammo-tooltip-golden.txt}). Each line is printed as the selftest's {@code dump} prints a
 * lore line ({@link SelfTestLines#styled}): its text and its colours in order.
 */
class AmmoTooltipGoldenTest {

    private static final File SHIPPED = new File("src/main/resources/content/ammo");
    private static final Path GOLDEN = Path.of("src/test/resources/ammo-tooltip-golden.txt");

    private static final List<String> DYES = List.of("white_dye", "orange_dye", "magenta_dye", "light_blue_dye",
            "yellow_dye", "lime_dye", "pink_dye", "gray_dye", "light_gray_dye", "cyan_dye", "purple_dye", "blue_dye",
            "brown_dye", "green_dye", "red_dye", "black_dye");

    /** The shipped files' items; a fake, since Material needs a server (as AmmoContentTest's). */
    private static final Predicate<String> ITEMS = name -> {
        List<String> known = new ArrayList<>(List.of("gold_nugget", "copper_nugget", "iron_nugget", "egg", "snowball",
                "amethyst_shard", "flint"));
        known.addAll(DYES);
        return known.stream().map(s -> s.toUpperCase(Locale.ROOT)).toList().contains(name);
    };

    private static AmmoRegistry shipped() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return new AmmoLoader(log, ITEMS).loadAll(SHIPPED);
    }

    @Test
    void theEightEntriesReadAsTheGoldenFile() throws IOException {
        AmmoRegistry registry = shipped();
        AmmoTooltipSnapshot snapshot = AmmoTooltipSnapshot.of(registry);
        StringBuilder actual = new StringBuilder();
        for (AmmoDefinition a : registry.all()) {
            actual.append(a.id()).append('\n');
            for (Component line : snapshot.lines(a.materials().get(0)).orElseThrow()) {
                actual.append("  ").append(SelfTestLines.styled(line)).append('\n');
            }
        }
        String golden = Files.readString(GOLDEN, StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertEquals(golden, actual.toString());
        assertEquals(8, registry.size());
    }

    @Test
    void everyMaterialOfAnEntryCarriesThatEntrysLines_andNothingElseCarriesAny() {
        AmmoRegistry registry = shipped();
        AmmoTooltipSnapshot snapshot = AmmoTooltipSnapshot.of(registry);
        assertEquals(23, snapshot.materials(), "seven single items and 16 dyes");
        for (AmmoDefinition a : registry.all()) {
            List<Component> first = snapshot.lines(a.materials().get(0)).orElseThrow();
            for (String m : a.materials()) assertSame(first, snapshot.lines(m).orElseThrow(), m);
        }
        assertTrue(snapshot.lines("stick").isEmpty());
        assertTrue(snapshot.lines("minecraft:gold_nugget").isEmpty(), "the snapshot is keyed by the BARE id");
        assertTrue(AmmoTooltipSnapshot.EMPTY.lines("gold_nugget").isEmpty());
    }

    /** P5: the client italicises a lore line unless it says otherwise, so every segment SAYS false. */
    @Test
    void everySegmentStatesItalicFalse() {
        AmmoTooltipSnapshot snapshot = AmmoTooltipSnapshot.of(shipped());
        int segments = 0;
        for (String m : List.of("amethyst_shard", "copper_nugget", "red_dye", "egg", "flint", "gold_nugget",
                "iron_nugget", "snowball")) {
            for (Component line : snapshot.lines(m).orElseThrow()) {
                List<Component> all = new ArrayList<>();
                all.add(line);
                all.addAll(line.children());
                for (Component c : all) {
                    assertEquals(TextDecoration.State.FALSE, c.decoration(TextDecoration.ITALIC), m);
                    segments++;
                }
            }
        }
        assertEquals(51, segments, "eight blank lines, eight Common Ammo lines, 16 two-segment stat lines, three sentences");
    }

    /**
     * B4: the line COUNT each shipped entry carries, the figure a gate's {@code AMMOTIP … lines=<n>} names. READ from the
     * golden file above, not derived: the gold nugget is two stats and the ending (4); a dye is one stat, its sentence,
     * the off-hand line and the ending (5).
     */
    @Test
    void theLineCountsAGateNames() {
        AmmoTooltipSnapshot snapshot = AmmoTooltipSnapshot.of(shipped());
        assertEquals(4, snapshot.lines("gold_nugget").orElseThrow().size());
        assertEquals(5, snapshot.lines("red_dye").orElseThrow().size());
    }

    /**
     * B1, THE SAMENESS (the seat's ruling, 2026-12-07): an ammunition's last two lines ARE the ending every gear tooltip
     * has, as {@link GearLore#appendRarityFooter(List, Rarity, String)} builds it, compared as whole components (text,
     * colour, every decoration), for every tier. So a nugget's ending and a sword's differ only in the noun, and that
     * is asserted too, against the footer a weapon gets ("Melee Weapon").
     *
     * <p>What this cannot hold, and nothing offline can: that the CLIENT draws the two alike. That is the gate's ask.
     * Everything the server builds is held here; no source pin is needed beside it, because the comparison calls
     * {@code GearLore} itself, so a change to the gear ending turns this red until the ammo ending follows.
     */
    @Test
    void theEndingIsGearsEnding_differingOnlyInTheNoun_onEveryTier() {
        for (Rarity tier : Rarity.values()) {
            AmmoDefinition a = new AmmoDefinition("t", List.of("flint"), tier, 4, 2.0, 0, java.util.Optional.empty(), false);
            List<Component> lines = AmmoTooltipSnapshot.render(a);
            List<Component> ending = lines.subList(lines.size() - 2, lines.size());

            List<Component> gear = new ArrayList<>();
            GearLore.appendRarityFooter(gear, tier, AmmoTooltipLines.FOOTER_NOUN);
            assertEquals(gear, ending, tier + ": the ammo ending is gear's ending, component for component");

            List<Component> weapon = new ArrayList<>();
            GearLore.appendRarityFooter(weapon, tier, "Melee Weapon");
            assertEquals(weapon.get(0), ending.get(0), tier + ": the same blank line");
            assertEquals(weapon.get(1).style(), ending.get(1).style(), tier + ": the same colour and decorations");
            assertEquals(GearLore.titleCase(tier.name()) + " Melee Weapon", plainText(weapon.get(1)));
            assertEquals(GearLore.titleCase(tier.name()) + " Ammo", plainText(ending.get(1)), tier + ": only the noun differs");
        }
    }

    private static String plainText(Component c) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c);
    }

    @Test
    void theSnapshotCannotBeChangedAfterItIsBuilt() {
        AmmoTooltipSnapshot snapshot = AmmoTooltipSnapshot.of(shipped());
        List<Component> lines = snapshot.lines("gold_nugget").orElseThrow();
        assertThrows(UnsupportedOperationException.class, () -> lines.add(Component.empty()));
    }

    /** The threading ruling's ONE volatile reference: a plain field could hand the packet thread a stale snapshot. */
    @Test
    void theHoldersOneReferenceIsVolatile() throws NoSuchFieldException {
        int modifiers = AmmoTooltipHolder.class.getDeclaredField("current").getModifiers();
        assertTrue(java.lang.reflect.Modifier.isVolatile(modifiers), "AmmoTooltipHolder.current must be volatile");
        assertEquals(1, AmmoTooltipHolder.class.getDeclaredFields().length, "one reference, nothing else");
    }

    @Test
    void theHolderPublishesWholeSnapshots_andRefusesNull() {
        AmmoTooltipHolder holder = new AmmoTooltipHolder();
        assertSame(AmmoTooltipSnapshot.EMPTY, holder.current());
        AmmoTooltipSnapshot built = AmmoTooltipSnapshot.of(shipped());
        holder.publish(built);
        assertSame(built, holder.current());
        assertThrows(IllegalArgumentException.class, () -> holder.publish(null));
    }

    @Test
    void anEffectTextThatIsNotTextIsSkippedByName(@org.junit.jupiter.api.io.TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("bad.yml"), "material: flint\nrarity: common\ndamage: 1\npower: 1\neffect_text: [a, b]\n");
        List<String> lines = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        AmmoRegistry registry = new AmmoLoader(log, ITEMS).loadAll(dir.toFile());
        assertEquals(0, registry.size());
        assertTrue(lines.get(0).startsWith("Skipping ammo 'bad.yml': effect_text must be text"), lines.get(0));
    }
}
