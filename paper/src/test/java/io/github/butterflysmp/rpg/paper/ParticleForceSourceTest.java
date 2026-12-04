package io.github.butterflysmp.rpg.paper;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EVERY {@code World.spawnParticle} CALL OF OURS PASSES {@code force} ITSELF (the seat's P1, 2026-12-04).
 *
 * <p>WHY: the 26.3 API changed the silent default. Every {@code World.spawnParticle} overload WITHOUT a {@code force}
 * argument forwarded {@code true} on 26.1.2 ({@code iconst_1}) and forwards {@code false} on 26.3 ({@code World.java}
 * 4205; {@code iconst_0}), so a call that omitted it was sent 512 blocks on 26.1.2 and is sent 32 on 26.3
 * ({@code ServerLevel.sendParticles}, the same 512 / 32 on both). The update must not change what Ben sees, so every
 * call passes it explicitly, and this scan fails if one ever omits it again.
 *
 * <p>THE SCAN: every {@code .spawnParticle(} in {@code paper/src/main}, comments removed, its argument list read with
 * balanced brackets. A call on a WORLD (its receiver ends in {@code world} or {@code getWorld()}) must end with a
 * {@code force} argument: {@code true}, {@code false}, or a named force ({@code longDistance()}, {@code force}). Any
 * other receiver must be one of {@link #PLAYER_RECEIVERS}, {@code Player.spawnParticle}, which sends to that one player
 * and has no range; a NEW receiver fails until it is classified here.
 */
class ParticleForceSourceTest {

    private static final Path MAIN = Path.of("src/main/java");

    /** The two receivers that are a Player, read at their sites (BukkitFightPort, MiningService). */
    private static final Set<String> PLAYER_RECEIVERS = Set.of("p", "player");

    /** A force argument as our code writes one. */
    private static final Pattern FORCE = Pattern.compile("true|false|.*\\.longDistance\\(\\)|force");

    private static final Pattern CALL = Pattern.compile("([\\w.()]*?)\\.spawnParticle\\(");

    record Call(String file, String receiver, List<String> args) {}

    @Test
    void everyWorldCallPassesForce() throws IOException {
        List<Call> calls = scan();
        List<String> missing = new ArrayList<>();
        int world = 0;
        for (Call c : calls) {
            if (isWorld(c.receiver())) {
                world++;
                if (!passesForce(c.args())) missing.add(c.file() + " " + c.receiver() + ".spawnParticle" + c.args());
            } else {
                assertTrue(PLAYER_RECEIVERS.contains(c.receiver()),
                        "an unclassified receiver '" + c.receiver() + "' in " + c.file() + ": is it a World or a Player?");
            }
        }
        assertTrue(missing.isEmpty(), "World.spawnParticle without force: " + missing);
        // THE CONTROL THAT THE SCAN FOUND THEM: 15 World calls and 2 Player calls at 2026-12-04. A refactor that moves
        // or adds one changes these on purpose; a scan that silently matched nothing could not pass them.
        assertEquals(15, world, "World.spawnParticle calls found");
        assertEquals(17, calls.size(), "spawnParticle calls found");
    }

    /** The rule itself, on calls written here: without force it fails, with it it passes. */
    @Test
    void theRuleCatchesAMissingForce() {
        List<Call> fixture = parse("Fixture.java", """
                world.spawnParticle(Particle.SOUL, mid, 12, 0.4, 0.8, 0.4, 0.02);
                at.getWorld().spawnParticle(Particle.CRIT, x, y, z, 3, 0.2, 0.2, 0.2, 0.0, null, true);
                world.spawnParticle(p.particle(), at, 1, 0.0, 0.0, 0.0, 0.0,
                        new org.bukkit.Particle.Trail(target, p.trail().color(), p.trail().durationTicks()), p.longDistance());
                """);
        assertEquals(3, fixture.size());
        assertFalse(passesForce(fixture.get(0).args()), "no force: caught");
        assertTrue(passesForce(fixture.get(1).args()), "an explicit true");
        assertTrue(passesForce(fixture.get(2).args()), "a named force, with a nested call's comma before it");
    }

    static boolean isWorld(String receiver) {
        return receiver.equals("world") || receiver.endsWith("getWorld()");
    }

    static boolean passesForce(List<String> args) {
        return !args.isEmpty() && FORCE.matcher(args.get(args.size() - 1).strip()).matches();
    }

    private static List<Call> scan() throws IOException {
        List<Call> calls = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                calls.addAll(parse(f.toString(), Files.readString(f)));
            }
        }
        return calls;
    }

    static List<Call> parse(String file, String source) {
        String code = source.replace("\r\n", "\n").replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
        List<Call> calls = new ArrayList<>();
        Matcher m = CALL.matcher(code);
        while (m.find()) {
            // The whole receiver chain: "target.getWorld()", "world", "p". isWorld reads its end.
            calls.add(new Call(file, m.group(1), args(code, m.end())));
        }
        return calls;
    }

    /** The top-level arguments of the call whose '(' ends just before {@code from}. */
    private static List<String> args(String code, int from) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        StringBuilder cur = new StringBuilder();
        for (int i = from; i < code.length(); i++) {
            char ch = code.charAt(i);
            if (ch == '(' || ch == '[' || ch == '{') depth++;
            if (ch == ')' || ch == ']' || ch == '}') {
                if (depth == 0) {
                    out.add(cur.toString().strip());
                    return out;
                }
                depth--;
            }
            if (ch == ',' && depth == 0) {
                out.add(cur.toString().strip());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        throw new AssertionError("unclosed call at " + from);
    }
}
