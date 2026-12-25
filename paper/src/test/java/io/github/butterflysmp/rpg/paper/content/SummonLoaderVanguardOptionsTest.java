package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VANGUARD FILE'S TWO OPTIONAL THINGS (the Overgrown Totem's brief, 2026-12-23, K1 to K3): the bolt, whole or absent, and
 * {@code knock_back}. Every fixture is the shipped {@code mini_golem.yml} with lines taken out or put in, and that file itself
 * still loads to the definition it loaded to before.
 */
class SummonLoaderVanguardOptionsTest {

    private static final Path SHIPPED = Path.of("src", "main", "resources", "content", "summons");
    private static final Path GOLEM = SHIPPED.resolve("mini_golem.yml");
    private static final List<String> GROUP = List.of("bolt_range", "bolt_speed", "bolt_every_ticks", "bolt_fraction",
            "bolt_trail", "shot_visual");

    @TempDir Path dir;
    private final List<String> warnings = new ArrayList<>();

    private SummonLoader loader() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains);
    }

    /** The shipped file without the lines of {@code keys}, each of which must have been there. */
    private static String without(List<String> keys) throws IOException {
        List<String> lines = new ArrayList<>(Files.readAllLines(GOLEM));
        for (String key : keys) assertTrue(lines.removeIf(l -> l.startsWith(key + ":")), "hollow: no '" + key + "' line");
        return String.join("\n", lines) + "\n";
    }

    private static String line(String key) throws IOException {
        return Files.readAllLines(GOLEM).stream().filter(l -> l.startsWith(key + ":")).findFirst().orElseThrow() + "\n";
    }

    private Optional<SummonDefinition> load(String yaml) throws IOException {
        warnings.clear();
        Files.writeString(dir.resolve("one.yml"), yaml);
        SummonRegistry r = loader().loadAll(dir.toFile());
        return r.find("one");
    }

    private void refuses(String yaml, String why) throws IOException {
        assertEquals(Optional.empty(), load(yaml), why);
        assertEquals("Skipping summon 'one.yml': " + why, warnings.getFirst());
    }

    /**
     * K3: THE SHIPPED MINI GOLEM IS THE DEFINITION IT WAS. The text is what {@code f46d2b1a}, this change's base, printed for it
     * (executed there, 2026-12-24); the same sixteen figures are read off today's definition by the names they had.
     */
    @Test
    void theMiniGolemIsEqualInEveryFigureTheBaseKnew() {
        SummonDefinition d = loader().loadAll(SHIPPED.toFile()).find("mini_golem").orElseThrow();
        SummonDefinition.Vanguard v = d.vanguard();
        assertEquals("SummonDefinition[id=mini_golem, entity=iron_golem, name={owner}'s Golem, health=320.0, damage=50.0,"
                        + " scale=OptionalDouble[0.5], kind=Vanguard[guardRadius=8.0, meleeRadius=12.0, meleeLeaveRadius=14.0,"
                        + " screenDistance=6.0, threatRadius=20.0, boltRange=20.0, boltSpeed=1.2, boltEveryTicks=60, boltFraction=0.5,"
                        + " meleeCadenceTicks=20, giveUpRange=32.0, teleportBack=24.0, damagedWindowTicks=100, knockUp=0.4,"
                        + " boltTrail=mini_golem_bolt_trail, shotVisual=mini_golem_shot], silent=false]",
                "SummonDefinition[id=" + d.id() + ", entity=" + d.entity() + ", name=" + d.name() + ", health=" + d.health()
                        + ", damage=" + d.damage() + ", scale=" + d.scale() + ", kind=Vanguard[guardRadius=" + v.guardRadius()
                        + ", meleeRadius=" + v.meleeRadius() + ", meleeLeaveRadius=" + v.meleeLeaveRadius() + ", screenDistance="
                        + v.screenDistance() + ", threatRadius=" + v.threatRadius() + ", boltRange=" + v.boltRange() + ", boltSpeed="
                        + v.boltSpeed() + ", boltEveryTicks=" + v.boltEveryTicks() + ", boltFraction=" + v.boltFraction()
                        + ", meleeCadenceTicks=" + v.meleeCadenceTicks() + ", giveUpRange=" + v.giveUpRange() + ", teleportBack="
                        + v.teleportBack() + ", damagedWindowTicks=" + v.damagedWindowTicks() + ", knockUp=" + v.knockUp()
                        + ", boltTrail=" + v.boltTrail() + ", shotVisual=" + v.shotVisual() + "], silent=" + d.silent() + "]");
        assertEquals(OptionalDouble.empty(), v.knockBack(), "and it gained no push");
    }

    /** K1: none of the group is a vanguard with no bolt, every other figure as the file has it. */
    @Test
    void aFileWithNoneOfTheBoltGroupHasNoBolt() throws IOException {
        SummonDefinition d = load(without(GROUP)).orElseThrow(() -> new AssertionError("refused: " + warnings));
        assertEquals(new SummonDefinition.Vanguard(8, 12, 14, 6, 20, Optional.empty(), 20, 32, 24, 100, 0.4, OptionalDouble.empty()),
                d.vanguard());
        assertEquals(List.of(), warnings);
    }

    /** K1: any one key missing, or any one key alone, is some of the group: refused by file and key. */
    @Test
    void aFileWithSomeOfTheBoltGroupIsRefusedByKey() throws IOException {
        for (String key : GROUP) {
            boolean visual = SummonLoader.VANGUARD_VISUALS.contains(key);
            refuses(without(List.of(key)), "'" + key + "' is missing" + (visual ? "; it names a visual" : " or not a number")
                    + "; a vanguard declares every one of " + GROUP + ", or none");
            String first = key.equals("bolt_range") ? "bolt_speed" : "bolt_range";
            refuses(without(GROUP) + line(key), "'" + first + "' is missing or not a number; a vanguard declares every one of "
                    + GROUP + ", or none");
        }
    }

    /** K2: absent is no push; present it is the figure; a bad one is refused; another kind may not declare it. */
    @Test
    void knockBackIsOptionalAndNeverZero() throws IOException {
        String golem = without(List.of());
        assertEquals(OptionalDouble.empty(), load(golem).orElseThrow().vanguard().knockBack());
        assertEquals(OptionalDouble.of(0.25), load(golem + "knock_back: 0.25\n").orElseThrow().vanguard().knockBack());
        refuses(golem + "knock_back: 0\n", "summon 'one' knock_back must be more than 0, was 0.0");
        refuses(golem + "knock_back: -0.2\n", "summon 'one' knock_back must be more than 0, was -0.2");
        refuses(golem + "knock_back: hard\n", "'knock_back' is not a number, was hard");
        refuses(Files.readString(SHIPPED.resolve("bone_whistle_wolf.yml")) + "\nknock_back: 0.2\n",
                "declares 'knock_back', which only a vanguard has; this summon is a guard");
    }

    /**
     * A KNOWN GAP, ACCEPTED BY THE SEAT (A1.4, 2026-12-24): a key with no value ({@code key:}, {@code ~} or {@code null}) is not
     * refused as blank. All six bolt keys blank load as no bolt, and a blank {@code knock_back} as no push, with no log line,
     * exactly as the same file without the lines. One blank key among five written ones is still refused, as a missing one. If
     * this reddens because a blank key is now refused, the gap was closed: say so here.
     */
    @Test
    void aKnownGap_aKeyWithNoValueLoadsAsIfTheLineWereAbsent() throws IOException {
        SummonDefinition none = load(without(GROUP)).orElseThrow();
        for (String blank : List.of(":", ": ~", ": null")) {
            StringBuilder six = new StringBuilder();
            for (String key : GROUP) six.append(key).append(blank).append('\n');
            assertEquals(Optional.of(none), load(without(GROUP) + six + "knock_back" + blank + "\n"), blank);
            assertEquals(List.of(), warnings, blank);
            refuses(without(List.of("bolt_speed")) + "bolt_speed" + blank + "\n", "'bolt_speed' is missing or not a number; a vanguard"
                    + " declares every one of " + GROUP + ", or none");
        }
    }

    /** A vanguard has no ride, with a bolt or without. */
    @Test
    void aVanguardMayNotDeclareARide() throws IOException {
        refuses(without(GROUP) + "ride:\n  speed: 7.0\n", "declares 'ride', which only a guard or a sentry has; this summon is a vanguard");
    }
}
