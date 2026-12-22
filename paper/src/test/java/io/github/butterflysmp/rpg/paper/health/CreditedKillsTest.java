package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * THE CREDITED-KILL HOOKS IN A FIXED ORDER (the seat's brief of 2026-12-22, M4): each hook called once a kill, in order,
 * with the same killer and victim; one's exception does not starve the next, and is logged at WARNING once per hook.
 * The killer and victim are passed through untouched, so nulls stand for them here (no server).
 */
class CreditedKillsTest {

    private static Logger collecting(List<LogRecord> into) {
        Logger log = Logger.getLogger("CreditedKillsTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    @Test
    void theHooksRunInTheOrderGiven_eachOnce() {
        List<String> calls = new ArrayList<>();
        CreditedKills both = CreditedKills.inOrder(collecting(new ArrayList<>()),
                (k, v) -> calls.add("souls"), (k, v) -> calls.add("mana"));
        both.onCreditedKill(null, null);
        assertEquals(List.of("souls", "mana"), calls);
        assertEquals(2, both.size());
    }

    @Test
    void oneHooksExceptionDoesNotStarveTheNext_andIsWarnedOnce() {
        List<String> calls = new ArrayList<>();
        List<LogRecord> logged = new ArrayList<>();
        RuntimeException boom = new IllegalStateException("boom");
        CreditedKills both = CreditedKills.inOrder(collecting(logged),
                (k, v) -> { calls.add("souls"); throw boom; }, (k, v) -> calls.add("mana"));
        both.onCreditedKill(null, null);
        both.onCreditedKill(null, null);
        assertEquals(List.of("souls", "mana", "souls", "mana"), calls, "the second hook ran both times");
        assertEquals(1, logged.size(), "WARNING once for the hook, not once a kill");
        assertEquals(Level.WARNING, logged.getFirst().getLevel());
        assertSame(boom, logged.getFirst().getThrown());

        // The other way round: the LAST hook throwing leaves the first's call made.
        List<String> calls2 = new ArrayList<>();
        CreditedKills.inOrder(collecting(new ArrayList<>()), (k, v) -> calls2.add("souls"),
                (k, v) -> { throw boom; }).onCreditedKill(null, null);
        assertEquals(List.of("souls"), calls2);
    }
}
