package io.github.butterflysmp.rpg.core.party;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/**
 * THE PARTY BOOK (the seat's P-1 to P-6, 2026-12-02): every party, every invite, every offline clock. Pure: the tick
 * clock and the random are injected, so a test stages every expiry and every promotion.
 *
 * <ul>
 *   <li><b>P-1.</b> A party is a leader and members in JOIN ORDER (the leader is one of them, and a field). In memory
 *       only: a restart forgets every party.</li>
 *   <li><b>P-2.</b> {@link #create}: refused if he is in one. A party of one is a party.</li>
 *   <li><b>P-3.</b> {@link #invite}: leader only (one in NO party is first made the leader of his own, 2026-12-19),
 *       not himself, the target in no party, the party below
 *       {@link #MAX_SIZE} (Ben: "Max Party size will be 6"); it lasts {@link #INVITE_TICKS}. {@link #join}: a live invite
 *       from that leader, he in no party, and the party below six AT THE JOIN. The caller checks the target is online.</li>
 *   <li><b>P-4.</b> {@link #leave}: any member; a leaving leader is succeeded by a random ONLINE member, else a random
 *       member; alone, the party is gone. {@link #kick}: leader only, a member, not himself. {@link #disband}: leader
 *       only.</li>
 *   <li><b>P-5</b> (Ben: "9. Yes,"). A member who quits ({@link #quit}) is removed {@link #OFFLINE_TICKS} later unless
 *       back first ({@link #rejoin}); a removed leader is succeeded as at a leave. A party none of whose members has been
 *       online for 6000 ticks is therefore gone: its last member is removed, alone.</li>
 *   <li><b>P-6.</b> Every change, and only a change, tells the one listener, with everyone it touched. No party state
 *       lives outside this book.</li>
 * </ul>
 *
 * <p><b>Threads.</b> Every mutator is {@code synchronized}; {@link #sameParty} and {@link #partyOf} read an immutable
 * snapshot published at the end of each change, so a region thread asking an allegiance question never takes the lock.
 */
public final class PartyBook {

    /** Ben: "Max Party size will be 6". */
    public static final int MAX_SIZE = 6;

    /** P-3: the old game's 60 s. */
    public static final long INVITE_TICKS = 1200;

    /** P-5: the old game's 5 minutes. */
    public static final long OFFLINE_TICKS = 6000;

    /** A party: its id, its leader, its members in join order (the leader among them). */
    public record Party(long id, UUID leader, List<UUID> members) {
        public Party {
            members = List.copyOf(members);
        }
    }

    /** Every answer a command can get. */
    public enum Outcome {
        CREATED, ALREADY_IN_PARTY,
        INVITED, CREATED_AND_INVITED, NOT_LEADER_INVITE, INVITE_SELF, TARGET_IN_PARTY, PARTY_FULL,
        JOINED, NO_INVITE,
        LEFT, LEFT_DISBANDED, NOT_IN_PARTY,
        KICKED, NOT_LEADER_KICK, NO_SUCH_MEMBER, KICK_SELF,
        DISBANDED, NOT_LEADER_DISBAND
    }

    /** A command's answer: the outcome, the party after it (if any), and whoever was promoted by it. */
    public record Result(Outcome outcome, Optional<Party> party, Optional<UUID> promoted) {
        static Result of(Outcome o) {
            return new Result(o, Optional.empty(), Optional.empty());
        }
    }

    /** What changed, for the listener. */
    public enum Kind { CREATED, JOINED, LEFT, KICKED, DISBANDED, REMOVED_OFFLINE, WENT_OFFLINE, CAME_BACK }

    /**
     * One change: its kind, the party it was in, the player it was about, whoever was promoted, the party after it (empty
     * when gone), and every player it touched (the members before and after, and the subject).
     */
    public record Change(Kind kind, long partyId, UUID subject, Optional<UUID> promoted, Optional<Party> after,
                         Set<UUID> touched) {
        public Change {
            touched = Set.copyOf(touched);
        }
    }

    private record Invite(UUID from, long partyId, long at) {}

    private final LongSupplier now;
    private final IntUnaryOperator random;
    private final Consumer<Change> listener;

    private final Map<Long, Party> parties = new LinkedHashMap<>();
    private final Map<UUID, Long> partyOf = new HashMap<>();
    /** target -> inviter -> invite. */
    private final Map<UUID, Map<UUID, Invite>> invites = new HashMap<>();
    /** member -> the tick he went offline. */
    private final Map<UUID, Long> offlineSince = new HashMap<>();
    private long nextId = 1;

    private volatile Map<UUID, Party> snapshot = Map.of();

    /**
     * @param now      the server's tick counter
     * @param random   given n, an index in 0..n-1 (a promotion's pick)
     * @param listener told of every change (P-6)
     */
    public PartyBook(LongSupplier now, IntUnaryOperator random, Consumer<Change> listener) {
        this.now = now;
        this.random = random;
        this.listener = listener;
    }

