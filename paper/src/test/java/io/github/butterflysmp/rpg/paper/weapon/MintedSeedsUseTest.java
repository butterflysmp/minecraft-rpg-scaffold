package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * G1 (2026-12-01): a minted pumpkin seed does nothing a pumpkin seed does; a plain one is untouched. The decisions as a
 * table, and the wiring read from the source: the listener asks them, and the chicken and parrot are covered by the
 * existing entity guard's SUMMONER clause.
 */
class MintedSeedsUseTest {

    @Test
    void onlyAMintedPumpkinSeed_isRefused() {
        assertTrue(MintedSeedsUse.isMintedSeeds(true, "pumpkin_seeds"));
        assertFalse(MintedSeedsUse.isMintedSeeds(false, "pumpkin_seeds"), "a plain seed is untouched");
        assertFalse(MintedSeedsUse.isMintedSeeds(true, "melon_seeds"), "control: the material is read");
    }

    @Test
    void theComposter_byClickAndByHopper() {
        assertTrue(MintedSeedsUse.denyBlock("composter"));
        assertFalse(MintedSeedsUse.denyBlock("chest"), "a chest still opens with it in hand");
        assertFalse(MintedSeedsUse.denyBlock("farmland"), "planting is refused at the placement (onWeaponPlace), not here");
        assertTrue(MintedSeedsUse.refuseMoveInto(true, "composter"));
        assertFalse(MintedSeedsUse.refuseMoveInto(false, "composter"), "a plain seed composts");
        assertFalse(MintedSeedsUse.refuseMoveInto(true, "chest"), "a hopper still fills a chest");
    }

    /** A chicken or a parrot: the existing guard refuses any minted SUMMONER weapon in the hand that clicked. */
    @Test
    void feedingAndTaming_areTheEntityGuardsSummonerClause() {
        assertTrue(MintedBoneUse.refuseEntityUse(true, "pumpkin_seeds", true), "the seeds are a summoner weapon");
        assertFalse(MintedBoneUse.refuseEntityUse(false, "pumpkin_seeds", false), "control: a plain seed feeds");
    }

    @Test
    void theListenerAsksIt_inEitherHand_andForTheHopper() throws IOException {
        String l = String.join(" ", Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp",
                "rpg", "paper", "listener", "RpgListeners.java"))).replaceAll("\\s+", " ");
        assertTrue(l.contains("public void onMintedSeedsUse(PlayerInteractEvent event) {"));
        assertTrue(l.contains("if (!mintedSeeds(event.getItem())) return; event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);"),
                "the item in either hand: getItem is the hand that acted");
        assertTrue(l.contains("io.github.butterflysmp.rpg.paper.weapon.MintedSeedsUse.denyBlock(clicked.getType().getKey().getKey())) {"
                + " event.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);"));
        assertTrue(l.contains("public void onMintedSeedsMove(org.bukkit.event.inventory.InventoryMoveItemEvent event) {"));
        assertTrue(l.contains("io.github.butterflysmp.rpg.paper.weapon.MintedBoneUse.refuseEntityUse( weapon.isPresent(),"
                + " held.getType().getKey().getKey(), summonerWeapon)"), "the entity guard the feeding rows rely on");
        assertTrue(l.contains("public void onWeaponPlace(org.bukkit.event.block.BlockPlaceEvent event) {"),
                "the placement guard planting relies on");
    }
}
