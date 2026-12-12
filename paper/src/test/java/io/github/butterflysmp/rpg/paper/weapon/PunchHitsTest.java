package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantHandle;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The seat's P2 and P3 (2026-12-12): {@link PunchHits#land} hands the punch to the victim's port UNTOUCHED, through the
 * six-argument {@code applyDamage} a basic melee hit ends in, with no crit, Defense as for every melee hit, no element
 * and no status. EXECUTED against a recording {@link CombatantHandle} (a {@link Proxy}: every call is written down).
 */
class PunchHitsTest {

    @Test
    void thePunchReachesThePortUntouched() {
        List<String> methods = new ArrayList<>();
        List<Object[]> args = new ArrayList<>();
        CombatantHandle handle = (CombatantHandle) Proxy.newProxyInstance(CombatantHandle.class.getClassLoader(),
                new Class<?>[] {CombatantHandle.class}, (proxy, method, a) -> {
                    if (method.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, a);
                    methods.add(method.getName() + "/" + (a == null ? 0 : a.length));
                    args.add(a);
                    return null;
                });
        UUID attacker = new UUID(0, 42);
        Combatant victim = new Combatant(new CombatantSnapshot(new UUID(0, 7), Vec3.ZERO, 1.74, true,
                MobHostility.Side.MOB, 4, 0, 0, 0, 1), handle);

        PunchHits.land(victim, attacker, 5.0);
        PunchHits.land(victim, attacker, 7.0);   // a second value, so a row cannot pass on a 5 of its own

        assertEquals(List.of("applyDamage/6", "applyDamage/6"), methods, "one damage call each, nothing else");
        Object[] first = args.get(0);
        assertEquals(5.0, (double) first[0], 0.0, "the amount, untouched");
        assertEquals(attacker, first[1], "credited to the puncher");
        assertEquals(CritState.NORMAL, first[2], "never a crit");
        assertEquals(DefenseRule.APPLIES, first[3], "Defense as for every melee hit");
        assertNull(first[4], "no element");
        assertEquals(HitAccrual.inert(), first[5], "no status");
        assertEquals(7.0, (double) args.get(1)[0], 0.0, Arrays.toString(args.get(1)));
    }
}
