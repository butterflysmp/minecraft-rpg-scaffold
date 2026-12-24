package io.github.butterflysmp.rpg.core.fight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * ONE DRAGON FIGHT'S TALLY (update 8, 2026-12-23). Ben: "For the Dragon Fight, I want a chat message after the fight is
 * over to show various stats including: Damage, Kills, Deaths"; he added Revives and the fight's time. Pure: it is fed plain
 * values and holds one row per player. What the rows say in chat and in the log is {@link FightStatLines}.
 * <ul>
 *   <li><b>Who has a row</b> (S1): every entrant from the moment he enters, kept if he leaves or quits; anyone else at
 *       his first credit. In that order.</li>
 *   <li><b>Damage</b> (S2): what landed on an enemy of the fight, and never more than the health it had left, so the
 *       damage on one enemy never adds up to more than it lost.</li>
 *   <li><b>Kills</b> (S3): the dealer of the hit that took the body to zero, counted when it dies. One body, one kill.</li>
 *   <li><b>Deaths</b> (S4): each time he went down. <b>Revives</b> (S5): each player he restored.</li>
 * </ul>
 * Which bodies are the fight's enemies, and which player stands behind a hit, the caller decides. The tally lives and dies
 * with its fight: nothing is saved. Once {@link #close closed} it never moves again.
 *
 * <p>NOT THREAD-SAFE: every call comes from the fight's own thread.
 */
public final class FightStats {

    /** One player's figures. A {@code record} is an immutable value whose constructor and accessors Java writes. */
    public record Row(UUID id, String name, double damage, int kills, int deaths, int revives) {}

    /** A row while it is still being added to. */
    private static final class Tally {
        final UUID id;
        final String name;
        double damage;
        int kills;
        int deaths;
        int revives;

        Tally(UUID id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    /** Who took a body to zero; {@code id} null when no player did. */
    private record Dealer(UUID id, String name) {}

    /** The rows, in entry order (a LinkedHashMap iterates in the order its keys were first put). */
    private final Map<UUID, Tally> rows = new LinkedHashMap<>();
    /** Each enemy's health as last seen, so a killing hit can be cut to what was left. */
    private final Map<UUID, Double> healthSeen = new HashMap<>();
    /** The enemies at zero, and who took them there; read when the body dies. */
    private final Map<UUID, Dealer> zeroedBy = new HashMap<>();
    /** The bodies whose death has been counted. */
    private final Set<UUID> dead = new HashSet<>();
    private long closedAt = -1;

    /** He entered the fight: his row begins, all zeros. A second entry keeps the row he had. */
    public void entered(UUID id, String name) {
        if (closed()) return;
        row(id, name);
    }

    /** Whether he has a row. */
    public boolean knows(UUID id) {
        return rows.containsKey(id);
    }

    /** An enemy's health changed other than by a hit (a heal, a new maximum): {@code now} is what it has. */
    public void health(UUID body, double now) {
        if (closed()) return;
        healthSeen.put(body, now);
        if (now > 0.0) zeroedBy.remove(body); // it lives again, so whoever took it to zero did not kill it
    }

    /**
     * A hit landed on an enemy.
     *
     * @param body   the enemy
     * @param dealer the player behind the hit, or null for none (nothing is then counted for anyone)
     * @param name   his name
     * @param amount what the store says landed; on a killing hit it can exceed what was left
     * @param now    the enemy's health after it
     * @param max    the enemy's maximum: what it had if this is the first change seen (every body is seeded full)
     * @param zeroed whether this hit took it to zero
     */
    public void hit(UUID body, UUID dealer, String name, double amount, double now, double max, boolean zeroed) {
        if (closed()) return;
        double before = healthSeen.getOrDefault(body, max);
        double landed = zeroed ? Math.min(amount, before) : now > 0.0 ? amount : 0.0; // at zero already: a corpse
        health(body, now);
        if (zeroed) zeroedBy.put(body, new Dealer(dealer, name));
        if (dealer == null || !(landed > 0.0)) return;
        row(dealer, name).damage += landed;
    }

    /**
     * An enemy died. The kill is the dealer's of the hit that took it to zero, or nobody's when no player dealt that hit. Only
     * when NO such hit was seen (the void, {@code /kill}, a vanilla blow of a mob's) is it the fallback's, null for none.
     */
    public void died(UUID body, UUID fallback, String fallbackName) {
        if (closed() || !dead.add(body)) return;
        Dealer by = zeroedBy.containsKey(body) ? zeroedBy.remove(body) : new Dealer(fallback, fallbackName);
        healthSeen.remove(body);
        if (by.id() != null) row(by.id(), by.name()).kills++;
    }

    /** He went down: a death. */
    public void down(UUID id, String name) {
        if (closed()) return;
        row(id, name).deaths++;
    }

    /** He restored a down player. The revived player's row does not change. */
    public void revived(UUID by, String name) {
        if (closed()) return;
        row(by, name).revives++;
    }

    /** The end, told or not, on this fight tick: from here nothing moves. A second call does nothing. */
    public void close(long tick) {
        if (!closed()) closedAt = tick;
    }

    public boolean closed() {
        return closedAt >= 0;
    }

    /** How long the fight has lasted, ticks: {@code now} while open, the tick it closed on after. */
    public long ticks(long now) {
        return closed() ? closedAt : now;
    }

    /** Every row, in entry order. A copy. */
    public List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (Tally t : rows.values()) out.add(new Row(t.id, t.name, t.damage, t.kills, t.deaths, t.revives));
        return List.copyOf(out);
    }

    private Tally row(UUID id, String name) {
        return rows.computeIfAbsent(id, k -> new Tally(k, name));
    }
}
