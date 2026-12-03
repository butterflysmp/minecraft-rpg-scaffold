package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A5 (the seat, 2026-12-03; Ben's stated concern, the old Goldrot's invisible entities that ate the Healing Tome's
 * clicks): NO ENTITY IS SPAWNED for the strike. Held at the source, because no unit test can watch a world: the driver
 * names no spawning call, no stand, display, interaction entity or lightning bolt, and the one hit it deals is the
 * handle's. The POSITIVE CONTROL is the same scan finding the needles it must, so a scan that reads nothing cannot pass.
 */
class ArmorStrikeNoEntitySourceTest {

    static final Path DRIVER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper/health/ArmorStrikeDriver.java");

    static final List<String> FORBIDDEN = List.of("spawn(", "spawnEntity(", "strikeLightning", "LightningStrike",
            "ArmorStand", "Interaction", "Display", "addEntity(", "EntityType.");

    @Test
    void theDriverSpawnsNothing() throws IOException {
        String code = codeOnly(Files.readString(DRIVER));
        for (String needle : FORBIDDEN) {
            assertTrue(!code.contains(needle), "the strike's driver names '" + needle + "'");
        }
        // POSITIVE CONTROL: the scan reads the real file, which deals its hit through the handle and draws particles.
        assertEquals(1, count(code, ".handle().applyDamage("), "the one hit, through the handle");
        assertTrue(code.contains("presentAlong("), "the bolt is particles");
    }

    /**
     * A5: the ONE hit is the handle's, credited to HIM, the tier's damage, no crit, Defense APPLIED, the STRIKE'S OWN
     * element and an ordinary (accruing) hit, so Withering lands by the element ({@code WitherRotContentTest} holds that
     * the shipped element accrues it) and by no second path: the driver names no status at all.
     */
    @Test
    void theHitIsTheHandlesWithTheStrikesElementAndNoSecondStatusPath() throws IOException {
        String code = codeOnly(Files.readString(DRIVER)).replaceAll("\\s+", " ");
        assertEquals(1, count(code, ".handle().applyDamage(s.damage(), id, CritState.NORMAL, DefenseRule.APPLIES, "
                + "s.element(), HitAccrual.weapon());"), "the exact call");
        for (String status : List.of("applyStatus(", "withering", "Wither.", "WitherPotion")) {
            assertTrue(!code.contains(status), "the driver names '" + status + "': a second status path");
        }
    }

    @Test
    void theScanWouldSeeASpawnIfOneWereWritten() {
        // The control for the absence: the same filter, on a line that spawns, finds it.
        String planted = codeOnly("class X { void f() { world.spawn(loc, ArmorStand.class); } }");
        assertTrue(planted.contains("spawn(") && planted.contains("ArmorStand"));
        // And a comment naming it is not code.
        assertTrue(!codeOnly("// no ArmorStand is spawned\n").contains("ArmorStand"));
    }

    /** The source with comments removed, so prose ABOUT a spawn (the javadoc above says "NO ENTITY") is not counted. */
    static String codeOnly(String src) {
        return src.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
