package io.github.butterflysmp.rpg.paper.hud;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.hud.ActionBarHolds;
import io.github.butterflysmp.rpg.core.hud.NoticeHolds;
import io.github.butterflysmp.rpg.paper.build.StoneNotice;
import io.github.butterflysmp.rpg.paper.weapon.PlumeNotice;
import io.github.butterflysmp.rpg.paper.weapon.QuiverNotice;
import io.github.butterflysmp.rpg.paper.weapon.SlingshotNotice;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The one door to the action bar, EXECUTED (the notice-holds brief, the seat, 2026-12-12; Ben: "the action bar stats (hp
 * defense etc) all override the cooldowns almost instantly and they become unreadable").
 *
 * <p>Every notice is driven through its real method with a fake player (a {@link Proxy} that records what it is sent)
 * and the real {@link CooldownTracker} throttle; the hold is then read from the door's one {@link ActionBarHolds} by the
 * same {@code beat} the stats bar calls. Staging: the clock stands at 1000, so a hold's start (1000) and its end (1030,
 * 1008, 1001) never coincide with a remainder or with 30.
 */
class ActionBarNoticesTest {

    private static final UUID BEN = new UUID(7, 7);

    private long tick = 1000;
    private final List<Component> sent = new ArrayList<>();
    private final ActionBarNotices door = new ActionBarNotices(new ActionBarHolds<>(), () -> tick, () -> true);
    private final CooldownTracker cooldowns = new CooldownTracker(() -> tick);
    private final Player ben = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (p, m, a) -> switch (m.getName()) {
                case "getUniqueId" -> BEN;
                case "getName" -> "Ben";
                case "sendActionBar" -> { sent.add((Component) a[0]); yield null; }
                default -> null;
            });

    private ActionBarHolds.Hold<Component> held() {
        return assertInstanceOf(ActionBarHolds.Beat.Held.class, door.holds().beat(BEN, tick)).hold();
    }

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    // ------------------------------------------------------------------------------------------------ H1: the door

    @Test
    void h1_theDoorHoldsTheMessageAndSendsItAtOnce() {
        Component line = Component.text("hello", NamedTextColor.GRAY);
        ActionBarHolds.Hold<Component> hold = door.send(ben, line, "test", 1000, 17, true);
        assertEquals(List.of(line), sent, "sent once, at once");
        assertEquals(1017L, hold.until());
        assertEquals(line, held().message(), "and the stats beat now re-sends it rather than the stats line");
        assertEquals("test", held().reason());
        assertTrue(held().traced());
    }

    // ------------------------------------------------------------------------------------------------ H2, H3

    @Test
    void h2_aNoticeThatDidNotHoldBeforeHoldsThirtyTicks() {
        SlingshotNotice.noAmmo(ben, cooldowns, door);
        assertEquals(1000L + NoticeHolds.HOLD_TICKS, held().until());
        assertEquals(1030L, held().until(), "30, SEAT PLACEHOLDER 2026-12-12");
        tick = 1029;
        assertInstanceOf(ActionBarHolds.Beat.Held.class, door.holds().beat(BEN, tick), "held through 1029");
        tick = 1030;
        assertInstanceOf(ActionBarHolds.Beat.Released.class, door.holds().beat(BEN, tick), "the stats line at 1030");
    }

    /** The Stone's cooldown key in these rows: StoneNotice reads what remains from the tracker under it, live. */
    private static final String FIREBALL = "fireball";

    /**
     * RESTATED 2026-12-12 (the cooldown-lines brief, L2; BEN: "only show for 0.5s and the timer should update while it
     * occupies the action bar"). Was h3_theCooldownLineHoldsTheSmallerOfThirtyAndItsRemainder_andAtLeastOne: 100 remaining
     * held 30 (to 1030), 8 held 8 with its text FIXED ("0.4s" still at 2007), 0 held 1. Now: 100 holds 10 (to 1010) and
     * COUNTS DOWN, 6 holds 6, 0 holds 1; and the door hands the player to the live refresh.
     */
    @Test
    void l2_theStoneLineHoldsTenOrWhatRemains_countsDown_andStartsTheLiveRefresh() {
        List<UUID> refreshed = new ArrayList<>();
        door.bindLive(p -> refreshed.add(p.getUniqueId()));
        cooldowns.trigger(BEN, FIREBALL, 100);
        StoneNotice.onCooldown(ben, cooldowns, door, "<red>Fireball", FIREBALL);
        assertEquals(1010L, held().until(), "remaining 100 holds 10");
        assertEquals("stone_cooldown", held().reason());
        assertEquals("Fireball -- ready in 5.0s", plain(sent.get(0)), "the words, unchanged, sent at once");
        assertEquals(List.of(BEN), refreshed, "the live refresh is started");
        tick = 1002;
        assertEquals("Fireball -- ready in 4.9s",
                plain(door.holds().refresh(BEN, tick).map(b -> ((ActionBarHolds.Beat.Held<Component>) b).message()).orElseThrow()),
                "it counts down: 98 remaining at 1002");
        tick = 1010;
        assertInstanceOf(ActionBarHolds.Beat.Released.class, door.holds().refresh(BEN, tick).orElseThrow(),
                "released by the refresh at 1010");

        tick = 2000;   // past the 10-tick throttle
        cooldowns.trigger(BEN, FIREBALL, 6);
        StoneNotice.onCooldown(ben, cooldowns, door, "<red>Fireball", FIREBALL);
        assertEquals(2006L, held().until(), "remaining 6 holds 6");
        // A remainder of 0 holds 1: core's CooldownLineTest row. No press reaches it, the cast refuses only while not ready.
    }

    // ------------------------------------------------------------------------------------------------ H4

    /**
     * RESTATED 2026-12-12 (the cooldown-lines brief, L1: "Reloading -- Ns" is a cooldown line). Was: reloading(60) held 30
     * (to 1030) with fixed text, the throttled press at 1020 saw "3.0s" held, the resend at 1040 held to 1070. Now 60 holds
     * 10 (to 1010) and counts; the throttle (40, shared with "Reloading...") is unchanged.
     */
    @Test
    void h4_aResendAfterItsThrottleRestartsTheHold_andInsideItNothingChanges() {
        QuiverNotice.reloading(ben, cooldowns, door, 60);
        assertEquals(1010L, held().until(), "60 remaining holds 10");
        tick = 1006;   // inside the 40-tick throttle: refused, the hold untouched, the line still counting
        QuiverNotice.reloading(ben, cooldowns, door, 54);
        assertEquals(1, sent.size(), "the throttle is unchanged: no second send inside 40 ticks");
        assertEquals("Reloading -- 2.7s", plain(held().messageAt(tick)), "54 remaining at 1006");
        assertEquals(1010L, held().until(), "not restarted");
        tick = 1040;   // past it: the new text, and the time starts again
        QuiverNotice.reloading(ben, cooldowns, door, 20);
        assertEquals(2, sent.size());
        assertEquals("Reloading -- 1.0s", plain(sent.get(1)));
        assertEquals(1050L, held().until(), "restarted from 1040, 10 ticks");
    }

    @Test
    void h4_aDifferentNoticeReplacesAnOlderHoldAtOnce() {
        QuiverNotice.empty(ben, cooldowns, door, "Magazine");
        tick = 1005;
        StoneNotice.emptySlot(ben, cooldowns, door);
        assertEquals("stone_empty_slot", held().reason());
        assertEquals(1035L, held().until(), "the newer hold, from 1005");
    }

    // ------------------------------------------------------------------------------------------------ H6, H7

    /** Every notice moved to the door, its reason, its words and its colour (H7: none changed). */
    @Test
    void h6_eachNoticePassesAReasonOfItsOwn_andItsWordsAndColourAreUnchanged() {
        Map<String, Runnable> notices = new LinkedHashMap<>();
        // RESTATED 2026-12-12: the Stone's line reads what remains from the tracker under the ability's key (L2), not an argument.
        notices.put("stone_cooldown", () -> {
            cooldowns.trigger(BEN, FIREBALL, 100);
            StoneNotice.onCooldown(ben, cooldowns, door, "Fireball", FIREBALL);
        });
        notices.put("stone_not_enough", () -> StoneNotice.notEnoughMana(ben, cooldowns, door, "Fireball", "mana", 30, 12));
        notices.put("stone_no_loadout", () -> StoneNotice.noLoadout(ben, cooldowns, door));
        notices.put("stone_empty_slot", () -> StoneNotice.emptySlot(ben, cooldowns, door));
        notices.put("quiver_empty", () -> QuiverNotice.empty(ben, cooldowns, door, "Magazine"));
        notices.put("quiver_no_ammo", () -> QuiverNotice.noAmmo(ben, cooldowns, door, "arrow", "Quiver"));
        notices.put("quiver_reload_started", () -> QuiverNotice.reloadStarted(ben, cooldowns, door));
        notices.put("quiver_reloading", () -> QuiverNotice.reloading(ben, cooldowns, door, 30));
        notices.put("plume_no_rounds", () -> PlumeNotice.noRounds(ben, cooldowns, door));
        notices.put("plume_no_draw", () -> PlumeNotice.noDraw(ben, cooldowns, door));
        notices.put("slingshot_no_ammo", () -> SlingshotNotice.noAmmo(ben, cooldowns, door));

        Map<String, String> words = new LinkedHashMap<>();
        Map<String, Object> colours = new LinkedHashMap<>();
        for (Map.Entry<String, Runnable> n : notices.entrySet()) {
            tick += 100;   // past every throttle
            int before = sent.size();
            n.getValue().run();
            assertEquals(before + 1, sent.size(), n.getKey() + " sent once");
            ActionBarHolds.Hold<Component> h = held();
            assertEquals(n.getKey(), h.reason(), "its own reason");
            assertEquals(sent.get(sent.size() - 1), h.message(), "the held message is the one sent");
            words.put(n.getKey(), plain(h.message()));
            colours.put(n.getKey(), h.message().children().isEmpty() ? h.message().color()
                    : h.message().children().get(h.message().children().size() - 1).color());
        }
        assertEquals(11, words.size());
        assertEquals(Map.ofEntries(
                Map.entry("stone_cooldown", "Fireball -- ready in 5.0s"),
                Map.entry("stone_not_enough", "Fireball -- needs 30 mana, you have 12"),
                Map.entry("stone_no_loadout", "Choose a class and an element first: open the Nexus, then Build."),
                Map.entry("stone_empty_slot", "Nothing is equipped in that slot."),
                Map.entry("quiver_empty", "Your magazine is empty -- left-click to reload."),
                Map.entry("quiver_no_ammo", "You have no arrows -- plain Arrows load a quiver."),
                Map.entry("quiver_reload_started", "Reloading..."),
                Map.entry("quiver_reloading", "Reloading -- 1.5s"),
                // RESTATED 2026-12-23 (u8/e-bow-refill, B7a; Ben: "Bows no longer reload." "Bows do not need arrows in the
                // inventory."): they told him to left-click, and to put a plain Arrow in his off-hand (plume_no_arrow).
                Map.entry("plume_no_rounds", "Your quiver is empty."),
                Map.entry("plume_no_draw", "Your quiver is empty."),
                Map.entry("slingshot_no_ammo", SlingshotNotice.NO_AMMO_TEXT)), words);
        assertEquals(NamedTextColor.YELLOW, colours.get("stone_no_loadout"));
        colours.forEach((k, c) -> {
            if (!k.equals("stone_no_loadout")) assertEquals(NamedTextColor.GRAY, c, k);
        });
        assertEquals(11, colours.size());
    }

    @Test
    void h6_aTracedHoldsEndLineNamesItsNotice() {
        PlumeNotice.noDraw(ben, cooldowns, door);
        ActionBarHolds.Hold<Component> h = held();
        tick = 1030;
        ActionBarHolds.Beat<Component> end = door.holds().beat(BEN, tick);
        assertEquals(h, assertInstanceOf(ActionBarHolds.Beat.Released.class, end).hold());
        assertEquals("HUD hold-end player=Ben reason=plume_no_draw start=1000 until=1030 tick=1030",
                ActionBarHolds.endLine("Ben", h, tick));
    }

    // ------------------------------------------------------------------------------------------------ H2: the four own times

    /**
     * THE FOUR NOTICES THAT HELD THE BAR BEFORE KEEP THEIR OWN AUTHORED TIMES. Read from source, because two of the four
     * are 30 like H2, so no executed value could tell their own constant from {@code NoticeHolds.HOLD_TICKS}.
     */
    @Test
    void h2_theFourNoticesThatHeldBeforeKeepTheirOwnTimes() throws IOException {
        Map<String, String> own = Map.of(
                "mining/MiningService.java", "MiningNotices.DENIED_HOLD_TICKS, tracing.contains(player.getUniqueId()));",
                "summon/SummonRides.java", "ctx.notices().send(him, text, HOLD_REASON, now, ride.noticeTicks(), ctx.mobTrace().getAsBoolean());",
                "waypoint/WaypointService.java", "ctx.notices().send(p, line, \"waypoint\", Bukkit.getCurrentTick(), BAR_HOLD_TICKS, false);",
                "fight/FightFixtures.java", "adapters.notices().send(who, line, \"revive\", Bukkit.getCurrentTick(), REVIVE_BAR_HOLD_TICKS, false);");
        for (Map.Entry<String, String> e : own.entrySet()) {
            String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper", e.getKey()),
                    StandardCharsets.UTF_8);
            assertTrue(src.contains(e.getValue()), e.getKey() + " sends with its own time: " + e.getValue());
            assertFalse(src.contains("NoticeHolds"), e.getKey() + " does not take H2's time");
            assertFalse(src.contains(".notices().notice(") || src.contains("notices.notice("), e.getKey());
        }
    }
}
