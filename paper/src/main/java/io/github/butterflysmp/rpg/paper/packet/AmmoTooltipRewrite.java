package io.github.butterflysmp.rpg.paper.packet;

import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemLore;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * THE AMMO TOOLTIP'S REWRITE OF ONE STACK, AS THE PACKET CARRIES IT (S8; the seat's A3 and A4, 2026-12-07). Everything
 * here runs on a NETTY thread and touches only PacketEvents' types, Adventure components and the immutable
 * {@link AmmoTooltipSnapshot} (CLAUDE.md THREADING, the ruling of 2026-12-07). The server's own item is never read and
 * never written: the stack here is PacketEvents' model of the bytes already encoded for one viewer.
 *
 * <p>The decisions are pure functions of plain values ({@link #decorated}, {@link #plain}, {@link #endsWith}), unit
 * tested without a server. The two PacketEvents calls that read a stack and build its copy ({@link #decorate}) cannot run
 * offline (PacketEvents' item types need its running API), so they are held by source pins, not by tests:
 * UNGUARDABLE, NOT UNGUARDED, offline; the gate reads them on a server.
 */
public final class AmmoTooltipRewrite {

    /**
     * Where Bukkit keeps its persistent data inside an item's {@code custom_data} (READ, 26.3,
     * {@code CraftItemStack.getPersistentDataContainer}: {@code getCompoundOrEmpty("PublicBukkitValues")}). Its keys are
     * {@code "<namespace>:<key>"} strings.
     */
    static final String BUKKIT_VALUES = "PublicBukkitValues";

    private AmmoTooltipRewrite() {
    }

    /**
     * PLAIN, over the packet's own data: {@link io.github.butterflysmp.rpg.paper.weapon.PlainItems}' rule ("no key in our
     * namespace, whatever the key"), restated over the wire's {@code custom_data}. Absent custom data, no Bukkit compound,
     * or no key beginning {@code "<ourNamespace>:"} is plain.
     */
    static boolean plain(NBTCompound customData, String ourNamespace) {
        if (customData == null) return true;
        NBTCompound bukkit = customData.getCompoundTagOrNull(BUKKIT_VALUES);
        if (bukkit == null) return true;
        String prefix = ourNamespace + ":";
        for (String key : bukkit.getTagNames()) {
            if (key.startsWith(prefix)) return false;
        }
        return true;
    }

    /**
     * A3 and A4, the whole decision: the lore a stack of {@code itemId} (as the wire names it, {@code
     * "minecraft:gold_nugget"}) is shown with, or empty to leave the stack untouched. Untouched when: the item is not a
     * vanilla one; it is not ammunition in {@code snapshot}; it is not {@link #plain}; or its lore ALREADY ends with the
     * lines (A4: never decorated twice). Otherwise its lore with the lines APPENDED after whatever it already has.
     */
    static Optional<List<Component>> decorated(String itemId, NBTCompound customData, List<Component> lore,
                                               AmmoTooltipSnapshot snapshot, String ourNamespace) {
        Optional<String> bare = bareVanilla(itemId);
        if (bare.isEmpty()) return Optional.empty();
        Optional<List<Component>> lines = snapshot.lines(bare.get());
        if (lines.isEmpty()) return Optional.empty();
        if (!plain(customData, ourNamespace)) return Optional.empty();
        if (endsWith(lore, lines.get())) return Optional.empty();
        List<Component> out = new ArrayList<>(lore);
        out.addAll(lines.get());
        return Optional.of(List.copyOf(out));
    }

    /** {@code "minecraft:gold_nugget"} is {@code "gold_nugget"}; an id in any other namespace is none of ours to read. */
    static Optional<String> bareVanilla(String itemId) {
        if (itemId == null) return Optional.empty();
        int colon = itemId.indexOf(':');
        if (colon < 0) return Optional.of(itemId);
        return itemId.substring(0, colon).equals("minecraft") ? Optional.of(itemId.substring(colon + 1)) : Optional.empty();
    }

    /**
     * Does {@code lore} end with exactly {@code tail}, line for line, compared by what a client DRAWS ({@link #runs}): the
     * text of each run, its colour and its italic state, with inherited style resolved. So a line that went to the client
     * and came back re-encoded compares equal to the line we built, whatever tree shape the round trip gave it.
     */
    static boolean endsWith(List<Component> lore, List<Component> tail) {
        if (tail.isEmpty() || lore.size() < tail.size()) return false;
        int offset = lore.size() - tail.size();
        for (int i = 0; i < tail.size(); i++) {
            if (!runs(lore.get(offset + i)).equals(runs(tail.get(i)))) return false;
        }
        return true;
    }

    /** One drawn run of a line: its text, its resolved colour (null for none) and its resolved italic state. */
    record Run(String text, TextColor colour, TextDecoration.State italic) {
    }

    /** A line as its drawn runs, adjacent runs of one style merged, empty text dropped. A non-text piece: a marker run. */
    static List<Run> runs(Component line) {
        List<Run> out = new ArrayList<>();
        collect(line, null, TextDecoration.State.NOT_SET, out);
        return out;
    }

    private static void collect(Component c, TextColor parentColour, TextDecoration.State parentItalic, List<Run> out) {
        TextColor colour = c.color() != null ? c.color() : parentColour;
        TextDecoration.State own = c.decoration(TextDecoration.ITALIC);
        TextDecoration.State italic = own != TextDecoration.State.NOT_SET ? own : parentItalic;
        String text = c instanceof TextComponent t ? t.content() : "\u0000" + c.getClass().getSimpleName();
        if (!text.isEmpty()) {
            Run last = out.isEmpty() ? null : out.getLast();
            if (last != null && java.util.Objects.equals(last.colour(), colour) && last.italic() == italic) {
                out.set(out.size() - 1, new Run(last.text() + text, colour, italic));
            } else {
                out.add(new Run(text, colour, italic));
            }
        }
        for (Component child : c.children()) collect(child, colour, italic, out);
    }

    /**
     * THE PACKETEVENTS GLUE (source-pinned, not unit tested: see the class note). The decorated COPY of {@code stack}, or
     * empty to leave it as it is. Never mutates {@code stack}: within one event a same-class wrapper made earlier shares
     * its stacks with ours (PacketWrapper.copy assigns), so the change is made on {@link ItemStack#copy()}, which copies
     * the component map (READ, 2.14.0).
     */
    static Optional<ItemStack> decorate(ItemStack stack, AmmoTooltipSnapshot snapshot, String ourNamespace) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        String itemId = stack.getType().getName().toString();
        NBTCompound customData = stack.getComponent(ComponentTypes.CUSTOM_DATA).orElse(null);
        List<Component> lore = stack.getComponent(ComponentTypes.LORE).map(ItemLore::getLines).orElse(List.of());
        Optional<List<Component>> shown = decorated(itemId, customData, lore, snapshot, ourNamespace);
        if (shown.isEmpty()) return Optional.empty();
        ItemStack copy = stack.copy();
        copy.setComponent(ComponentTypes.LORE, new ItemLore(new ArrayList<>(shown.get())));
        return Optional.of(copy);
    }

    /**
     * A6, THE BACKSTOP, the whole decision: a stack a CREATIVE client sends back, of {@code itemId}, whose lore ENDS with
     * exactly the snapshot's lines for that material, has those trailing lines removed: the lore it is left with, or
     * empty when the stack is not one to strip (not ammunition, or its lore does not end that way). It removes nothing
     * else, and it never asks whether the stack is plain: the lines are ours wherever they arrive.
     */
    static Optional<List<Component>> stripped(String itemId, List<Component> lore, AmmoTooltipSnapshot snapshot) {
        Optional<String> bare = bareVanilla(itemId);
        if (bare.isEmpty()) return Optional.empty();
        Optional<List<Component>> lines = snapshot.lines(bare.get());
        if (lines.isEmpty() || !endsWith(lore, lines.get())) return Optional.empty();
        return Optional.of(List.copyOf(lore.subList(0, lore.size() - lines.get().size())));
    }

    /**
     * THE PACKETEVENTS GLUE FOR A6 (source-pinned). The stripped COPY of {@code stack}, or empty to leave it as it is.
     * When nothing is left of its lore, the lore PATCH is removed, so the stack is the item's prototype again (what a
     * plain nugget is on the server); otherwise its lore is set to what remains. READ (2.14.0,
     * {@code PatchableComponentMap.set}): setting a value equal to the base also drops the patch; removing it directly does
     * not depend on PacketEvents' base for the item being the empty lore.
     */
    @SuppressWarnings("deprecation")   // getPatches(): the one way to drop a patch without writing a "removed" marker
    static Optional<ItemStack> strip(ItemStack stack, AmmoTooltipSnapshot snapshot) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        String itemId = stack.getType().getName().toString();
        List<Component> lore = stack.getComponent(ComponentTypes.LORE).map(ItemLore::getLines).orElse(List.of());
        Optional<List<Component>> left = stripped(itemId, lore, snapshot);
        if (left.isEmpty()) return Optional.empty();
        ItemStack copy = stack.copy();
        if (left.get().isEmpty()) {
            copy.getComponents().getPatches().remove(ComponentTypes.LORE);
        } else {
            copy.setComponent(ComponentTypes.LORE, new ItemLore(new ArrayList<>(left.get())));
        }
        return Optional.of(copy);
    }

    /** The bare material of a stack, for the trace line; "unknown" if the wire names none of ours. */
    static String material(ItemStack stack) {
        return bareVanilla(stack.getType().getName().toString()).orElse("unknown");
    }
}
