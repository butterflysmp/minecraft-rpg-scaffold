package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.ReloadTime;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * THE PLAYER'S QUIVER RELOADS IN 8 SECONDS. Ben, 2026-12-08, verbatim: "Increase the base quiver reload time to 8s".
 *
 * <p>The quiver is the PLAYER'S (Ben, 2026-12-07), but the number is still read off the HELD BOW's {@code reload_ticks}
 * (no Java changed), so ONE BASE means every {@code ranger_type: bow} authors the same 160. Read off the shipped
 * content folder, never a fixture. Crossbows keep their own magazines and reloads, and are not read here.
 *
 * <p><b>RESTATED 2026-12-23 (u8/e-bow-refill; Ben: "Bows no longer reload." "The quiver refills itself: 2 arrows a
 * second.").</b> No bow authors a reload now. The figures through {@code ReloadTime} are kept as the record of what 160 gave,
 * and they still pin that Chainmail's bonus and Deft Hands' three cuts are the shipped files' numbers, which a crossbow uses.
 */
class QuiverReloadContentTest {

    /** 8 seconds at 20 ticks a second: every bow's reload until 2026-12-23. */
    private static final int BASE = 160;

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private static Map<String, Integer> bowReloads() {
        Map<String, Integer> reloads = new TreeMap<>();
        for (WeaponDefinition w : RangerTypeContentTest.shipped().all()) {
            if (w.ranger().map(r -> r.type() == RangerType.BOW).orElse(false)) reloads.put(w.id(), w.reloadTicks());
        }
        return reloads;
    }

    /** No bow on shipped content authors a reload, and the set read is the seven named (2026-12-24: + tattered_bow). It was the one base of 160. */
    @Test
    void noBowAuthorsAReload() {
        Map<String, Integer> reloads = bowReloads();
        assertFalse(reloads.isEmpty(), "the walk found no bow at all");
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): a bow, which authors no reload
        assertEquals(List.of("bow", "dragons_plume", "gilded_bow", "short_bow", "tattered_bow", "whisper_of_the_void", "withered_shortbow"), List.copyOf(reloads.keySet()),
                "the bows read (RESTATED 2026-12-18, R1: + whisper_of_the_void; RESTATED 2026-12-12, B7: + gilded_bow)");
        for (Map.Entry<String, Integer> e : reloads.entrySet()) {
            assertEquals(0, e.getValue(), e.getKey() + "'s reload_ticks");
        }
    }

    /**
     * The seat's executed figures through ReloadTime.resolve, with Chainmail's set bonus and Deft Hands' levels read off
     * the shipped armor and enchant files: 160 alone; full Chainmail 80; Deft Hands I / II / III 144 / 128 / 112;
     * Chainmail with Deft Hands I / II / III 64 / 48 / 32.
     */
    @Test
    void theBaseThroughEveryReloadSource() {
        int authored = BASE;   // the record: no shipped bow authors it since 2026-12-23
        List<ArmorSetBonus> set = new ArmorLoader(quiet())
                .loadAll(Path.of("src", "main", "resources", "content", "armor").toFile())
                .find("chainmail_leggings").orElseThrow().setBonus();
        assertEquals(List.of(new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50)), set);
        double chainmail = set.get(0).engineValue();
        List<Integer> deft = ManaNecklaceContentTest.shippedEnchants().find("deft_hands").orElseThrow().valueByLevel();
        assertEquals(3, deft.size());

        assertEquals(160, ReloadTime.resolve(authored, 0, 0), "alone");
        assertEquals(80, ReloadTime.resolve(authored, 0, chainmail), "full Chainmail");
        int[] deftAlone = new int[3];
        int[] deftWithSet = new int[3];
        for (int i = 0; i < 3; i++) {
            int cut = ReloadTime.percentCut(authored, deft.get(i).intValue());
            deftAlone[i] = ReloadTime.resolve(authored, cut, 0);
            deftWithSet[i] = ReloadTime.resolve(authored, cut, chainmail);
        }
        assertEquals(List.of(144, 128, 112), List.of(deftAlone[0], deftAlone[1], deftAlone[2]), "Deft Hands I / II / III");
        assertEquals(List.of(64, 48, 32), List.of(deftWithSet[0], deftWithSet[1], deftWithSet[2]),
                "Chainmail with Deft Hands I / II / III");
    }
}
