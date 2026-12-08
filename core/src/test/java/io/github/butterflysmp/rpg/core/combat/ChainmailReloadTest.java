package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetContributions;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision;
import io.github.butterflysmp.rpg.core.weapon.PlayerQuiver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * C1 and C2 (the seat, 2026-12-07; Ben: full Chainmail set, "50% faster reloads"). EXECUTED, never predicted: the seat's
 * table, the set's line, the set's own stat, and the old quiver-percent type's new destination.
 */
class ChainmailReloadTest {

    /**
     * C1: the set's cut is a PERCENT of the AUTHORED reload (ReloadTime.percentCut), added in resolve to every other
     * term, floored at MIN_TICKS. With Deft Hands I/II/III (whose ticks arrive in the bonus stat): the cuts ADD (SEAT
     * PLACEHOLDER 2026-12-07, OPEN FOR BEN).
     */
    @Test
    void theSeatsTable() {
        assertEquals(30, ReloadTime.resolve(60, 0, 50));
        assertEquals(List.of(24, 18, 12), List.of(
                ReloadTime.resolve(60, ReloadTime.percentCut(60, 10), 50),
                ReloadTime.resolve(60, ReloadTime.percentCut(60, 20), 50),
                ReloadTime.resolve(60, ReloadTime.percentCut(60, 30), 50)));
        assertEquals(20, ReloadTime.resolve(40, 0, 50));
        assertEquals(List.of(16, 12, 8), List.of(
                ReloadTime.resolve(40, ReloadTime.percentCut(40, 10), 50),
                ReloadTime.resolve(40, ReloadTime.percentCut(40, 20), 50),
                ReloadTime.resolve(40, ReloadTime.percentCut(40, 30), 50)));
    }

    /** At percent 0 it is the two-term resolve exactly; and it never goes under MIN_TICKS. */
    @Test
    void zeroIsTheOldResolve_andTheFloorHolds() {
        for (int authored : new int[] {34, 40, 60}) {
            for (int bonus : new int[] {-18, -6, 0, 14}) {
                assertEquals(ReloadTime.resolve(authored, bonus), ReloadTime.resolve(authored, bonus, 0), authored + "/" + bonus);
            }
        }
        assertEquals(ReloadTime.MIN_TICKS, ReloadTime.resolve(60, -40, 50));
    }

    /** C1: the set's line (wording SEAT PLACEHOLDER 2026-12-07). */
    @Test
    void theSetsLineIsMinusFiftyPercentReloadTime() {
        assertEquals("-50% Reload Time",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50)));
        assertEquals(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, ArmorSetBonus.Type.fromToken("reload_time_percent"));
    }

    private static List<ArmorSetDecision.ActiveSet> set(String id, ArmorSetBonus.Type type, double value) {
        return List.of(new ArmorSetDecision.ActiveSet(id, List.of(new ArmorSetBonus(type, value))));
    }

    /** C1: the set's percent is its own source map, under the set's one key, reaching its own stat and nothing else. */
    @Test
    void theSetsPercentReachesTheReloadPercentStat() {
        var c = ArmorSetContributions.of(set("chainmail", ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50));
        assertEquals(Map.of("armorset:chainmail", 50.0), c.reloadPercent());
        assertEquals(Map.of(), c.quiverPercent(), "not the quiver's");
        assertEquals(Map.of(), ArmorSetContributions.NONE.reloadPercent());
        CombatantStats stats = new CombatantStats();
        UUID ben = UUID.randomUUID();
        stats.register(ben, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileReloadTimePercentModifiers(ben, c.reloadPercent());
        assertEquals(50.0, stats.reloadTimePercentValue(ben));
        assertEquals(0.0, stats.reloadTimeBonusValue(ben), "the flat stat is untouched");
        stats.reconcileReloadTimePercentModifiers(ben, ArmorSetContributions.NONE.reloadPercent());
        assertEquals(0.0, stats.reloadTimePercentValue(ben), "the set off: removed by absence");
    }

    /**
     * C2: THE OLD quiver_size_percent TYPE, NO SHIPPED USER, A FIXTURE: it feeds the PLAYER's percent stat, which sizes
     * HIS quiver (24 -> 36 at 50%), and no crossbow's magazine (QuiverSize.magazine reads no player stat).
     */
    @Test
    void theOldQuiverPercentTypeSizesHisQuiverOnly() {
        var c = ArmorSetContributions.of(set("fixture", ArmorSetBonus.Type.QUIVER_SIZE_PERCENT, 50));
        assertEquals(Map.of("armorset:fixture", 50.0), c.quiverPercent());
        CombatantStats stats = new CombatantStats();
        UUID ben = UUID.randomUUID();
        stats.register(ben, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.reconcileQuiverSizePercentModifiers(ben, c.quiverPercent());
        assertEquals(36, PlayerQuiver.capacity(stats.quiverSizeBonusValue(ben), stats.quiverSizePercentValue(ben)));
        assertEquals(8, QuiverSize.magazine(8, QuiverSize.NO_PERCENT), "the Boltor's magazine is not an argument it reaches");
        assertEquals("+50% Quiver Size",
                ArmorLoreLines.setBonusLine(new ArmorSetBonus(ArmorSetBonus.Type.QUIVER_SIZE_PERCENT, 50)));
    }
}
