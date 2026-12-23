package io.github.butterflysmp.rpg.paper.packet;

import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R5 (the seat's amendment to the party glow, 2026-12-21): the listener's rewrite EXECUTED on real PacketEvents
 * {@link EntityData} entries, not only pinned by its source. {@link PartyGlowListener#lit} is the exact loop
 * {@code onPacketSend} runs.
 *
 * <p>The entry TYPES are made here, not taken from {@code EntityDataTypes}: EXECUTED 2026-12-21, that class cannot
 * initialise without PacketEvents' running API ({@code NullPointerException: Cannot invoke
 * "com.github.retrooper.packetevents.PacketEventsAPI.getSettings()" because the return value of
 * "com.github.retrooper.packetevents.PacketEvents.getAPI()" is null}). The rewrite keeps the entry's own type, so a
 * made type is carried through exactly as the server's would be.
 */
class PartyGlowRewriteTest {

    private static final EntityDataType<Byte> BYTE = new EntityDataType<>(null, w -> (byte) 0, (w, v) -> { });
    private static final EntityDataType<Integer> INT = new EntityDataType<>(null, w -> 0, (w, v) -> { });
    private static final EntityDataType<Float> FLOAT = new EntityDataType<>(null, w -> 0f, (w, v) -> { });

    @Test
    void theFlagsByteGainsTheGlowBit_andEveryOtherEntryIsTheSameObject() {
        EntityData<?> air = new EntityData<>(1, INT, 300);
        EntityData<?> flags = new EntityData<>(0, BYTE, (byte) 0x22);
        EntityData<?> health = new EntityData<>(9, FLOAT, 20f);
        List<EntityData<?>> in = List.of(air, flags, health);

        Optional<List<EntityData<?>>> out = PartyGlowListener.lit(in);

        assertTrue(out.isPresent(), "changed");
        List<EntityData<?>> o = out.get();
        assertEquals(3, o.size());
        assertSame(air, o.get(0), "untouched entries are the same objects");
        assertSame(health, o.get(2));
        assertEquals(0, o.get(1).getIndex());
        assertEquals((byte) 0x62, o.get(1).getValue(), "sneaking and invisible kept, glowing added");
        assertSame(BYTE, o.get(1).getType(), "the entry's own serializer is kept");
        assertEquals((byte) 0x22, flags.getValue(), "the packet's own entry object was not written in place");
        assertEquals(List.of(air, flags, health), in, "nor its list");
    }

    @Test
    void theSignBitAndEveryOtherFlagSurvive() {
        Optional<List<EntityData<?>>> out = PartyGlowListener.lit(List.of(new EntityData<>(0, BYTE, (byte) 0x81)));
        assertEquals((byte) 0xC1, out.orElseThrow().get(0).getValue(), "fire and gliding (the sign bit) kept");
    }

    @Test
    void noFlagsByte_orAFlagsByteAlreadyGlowing_isNoChange() {
        EntityData<?> air = new EntityData<>(1, INT, 300);
        assertEquals(Optional.empty(), PartyGlowListener.lit(List.of(air)), "no index 0: nothing to light");
        EntityData<?> lit = new EntityData<>(0, BYTE, (byte) 0x41);
        assertEquals(Optional.empty(), PartyGlowListener.lit(List.of(air, lit)), "a real glow already set: unchanged");
        assertEquals(Optional.empty(), PartyGlowListener.lit(List.of()), "an empty packet");
    }

    @Test
    void anIndexZeroThatIsNotAByteIsLeftAlone() {
        assertEquals(Optional.empty(), PartyGlowListener.lit(List.of(new EntityData<>(0, INT, 5))));
    }
}