    // ------------------------------------------------------------------------------------------------ reads

    /** His party, from the published snapshot (lock-free). */
    public Optional<Party> partyOf(UUID player) {
        return Optional.ofNullable(snapshot.get(player));
    }

    /** Are these two in the SAME party? A player in no party is in no party with anyone, himself included. */
    public boolean sameParty(UUID a, UUID b) {
        Party pa = snapshot.get(a);
        return pa != null && pa.equals(snapshot.get(b));
    }

    /** Is this member online, as far as the book knows? Anyone the book does not hold as offline is. */
    public synchronized boolean online(UUID player) {
        return !offlineSince.containsKey(player);
    }

    public synchronized boolean hasInvite(UUID target, UUID from) {
        return liveInvite(target, from).isPresent();
    }

    public synchronized List<Party> parties() {
        return List.copyOf(parties.values());
    }

    // ------------------------------------------------------------------------------------------------ P-2

    public synchronized Result create(UUID player) {
        if (partyOf.containsKey(player)) return Result.of(Outcome.ALREADY_IN_PARTY);
        Party p = newParty(player);
        return done(Outcome.CREATED, p, Optional.empty(), Kind.CREATED, player, Set.of(player));
    }

    // ------------------------------------------------------------------------------------------------ P-3

    /**
     * An invite. From a player in NO party it first makes him one, exactly as {@link #create} does, and answers
     * {@link Outcome#CREATED_AND_INVITED} (Ben, 2026-12-19: "inviting a player via the /p invite command while not in a
     * party automatically creates a party"). ONE decision under the lock: the self and target-in-party refusals come
     * first, so a refused invite leaves no party behind and publishes nothing.
     */
    public synchronized Result invite(UUID leader, UUID target) {
        if (!partyOf.containsKey(leader)) {
            if (leader.equals(target)) return Result.of(Outcome.INVITE_SELF);
            if (partyOf.containsKey(target)) return Result.of(Outcome.TARGET_IN_PARTY);
            Party made = newParty(leader);
            record(leader, target, made);
            return done(Outcome.CREATED_AND_INVITED, made, Optional.empty(), Kind.CREATED, leader, Set.of(leader));
        }
        Party p = led(leader);
        if (p == null) return Result.of(Outcome.NOT_LEADER_INVITE);
        if (leader.equals(target)) return Result.of(Outcome.INVITE_SELF);
        if (partyOf.containsKey(target)) return Result.of(Outcome.TARGET_IN_PARTY);
        if (p.members().size() >= MAX_SIZE) return Result.of(Outcome.PARTY_FULL);
        record(leader, target, p);
        return new Result(Outcome.INVITED, Optional.of(p), Optional.empty());
    }

    public synchronized Result join(UUID player, UUID leader) {
        if (partyOf.containsKey(player)) return Result.of(Outcome.ALREADY_IN_PARTY);
        Optional<Invite> invite = liveInvite(player, leader);
        Party p = invite.map(i -> parties.get(i.partyId())).orElse(null);
        if (p == null) return Result.of(Outcome.NO_INVITE);
        if (p.members().size() >= MAX_SIZE) return Result.of(Outcome.PARTY_FULL);
        List<UUID> members = new ArrayList<>(p.members());
        members.add(player);
        Party after = new Party(p.id(), p.leader(), members);
        put(after);
        invites.remove(player);
        return done(Outcome.JOINED, after, Optional.empty(), Kind.JOINED, player, new HashSet<>(after.members()));
    }

    // ------------------------------------------------------------------------------------------------ P-4

    public synchronized Result leave(UUID player) {
        Long id = partyOf.get(player);
        if (id == null) return Result.of(Outcome.NOT_IN_PARTY);
        return removeMember(parties.get(id), player, Outcome.LEFT, Kind.LEFT);
    }

    public synchronized Result kick(UUID leader, UUID target) {
        Party p = led(leader);
        if (p == null) return Result.of(Outcome.NOT_LEADER_KICK);
        if (leader.equals(target)) return Result.of(Outcome.KICK_SELF);
        if (!p.members().contains(target)) return Result.of(Outcome.NO_SUCH_MEMBER);
        return removeMember(p, target, Outcome.KICKED, Kind.KICKED);
    }

    public synchronized Result disband(UUID leader) {
        Party p = led(leader);
        if (p == null) return Result.of(Outcome.NOT_LEADER_DISBAND);
        drop(p);
        return done(Outcome.DISBANDED, null, Optional.empty(), Kind.DISBANDED, leader, new HashSet<>(p.members()), p.id());
    }

    // ------------------------------------------------------------------------------------------------ P-5

