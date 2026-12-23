package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UPDATE 7's wiring (2026-12-21): the breath touches players only, and a homing shot passes over a body the fight's gate
 * refuses. The decisions are core's ({@code BreathTargetsTest}, {@code GateAskedWithoutAHitTest},
 * {@code HomingSkipsRefusedBodyTest}); the wiring sits behind a real cloud and a real gate, so it is pinned from the
 * source, comments stripped, as {@code FightRulesSourceTest} does.
 */
class FightImmuneSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int to = code.length();
        for (String next : new String[] {"@Override", "@EventHandler", "\n    public ", "\n    private ", "\n    void ",
                "\n    static ", "\n    String ", "\n    UUID "}) {
            int i = code.indexOf(next, from + signature.length());
            if (i >= 0 && i < to) to = i;
        }
        return code.substring(from, to);
    }

    /** The fight's own dragon's cloud only, and the non-players are taken out of the live list before anything else. */
    @Test
    void theBreathCloudLosesEveryNonPlayerAfterTheDragonCheck() throws IOException {
        String b = body(code("fight/FightInstance.java"), "public void onCloudApply(");
        int check = b.indexOf("!d.getUniqueId().equals(dragon.getUniqueId())");
        int decide = b.indexOf("io.github.butterflysmp.rpg.core.fight.BreathTargets.dropped(affected,\n"
                + "                e -> e instanceof Player);");
        int remove = b.indexOf("affected.removeAll(dropped);");
        int log = b.indexOf("\"DRAGONBREATH apply t=%d");
        assertTrue(check > 0 && decide > check && remove > decide && log > remove, b);
        assertTrue(b.contains(" affected=%s removed=%s players=[%s]"), "the line keeps its fields and gains removed=");
    }

    /** The listener may change the event: not MONITOR. It still hands the event's own list to the fights. */
    @Test
    void theApplyListenerRunsBeforeMonitorAndPassesTheLiveList() throws IOException {
        String l = code("listener/RpgListeners.java");
        String sig = "public void onFightBreathApply(";
        int at = l.indexOf(sig);
        assertTrue(at > 0, "found");
        String head = l.substring(l.lastIndexOf("@EventHandler", at), at);
        assertTrue(head.contains("priority = EventPriority.HIGH"), head);
        assertTrue(body(l, sig).contains("fights.onCloudApply(event.getEntity(), event.getAffectedEntities());"));
    }

    /** The homing pick's port asks the server's one gate, the very object BukkitCombatant's choke point asks. */
    @Test
    void theHomingPortAsksTheOneGate() throws IOException {
        String w = body(code("adapter/PaperCombatWorld.java"), "public boolean hitRefusedNow(");
        assertTrue(w.contains("return ctx.gate().refusesNow(combatantId);"), w);
        assertTrue(code("adapter/BukkitCombatant.java").contains("ctx.gate().refuses(entity.getUniqueId(), amount,"));
    }
}
