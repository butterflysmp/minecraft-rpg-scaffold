package io.github.butterflysmp.rpg.paper.rapidfire;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WHERE GUNSLINGER IS ASKED (update 8 piece l, C4 and C5, 2026-12-24), A SOURCE SCAN: no unit test here has a live player drawing
 * a bow. It sees that each site asks, and with which words; it CANNOT see that the server calls the site, nor that the client
 * shows it. The arithmetic behind each site is executed in core's {@code RapidFireTest} and {@code AbilityServiceRapidFireTest}.
 */
class GunslingerWiringTest {

    private static final Path MAIN = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        return Files.readString(MAIN.resolve(file), StandardCharsets.UTF_8).replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("//[^\n]*", "").replaceAll("\\s+", " ");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }

    @Test
    void everyDrawSiteCountsAtHisRate() throws IOException {
        String bow = code("weapon/PlumeDraw.java");
        assertEquals(1, count(bow, "double rate = adapters.rapidFires().rate(id);"), "the charge steps, each tick");
        assertEquals(1, count(bow, "DrawCharge.stepsFor(RapidFire.counted(player.getActiveItemUsedTime(), rate), weapon.get().drawTicks())"));
        assertEquals(1, count(bow, "double rate = adapters.rapidFires().rate(player.getUniqueId()); DrawRelease decided ="
                + " DrawRelease.decide(RapidFire.counted(ticksHeldFor, rate), weapon.get().drawTicks(),"), "read AT the release");
        assertEquals(1, count(bow, "DrawCharge.disagreement(tracker.step(), ticksHeldFor, tracker.rate())"));
        String sling = code("weapon/SlingshotDraw.java");
        assertEquals(1, count(sling, "double rate = adapters.rapidFires().rate(player.getUniqueId()); SlingshotRelease decided ="
                + " SlingshotRelease.decide(RapidFire.counted(ticksHeldFor, rate), weapon.get().windTicks(), picked);"));
    }

    /** The one store, on the server's tick, and production makes no other (A1.3): {@code RapidFireServiceTest} RUNS both constructions. */
    @Test
    void productionBuildsOneStoreOnTheServersTick() throws IOException {
        assertEquals(1, count(code("adapter/AdapterContext.java"),
                "new io.github.butterflysmp.rpg.core.ability.RapidFires(() -> org.bukkit.Bukkit.getCurrentTick()));"));
        assertEquals(1, count(code("rapidfire/RapidFireService.java"), "line -> adapters.log().info(line), Bukkit::getCurrentTick);"));
        int made = 0;
        try (var files = Files.walk(MAIN)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String src = code(MAIN.relativize(p).toString());
                made += count(src, "new io.github.butterflysmp.rpg.core.ability.RapidFires(") + count(src, "new RapidFires(");
            }
        }
        assertEquals(1, made);
    }

    /** A draw site added later must ask too: these are ALL of them, over every file of the module. */
    @Test
    void thereIsNoOtherDrawSite() throws IOException {
        List<String> found = new ArrayList<>();
        int read = 0;
        try (var files = Files.walk(MAIN)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                read++;
                String src = code(MAIN.relativize(p).toString());
                for (String call : List.of("DrawRelease.decide(", "SlingshotRelease.decide(", "DrawCharge.stepsFor(",
                        "DrawCharge.disagreement(", "BowForce.force(")) {
                    for (int i = 0; i < count(src, call); i++) found.add(p.getFileName() + " " + call);
                }
            }
        }
        assertTrue(read > 100, "CONTROL: the module was walked, " + read);
        assertEquals(List.of("PlumeDraw.java DrawRelease.decide(", "PlumeDraw.java DrawCharge.stepsFor(",
                "PlumeDraw.java DrawCharge.disagreement(", "PlumeDraw.java BowForce.force(",
                "SlingshotDraw.java SlingshotRelease.decide("), found);
        assertTrue(code("weapon/PlumeDraw.java").contains("BowForce.force(RapidFire.counted(ticks, rate), drawTicks)"));
    }

    @Test
    void theOneOrdinaryShotIsStampedAtHisRate_andNoOtherChargeIs() throws IOException {
        String fire = code("weapon/WeaponFire.java");
        assertEquals(1, count(fire, "double shotRate = adapters.rapidFires().shotRate(player.getUniqueId(), weapon, input);"));
        assertEquals(1, count(fire, "weaponService.fire(caster, binding.get(), aim, pressBehaviours, shotRate)"));
        assertEquals(2, count(fire, "weaponService.fire(caster, binding.get(), aim, pressBehaviours))"),
                "the two summon charges, which are no shot");
        List<String> askers = new ArrayList<>();
        try (var files = Files.walk(MAIN)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                if (code(MAIN.relativize(p).toString()).contains("rapidFires()")) askers.add(p.getFileName().toString());
            }
        }
        assertEquals(List.of("RapidFireService.java", "PlumeDraw.java", "SlingshotDraw.java", "WeaponFire.java"), askers);
    }

    @Test
    void theStoneStartsIt_andHisDeathHisQuitAndTheStopEndIt() throws IOException {
        String stone = code("build/StoneCaster.java");
        assertEquals(1, count(stone, "} else if (success.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.RapidFire faster) {"
                + " rapidFire.start(player, faster); } else { run(player, eye, success); }"));
        assertEquals(1, count(stone, "rapidFire.onQuit(playerId);"));
        assertEquals(1, count(stone, "rapidFire.onDeath(playerId);"));
        assertTrue(stone.indexOf("public void forget(UUID playerId) {") < stone.indexOf("rapidFire.onQuit(playerId);"));
        assertTrue(stone.indexOf("public void onDeath(UUID playerId) {") < stone.indexOf("rapidFire.onDeath(playerId);"));
        String listeners = code("listener/RpgListeners.java");
        assertTrue(listeners.contains("stoneCaster.forget(playerId);"), "his quit");
        assertEquals(2, count(listeners, "stoneCaster.onDeath("), "his death, and a fight's DOWN");
        String plugin = code("RpgPlugin.java");
        assertTrue(plugin.contains("this.rapidFire = new io.github.butterflysmp.rpg.paper.rapidfire.RapidFireService(adapters);"));
        assertTrue(plugin.contains("if (rapidFire != null) rapidFire.onDisable();"));
    }
}
