package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.SweptLine;
import io.github.butterflysmp.rpg.core.combat.TracedHit;
import io.github.butterflysmp.rpg.core.friend.FriendBook;
import io.github.butterflysmp.rpg.core.friend.Friendship;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobHostility.PvpPath;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.party.Allegiance;
import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * FRIENDS CANNOT HURT EACH OTHER (Friends piece 2, 2026-12-21; the owner: "Friends can't hurt each other", the option reading
 * "Your attacks, blasts and summons never damage a friend, the way they never damage a party member today"). The twin of
 * {@code PvpAlliedTwinTest}, for a FRIEND who is in no party with the caster: the allegiance port stays at its default
 * (himself only) in every engine row below, so nothing but the friendship can spare anybody.
 *
 * <p>Each landing row runs its cast on fresh worlds four times: a STRANGER (the row's control: he is hit, as today), a
 * FRIEND (spared), a WAITING REQUEST (hit: only an accept makes a friend) and a friendship that was REMOVED (hit).
 *
 * <p>HELP IS NOT WIDENED (H2): the last rows prove a friend outside the party is still not purified, not healed by the
 * Healing Tome's Radiant Pulse, and not let through a waypoint. Each builds its allegiance the way the server does
 * ({@link Allegiance#of} over a party book), so a later change that made "allied" mean "friend" would turn them red.
 */
class FriendsSparedTest {

    private static final double EYE = 1.62;

    /** What the two are to each other in the book. Never a party: the allegiance port is left at SELF_ONLY. */
    enum Bond { STRANGER, FRIEND, WAITING_REQUEST, REMOVED }

    static FriendBook book(Bond bond, UUID him, UUID other) {
        FriendBook asked = FriendBook.EMPTY.add(him, other).after();
        return switch (bond) {
            case STRANGER -> FriendBook.EMPTY;
            case WAITING_REQUEST -> asked;
            case FRIEND -> asked.accept(other, him).after();
            case REMOVED -> asked.accept(other, him).after().remove(him, other).after();
        };
    }

    private static FakeWorld.Dummy at(FakeWorld world, Vec3 pos, boolean player) {
        var d = new FakeWorld.Dummy(pos);
        d.player = player;
        world.entities.add(d);
        return d;
    }

    private static void cast(FakeWorld world, FakeWorld.Dummy caster, CastSpec spec, List<EffectSpec> onHit) {
        var def = new AbilityDefinition("friend_spared", "Test", "kinetic", 0, ResourceCost.FREE, spec, onHit);
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), new Aim(new Vec3(0, EYE, 0), new Vec3(1, 0, 0)),
                        Set.of(def.id())));
        new CastExecutor(world).execute(success);
        world.advanceTicks(40);
    }

    private static List<EffectSpec> hit() {
        return List.of(new EffectSpec.Damage(10, "kinetic"));
    }

    /** One landing path: a friend is spared; a stranger, a waiting request and a removed friend are hit as today. */
    private static void sparesAFriendOnly(Vec3 victimAt, CastSpec spec, List<EffectSpec> onHit, String path) {
        for (Bond bond : Bond.values()) {
            var world = new FakeWorld();
            var him = at(world, Vec3.ZERO, true);
            var other = at(world, victimAt, true);
            FriendBook b = book(bond, him.id(), other.id());
            world.friendship = Friendship.over(() -> b);
            cast(world, him, spec, onHit);
            if (bond == Bond.FRIEND) assertEquals(0, other.damageCalls, path + ": a FRIEND is spared");
            else assertTrue(other.damageCalls >= 1, path + ": " + bond + " is hit, as today: " + other.damageCalls);
        }
    }

    // ============================================================================================ HARM: the engine rows

    @Test
    void theSwing() {
        sparesAFriendOnly(new Vec3(2, 0, 0), new CastSpec.Melee(3.0, 90), hit(), "SWING");
    }

    @Test
    void theRay() {
        sparesAFriendOnly(new Vec3(5, EYE, 0), new CastSpec.Ray(30), hit(), "RAY");
    }

    /** The sweeping ray ({@code CastExecutor.stepSweep}) is its own site, apart from the plain ray's. */
    @Test
    void theSweepingRay() {
        sparesAFriendOnly(new Vec3(5, EYE, 0), new CastSpec.Ray(30, null, true, 0.5), hit(), "RAY (sweep)");
    }

    @Test
    void theCone() {
        sparesAFriendOnly(new Vec3(3, 0, 0), new CastSpec.Cone(5.0, 60, 0, null), hit(), "CONE");
    }

    @Test
    void theBurst() {
        sparesAFriendOnly(new Vec3(2, 0, 0), new CastSpec.Self(),
                List.of(new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(10, "kinetic")))), "BURST");
    }

    @Test
    void theProjectile() {
        sparesAFriendOnly(new Vec3(6, EYE, 0), new CastSpec.Projectile(1.0, 0.0, 40, null, null, null), hit(),
                "PROJECTILE");
    }

    @Test
    void theAreasPulses() {
        sparesAFriendOnly(new Vec3(2, 0, 0), new CastSpec.Self(),
                List.of(new EffectSpec.Area(3.0, 20, 10, List.of(new EffectSpec.Damage(10, "kinetic")))), "AREA");
    }

    /** A status a direct hit carries (a scorch: the burn) is not put on a friend, and is put on the other three. */
    @Test
    void aBurnFromADirectHitIsNotPutOnAFriend() {
        for (Bond bond : Bond.values()) {
            var world = new FakeWorld();
            var him = at(world, Vec3.ZERO, true);
            var other = at(world, new Vec3(5, EYE, 0), true);
            FriendBook b = book(bond, him.id(), other.id());
            world.friendship = Friendship.over(() -> b);
            cast(world, him, new CastSpec.Ray(30), List.of(new EffectSpec.Status("scorch", 60, 0)));
            assertEquals(bond == Bond.FRIEND ? List.of() : List.of("scorch"), other.statuses, "bond=" + bond);
        }
    }

    @Test
    void anImplosionAffectingPlayersDoesNotPullAFriend() {
        var shape = new io.github.butterflysmp.rpg.core.shape.Implosion(6.0,
                io.github.butterflysmp.rpg.core.shape.Implosion.Falloff.VANILLA_EXPLOSION, 1.0, 0.0,
                io.github.butterflysmp.rpg.core.shape.Implosion.Resistance.NONE);
        for (Bond bond : Bond.values()) {
            var world = new FakeWorld();
            var him = at(world, new Vec3(-20, 64, 0), true);
            var other = at(world, new Vec3(2, 64, 0), true);
            FriendBook b = book(bond, him.id(), other.id());
            world.friendship = Friendship.over(() -> b);
            new io.github.butterflysmp.rpg.core.ability.effect.EffectApplier(world).applyAll(
                    List.of(new EffectSpec.Implosion(shape, EffectSpec.Affects.PLAYERS, null, null)), him.asCaster(), null,
                    new Vec3(0, 64, 0));
            assertEquals(bond == Bond.FRIEND ? 0 : 1, other.pullCalls, "bond=" + bond);
        }
    }

    /**
     * THE PIERCING BOLT ({@code ProjectileFlight.pierceSegment}), its own site. L 2, mobs at 5, 13 and 17 and the other
     * player at 9. A friend is passed for free, so the bolt strikes all three mobs; anyone else spends a pierce, so the
     * mob at 17 is never reached.
     */
    @Test
    void aPiercingBoltPassesAFriendAndSpendsNoPierce() {
        var def = new AbilityDefinition("bolt", "Bolt", "kinetic", 0, ResourceCost.FREE,
                new CastSpec.Projectile(2.0, 0.0, 40, null, null, null, "arrow", null, 0, null, 0.0, null,
                        ProjectileFlight.NO_DRAG),
                List.of(new EffectSpec.WeaponDamage("kinetic", 1.0), new EffectSpec.Knockback(0.1)));
        for (Bond bond : Bond.values()) {
            var world = new FakeWorld();
            var him = at(world, Vec3.ZERO, true);
            him.attackDamage = 37.0;
            him.pierces = 2;
            var a = at(world, new Vec3(5, 0, 0), false);
            var other = at(world, new Vec3(9, 0, 0), true);
            var b = at(world, new Vec3(13, 0, 0), false);
            var c = at(world, new Vec3(17, 0, 0), false);
            FriendBook book = book(bond, him.id(), other.id());
            world.friendship = Friendship.over(() -> book);
            var registry = new AbilityRegistry();
            registry.register(def);
            var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
            var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                    service.fireTrigger(him.snapshot(), def, new Aim(Vec3.ZERO, new Vec3(1, 0, 0))));
            new CastExecutor(world).execute(success);
            world.advanceTicks(45);
            List<UUID> mobs = world.traced.stream().map(TracedHit::targetId).toList();
            if (bond == Bond.FRIEND) {
                assertEquals(0, other.damageCalls, "the friend takes nothing");
                assertEquals(List.of(a.id(), b.id(), c.id()), mobs, "the friend cost no pierce");
            } else {
                assertTrue(other.damageCalls >= 1, bond + ": struck as today");
                assertEquals(List.of(a.id(), b.id()), mobs, bond + ": he spent a pierce");
            }
        }
    }

    /** H1: removing the friend ends the sparing AT ONCE, on the same world and the same port, on the next cast. */
    @Test
    void removingTheFriendEndsTheSparingAtOnce() {
        var world = new FakeWorld();
        var him = at(world, Vec3.ZERO, true);
        var other = at(world, new Vec3(2, 0, 0), true);
        AtomicReference<FriendBook> live = new AtomicReference<>(book(Bond.FRIEND, him.id(), other.id()));
        world.friendship = Friendship.over(live::get);
        cast(world, him, new CastSpec.Melee(3.0, 90), hit());
        assertEquals(0, other.damageCalls, "friends: spared");
        live.set(live.get().remove(other.id(), him.id()).after());
        cast(world, him, new CastSpec.Melee(3.0, 90), hit());
        assertEquals(1, other.damageCalls, "removed: the very next swing lands");
    }

    /** H1: a friend's SUMMON is spared, as every player's summon is (PLAYER -> SUMMON is refused); the mob is not. */
    @Test
    void aFriendsSummonIsSpared() {
        var world = new FakeWorld();
        var him = at(world, Vec3.ZERO, true);
        var friend = at(world, new Vec3(-6, 0, 0), true);
        var friendsWolf = at(world, new Vec3(2, 0, 0), false);
        friendsWolf.summon = true;
        var mob = at(world, new Vec3(0, 0, 2), false);
        FriendBook b = book(Bond.FRIEND, him.id(), friend.id());
        world.friendship = Friendship.over(() -> b);
        cast(world, him, new CastSpec.Self(),
                List.of(new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(10, "kinetic")))));
        assertEquals(0, friendsWolf.damageCalls, "the friend's summon");
        assertTrue(mob.damageCalls >= 1, "CONTROL: the burst ran and struck the mob");
    }

    /** The dash's line, through the port overload: a friend is passed, as every player is, and the mob is still taken. */
    @Test
    void theDashsLineThroughThePorts() {
        var world = new FakeWorld();
        var him = at(world, Vec3.ZERO, true);
        var friend = at(world, new Vec3(2, 0, 0), true);
        var mob = at(world, new Vec3(3, 0, 0), false);
        FriendBook b = book(Bond.FRIEND, him.id(), friend.id());
        List<Combatant> hits = SweptLine.enemiesAlong(Vec3.ZERO, new Vec3(1, 0, 0), 5.0, 1.0,
                world.combatantsNear(Vec3.ZERO, 10), him.id(), Side.PLAYER, Allegiance.SELF_ONLY,
                Friendship.over(() -> b));
        assertEquals(List.of(mob.id()), hits.stream().map(Combatant::id).toList());
    }

    /**
     * A NEAREST PICK (the homing bolt's, {@code PvpPath.HOMING_PICK}) never chooses a friend, whichever of the two the
     * world registered first. {@code ProjectileHomingTest}'s staging: the friend NEARER, at -z, the mob at +z, so the
     * answer is the SIGN of where the bolt ends (chase the mob and z goes positive). The pick spares every player today,
     * so this pins H1 on the pick; it cannot tell a friend from a stranger, and says so.
     */
    @Test
    void theHomingPickPassesOverAFriendInEitherRegistrationOrder() {
        var homing = new CastSpec.Homing(0.65, 15.0, 10.0);
        var def = new AbilityDefinition("plume", "Plume", "void", 0, ResourceCost.FREE,
                new CastSpec.Projectile(2.5, 0.05, 120, null, null, homing), List.of(new EffectSpec.Damage(12, "void")));
        for (boolean friendFirst : new boolean[] {true, false}) {
            var world = new FakeWorld();
            var him = at(world, Vec3.ZERO, true);
            var friend = new FakeWorld.Dummy(new Vec3(25, 0, -3));
            friend.player = true;
            var mob = new FakeWorld.Dummy(new Vec3(30, 0, 9));
            if (friendFirst) {
                world.entities.add(friend);
                world.entities.add(mob);
            } else {
                world.entities.add(mob);
                world.entities.add(friend);
            }
            FriendBook b = book(Bond.FRIEND, him.id(), friend.id());
            world.friendship = Friendship.over(() -> b);
            var registry = new AbilityRegistry();
            registry.register(def);
            var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
            var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                    service.cast(him.snapshot(), "plume", new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), Set.of("plume")));
            new CastExecutor(world).execute(success);
            world.advanceTicks(125);
            List<Vec3> path = world.castRayFrom;
            double finalZ = path.get(path.size() - 1).z();
            assertTrue(finalZ > 0, "friendFirst=" + friendFirst + ": turned to the MOB at +z, not the friend: z=" + finalZ);
            assertEquals(0, friend.damageCalls, "friendFirst=" + friendFirst + ": the friend");
        }
    }

    // ============================================================================================ HARM: the table

    /** THE TABLE, every path: a FRIEND victim is refused; a stranger gets landsOnAPlayer(), unchanged; an ally still refused. */
    @Test
    void everyPathRefusesAFriendAndLeavesAStrangerAsToday() {
        for (PvpPath p : PvpPath.values()) {
            assertFalse(MobHostility.harms(Side.PLAYER, Side.PLAYER, false, false, false, true, p), p + ": a friend");
            assertFalse(MobHostility.harms(Side.PLAYER, Side.PLAYER, false, false, true, true, p), p + ": both");
            assertFalse(MobHostility.harms(Side.PLAYER, Side.PLAYER, false, false, true, false, p), p + ": an ally");
            assertEquals(p.landsOnAPlayer(), MobHostility.harms(Side.PLAYER, Side.PLAYER, false, false, false, false, p),
                    p + ": a stranger, as today");
        }
    }

    /** The friend answer moves NO other cell: summons and mobs are untouched, for either answer, on any path. */
    @Test
    void noOtherCellReadsTheFriendAnswer() {
        for (Side a : Side.values()) {
            for (Side v : Side.values()) {
                if (a == Side.PLAYER && v == Side.PLAYER) continue;
                for (PvpPath p : PvpPath.values()) {
                    for (boolean passive : new boolean[] {false, true}) {
                        for (boolean allied : new boolean[] {false, true}) {
                            assertEquals(MobHostility.harms(a, v, false, passive, allied, false, p),
                                    MobHostility.harms(a, v, false, passive, allied, true, p), a + " -> " + v + " on " + p);
                        }
                    }
                }
            }
        }
        assertFalse(MobHostility.summonHarms(Side.PLAYER, false), "his summon never hurts a player, a friend included");
        assertFalse(MobHostility.summonHarms(Side.SUMMON, false), "nor a friend's summon");
    }

    /** The six-argument form is the table with NO friend: kept for the tests that pin today's table, unedited. */
    @Test
    void theSixArgumentFormIsTheNoFriendForm() {
        for (Side a : Side.values()) {
            for (Side v : Side.values()) {
                for (PvpPath p : PvpPath.values()) {
                    for (boolean allied : new boolean[] {false, true}) {
                        assertEquals(MobHostility.harms(a, v, false, false, allied, false, p),
                                MobHostility.harms(a, v, false, false, allied, p), a + " -> " + v + " on " + p);
                    }
                }
            }
        }
    }

    /**
     * EVERY HARM CALLER IN MAIN CODE NAMES A FRIEND ANSWER. The six-argument form answers "no friend", so a caller left on
     * it would hit a friend with nothing else to say so. This reads every {@code MobHostility.harms(} call in core's and
     * paper's main sources and counts its top-level arguments: each must pass seven. The control: it finds at least the
     * 22 calls that exist on 2026-12-21.
     */
    @Test
    void everyHarmsCallInMainCodePassesAFriendAnswer() throws IOException {
        List<Path> roots = List.of(Path.of("src", "main", "java"), Path.of("..", "paper", "src", "main", "java"));
        List<String> sixes = new ArrayList<>();
        int found = 0;
        for (Path root : roots) {
            List<Path> files;
            try (Stream<Path> s = Files.walk(root)) {
                files = s.filter(f -> f.toString().endsWith(".java")).toList();
            }
            for (Path f : files) {
                String text = Files.readString(f, StandardCharsets.UTF_8);
                String needle = "MobHostility.harms(";
                for (int i = text.indexOf(needle); i >= 0; i = text.indexOf(needle, i + 1)) {
                    int lineStart = text.lastIndexOf('\n', i) + 1;
                    String before = text.substring(lineStart, i);
                    if (before.contains("//") || before.trim().startsWith("*")) continue;   // prose about it, not a call
                    found++;
                    int args = arguments(text, i + needle.length());
                    if (args != 7) sixes.add(f.getFileName() + " at char " + i + ": " + args + " arguments");
                }
            }
        }
        assertTrue(found >= 22, "CONTROL: the scan found the calls (" + found + ")");
        assertEquals(List.of(), sixes, "a harm caller that names no friend answer");
    }

    /** Top-level arguments of the call whose '(' ends just before {@code from}. */
    private static int arguments(String text, int from) {
        int depth = 0;
        int commas = 0;
        for (int i = from; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '(') depth++;
            else if (ch == ')') {
                if (depth == 0) return commas + 1;
                depth--;
            } else if (ch == ',' && depth == 0) commas++;
        }
        throw new IllegalStateException("unclosed call at " + from);
    }

    // ============================================================================================ HELP is not widened

    private static PartyBook noParties() {
        return new PartyBook(() -> 0, n -> 0, ch -> { });
    }

    private static final AbilityDefinition PURIFY = new AbilityDefinition("purify", "Purify", "fire", 600,
            ResourceCost.FREE, new CastSpec.Self(),
            List.of(new EffectSpec.Purify(8.0, 10.0, 10, 20, "crystal_motes")));

    /** H2, Purify (the owner, 2026-12-20: allies are "Party members and summons"): a friend outside his party is not reached. */
    @Test
    void purifyDoesNotReachAFriendOutsideTheParty() {
        for (boolean inParty : new boolean[] {false, true}) {
            var world = new FakeWorld();
            var him = at(world, Vec3.ZERO, true);
            var friend = at(world, new Vec3(2, 0, 0), true);
            him.health = 50;
            friend.health = 50;
            PartyBook parties = noParties();
            if (inParty) {
                parties.create(him.id());
                parties.invite(him.id(), friend.id());
                parties.join(friend.id(), him.id());
            }
            world.allegiance = Allegiance.of(parties, id -> Optional.empty());
            FriendBook b = book(Bond.FRIEND, him.id(), friend.id());
            world.friendship = Friendship.over(() -> b);
            var registry = new AbilityRegistry();
            registry.register(PURIFY);
            var service = new AbilityService(registry, new CooldownTracker(world::now), new ResourcePool(() -> 0L, 100, 1));
            var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                    service.cast(him.snapshot(), "purify", new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), Set.of("purify")));
            new CastExecutor(world).execute(success);
            world.advanceTicks(400);
            if (inParty) {
                assertEquals(List.of(him.id()), friend.cleansedBy, "CONTROL: in his party, the same body is reached");
            } else {
                assertEquals(List.of(), friend.cleansedBy, "a friend outside the party: not cleansed");
                assertEquals(50, friend.health, 1e-9, "and not healed");
            }
        }
    }

    /** H2, the Healing Tome's Radiant Pulse (A5: "only party members"): a hurt friend outside his party is not healed. */
    @Test
    void theRadiantPulseDoesNotHealAFriendOutsideTheParty() {
        UUID him = UUID.nameUUIDFromBytes("alex".getBytes());
        UUID friend = UUID.nameUUIDFromBytes("amy".getBytes());
        Vec3 here = new Vec3(0, 64, 0);
        var terms = new RadiantPulse.Terms(220, 15, 20);
        List<RadiantPulse.Candidate> near = List.of(
                new RadiantPulse.Candidate(him, "alex", RadiantPulse.Kind.PLAYER, "world", here, true, false, 50, 100),
                new RadiantPulse.Candidate(friend, "amy", RadiantPulse.Kind.PLAYER, "world", new Vec3(2, 64, 0), true,
                        false, 50, 100));
        assertTrue(Friendship.over(() -> book(Bond.FRIEND, him, friend)).friends(him, friend), "they ARE friends");
        PartyBook parties = noParties();
        Allegiance allegiance = Allegiance.of(parties, id -> Optional.empty());
        assertEquals(List.of("alex"), RadiantPulse.decide(terms, 8, him, "world", here, allegiance, near).heals().stream()
                .map(RadiantPulse.Heal::name).toList(), "a friend outside the party: not healed");
        parties.create(him);
        parties.invite(him, friend);
        parties.join(friend, him);
        assertEquals(List.of("alex", "amy"), RadiantPulse.decide(terms, 8, him, "world", here, allegiance, near).heals()
                .stream().map(RadiantPulse.Heal::name).toList(), "CONTROL: in his party, healed");
    }

    /** H2, waypoints ("The party simply dictates who shares which"): a friend outside his party may not use his. */
    @Test
    void aWaypointIsNotSharedWithAFriendOutsideTheParty() {
        UUID him = new UUID(0, 1);
        UUID friend = new UUID(0, 2);
        assertTrue(Friendship.over(() -> book(Bond.FRIEND, him, friend)).friends(him, friend), "they ARE friends");
        var w = new WaypointBook.Waypoint(1L, WaypointBook.Kind.PYLON, him, Optional.empty(), 0, 100, 1, 0, false,
                Optional.empty());
        PartyBook parties = noParties();
        Allegiance allegiance = Allegiance.of(parties, id -> Optional.empty());
        assertFalse(WaypointBook.mayUse(w, friend, allegiance), "a friend outside the party");
        parties.create(him);
        parties.invite(him, friend);
        parties.join(friend, him);
        assertTrue(WaypointBook.mayUse(w, friend, allegiance), "CONTROL: in his party");
    }
}
