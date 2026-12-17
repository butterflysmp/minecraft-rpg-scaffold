package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.hud.ActionBarHolds;
import io.github.butterflysmp.rpg.core.hud.NoticeHolds;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.paper.hud.ActionBarNotices;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L3 to L5 of the cooldown-lines brief (the seat, 2026-12-12), EXECUTED through the real notice, the real door, the real
 * tracker and a fake player that records what it is sent. Ben, 2026-12-12: "I want every cooldown to show no matter how
 * long it has left but only show for 0.5s and the timer should update while it occupies the action bar"; and on the
 * weapon's "Not enough mana" moving to the action bar: "Yes".
 *
 * <p>Staging: the clock stands at 1000; the named trigger's cooldown key is its synthesized id, as the loader makes it.
 */
class WeaponCooldownNoticeTest {

    private static final UUID BEN = new UUID(9, 9);

    private long tick = 1000;
    private final List<Component> sent = new ArrayList<>();
    private final List<UUID> refreshed = new ArrayList<>();
    private final ActionBarNotices door = new ActionBarNotices(new ActionBarHolds<>(), () -> tick, () -> false);
    private final CooldownTracker cooldowns = new CooldownTracker(() -> tick);
    private final Player ben = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (p, m, a) -> switch (m.getName()) {
                case "getUniqueId" -> BEN;
                case "getName" -> "Ben";
                case "sendActionBar" -> { sent.add((Component) a[0]); yield null; }
                default -> null;
            });

    WeaponCooldownNoticeTest() {
        door.bindLive(p -> refreshed.add(p.getUniqueId()));
    }

    /** A named trigger: a literal-damage special, drawn as an ability block. */
    private static final TriggerBinding NAMED = new TriggerBinding("right_click", new AbilityDefinition(
            "flint_staff/right_click", "Arcane Bolt", "fire", 300, ResourceCost.FREE,
            new CastSpec.Projectile(1.2, 0.03, 100), List.of(new EffectSpec.Damage(30, "fire"))));
    /** A nameless trigger: a crossbow's shot, a weapon_damage basic attack, drawn as the stat block. */
    private static final TriggerBinding NAMELESS = new TriggerBinding("right_click", new AbilityDefinition(
            "boltor/right_click", "Boltor", "kinetic", 16, ResourceCost.FREE,
            new CastSpec.Projectile(3.0, 0.0, 60), List.of(new EffectSpec.WeaponDamage("kinetic", 1.0))));

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    private ActionBarHolds.Hold<Component> held() {
        return assertInstanceOf(ActionBarHolds.Beat.Held.class, door.holds().beat(BEN, tick)).hold();
    }

    @Test
    void l3_aNamedTriggerOnCooldownShowsALiveLine_nameGoldRestGray() {
        cooldowns.trigger(BEN, NAMED.ability().id(), 300);
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.OnCooldown(300), cooldowns, door);
        assertEquals(1, sent.size(), "sent at once");
        Component line = sent.get(0);
        assertEquals("Arcane Bolt -- ready in 15.0s", plain(line));
        assertEquals(NamedTextColor.GOLD, line.color(), "the name, as the tooltip draws an ability's name");
        assertEquals(NamedTextColor.GRAY, line.children().get(0).color(), "the rest");
        assertEquals(1010L, held().until(), "held 10 (L2)");
        assertEquals("weapon_cooldown", held().reason());
        assertTrue(held().counts(), "a cooldown line");
        assertEquals(List.of(BEN), refreshed, "its live refresh started");
        tick = 1004;
        assertEquals("Arcane Bolt -- ready in 14.8s", plain(((ActionBarHolds.Beat.Held<Component>)
                door.holds().refresh(BEN, tick).orElseThrow()).message()), "296 remaining at 1004: it counts");
        assertFalse(sent.stream().anyMatch(c -> plain(c).contains("On cooldown")), "no chat-style line");
    }

    @Test
    void l3_thereIsNoThreshold_aShortCooldownShowsAsALongOneDoes() {
        for (long remaining : new long[]{79, 80, 2}) {
            tick += 100;   // past the throttle
            cooldowns.trigger(BEN, NAMED.ability().id(), (int) remaining);
            int before = sent.size();
            WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.OnCooldown(remaining), cooldowns, door);
            assertEquals(before + 1, sent.size(), remaining + " remaining is shown");
        }
        assertEquals(3, sent.size());
        assertEquals("Arcane Bolt -- ready in 4.0s", plain(sent.get(1)), "80 remaining");
        assertEquals("Arcane Bolt -- ready in 0.1s", plain(sent.get(2)), "2 remaining");
        assertTrue(plain(sent.get(0)).startsWith("Arcane Bolt -- ready in "), "79 remaining: " + plain(sent.get(0)));
    }

    @Test
    void l4_aNamelessTriggerOnCooldownSendsNothing() {
        cooldowns.trigger(BEN, NAMELESS.ability().id(), 16);
        WeaponCooldownNotice.onCooldown(ben, NAMELESS, new CastResult.OnCooldown(16), cooldowns, door);
        assertEquals(List.of(), sent);
        assertInstanceOf(ActionBarHolds.Beat.Stats.class, door.holds().beat(BEN, tick), "nothing holds the bar");
        assertEquals(List.of(), refreshed);
    }

    @Test
    void l3_onlyACooldownMakesALine_otherRefusalsSendNothingHere() {
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.InsufficientResource("mana", 30, 12), cooldowns, door);
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.Reloading(40), cooldowns, door);
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.Broken(), cooldowns, door);
        assertEquals(List.of(), sent);
    }

    @Test
    void l3_aPressInsideTheThrottleChangesNothing_andTheLineGoesOnCounting() {
        cooldowns.trigger(BEN, NAMED.ability().id(), 300);
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.OnCooldown(300), cooldowns, door);
        tick = 1006;
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.OnCooldown(294), cooldowns, door);
        assertEquals(1, sent.size(), "inside the 10-tick throttle: no second send");
        assertEquals(1010L, held().until(), "the hold is not restarted");
        assertEquals("Arcane Bolt -- ready in 14.7s", plain(held().messageAt(tick)), "and it goes on counting");
        tick = 1010;
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.OnCooldown(290), cooldowns, door);
        assertEquals(2, sent.size(), "past the throttle at 1010");
    }

    // ---- A HELD PRESS (update 3, PR "B", the seat's R1, 2026-12-17; a SEAT PLACEHOLDER, OPEN FOR BEN). Each press is
    // recorded as WeaponFire's input counter records it, by HeldPress.press, and its answer is handed to the notice. ----

    /** One press of the 16-tick staff at the clock's tick: recorded, and refused on cooldown (the fire is staged apart). */
    private void refusedPress() {
        boolean held = io.github.butterflysmp.rpg.core.hud.HeldPress.press(cooldowns, BEN);
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.OnCooldown(cooldowns.ticksRemaining(BEN,
                NAMED.ability().id())), cooldowns, door, held);
    }

    /** The fire: recorded as a press, and its 16-tick cooldown started. */
    private void firedPress() {
        io.github.butterflysmp.rpg.core.hud.HeldPress.press(cooldowns, BEN);
        cooldowns.trigger(BEN, NAMED.ability().id(), 16);
    }

    @Test
    void held_aRefusedPressFourTicksAfterAFiredOne_sendsNothing() {
        firedPress();
        tick = 1004;
        refusedPress();
        assertEquals(List.of(), sent);
        assertInstanceOf(ActionBarHolds.Beat.Stats.class, door.holds().beat(BEN, tick), "nothing holds the bar");
        assertEquals(List.of(), refreshed);
    }

    @Test
    void fresh_aRefusedPressWithNoPressInTheLastSixTicks_showsTheLiveLineAsToday() {
        firedPress();
        tick = 1007;
        refusedPress();
        assertEquals(1, sent.size());
        assertEquals("Arcane Bolt -- ready in 0.5s", plain(sent.get(0)), "9 remaining at 1007");
        assertEquals(1007L + 9, held().until(), "held what remains, 9 (L2)");
        assertEquals(List.of(BEN), refreshed, "its live refresh started");
    }

    @Test
    void held_aStreamOfPressesAcrossAWholeSixteenTickCooldown_showsNoLineAtAll() {
        for (long t = 1000; t <= 1032; t += 4) {
            tick = t;
            if (cooldowns.isReady(BEN, NAMED.ability().id())) firedPress();
            else refusedPress();
        }
        assertEquals(1032L, tick, "CONTROL: three fires (1000, 1016, 1032) and six refused presses ran");
        assertEquals(List.of(), sent, "no line, through two whole cooldowns");
        assertEquals(List.of(), refreshed);
        tick = 1032 + 7;   // he lets go and clicks again: fresh
        refusedPress();
        assertEquals(1, sent.size(), "a fresh click after the stream shows the line");
    }

    @Test
    void held_aLineAlreadyOnTheBarRunsOutItsHold_andAHeldPressDoesNotRestartIt() {
        cooldowns.trigger(BEN, NAMED.ability().id(), 300);
        refusedPress();   // fresh: the line, held to 1010
        assertEquals(1, sent.size());
        tick = 1004;
        refusedPress();   // held
        tick = 1008;
        refusedPress();   // held
        assertEquals(1, sent.size(), "no second send");
        assertEquals(1010L, held().until(), "the hold is the first line's, not restarted");
        assertEquals("Arcane Bolt -- ready in 14.6s", plain(held().messageAt(tick)), "and it goes on counting");
    }

    @Test
    void l5_theResourceRefusalIsTheFixedLine_heldThirty_underAThrottleOfItsOwn() {
        String words = "Not enough mana: 60 needed, 12 available";
        WeaponCooldownNotice.notEnough(ben, words, cooldowns, door);
        assertEquals(1, sent.size());
        assertEquals(Component.text(words, NamedTextColor.GRAY), sent.get(0), "the same words and colour as the chat line");
        assertEquals(1000L + NoticeHolds.HOLD_TICKS, held().until(), "held 30");
        assertEquals("weapon_not_enough", held().reason());
        assertFalse(held().counts(), "NOT a cooldown line: fixed text");
        assertTrue(door.holds().refresh(BEN, 1002).isEmpty(), "never refreshed: the 10-tick beat owns it");
        assertEquals(List.of(), refreshed, "no live refresh is started");
        tick = 1009;
        WeaponCooldownNotice.notEnough(ben, words, cooldowns, door);
        assertEquals(1, sent.size(), "throttled 10 ticks");
        // Its key is its own: the cooldown line is not throttled by it.
        cooldowns.trigger(BEN, NAMED.ability().id(), 300);
        WeaponCooldownNotice.onCooldown(ben, NAMED, new CastResult.OnCooldown(291), cooldowns, door);
        assertEquals(2, sent.size(), "the cooldown line has a key of its own");
        assertFalse(WeaponCooldownNotice.RESOURCE_KEY.equals(WeaponCooldownNotice.COOLDOWN_KEY));
        tick = 1010;
        WeaponCooldownNotice.notEnough(ben, words, cooldowns, door);
        assertEquals(3, sent.size(), "past its throttle at 1010");
    }
}
