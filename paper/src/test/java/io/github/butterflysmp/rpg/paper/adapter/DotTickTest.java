package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.Wither;
import io.github.butterflysmp.rpg.paper.content.StatusDefinition;
import io.github.butterflysmp.rpg.paper.content.StatusRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code DOTTICK} (the seat's S3 ruling): one trace per DoT tick, from the SHARED store, for scorch AND
 * wither, carrying the victim's uuid and type, the status id, the applier, the amount sent, and (since the burn pool,
 * the seat's R13, 2026-12-20, in place of the cap) the pool left and the ticks left after the tick, and the tick time.
 * The gate's tick rows read this line, so its text is pinned here; and the {@code BURN add} line beside it.
 */
class DotTickTest {

    private static final UUID VICTIM = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID APPLIER = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    /**
     * THE TEXT THE GATE ROWS QUOTE, exactly. Mutation: drop a field from the format -> reddens.
     */
    @Test
    void theLineCarriesEveryFieldTheRulingNames() {
        assertEquals("DOTTICK 00000000-0000-0000-0000-00000000000a zombie status=withering"
                        + " applier=00000000-0000-0000-0000-00000000000b sent=6.400 pool=25.600 left=4 tick=1234",
                new DotTick(VICTIM, "zombie", "withering", APPLIER, 6.4, 25.6, 4).line(1234));
        assertEquals("DOTTICK 00000000-0000-0000-0000-00000000000a zombie status=scorch applier=-"
                        + " sent=3.000 pool=0.000 left=0 tick=7",
                new DotTick(VICTIM, "zombie", "scorch", null, 3.0, 0.0, 0).line(7),
                "no applier on record prints '-', not 'null'");
    }

    /** THE {@code BURN add} LINE (R13): every field, the applier as a name or {@code -}. */
    @Test
    void theBurnAddLine() {
        assertEquals("BURN add victim=zombie status=scorch dealt=60.000 share=0.330 added=19.800 pool=31.800 ticks=6"
                        + " applier=Ben tick=99",
                new BurnAdd("zombie", "scorch", 60, 0.33, 19.8, 31.8, 6, APPLIER).line("Ben", 99));
        assertEquals("BURN add victim=husk status=withering dealt=80.000 share=0.400 added=32.000 pool=32.000 ticks=5"
                        + " applier=- tick=3",
                new BurnAdd("husk", "withering", 80, 0.40, 32, 32, 5, null).line(null, 3));
    }

    /** Every addition is traced, with what the store then holds. Mutation: drop trace.add in a store arm -> red. */
    @Test
    void everyAdditionIsTracedWithThePoolAfterIt() {
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        List<BurnAdd> adds = new ArrayList<>();
        DotTrace trace = new DotTrace() {
            @Override public void tick(DotTick t) { }
            @Override public void add(BurnAdd a) { adds.add(a); }
        };
        var scorch = new ScorchStatus("scorch", trace);
        UUID id = UUID.randomUUID();
        scorch.apply(id, clock, sink, 60, 0.30, 6, APPLIER, "fire", 0,
                io.github.butterflysmp.rpg.core.combat.HitAccrual.weapon());
        clock.advance(20);
        scorch.apply(id, clock, sink, 10, 0.30, 6, APPLIER, "fire", 0,
                io.github.butterflysmp.rpg.core.combat.HitAccrual.weapon());
        assertEquals(2, adds.size(), "the first application and the refresh");
        assertEquals(18.0, adds.get(0).poolAfter(), 1e-9);
        assertEquals(6, adds.get(0).ticksLeft());
        assertEquals(3.0, adds.get(1).added(), 1e-9);
        assertEquals(18.0, adds.get(1).poolAfter(), 1e-9, "15 left after one tick of 3, plus 3");
        assertEquals(6, adds.get(1).ticksLeft(), "the window reset");
    }

    /**
     * BOTH INSTANCES OF THE ONE STORE EMIT, ONE LINE PER TICK, BEFORE THE DAMAGE -- so the tick that
     * kills has its line ahead of the death. Staged at WS2b's numbers (cap 2.0 on a 100-max zombie
     * binds; on a 20-max one the percent arm gave 1.0). RE-STAGED 2026-12-20 for the pool: a wither hit
     * that dealt 80 (32 over five ticks) and a scorch hit that dealt 20 (6 over six).
     *
     * <p>Mutations: move the {@code trace.tick} call below {@code sink.deal} in {@code burnOnce} -> the
     * ordering assertion reddens. Delete it -> the counts redden, for scorch and wither alike.
     */
    @Test
    void scorchAndWitherBothTraceEveryTickBeforeItsDamage() {
        var clock = new FakeTickTarget();
        var witherSink = new FakeScorchSink(clock, 100.0);
        var scorchSink = new FakeScorchSink(clock, 20.0);
        scorchSink.victimType = "skeleton";

        List<DotTick> traced = new ArrayList<>();
        // How many wither burns had LANDED when each wither line was written: 0, 1, 2... if the line
        // comes first, 1, 2, 3... if it comes after the damage.
        List<Integer> witherBurnsAtTrace = new ArrayList<>();
        DotTrace trace = t -> {
            traced.add(t);
            if (t.statusId().equals("withering")) witherBurnsAtTrace.add(witherSink.count());
        };

        var wither = new DotStatus(Wither.PERIOD_TICKS, "wither", "withering", trace);
        var scorch = new ScorchStatus("scorch", trace);
        wither.apply(VICTIM, clock, witherSink, 80, 0.40, 5, APPLIER, "wither");
        scorch.apply(UUID.randomUUID(), clock, scorchSink, 20, 0.30, 6, APPLIER, "fire", 0,
                io.github.butterflysmp.rpg.core.combat.HitAccrual.weapon());
        clock.advance(400);

        List<DotTick> witherTicks = traced.stream().filter(t -> t.statusId().equals("withering")).toList();
        List<DotTick> scorchTicks = traced.stream().filter(t -> t.statusId().equals("scorch")).toList();
        assertEquals(5, witherTicks.size(), "wither: five ticks, five lines");
        assertEquals(6, scorchTicks.size(), "scorch: six ticks, six lines -- the same store, traced too");
        assertEquals(witherSink.count(), witherTicks.size(), "one line per burn, no more");

        DotTick first = witherTicks.get(0);
        assertEquals(VICTIM, first.victim());
        assertEquals("zombie", first.victimType());
        assertEquals(APPLIER, first.applier());
        assertEquals(6.4, first.sent(), 1e-9, "the amount SENT: 32 / 5");
        assertEquals(25.6, first.poolLeft(), 1e-9, "what is left after it");
        assertEquals(4, first.ticksLeft());
        assertEquals(0, witherTicks.get(4).ticksLeft(), "the last line says nothing is left");
        assertEquals(0.0, witherTicks.get(4).poolLeft(), 0.0);
        assertEquals(1.0, scorchTicks.get(0).sent(), 1e-9, "scorch: 6 / 6");
        assertEquals("skeleton", scorchTicks.get(0).victimType(), "the type comes from the victim's sink");

        assertEquals(List.of(0, 1, 2, 3, 4), witherBurnsAtTrace,
                "each line is written BEFORE the damage it reports");
    }

    /**
     * THE STATUS ID IS THE CONTENT'S, RESOLVED BY KIND -- {@code withering}, the id a gate row quotes,
     * not the kind {@code wither}. Mutation: return the fallback unconditionally -> reddens.
     */
    @Test
    void theStoreIsNamedForTheLoadedStatusOfItsKind() {
        var statuses = new StatusRegistry();
        statuses.register(new StatusDefinition.Scorch("scorch"));
        statuses.register(new StatusDefinition.Wither("withering", Set.of()));

        assertEquals("withering", AdapterContext.statusIdOf(statuses, StatusDefinition.Wither.class, "wither"));
        assertEquals("scorch", AdapterContext.statusIdOf(statuses, StatusDefinition.Scorch.class, "x"));
        assertEquals("wither", AdapterContext.statusIdOf(null, StatusDefinition.Wither.class, "wither"),
                "no registry (a unit test): the fallback");
        assertEquals("wither", AdapterContext.statusIdOf(new StatusRegistry(),
                StatusDefinition.Wither.class, "wither"), "none of that kind loaded: the fallback");
    }
}