    /** He quit. Only a member is tracked; his removal is {@link #OFFLINE_TICKS} away. */
    public synchronized void quit(UUID player) {
        Long id = partyOf.get(player);
        if (id == null) return;
        offlineSince.put(player, now.getAsLong());
        Party p = parties.get(id);
        listener.accept(new Change(Kind.WENT_OFFLINE, p.id(), player, Optional.empty(), Optional.of(p),
                new HashSet<>(p.members())));
    }

    /** He is back: no removal. */
    public synchronized void rejoin(UUID player) {
        if (offlineSince.remove(player) == null) return;
        Party p = parties.get(partyOf.get(player));
        listener.accept(new Change(Kind.CAME_BACK, p.id(), player, Optional.empty(), Optional.of(p),
                new HashSet<>(p.members())));
    }

    /** Expire invites, and remove every member offline for {@link #OFFLINE_TICKS}, oldest first. */
    public synchronized void tick() {
        long t = now.getAsLong();
        invites.values().forEach(m -> m.values().removeIf(i -> t - i.at() >= INVITE_TICKS));
        invites.values().removeIf(Map::isEmpty);
        List<Map.Entry<UUID, Long>> due = offlineSince.entrySet().stream()
                .filter(e -> t - e.getValue() >= OFFLINE_TICKS)
                .sorted(Map.Entry.comparingByValue()).toList();
        for (Map.Entry<UUID, Long> e : due) {
            Long id = partyOf.get(e.getKey());
            if (id == null) continue;
            removeMember(parties.get(id), e.getKey(), Outcome.LEFT, Kind.REMOVED_OFFLINE);
        }
    }

    // ------------------------------------------------------------------------------------------------ internals

    /** A party of one, him its leader; his own pending invites are spent. The caller publishes the CREATED change. */
    private Party newParty(UUID player) {
        Party p = new Party(nextId++, player, List.of(player));
        put(p);
        invites.remove(player);
        return p;
    }

    private void record(UUID leader, UUID target, Party p) {
        invites.computeIfAbsent(target, k -> new HashMap<>()).put(leader, new Invite(leader, p.id(), now.getAsLong()));
    }

    private Party led(UUID leader) {
        Long id = partyOf.get(leader);
        Party p = id == null ? null : parties.get(id);
        return p != null && p.leader().equals(leader) ? p : null;
    }

    private Optional<Invite> liveInvite(UUID target, UUID from) {
        Map<UUID, Invite> his = invites.get(target);
        Invite i = his == null ? null : his.get(from);
        if (i == null || now.getAsLong() - i.at() >= INVITE_TICKS) return Optional.empty();
        return Optional.of(i);
    }

    /** Remove one member; promote if he led (P-4); the party is gone if he was alone. */
    private Result removeMember(Party p, UUID player, Outcome outcome, Kind kind) {
        Set<UUID> touched = new HashSet<>(p.members());
        List<UUID> rest = new ArrayList<>(p.members());
        rest.remove(player);
        partyOf.remove(player);
        offlineSince.remove(player);
        if (rest.isEmpty()) {
            drop(p);
            Outcome o = outcome == Outcome.LEFT ? Outcome.LEFT_DISBANDED : outcome;
            return done(o, null, Optional.empty(), kind, player, touched, p.id());
        }
        UUID leader = p.leader();
        Optional<UUID> promoted = Optional.empty();
        if (leader.equals(player)) {
            List<UUID> online = rest.stream().filter(m -> !offlineSince.containsKey(m)).toList();
            List<UUID> pool = online.isEmpty() ? rest : online;
            leader = pool.get(random.applyAsInt(pool.size()));
            promoted = Optional.of(leader);
        }
        Party after = new Party(p.id(), leader, rest);
        put(after);
        return done(outcome, after, promoted, kind, player, touched);
    }

    private void put(Party p) {
        parties.put(p.id(), p);
        for (UUID m : p.members()) partyOf.put(m, p.id());
    }

    private void drop(Party p) {
        parties.remove(p.id());
        for (UUID m : p.members()) {
            partyOf.remove(m);
            offlineSince.remove(m);
        }
    }

    private Result done(Outcome o, Party after, Optional<UUID> promoted, Kind kind, UUID subject, Set<UUID> touched) {
        return done(o, after, promoted, kind, subject, touched, after.id());
    }

    private Result done(Outcome o, Party after, Optional<UUID> promoted, Kind kind, UUID subject, Set<UUID> touched,
                        long partyId) {
        publish();
        Set<UUID> all = new HashSet<>(touched);
        all.add(subject);
        listener.accept(new Change(kind, partyId, subject, promoted, Optional.ofNullable(after), all));
        return new Result(o, Optional.ofNullable(after), promoted);
    }

    private void publish() {
        Map<UUID, Party> next = new HashMap<>();
        for (Party p : parties.values()) for (UUID m : p.members()) next.put(m, p);
        snapshot = Map.copyOf(next);
    }
}
