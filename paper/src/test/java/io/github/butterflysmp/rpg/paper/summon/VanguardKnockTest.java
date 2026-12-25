package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.fight.DamageGate;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VANGUARD'S KNOCK, EXECUTED (the Overgrown Totem's brief, 2026-12-23, K2): {@link SummonVanguardGoal#knock}, the goal's own
 * method, against the REAL handle ({@code BukkitCombatant}'s {@code applyKnockback}) over a proxied golem and mob, with a
 * scheduler that runs each task at once. Each push the handle is asked for is one velocity written on the mob, so the
 * pushes are read as the differences between them. The handle is built with a snapshot, which asks {@code Bukkit} whether
 * this thread owns the mob, so each test lends {@code Bukkit} a server that says yes and takes it back after. What the
 * mob's body then does is the server's, and unread here.
 */
class VanguardKnockTest {

    private static final double RESTING = -0.0784;   // what a standing body carries downward (docs/accounts/strength-reads.md)

    private final List<String> log = new ArrayList<>();
    private final List<Vector> written = new ArrayList<>();
    private Vector velocity = new Vector(0.05, RESTING, 0);
    private Consumer<Vector> onPush = push -> { };

    private static void lend(Server server) throws ReflectiveOperationException {
        Field f = Bukkit.class.getDeclaredField("server");
        f.setAccessible(true);
        f.set(null, server);
    }

    @BeforeEach
    void aServerThatOwnsEveryBody() throws ReflectiveOperationException {
        lend((Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[]{Server.class}, (p, m, a) -> {
            if (m.getName().equals("isOwnedByCurrentRegion")) return true;
            throw new AssertionError("unexpected call on the server: " + m.getName());
        }));
    }

    @AfterEach
    void takeTheServerBack() throws ReflectiveOperationException {
        lend(null);
    }

    private Logger logger() {
        Logger l = Logger.getAnonymousLogger();
        l.setUseParentHandlers(false);
        l.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { log.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return l;
    }

    private AdapterContext ctx() {
        Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[]{Plugin.class},
                (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));
        Scheduler now = (Scheduler) Proxy.newProxyInstance(Scheduler.class.getClassLoader(), new Class<?>[]{Scheduler.class},
                (p, m, a) -> {
                    if (!m.getName().equals("onEntity")) throw new AssertionError("unexpected: " + m.getName());
                    ((Runnable) a[1]).run();
                    return null;
                });
        return new AdapterContext(now, keys, null, null, null, null, logger(), new CombatantStats(), 0.0, null, null, null, null, null,
                () -> false, null, null);
    }

    private LivingEntity at(UUID id, double x, double y, double z) {
        return (LivingEntity) Proxy.newProxyInstance(Entity.class.getClassLoader(), new Class<?>[]{LivingEntity.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getLocation" -> new Location(null, x, y, z);
                    case "getVelocity" -> velocity.clone();
                    case "setVelocity" -> {
                        onPush.accept(((Vector) a[0]).clone().subtract(velocity));
                        velocity = ((Vector) a[0]).clone();
                        written.add(velocity.clone());
                        yield null;
                    }
                    case "getEyeHeight" -> 1.74;
                    case "isDead" -> false;
                    case "getBoundingBox" -> new BoundingBox(x, y, z, x + 0.6, y + 1.95, z + 0.6);
                    case "getPersistentDataContainer" -> Proxy.newProxyInstance(PersistentDataContainer.class.getClassLoader(),
                            new Class<?>[]{PersistentDataContainer.class}, (q, n, b) -> n.getReturnType() == boolean.class ? false : null);
                    case "equals" -> p == a[0];
                    case "hashCode" -> System.identityHashCode(p);
                    case "toString" -> "body";
                    default -> throw new AssertionError("unexpected call: " + m.getName());
                });
    }

    private static SummonDefinition.Vanguard vanguard(OptionalDouble knockBack) {
        return new SummonDefinition.Vanguard(8, 12, 14, 6, 20, Optional.empty(), 30, 32, 24, 100, 0.4, knockBack);
    }

    /** A golem's body for the goal: {@link #at}'s answers for a {@code Mob}, and a swing that is said. */
    private Mob body(UUID id, double x, double y, double z, List<String> order) {
        LivingEntity as = at(id, x, y, z);
        return (Mob) Proxy.newProxyInstance(Entity.class.getClassLoader(), new Class<?>[]{Mob.class}, (p, m, a) -> switch (m.getName()) {
            case "swingMainHand" -> {
                order.add("swing");
                yield null;
            }
            case "equals" -> p == a[0];
            default -> m.invoke(as, a);
        });
    }

    /**
     * A1.2 (the seat, 2026-12-24): THE HIT PERFORMS THE KNOCK. {@link SummonVanguardGoal#strike} itself, on a goal built as the
     * server builds it. The damage is the real {@code applyDamageAs}, followed as far as {@code BukkitCombatant}'s mage gate: a
     * rule on this mob refuses it there and writes down the amount and the element, so nothing below it (the store, the numbers)
     * is run or read here. Then the pushes, read off the mob's velocity: after the damage, and as many as the file authors.
     */
    @Test
    void theStrikeDealsItsDamage_thenPerformsTheKnock() {
        for (OptionalDouble back : List.of(OptionalDouble.of(0.25), OptionalDouble.empty())) {
            List<String> order = new ArrayList<>();
            velocity = new Vector(0.05, RESTING, 0);
            written.clear();
            onPush = push -> order.add(String.format(Locale.ROOT, "push %.2f %.2f %.2f", push.getX(), push.getY(), push.getZ()));
            UUID golem = new UUID(1, 2), mob = new UUID(7, 1);
            SummonDefinition def = new SummonDefinition("g", "iron_golem", "n", 200, 25, OptionalDouble.of(0.5), vanguard(back));
            SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "w", golem, def, 100, "kinetic");
            AdapterContext ctx = ctx();
            ctx.gate().guard(mob, new DamageGate.Rule() {
                @Override public boolean damageable() { return false; }
                @Override public void refused(double amount, String source) { order.add("damage " + amount + " " + source); }
            });
            new SummonVanguardGoal(ctx, null, s, def, body(golem, 10, 64, -3, order), 1.3).strike(at(mob, 11.5, 64, -3), 80);
            assertEquals(back.isPresent() ? List.of("swing", "damage 25.0 hit/kinetic", "push 0.00 0.40 0.00", "push 0.25 0.00 0.00")
                    : List.of("swing", "damage 25.0 hit/kinetic", "push 0.00 0.40 0.00"), order);
        }
    }

    /** The pushes one hit asks for, in order, from a golem at (10, 64, -3) on a mob at the given feet. */
    private List<Vector> pushes(SummonDefinition.Vanguard v, double x, double y, double z) {
        velocity = new Vector(0.05, RESTING, 0);
        written.clear();
        log.clear();
        Vector before = velocity.clone();
        UUID golem = new UUID(1, 2), mob = new UUID(7, 1);
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "w", golem,
                new SummonDefinition("g", "iron_golem", "n", 200, 25, OptionalDouble.of(0.5), v), 100, "kinetic");
        SummonVanguardGoal.knock(ctx(), s, v, at(golem, 10, 64, -3), at(mob, x, y, z), 80);
        List<Vector> out = new ArrayList<>();
        for (Vector w : written) {
            out.add(w.clone().subtract(before));
            before = w;
        }
        return out;
    }

    private static void near(double x, double y, double z, Vector got) {
        assertEquals(x, got.getX(), 1e-12, got::toString);
        assertEquals(y, got.getY(), 1e-12, got::toString);
        assertEquals(z, got.getZ(), 1e-12, got::toString);
    }

    @Test
    void aHitWithKnockBackAsksForBothPushes_upThenAway() {
        List<Vector> p = pushes(vanguard(OptionalDouble.of(0.25)), 11.5, 64, -3);
        assertEquals(2, p.size());
        near(0, 0.4, 0, p.get(0));
        near(0.25, 0, 0, p.get(1));
        List<Vector> slant = pushes(vanguard(OptionalDouble.of(0.25)), 7, 65, -7);
        near(0, 0.4, 0, slant.get(0));
        near(-0.15, 0, -0.2, slant.get(1));   // away along (-3, -4), whose length is 5; the mob's height adds nothing
        assertEquals(2, log.size(), log::toString);
        assertTrue(log.get(0).startsWith("SUMMON knockup ") && log.get(0).contains(" strength=0.400 tick=80"), log.get(0));
        assertTrue(log.get(1).startsWith("SUMMON knockback ") && log.get(1).contains(" strength=0.250 away=-0.600 -0.800 tick=80"), log.get(1));
    }

    /** K3: the Mini Golem's hit is the push it always was, and writes the one line it always wrote. */
    @Test
    void aHitWithoutKnockBackAsksForTheUpwardPushOnly() {
        List<Vector> p = pushes(vanguard(OptionalDouble.empty()), 11.5, 64, -3);
        assertEquals(1, p.size());
        near(0, 0.4, 0, p.getFirst());
        assertEquals(List.of("SUMMON knockup owner=" + new UUID(1, 1) + " weapon=w body=" + new UUID(1, 2)
                + " at=10.00 64.00 -3.00 victim=" + new UUID(7, 1) + " strength=0.400 tick=80 item=-"), log);
    }

    /** A mob straight above it has no "away": it goes up and nowhere else. */
    @Test
    void aMobStraightAboveIsPushedUpOnly() {
        assertEquals(1, pushes(vanguard(OptionalDouble.of(0.25)), 10, 66, -3).size());
    }
}
