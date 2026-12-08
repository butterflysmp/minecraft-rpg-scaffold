package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D1 and D2 (the seat's brief "THE RIDEABLE BONE WHISTLE WOLF", PR 5, 2026-12-08): the four ride drivers, as the existing
 * drivers are held. Their lines pinned whole, their grammar refused at load by its words, their wiring read off the source
 * (each anchored statement found exactly once), and what the lint knows of them.
 */
class SelfTestRideDriversTest {

    private static final UUID HIM = new UUID(1, 1), BODY = new UUID(1, 2);

    @Test
    void theLines() {
        assertEquals("DRIVE mount weapon=bone_whistle body=00000000-0000-0001-0000-000000000002 cancelled=true"
                + " vehicle=00000000-0000-0001-0000-000000000002 tick=900", SelfTestRide.mountLine("bone_whistle", BODY, true, BODY, 900));
        assertEquals("DRIVE mount weapon=bone_whistle body=00000000-0000-0001-0000-000000000002 cancelled=true vehicle=none tick=901",
                SelfTestRide.mountLine("bone_whistle", BODY, true, null, 901));
        assertEquals("DRIVE mount weapon=bone_whistle none: no summon of his for it", SelfTestRide.mountNoneLine("bone_whistle"));
        assertEquals("DRIVE ride_input forward=true backward=false left=false right=true jump=false tick=902",
                SelfTestRide.inputLine(new SelfTestRide.Keys(true, false, false, true, false), 902));
        assertEquals("DRIVE sneak on=true read=true tick=903", SelfTestRide.sneakLine(true, true, 903));
        assertEquals("RIDEPROBE weapon=bone_whistle body=00000000-0000-0001-0000-000000000002"
                        + " vehicle=00000000-0000-0001-0000-000000000002 passengers=[00000000-0000-0001-0000-000000000001]"
                        + " him=10.500 66.360 4.500 body_at=10.500 64.000 4.500 body_yaw=-90.00 step=1.000 on_ground=true tick=904",
                SelfTestRide.probeLine("bone_whistle", BODY, BODY, List.of(HIM), 10.5, 66.36, 4.5, 10.5, 64, 4.5, -90, 1.0, true, 904));
        assertEquals("RIDEPROBE weapon=bone_whistle body=00000000-0000-0001-0000-000000000002 vehicle=none passengers=[]"
                        + " him=0.000 0.000 0.000 body_at=0.000 0.000 0.000 body_yaw=0.00 step=none on_ground=false tick=905",
                SelfTestRide.probeLine("bone_whistle", BODY, null, List.of(), 0, 0, 0, 0, 0, 0, 0, Double.NaN, false, 905));
        assertEquals("RIDEPROBE none weapon=bone_whistle vehicle=none", SelfTestRide.probeNoneLine("bone_whistle", null));
    }

    @Test
    void theVerbsParseFromTheirYamlNames() {
        for (String v : List.of("mount", "ride_input", "sneak", "probe_ride")) {
            assertEquals(v, Scenario.Verb.valueOf(v.toUpperCase(Locale.ROOT)).name().toLowerCase(Locale.ROOT));
        }
    }

    @Test
    void eachGrammarIsRefusedAtLoadByItsWords() {
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.MOUNT, "bone_whistle"));
        assertEquals(Optional.of("mount takes a weapon id, got 'Bone Whistle'"),
                SelfTestStaging.refusal(Scenario.Verb.MOUNT, "Bone Whistle"));
        assertEquals(Optional.of("probe_ride takes a weapon id, got ''"), SelfTestStaging.refusal(Scenario.Verb.PROBE_RIDE, ""));
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.RIDE_INPUT, "1 0 0 0 0"));
        assertEquals(Optional.of("ride_input takes '<forward> <backward> <left> <right> <jump>', each 0 or 1, got '1 0 0 0'"),
                SelfTestStaging.refusal(Scenario.Verb.RIDE_INPUT, "1 0 0 0"));
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.RIDE_INPUT, "1 0 0 0 2").isPresent(), "only 0 and 1");
        assertTrue(SelfTestStaging.refusal(Scenario.Verb.RIDE_INPUT, "true 0 0 0 0").isPresent(), "only 0 and 1");
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.SNEAK, "off"));
        assertEquals(Optional.of("sneak takes on or off, got 'yes'"), SelfTestStaging.refusal(Scenario.Verb.SNEAK, "yes"));
        // Each key alone, so a swap of ANY two positions reads (a fixture with two equal keys hid one: lie #5, 2026-12-08).
        assertEquals(new SelfTestRide.Keys(true, false, false, false, false), SelfTestRide.parseKeys("1 0 0 0 0").orElseThrow());
        assertEquals(new SelfTestRide.Keys(false, true, false, false, false), SelfTestRide.parseKeys(" 0 1 0 0 0 ").orElseThrow());
        assertEquals(new SelfTestRide.Keys(false, false, true, false, false), SelfTestRide.parseKeys("0 0 1 0 0").orElseThrow());
        assertEquals(new SelfTestRide.Keys(false, false, false, true, false), SelfTestRide.parseKeys("0 0 0 1 0").orElseThrow());
        assertEquals(new SelfTestRide.Keys(false, false, false, false, true), SelfTestRide.parseKeys("0 0 0 0 1").orElseThrow(),
                "the five in their order");
    }

    @Test
    void theSyntheticInputHoldsNoSneakOrSprint() {
        SelfTestRide.Input in = SelfTestRide.Input.of(new SelfTestRide.Keys(true, true, true, true, true));
        assertTrue(in.isForward() && in.isBackward() && in.isLeft() && in.isRight() && in.isJump());
        assertFalse(in.isSneak() || in.isSprint(), "a ride_input never dismounts him or sprints");
    }

    @Test
    void theWiring() throws IOException {
        List<String> d = Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "selftest", "SelfTestDrivers.java"), StandardCharsets.UTF_8).stream().map(String::trim).toList();
        at(d, "case MOUNT -> mount(p, a);   // the rideable wolf, PR 5 (D1)");
        at(d, "case RIDE_INPUT -> rideInput(p, a);");
        at(d, "case SNEAK -> sneak(p, a);");
        at(d, "case PROBE_RIDE -> probeRide(p, a);");
        int event = at(d, "var event = new org.bukkit.event.player.PlayerInteractEntityEvent(p, body, org.bukkit.inventory.EquipmentSlot.HAND);");
        assertEquals("Bukkit.getPluginManager().callEvent(event);", d.get(event + 1), "the click, into every listener");
        at(d, "Bukkit.getPluginManager().callEvent(new org.bukkit.event.player.PlayerInputEvent(p, SelfTestRide.Input.of(k)));");
        int sneak = at(d, "p.setSneaking(on);");
        assertEquals("run.log(SelfTestRide.sneakLine(on, p.isSneaking(), Bukkit.getCurrentTick()));", d.get(sneak + 1),
                "read back after the act");
        at(d, "? l.getAttribute(org.bukkit.attribute.Attribute.STEP_HEIGHT) : null;");
    }

    private static int at(List<String> l, String exact) {
        int found = -1;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).equals(exact)) {
                assertEquals(-1, found, "once: " + exact);
                found = i;
            }
        }
        assertTrue(found >= 0, "present: " + exact);
        return found;
    }

    @Test
    void theLintKnowsThem_aMountOrARideProbeReadsHisSummon_andAKeyChangeReadsHisLook() {
        assertTrue(ScenarioLint.usesSummon(Scenario.Verb.MOUNT, "bone_whistle"));
        assertTrue(ScenarioLint.usesSummon(Scenario.Verb.PROBE_RIDE, "bone_whistle"));
        assertFalse(ScenarioLint.usesSummon(Scenario.Verb.SNEAK, "on"), "control");
        assertTrue(ScenarioLint.readsLook(new Scenario.Step(Scenario.Verb.RIDE_INPUT, "1 0 0 0 0")));
        assertFalse(ScenarioLint.readsLook(new Scenario.Step(Scenario.Verb.SNEAK, "on")), "control");

        // SUMMON_UNSTAGED, CAUSED: a row that mounts with no cast of its own is a finding; with clear_state then use, none.
        Scenario bare = new Scenario("rideable-wolf", "RWX", List.of(new Scenario.Step(Scenario.Verb.MOUNT, "bone_whistle")));
        assertTrue(ScenarioLint.lint("rideable-wolf", List.of(bare)).stream()
                .anyMatch(f -> f.rule() == ScenarioLint.Rule.SUMMON_UNSTAGED), "mount with no cast");
        Scenario staged = new Scenario("rideable-wolf", "RWY", List.of(new Scenario.Step(Scenario.Verb.CLEAR_STATE, ""),
                new Scenario.Step(Scenario.Verb.USE, "right_click"), new Scenario.Step(Scenario.Verb.MOUNT, "bone_whistle")));
        assertTrue(ScenarioLint.lint("rideable-wolf", List.of(staged)).stream()
                .noneMatch(f -> f.rule() == ScenarioLint.Rule.SUMMON_UNSTAGED), "control: its own cast first");
    }

    /**
     * A {@code rotate @s <yaw> <pitch>} sets his view for VIEW_UNSET (the turn that keeps him in a saddle; READ, ScenarioLint's
     * ROTATE_TURN), and only that exact form: CAUSED both ways, a key change with no turn before it is the control.
     */
    @Test
    void aRotateSetsHisView_soAKeyChangeInTheSaddleNeedsNoTeleport() {
        assertTrue(ScenarioLint.turns(new Scenario.Step(Scenario.Verb.CMD, "rotate @s -90 0")));
        assertFalse(ScenarioLint.turns(new Scenario.Step(Scenario.Verb.CMD, "rotate @e[type=minecraft:wolf] -90 0")),
                "his own rotation only");
        assertFalse(ScenarioLint.turns(new Scenario.Step(Scenario.Verb.CMD, "rotate @s -90")), "both angles");
        Scenario turned = new Scenario("rideable-wolf", "RWZ", List.of(new Scenario.Step(Scenario.Verb.CMD, "rotate @s -90 0"),
                new Scenario.Step(Scenario.Verb.WAIT, "1"), new Scenario.Step(Scenario.Verb.RIDE_INPUT, "1 0 0 0 0")));
        assertTrue(ScenarioLint.lint("rideable-wolf", List.of(turned)).stream()
                .noneMatch(f -> f.rule() == ScenarioLint.Rule.VIEW_UNSET), "rotated a tick before");
        Scenario unturned = new Scenario("rideable-wolf", "RWZ", List.of(new Scenario.Step(Scenario.Verb.CMD, "say hi"),
                new Scenario.Step(Scenario.Verb.WAIT, "1"), new Scenario.Step(Scenario.Verb.RIDE_INPUT, "1 0 0 0 0")));
        assertTrue(ScenarioLint.lint("rideable-wolf", List.of(unturned)).stream()
                .anyMatch(f -> f.rule() == ScenarioLint.Rule.VIEW_UNSET), "control: no turn before it");
    }
}
