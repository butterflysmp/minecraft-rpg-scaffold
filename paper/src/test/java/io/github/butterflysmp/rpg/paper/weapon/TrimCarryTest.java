package io.github.butterflysmp.rpg.paper.weapon;

import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A TRIM ON MINTED ARMOR SURVIVES A RE-MINT AND AN UPGRADE (the seat's owed code, 2026-12-02). There is no MockBukkit, so
 * the meta is a JDK {@link Proxy} over {@link ArmorMeta} holding one trim; the trim itself is allocated without its
 * constructor, because a real {@code TrimMaterial} needs the server's registry. The carry only hands the object across,
 * so identity is the right assertion.
 */
class TrimCarryTest {

    /** An ArmorMeta whose trim is a field: hasTrim/getTrim/setTrim, and nothing else answers. */
    private static final class Holder {
        ArmorTrim trim;
    }

    private static ArmorMeta armorMeta(Holder h) {
        return (ArmorMeta) Proxy.newProxyInstance(TrimCarryTest.class.getClassLoader(), new Class<?>[] {ArmorMeta.class},
                (proxy, m, args) -> switch (m.getName()) {
                    case "hasTrim" -> h.trim != null;
                    case "getTrim" -> h.trim;
                    case "setTrim" -> {
                        h.trim = (ArmorTrim) args[0];
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static ItemMeta plainMeta() {
        return (ItemMeta) Proxy.newProxyInstance(TrimCarryTest.class.getClassLoader(), new Class<?>[] {ItemMeta.class},
                (proxy, m, args) -> {
                    throw new UnsupportedOperationException(m.getName());
                });
    }

    private static ArmorTrim aTrim() throws Exception {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return (ArmorTrim) ((sun.misc.Unsafe) f.get(null)).allocateInstance(ArmorTrim.class);
    }

    @Test
    void aTrimIsCarriedOntoTheRemintedPiece() throws Exception {
        Holder from = new Holder();
        from.trim = aTrim();
        Holder to = new Holder();
        GearItems.carryTrim(armorMeta(from), armorMeta(to));
        assertSame(from.trim, to.trim);
        // Mutation: drop the setTrim -> to.trim stays null -> reddens.
    }

    @Test
    void noTrimLeavesTheMintedPieceAsMinted() {
        Holder to = new Holder();
        GearItems.carryTrim(armorMeta(new Holder()), armorMeta(to));
        assertNull(to.trim);
    }

    @Test
    void aMetaThatIsNotArmorIsNeverTouched() throws Exception {
        Holder from = new Holder();
        from.trim = aTrim();
        GearItems.carryTrim(armorMeta(from), plainMeta());   // the plain proxy throws on ANY call: none is made
        GearItems.carryTrim(plainMeta(), armorMeta(new Holder()));
    }

    /**
     * THE WIRING: the one carry calls it, as a statement. Every re-mint (join refresh, /rpg refresh, an enchant) and the
     * netherite upgrade reach {@code carryInstanceData}; delete this line and the three rows above stay green.
     */
    @Test
    void carryInstanceDataCallsTheTrimCarry() throws IOException {
        List<String> lines = Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg",
                "paper", "weapon", "GearItems.java"), StandardCharsets.UTF_8);
        int start = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains("public static void carryInstanceData(")) start = i;
        }
        assertTrue(start >= 0, "carryInstanceData's signature was not found (the scan is blind)");
        int end = start;
        while (!lines.get(end).equals("    }")) end++;
        long calls = lines.subList(start, end).stream().filter(l -> l.trim().equals("carryTrim(from, to);")).count();
        assertEquals(1, calls, "carryInstanceData must call carryTrim(from, to) exactly once");
    }
}
