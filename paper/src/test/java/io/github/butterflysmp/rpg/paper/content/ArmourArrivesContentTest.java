package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * VANILLA ARMOUR CONVERTS ON ARRIVAL (Ben, 2026-12-17: "Vanilla armour that arrives from a chest or a mob becomes our
 * armour"; and for its vanilla enchantments, "Same as swords today"). Over the SHIPPED content, by the plugin's own steps
 * ({@link WitherRotContentTest#boot()}, which is {@code BootCountLinesTest}'s):
 * <ul>
 *   <li>every piece of the six crafted sets claims its own material, so a plain one becomes that piece;</li>
 *   <li>the four netherite pieces still claim through their smithing rows, as before;</li>
 *   <li>a Wither Rot piece claims nothing, and nothing is refused.</li>
 * </ul>
 * The paper half (the slot the minted piece goes back into, what the join walks, what re-reads a worn piece) needs a live
 * inventory, so it is pinned from the source, as {@code ArrivalSourceTest} pins the weapons'.
 */
class ArmourArrivesContentTest {

    /** The six crafted sets, by their tier (the file name, which {@code ArmorLoader} gives each piece as its set). */
    private static final Set<String> CRAFTED = Set.of("leather", "chainmail", "copper", "golden", "iron", "diamond");

    @Test
    void everyPieceOfTheSixCraftedSetsClaimsItsOwnMaterial() {
        ArmorRegistry armor = WitherRotContentTest.armor();
        ArrivalClaims arrivals = WitherRotContentTest.boot().arrivals();
        int pieces = 0;
        for (ArmorDefinition piece : armor.all()) {
            if (!CRAFTED.contains(piece.set().orElse(""))) continue;
            pieces++;
            String material = piece.craftResult().orElseThrow(() -> new AssertionError(piece.id() + " has no craft_result"));
            assertEquals(piece.material(), material, piece.id());
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, piece.id()), arrivals.decide(false, material),
                    piece.id() + ": a plain one becomes this piece");
            assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, arrivals.decide(true, material).kind(), piece.id());
        }
        assertEquals(24, pieces, "the control: six sets of four were walked");
        // Mutation: the old weapons-only rule in ArrivalClaims.build -> reddens at the first piece (LEAVE_UNCLAIMED).
    }

    @Test
    void theNetheritePiecesStillClaimThroughSmithing_andAWitherRotPieceClaimsNothing() {
        ArmorRegistry armor = WitherRotContentTest.armor();
        WitherRotContentTest.Boot b = WitherRotContentTest.boot();
        // THE SMITHING ROUTE ALONE: the same gear and upgrades with an EMPTY craft index, so no craft_result can claim.
        List<GearDefinition> gear = new ArrayList<>(armor.all());
        List<String> problems = new ArrayList<>();
        ArrivalClaims smithingOnly = ArrivalClaims.build(gear, CraftResultIndex.build(List.of(), List.of(), problems::add),
                b.smithing(), problems::add);
        for (String noun : WitherRotContentTest.SLOT_NOUNS) {
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "netherite_" + noun),
                    smithingOnly.decide(false, "netherite_" + noun), noun + ": the smithing row's result, as before");
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "netherite_" + noun),
                    b.arrivals().decide(false, "netherite_" + noun), noun + ": and with both routes, still one claimant");
        }
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, smithingOnly.decide(false, "iron_helmet").kind(),
                "the control: with no craft index, a crafted set's piece does not claim");
        assertEquals(List.of(), problems);
        long rot = armor.all().stream().filter(p -> p.id().startsWith("wither_rot_")).count();
        assertEquals(4, rot, "the control: the Wither Rot pieces loaded");
        assertTrue(armor.all().stream().filter(p -> p.id().startsWith("wither_rot_")).allMatch(p -> p.craftResult().isEmpty()));
        assertTrue(b.arrivals().all().values().stream().noneMatch(id -> id.startsWith("wither_rot_")),
                "no material is claimed by a Wither Rot piece");
    }

    /**
     * R3: among the armour nothing is refused, and the claims number 48 (BootCountLinesTest prints the line). Over ALL the
     * shipped gear, "no contested arrival claim" is {@code UpgradeResultsArriveAndRefreshTest.shipped()}'s assertion.
     */
    @Test
    void theShippedArmourRefusesNothing() {
        List<String> problems = new ArrayList<>();
        WitherRotContentTest.Boot b = WitherRotContentTest.boot();
        ArmorRegistry armor = WitherRotContentTest.armor();
        List<GearDefinition> gear = new ArrayList<>(armor.all());
        ArrivalClaims armourOnly = ArrivalClaims.build(gear,
                CraftResultIndex.build(gear, List.of(), problems::add), b.smithing(), problems::add);
        assertEquals(List.of(), problems, "no contested craft_result and no refused arrival claim among the armour");
        assertEquals(29, armourOnly.size(), "24 crafted pieces, the four netherite ones and the elytra (RESTATED 2026-12-19: 28 -> 29)");
        // 2026-12-17 (PR D): the 24 tools, the shears and the shield joined, so every kind together is 74 (was 48).
        assertEquals(75, b.arrivals().size(), "every kind together, as the boot line counts them (RESTATED 2026-12-19: + the elytra, 74 -> 75)");
    }

    private static String code(String file) throws IOException {
        String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper").resolve(file))
                .replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    /**
     * R4 a, c, f, READ in the pinned server jar and pinned here: the slot-change slot is the PlayerInventory index (36 to
     * 39 the armour, 40 the off hand, by {@code CraftAbstractInventoryView.convertSlot}), and the converted piece goes back
     * into that same index; the join walks {@code getContents()} (storage, armour and off hand), not only storage; an
     * armour claim resolves to the armour registry; the mint is a single item.
     */
    @Test
    void aWornPieceIsReplacedInItsOwnSlot_theJoinWalksTheArmourSlots_andTheMintIsSingle() throws IOException {
        String l = code("listener/RpgListeners.java");
        assertTrue(l.contains("ItemStack current = player.getInventory().getItem(slot);"));
        assertTrue(l.contains("player.getInventory().setItem(slot, minted);"));
        assertTrue(l.contains("ItemStack[] contents = player.getInventory().getContents();"),
                "the join walks every slot, armour and off hand included (getStorageContents would skip them)");
        // 2026-12-17 (PR D): gearOf delegates to ArrivalConverter.gearOf, which asks the four registries (shields added).
        assertTrue(l.contains("ArrivalConverter.gearOf(id, weapons, tools, armor, shields);"), "an armour id resolves");
        assertTrue(code("weapon/ArrivalConverter.java").contains(".or(() -> tools.find(id)).or(() -> armor.find(id))"));
        assertTrue(code("weapon/ArmorItems.java").contains("meta.setMaxStackSize(1);"));
    }

    /**
     * R4 b: no equip handler re-reads worn armour; the health pass re-reads all four slots every five ticks, so a piece
     * replaced in place is read on the next pass (the Defense and the set), by the path an equip uses.
     */
    @Test
    void aReplacedWornPieceIsReadByTheHealthPass() throws IOException {
        String h = code("health/PlayerHealthSystem.java");
        assertTrue(h.contains("private static final int RECONCILE_PERIOD_TICKS = 5;"), h.length() + "");
        assertTrue(h.contains("RepeatingTask.start(target, RECONCILE_PERIOD_TICKS, \"health-reconcile\""));
        assertTrue(h.contains("ArmorSetItems.active(player, keys, armor);"));
        assertTrue(h.contains("DefenseModifierItems.Worn worn = DefenseModifierItems.scan(player, keys, enchants, armor);"));
    }
}
