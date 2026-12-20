package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.anvil.AnvilRepair;
import io.github.butterflysmp.rpg.core.anvil.RepairSide;
import io.github.butterflysmp.rpg.core.anvil.RepairStack;
import io.github.butterflysmp.rpg.core.anvil.RepairTable;
import io.github.butterflysmp.rpg.core.anvil.RepairVerdict;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ELYTRA, AS SHIPPED (the seat's brief E2, E3, E6, E7, E8; Ben, 2026-12-19). Every key of content/armor/elytra.yml,
 * through the real loader; its durability, repair row and arrival claim through the shipped files.
 */
class ElytraContentTest {

    private static final File ARMOR = new File("src/main/resources/content/armor");

    private static ArmorDefinition elytra() {
        Logger q = Logger.getLogger("ElytraContentTest-" + System.nanoTime());
        q.setUseParentHandlers(false);
        ArmorRegistry r = new ArmorLoader(q).loadAll(ARMOR);
        return r.find("elytra").orElseThrow(() -> new AssertionError("the elytra did not load"));
    }

    /** E2: every key. */
    @Test
    void everyKeyOfTheFileIsBens() {
        ArmorDefinition e = elytra();
        assertEquals("elytra", e.id());
        assertEquals("elytra", e.material());
        assertEquals(ArmorSlot.CHEST, e.slot());
        assertEquals(Rarity.RARE, e.rarity(), "BEN: \"Rare item\"");
        assertEquals(0.0, e.defense(), 0.0, "BEN: \"None\"");
        assertEquals("Elytra", e.displayName());
        assertEquals(Optional.of("elytra"), e.craftResult(), "BEN: \"Convert them all\"");
        assertEquals(Optional.empty(), e.set(), "a piece of no set");
        assertEquals(List.of(), e.setBonus());
        assertTrue(e.unscored(), "BEN: \"Enchants only\"");
        assertEquals(ArmorDefinition.Wear.GLIDE, e.wear(), "BEN: \"Gliding only\"");
        assertEquals(Optional.of("Elytra"), e.footerNoun());
        assertEquals(List.of(), e.flavor(), "a flair line is Ben's alone, and he gave none");
        YamlConfiguration raw = YamlConfiguration.loadConfiguration(new File(ARMOR, "elytra.yml"));
        assertFalse(raw.contains("flavor") || raw.contains("piece.flavor"), "no flavor key at all");
        assertEquals(java.util.Set.of("rarity", "piece"), raw.getKeys(false), "the standalone form's two keys and no others");
        assertEquals(java.util.Set.of("slot", "id", "material", "display_name", "defense", "craft_result", "unscored", "wear",
                "footer_noun"), raw.getConfigurationSection("piece").getKeys(false));
    }

    /** E6: Rare's 1365 over the normal game's 432, carrying the share of the bar. */
    @Test
    void itsDurabilityIsRaresAndAnArrivingOneKeepsItsShare() {
        ArmorDefinition e = elytra();
        assertEquals(432, ShippedDurability.materialMaxOf(e), "the normal game's, READ in the 26.3 jar");
        assertEquals(1365, ShippedDurability.maxOf(e), "Rare's");
        assertEquals(683, Durability.rescale(216, 432, 1365), "half worn stays half worn");
        assertEquals(1364, Durability.rescale(431, 432, 1365), "one at 1 left arrives at 1 left");
        assertTrue(Durability.isBroken(1364, 1365));
        assertEquals(0, Durability.rescale(0, 432, 1365));
    }

    /** E7: phantom membrane repairs it, a quarter of the bar each, the fewest that fill it. */
    @Test
    void phantomMembraneRepairsIt_aQuarterEach() {
        List<String> lines = new ArrayList<>();
        Logger log = Logger.getLogger("ElytraContentTest-repair-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        RepairTable t = new RepairLoader(log, id -> Material.matchMaterial(id) != null)
                .load(new File("src/main/resources/content/repair.yml"), () -> null);
        assertEquals(List.of("phantom_membrane"), t.materialsFor("elytra"));
        assertEquals(List.of(), t.materialsFor("phantom_membrane"), "control: the membrane is not itself repaired");
        RepairSide side = new RepairSide.Durable(1365, 1364, t.materialsFor("elytra"));
        RepairVerdict.Ready four = assertInstanceOf(RepairVerdict.Ready.class,
                AnvilRepair.evaluate(side, new RepairStack.Held("phantom_membrane", 64)));
        assertEquals(4, four.used(), "from 1 left, four fill it");
        assertEquals(0, four.damageAfter());
        RepairVerdict.Ready one = assertInstanceOf(RepairVerdict.Ready.class,
                AnvilRepair.evaluate(side, new RepairStack.Held("phantom_membrane", 1)));
        assertEquals(1, one.used());
        assertEquals(1364 - 342, one.damageAfter(), "a quarter of 1365, rounded up, is 342");
        assertFalse(AnvilRepair.evaluate(side, new RepairStack.Held("leather", 64)) instanceof RepairVerdict.Ready,
                "control: another material does not repair it");
    }

    /** E8: an untagged elytra arriving anywhere is claimed by this piece; a tagged one is left. */
    @Test
    void anArrivingElytraBecomesThisPiece() {
        ArrivalClaims arrivals = WitherRotContentTest.boot().arrivals();
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "elytra"), arrivals.decide(false, "elytra"));
        assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, arrivals.decide(true, "elytra").kind());
        // Mutation (9): drop craft_result from elytra.yml -> LEAVE_UNCLAIMED -> reddens.
    }

    /**
     * E3, the seats' wiring: the player's best five ask each carried item's declaration through the armour registry, so
     * the elytra (unscored: true) is handed to core's seatOf as declared, and fills no seat (core: ElytraPieceTest). A
     * SOURCE PIN, because the candidate needs a live ItemStack: UNGUARDABLE BY EXECUTION HERE, NOT UNGUARDED.
     */
    @Test
    void theBestFiveAskTheArmourPiecesOwnDeclaration() throws java.io.IOException {
        String src = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/github/butterflysmp/rpg/paper/weapon/GearScoreItems.java")).replace("\r\n", "\n");
        assertTrue(src.contains("return Optional.of(new GearScore.Carried(kind, slot, declaredUnscored(item, keys, weapons, armor), read(item, keys)));"),
                "the candidate passes the armour registry");
        assertTrue(src.contains("return GearItems.idOf(item, keys.armorId).flatMap(armor::find).map(ArmorDefinition::unscored).orElse(false);"),
                "and the piece's own unscored: is what is asked");
        assertTrue(src.contains("if (definition instanceof ArmorDefinition piece) return piece.unscored();"),
                "the mint's door asks it too, so a minted elytra is never stamped");
        String anvil = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/github/butterflysmp/rpg/paper/menu/AnvilMenu.java")).replace("\r\n", "\n");
        assertTrue(anvil.contains("if (definition instanceof ArmorDefinition piece) return piece.unscored();"),
                "the anvil's transfer asks it too, so an elytra on either side is UNSCOREABLE: \"Both items must be gear"
                        + " that carries a score.\"");
        // Mutation (3): .map(ArmorDefinition::unscored) -> .map(p -> false) -> the elytra takes the chest seat -> reddens.
    }

    /** The boot's coverage check: the elytra is wearable in the chest with no armour points, and that is not a problem. */
    @Test
    void theCoverageCheckAcceptsTheElytraAsAWearable() {
        ArmorRegistry content = new ArmorRegistry();
        content.register(elytra());
        Map<String, ArmorSlot> wearable = new LinkedHashMap<>();
        wearable.put("elytra", ArmorSlot.CHEST);
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getLogger("ElytraContentTest-coverage-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        assertEquals(0, ArmorConsistency.check(content, Map.of(), wearable, log), warnings.toString());
        assertEquals(1, ArmorConsistency.check(content, Map.of(), Map.of(), log),
                "control: with no wearable map it is reported, as before this change");
        assertTrue(warnings.stream().anyMatch(w -> w.contains("armor 'elytra' names 'elytra', which is not armor the server has")),
                warnings.toString());
    }
}
