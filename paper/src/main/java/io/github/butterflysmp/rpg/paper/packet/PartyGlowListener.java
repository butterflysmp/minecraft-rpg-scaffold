package io.github.butterflysmp.rpg.paper.packet;

import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataType;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import io.github.butterflysmp.rpg.core.party.PartyGlow;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * PARTY GLOW, THE BIT ADDED PER VIEWER (update 7, 2026-12-21; the seat's G2 and G3). Ben: <i>"party members had glowing
 * for teammates"</i>. The server's own glowing flag of a player is never set: when the server sends a teammate's entity
 * data to a viewer who should see him glow, and that data carries the shared flags byte (index 0), the glowing bit is
 * ADDED to this viewer's copy. Every other viewer's packet passes as its original bytes. If this listener fails, nobody
 * sees a party glow; it can never make anyone glow to the whole server (G3's reason).
 *
 * <p>A packet with no flags byte is left alone: the byte the client already holds stands. The two cases that need the
 * byte sent afresh (a pair begins, and a teammate comes into view with all his flags at their default, so the server
 * omits the byte) are sent from the main thread by {@code PartyGlowService}.
 *
 * <p><b>Threading (CLAUDE.md THREADING).</b> Runs on a NETTY thread. It reads the packet, reads the immutable snapshot
 * through {@link PartyGlowHolder}'s one volatile reference, and rewrites this packet's flags byte with PacketEvents'
 * own types. It calls nothing on Bukkit, takes no lock, logs nothing and touches nothing else. Untouched means byte for
 * byte: the event's last wrapper is put back unless the byte changed (the {@link AmmoTooltipListener} rule, P2).
 */
public final class PartyGlowListener extends PacketListenerBase {

    private final PartyGlowHolder glows;

    public PartyGlowListener(Scheduler scheduler, PartyGlowHolder glows) {
        super(scheduler, PacketListenerPriority.NORMAL);
        this.glows = glows;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.ENTITY_METADATA) return;
        UUID viewer = event.getUser().getUUID();
        if (viewer == null) return;
        Set<Integer> glowing = glows.glowingFor(viewer);
        if (glowing.isEmpty()) return;
        PacketWrapper<?> before = event.getLastUsedWrapper();
        boolean changed = false;
        try {
            WrapperPlayServerEntityMetadata w = new WrapperPlayServerEntityMetadata(event);
            if (!glowing.contains(w.getEntityId())) return;
            Optional<List<EntityData<?>>> lit = lit(w.getEntityMetadata());
            if (lit.isPresent()) {
                w.setEntityMetadata(lit.get());
                changed = true;
            }
        } finally {
            if (changed) event.markForReEncode(true);
            else event.setLastUsedWrapper(before);
        }
    }

    /**
     * The rewrite, over the packet's own entries (R5: lifted so a test runs it on real PacketEvents data): a new list in
     * which the flags byte at index 0 carries the glowing bit and every other entry is the SAME object; empty when
     * nothing would change (no flags byte, or the bit already set), so the packet passes as its bytes.
     */
    static Optional<List<EntityData<?>>> lit(List<EntityData<?>> entries) {
        List<EntityData<?>> data = new ArrayList<>(entries);
        boolean changed = false;
        for (int i = 0; i < data.size(); i++) {
            EntityData<?> d = data.get(i);
            // "instanceof Byte flags" tests the type and, when it matches, names the value as a Byte in one step.
            if (d.getIndex() != PartyGlow.FLAGS_INDEX || !(d.getValue() instanceof Byte flags)) continue;
            byte lit = PartyGlow.withGlow(flags);
            if (lit == flags) continue;
            // The entry's OWN type (the packet's byte serializer) is kept, so nothing but the value changes. The cast is
            // safe because the value was just tested to be a Byte. (EntityDataTypes.BYTE would do the same on a server,
            // but its class cannot initialise without PacketEvents' running API, so a test could not run this line.)
            @SuppressWarnings("unchecked")
            EntityDataType<Byte> type = (EntityDataType<Byte>) d.getType();
            data.set(i, new EntityData<>(PartyGlow.FLAGS_INDEX, type, lit));
            changed = true;
        }
        return changed ? Optional.of(data) : Optional.empty();
    }
}
