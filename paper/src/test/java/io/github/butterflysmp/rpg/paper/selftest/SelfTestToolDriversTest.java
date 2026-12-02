package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE TOOLING GATE-tools NEEDS (the seat's brief of 2026-12-02, its gate rows TL1 to TL4), each the smallest widening of a
 * verb or command that already exists, so no row asks Ben's hands:
 *
 * <ul>
 *   <li>{@code hold:} and {@code probe_inventory:} match a minted TOOL by its {@code tool_id}, as they match a weapon by
 *       its {@code weapon_id} (TL1 holds the crafted pickaxe; TL3 the minted diamond one).</li>
 *   <li>{@code vanilla_use: "netherite <held|plain>"}: the netherite upgrade on the REAL smithing table the {@code trim}
 *       use already opens. The base is a COPY of his held item ({@code held}) or a plain item of its material
 *       ({@code plain}, the unminted control); the template and the ingot are built by the driver. The prepared result is
 *       read whole (its id, wear, enchant bytes, name and lore), every input emptied, the view closed, so nothing is taken
 *       or handed back. It reads what the table OFFERS, never a take.</li>
 *   <li>{@code /rpg durability} accepts a minted tool (TL3 stages a worn diamond pickaxe), as it accepts a weapon, shield
 *       or armor piece.</li>
 * </ul>
 *
 * <p>The views need a server, so the wiring is pinned from the source, comments stripped; the argument grammar is pure.
 */
class SelfTestToolDriversTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int to = code.length();
        for (String next : new String[] {"\n    public ", "\n    private ", "\n    static "}) {
            int i = code.indexOf(next, from + signature.length());
            if (i >= 0 && i < to) to = i;
        }
        return code.substring(from, to);
    }

    @Test
    void theNetheriteUseIsALegalArgument_andItsNeighboursAreNot() {
        for (String ok : new String[] {"netherite held", "netherite plain", "trim held", "blue_dye plain"}) {
            assertTrue(SelfTestStaging.refusal(Scenario.Verb.VANILLA_USE, ok).isEmpty(), ok);
        }
        for (String bad : new String[] {"netherite", "netherite worn", "netherite_ingot held", "netherite held 1"}) {
            assertTrue(SelfTestStaging.refusal(Scenario.Verb.VANILLA_USE, bad).isPresent(), "'" + bad + "' is refused");
        }
    }

    @Test
    void holdAndProbeInventoryMatchAToolById() throws IOException {
        String d = code("selftest/SelfTestDrivers.java");
        String hold = body(d, "private Optional<String> hold(Player p, String what)");
        assertTrue(hold.contains("|| io.github.butterflysmp.rpg.paper.weapon.ToolItems.toolId(item, keys).filter(what::equals).isPresent()"),
                hold);
        String probe = body(d, "private Optional<String> probeInventory(Player p, String weaponId)");
        assertTrue(probe.contains("WeaponItems.weaponId(item, keys)\n                    .or(() -> io.github.butterflysmp.rpg.paper.weapon.ToolItems.toolId(item, keys))"
                + "\n                    .filter(weaponId::equals).isPresent()"), probe);
        // Mutation: drop the tool arm from hold -> reddens (TL1 would skip at "no hotbar slot holds diamond_pickaxe").
    }

    @Test
    void theNetheriteUseBuildsTheUpgradesInputs_readsTheOfferWhole_andEmptiesEverything() throws IOException {
        String v = body(code("selftest/SelfTestDrivers.java"), "private Optional<String> vanillaUse(Player p, String arg)");
        int open = v.indexOf("} else if (use.equals(\"netherite\")) {");
        assertTrue(open > 0, v);
        String arm = v.substring(open, v.indexOf("} else {", open));
        assertTrue(arm.contains("InventoryView view = p.openSmithingTable(p.getLocation(), true);"), arm);
        int t = arm.indexOf("smith.setInputTemplate(new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE));");
        int e = arm.indexOf("smith.setInputEquipment(input);");
        int m = arm.indexOf("smith.setInputMineral(new ItemStack(Material.NETHERITE_INGOT));");
        int r = arm.indexOf("result = smith.getResult();");
        assertTrue(t > 0 && e > t && m > e && r > m, "template, base, ingot, then the read: " + arm);
        assertTrue(arm.indexOf("smith.setInputMineral(null);") > r && arm.indexOf("smith.setInputEquipment(null);") > r
                && arm.indexOf("smith.setInputTemplate(null);") > r, "every input emptied after the read: " + arm);
        assertTrue(v.contains("ItemStack input = held ? hand.clone()\n                : use.equals(\"netherite\") ? new ItemStack(hand.getType())"
                + " : new ItemStack(Material.LAPIS_LAZULI);"), "plain is an unminted item of his held material: " + v);
        assertTrue(v.contains("if (use.equals(\"netherite\") && result != null && !result.isEmpty()) shown += offer(result, input);"), v);
        String offer = body(code("selftest/SelfTestDrivers.java"), "private String offer(ItemStack result, ItemStack input)");
        for (String field : new String[] {"\" id=\"", "\" wear=\"", "\" enchant_data=\"", "\" rolled=\"", "\" name=\"", "\" lore=\"",
                "\" input_wear=\"", "\" input_enchant_data=\"", "\" input_rolled=\""}) {
            assertTrue(offer.contains(field), field + " in " + offer);
        }
        // RULING A (2026-12-02): the offer's id names an armor piece too (GATE-tools TL5), after a weapon's and a tool's.
        assertTrue(offer.contains(".or(() -> io.github.butterflysmp.rpg.paper.weapon.ToolItems.toolId(result, keys))\n"
                + "                        .or(() -> io.github.butterflysmp.rpg.paper.weapon.ArmorItems.armorId(result, keys)).orElse(\"none\")"), offer);
        // Mutation: read the result before the ingot is placed -> the order assertion reddens.
    }

    @Test
    void theDurabilityCommandAcceptsATool() throws IOException {
        String c = code("command/RpgCommand.java");
        String d = body(c, "private static int durability(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,");
        assertTrue(d.contains("&& ArmorItems.armorId(held, adapters.keys()).isEmpty()\n"
                + "                    && ToolItems.toolId(held, adapters.keys()).isEmpty()) {"), d);
        assertTrue(d.contains("\"Hold one of our weapons, shields, armor pieces or tools.\""), d);
    }
}
