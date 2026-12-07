package io.github.butterflysmp.rpg.paper.packet;

import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.event.UserDisconnectEvent;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientCreativeInventoryAction;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChangeGameState;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerJoinGame;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRespawn;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.protocol.recipe.data.MerchantOffer;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMerchantOffers;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetCursorItem;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPlayerInventory;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * THE AMMO TOOLTIP, SHOWN ON THE ITEMS THEMSELVES BY REWRITING WHAT EACH VIEWER IS SENT (S8, route (ii); the seat's A3,
 * A4 and A7, 2026-12-07). Ben, 2026-12-06: <i>"2. They should be listed on the actual items used for ammo."</i>
 *
 * <p><b>The server's items are never written.</b> Writing lore onto the item would split a marked nugget from an unmarked
 * one in every inventory ({@code docs/accounts/slingshot-reads.md}, route (i)). So the lines are added only to the
 * outgoing packet, per viewer, after Minecraft has encoded it for that viewer: stacking, recipes, trades and every other
 * mechanic see the plain item ({@code docs/accounts/ammo-tooltip-reads.md}).
 *
 * <p><b>The packets</b> (P1, READ): container content ({@code WINDOW_ITEMS}: every slot and the carried item), one slot
 * ({@code SET_SLOT}), the cursor ({@code SET_CURSOR_ITEM}), the player-inventory set ({@code SET_PLAYER_INVENTORY}), and a
 * merchant's offers ({@code MERCHANT_OFFERS}: the OUTPUT of each; a cost is a predicate, not a stack, and is left alone,
 * a STOP item for the seat). Equipment, entity data (a dropped item, a frame), the recipe book and chat hovers are not
 * rewritten.
 *
 * <p><b>Untouched means byte for byte (P2, READ).</b> In PacketEvents 2.14.0 merely making a wrapper re-encodes the packet
 * from that wrapper ({@code reEncodeByDefault} is true). So when this listener changes nothing, it puts back the event's
 * last wrapper as it found it, and the original bytes pass. Only a packet that carries a decorated stack is re-encoded.
 *
 * <p><b>Creative (A5, A6).</b> A creative client sends back WHOLE stacks and the server keeps them, so a creative viewer
 * is never decorated: his mode is read from the join, respawn and game-mode packets his own client is sent
 * ({@link ViewerModes}), and {@code RpgListeners.onAmmoTooltipGameModeChange} re-sends his open view after a switch.
 * As a backstop, a creative-slot packet whose stack's lore ENDS with its material's lines has them removed before the
 * server reads it.
 *
 * <p><b>Threading (CLAUDE.md THREADING, the ruling of 2026-12-07).</b> Runs on a NETTY thread. It reads the packet, reads
 * the immutable {@link AmmoTooltipSnapshot} through {@link AmmoTooltipHolder}'s one volatile reference, and rewrites this
 * packet's fields with PacketEvents' types. It calls nothing on Bukkit. A7's trace line is the only side effect, and it
 * is HOPPED through {@link #bukkit} to the viewer's own thread: a logger's handlers lock, and the ruling allows no lock
 * here. The trace switch is read through a {@link BooleanSupplier} backed by a volatile field ({@code /rpg mobtrace}'s).
 */
public final class AmmoTooltipListener extends PacketListenerBase {

    private final AmmoTooltipHolder tooltips;
    private final String ourNamespace;
    private final BooleanSupplier tracing;
    private final Consumer<String> log;
    private final ViewerModes modes = new ViewerModes();

    public AmmoTooltipListener(Scheduler scheduler, AmmoTooltipHolder tooltips, String ourNamespace,
                               BooleanSupplier tracing, Consumer<String> log) {
        super(scheduler, PacketListenerPriority.NORMAL);
        this.tooltips = tooltips;
        this.ourNamespace = ourNamespace;
        this.tracing = tracing;
        this.log = log;
    }

    /** The five packet types this listener rewrites; any other is returned from before a wrapper is made. */
    static boolean rewrites(PacketTypeCommon type) {
        return type == PacketType.Play.Server.WINDOW_ITEMS
                || type == PacketType.Play.Server.SET_SLOT
                || type == PacketType.Play.Server.SET_CURSOR_ITEM
                || type == PacketType.Play.Server.SET_PLAYER_INVENTORY
                || type == PacketType.Play.Server.MERCHANT_OFFERS;
    }

    /** The three packets that tell a client its own game mode (P4, READ); read, never changed. */
    static boolean tellsTheMode(PacketTypeCommon type) {
        return type == PacketType.Play.Server.JOIN_GAME
                || type == PacketType.Play.Server.RESPAWN
                || type == PacketType.Play.Server.CHANGE_GAME_STATE;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        PacketTypeCommon type = event.getPacketType();
        if (tellsTheMode(type)) {
            recordMode(event, type);
            return;
        }
        if (!rewrites(type)) return;
        // A5: a creative viewer gets NO lines (his client would write them back into the server's item).
        if (!modes.decorates(event.getUser().getUUID())) return;
        AmmoTooltipSnapshot snapshot = tooltips.current();
        if (snapshot.materials() == 0) return;
        PacketWrapper<?> before = event.getLastUsedWrapper();
        List<String> traced = new ArrayList<>();
        boolean changed = false;
        try {
            changed = rewrite(event, type, snapshot, traced);
        } finally {
            // P2: an untouched packet passes as its original bytes, even when a read above threw (PacketEvents' event
            // manager catches and logs the throw; without this the half-read wrapper would re-encode the packet).
            if (changed) event.markForReEncode(true);
            else event.setLastUsedWrapper(before);
        }
        if (!traced.isEmpty() && tracing.getAsBoolean()) {
            String viewer = event.getUser().getName();
            Player player = event.getPlayer();
            for (String t : traced) {
                String line = "AMMOTIP viewer=" + viewer + " " + t;
                bukkit(player, () -> log.accept(line));
            }
        }
    }

    /**
     * A5: record the mode this client is being told. The wrapper is read and then the event's last wrapper is put back,
     * so the packet passes as its original bytes (P2). A game-state packet of any other reason says nothing of the mode.
     */
    private void recordMode(PacketSendEvent event, PacketTypeCommon type) {
        PacketWrapper<?> before = event.getLastUsedWrapper();
        try {
            GameMode mode;
            if (type == PacketType.Play.Server.JOIN_GAME) {
                mode = new WrapperPlayServerJoinGame(event).getGameMode();
            } else if (type == PacketType.Play.Server.RESPAWN) {
                mode = new WrapperPlayServerRespawn(event).getGameMode();
            } else {
                WrapperPlayServerChangeGameState w = new WrapperPlayServerChangeGameState(event);
                if (w.getReason() != WrapperPlayServerChangeGameState.Reason.CHANGE_GAME_MODE) return;
                mode = GameMode.getById((int) w.getValue());
            }
            modes.set(event.getUser().getUUID(), mode == GameMode.CREATIVE);
        } finally {
            event.setLastUsedWrapper(before);
        }
    }

    /**
     * A6, THE BACKSTOP: a creative client sends back a WHOLE stack, and the server makes it its item (P4, READ:
     * {@code Slot.setByPlayer}). If that stack's lore ends with exactly its material's lines, they are removed before the
     * server sees it. Nothing else in the packet changes; a stack whose lore does not end that way passes as its bytes.
     */
    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPacketType() != PacketType.Play.Client.CREATIVE_INVENTORY_ACTION) return;
        AmmoTooltipSnapshot snapshot = tooltips.current();
        if (snapshot.materials() == 0) return;
        PacketWrapper<?> before = event.getLastUsedWrapper();
        boolean changed = false;
        try {
            WrapperPlayClientCreativeInventoryAction w = new WrapperPlayClientCreativeInventoryAction(event);
            Optional<ItemStack> s = AmmoTooltipRewrite.strip(w.getItemStack(), snapshot);
            if (s.isPresent()) {
                w.setItemStack(s.get());
                changed = true;
            }
        } finally {
            if (changed) event.markForReEncode(true);
            else event.setLastUsedWrapper(before);
        }
    }

    @Override
    public void onUserDisconnect(UserDisconnectEvent event) {
        modes.forget(event.getUser().getUUID());
    }

    /** Decorate every ammunition stack in this packet; true if any was. {@code traced} gains one entry per stack. */
    private boolean rewrite(PacketSendEvent event, PacketTypeCommon type, AmmoTooltipSnapshot snapshot,
                            List<String> traced) {
        if (type == PacketType.Play.Server.SET_SLOT) {
            WrapperPlayServerSetSlot w = new WrapperPlayServerSetSlot(event);
            Optional<ItemStack> d = AmmoTooltipRewrite.decorate(w.getItem(), snapshot, ourNamespace);
            if (d.isEmpty()) return false;
            w.setItem(d.get());
            traced.add(trace("SET_SLOT", String.valueOf(w.getSlot()), d.get(), snapshot));
            return true;
        }
        if (type == PacketType.Play.Server.WINDOW_ITEMS) {
            WrapperPlayServerWindowItems w = new WrapperPlayServerWindowItems(event);
            boolean changed = false;
            List<ItemStack> items = new ArrayList<>(w.getItems());
            for (int i = 0; i < items.size(); i++) {
                Optional<ItemStack> d = AmmoTooltipRewrite.decorate(items.get(i), snapshot, ourNamespace);
                if (d.isPresent()) {
                    items.set(i, d.get());
                    traced.add(trace("WINDOW_ITEMS", String.valueOf(i), d.get(), snapshot));
                    changed = true;
                }
            }
            Optional<ItemStack> carried = w.getCarriedItem()
                    .flatMap(c -> AmmoTooltipRewrite.decorate(c, snapshot, ourNamespace));
            if (carried.isPresent()) {
                w.setCarriedItem(carried.get());
                traced.add(trace("WINDOW_ITEMS", "carried", carried.get(), snapshot));
                changed = true;
            }
            if (changed) w.setItems(items);
            return changed;
        }
        if (type == PacketType.Play.Server.SET_CURSOR_ITEM) {
            WrapperPlayServerSetCursorItem w = new WrapperPlayServerSetCursorItem(event);
            Optional<ItemStack> d = AmmoTooltipRewrite.decorate(w.getStack(), snapshot, ourNamespace);
            if (d.isEmpty()) return false;
            w.setStack(d.get());
            traced.add(trace("SET_CURSOR_ITEM", "cursor", d.get(), snapshot));
            return true;
        }
        if (type == PacketType.Play.Server.SET_PLAYER_INVENTORY) {
            WrapperPlayServerSetPlayerInventory w = new WrapperPlayServerSetPlayerInventory(event);
            Optional<ItemStack> d = AmmoTooltipRewrite.decorate(w.getStack(), snapshot, ourNamespace);
            if (d.isEmpty()) return false;
            w.setStack(d.get());
            traced.add(trace("SET_PLAYER_INVENTORY", String.valueOf(w.getSlot()), d.get(), snapshot));
            return true;
        }
        // MERCHANT_OFFERS: the output of each offer; its costs are left exactly as they were (a STOP item, P1).
        WrapperPlayServerMerchantOffers w = new WrapperPlayServerMerchantOffers(event);
        boolean changed = false;
        List<MerchantOffer> offers = new ArrayList<>(w.getMerchantOffers());
        for (int i = 0; i < offers.size(); i++) {
            MerchantOffer o = offers.get(i);
            Optional<ItemStack> d = AmmoTooltipRewrite.decorate(o.getOutputItem(), snapshot, ourNamespace);
            if (d.isEmpty()) continue;
            offers.set(i, MerchantOffer.of(o.getFirstInputCost(), o.getSecondInputCost(), d.get(), o.getUses(),
                    o.getMaxUses(), o.getXp(), o.getSpecialPrice(), o.getPriceMultiplier(), o.getDemand()));
            traced.add(trace("MERCHANT_OFFERS", "offer:" + i, d.get(), snapshot));
            changed = true;
        }
        if (changed) w.setMerchantOffers(offers);
        return changed;
    }

    /** A7's fields after {@code viewer=}: {@code packet= slot= material= lines=<n>}, n the ammunition's own line count. */
    private static String trace(String packet, String slot, ItemStack decorated, AmmoTooltipSnapshot snapshot) {
        String material = AmmoTooltipRewrite.material(decorated);
        int n = snapshot.lines(material).map(List::size).orElse(0);
        return "packet=" + packet + " slot=" + slot + " material=" + material + " lines=" + n;
    }
}
