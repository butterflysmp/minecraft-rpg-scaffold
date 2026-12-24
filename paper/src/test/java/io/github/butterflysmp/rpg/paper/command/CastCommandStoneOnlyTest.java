package io.github.butterflysmp.rpg.paper.command;

import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.FragmentDefinition;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.build.BuildService;
import io.github.butterflysmp.rpg.paper.build.Stones;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import io.github.butterflysmp.rpg.paper.content.AspectLoader;
import io.github.butterflysmp.rpg.paper.content.FragmentLoader;
import io.github.butterflysmp.rpg.paper.content.PoolLoader;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.storage.BuildRepository;
import io.github.butterflysmp.rpg.storage.CellLoadout;
import io.github.butterflysmp.rpg.storage.PlayerBuild;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code /rpg cast} AND THE STONE-ONLY ABILITIES, EXECUTED (A1.1, 2026-12-24): the command's own {@code cast}, over the shipped
 * abilities and pools, a stand-in player and a {@code Bukkit} lent for the snapshot's thread check. A region task is KEPT, not
 * run: the engine it would hand the cast to needs a world.
 */
class CastCommandStoneOnlyTest {

    private static final File CONTENT = new File("src/main/resources/content");
    private static final UUID HIM = new UUID(0, 7);

    private final Logger quiet = Logger.getLogger("CastCommandStoneOnlyTest");
    private final List<Component> told = new ArrayList<>();
    private final List<Runnable> handed = new ArrayList<>();
    private boolean dev;
    private CooldownTracker cooldowns;
    private ResourcePool pool;
    private AbilityService service;
    private AdapterContext adapters;
    private ProfileService profiles;

    @SuppressWarnings("unchecked")
    private static <T> T standIn(Class<T> type, InvocationHandler answers) {
        return (T) Proxy.newProxyInstance(CastCommandStoneOnlyTest.class.getClassLoader(), new Class<?>[]{type}, answers);
    }

    private static void lend(Server server) throws ReflectiveOperationException {
        Field f = Bukkit.class.getDeclaredField("server");
        f.setAccessible(true);
        f.set(null, server);
    }

    @BeforeEach
    void aServer() throws ReflectiveOperationException {
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        lend(standIn(Server.class, (p, m, a) -> {
            if (m.getName().equals("isOwnedByCurrentRegion")) return true;
            throw new AssertionError("unexpected call on the server: " + m.getName());
        }));
    }

    @AfterEach
    void takeItBack() throws ReflectiveOperationException {
        lend(null);
    }

    private final Player him = standIn(Player.class, (p, m, a) -> switch (m.getName()) {
        case "getUniqueId" -> HIM;
        case "getName" -> "Ben";
        case "hasPermission" -> dev;
        case "getEyeLocation", "getLocation" -> new Location(null, 0, 64, 0);
        case "getEyeHeight" -> 1.62;
        case "isDead" -> false;
        case "getBoundingBox" -> new BoundingBox(0, 0, 0, 0.6, 1.8, 0.6);
        case "getPersistentDataContainer" -> standIn(PersistentDataContainer.class, (q, n, b) -> false);
        case "sendMessage" -> {
            told.add((Component) a[0]);
            yield null;
        }
        default -> throw new AssertionError("unexpected call on the player: " + m.getName());
    });

    /** He is a {@code classId} of {@code element} with {@code ultimate} and {@code left} equipped, everything full. */
    private void as(String classId, String element, String ultimate, String left, String right) {
        told.clear();
        handed.clear();
        AbilityRegistry abilities = new AbilityLoader(quiet).loadAll(new File(CONTENT, "abilities"));
        var fragments = new FragmentLoader(quiet, s -> true).loadAll(new File(CONTENT, "fragments"));
        var aspects = new AspectLoader(quiet).loadAll(new File(CONTENT, "aspects"));
        var pools = new PoolLoader(quiet).loadAll(new File(CONTENT, "builds"), id -> abilities.find(id).isPresent(),
                id -> fragments.find(id).isPresent(), id -> aspects.find(id).map(AspectDefinition::target),
                id -> fragments.find(id).map(FragmentDefinition::target));
        CellLoadout saved = CellLoadout.empty(classId, element).withUltimate(ultimate).withActive(0, left).withActive(1, right);
        BuildService builds = new BuildService(standIn(BuildRepository.class, (p, m, a) ->
                CompletableFuture.completedFuture(Optional.of(PlayerBuild.empty(HIM).with(saved)))), quiet);
        builds.onJoin(HIM);
        PlayerProfile profile = PlayerProfile.fresh(HIM).withCell(classId, element);
        profiles = new ProfileService(standIn(PlayerRepository.class, (p, m, a) ->
                CompletableFuture.completedFuture(Optional.of(profile))), quiet, () -> 1L);
        profiles.onJoin(HIM);
        Keys keys = new Keys(standIn(Plugin.class, (p, m, a) ->
                m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));
        Scheduler scheduler = standIn(Scheduler.class, (p, m, a) -> {
            if (!m.getName().equals("onRegion")) throw new AssertionError("unexpected: " + m.getName());
            handed.add((Runnable) a[1]);
            return null;
        });
        adapters = new AdapterContext(scheduler, keys, null, null, null, null, quiet, new CombatantStats(), 0.0, null, null, null,
                null, new Stones(keys, pools, abilities, builds, fragments, aspects), () -> false, null, null);
        cooldowns = new CooldownTracker(() -> 1000L);
        pool = new ResourcePool(() -> 1000L, 100, 0.0);
        service = new AbilityService(abilities, cooldowns, pool);
    }

    private int cast(String ability) {
        return RpgCommand.cast(him, ability, service, adapters, profiles);
    }

    private List<String> lines() {
        return told.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    private void refusedUncharged(String ability, String resource, String line) {
        double before = pool.current(HIM, resource);
        assertTrue(before > 0, "CONTROL: he has some " + resource + " to lose");
        told.clear();
        assertEquals(0, cast(ability), ability);
        assertEquals(List.of(line), lines(), "one line");
        assertEquals(NamedTextColor.YELLOW, told.getFirst().color());
        assertEquals(before, pool.current(HIM, resource), ability + ": nothing spent");
        assertTrue(cooldowns.isReady(HIM, ability), ability + ": no cooldown started");
        assertEquals(0, handed.size(), ability + ": the engine is never handed it");
    }

    @Test
    void aStoneOnlyAbilityIsRefusedBeforeAnythingIsCharged_forAPlayerAndForADev() {
        for (boolean asDev : new boolean[] {false, true}) {
            dev = asDev;
            as("ranger", "fire", "solar_flare", "recall", "gunslinger");
            refusedUncharged("gunslinger", "mana", "Gunslinger is cast with the Ability Stone.");
            as("summoner", "fire", "placeholder_ultimate_fire", "levitate", "placeholder_active_a_fire");
            refusedUncharged("levitate", "mana", "Levitate is cast with the Ability Stone.");
            as("melee", "fire", "solar_divergence", "sunder", "active_placeholder_melee");
            refusedUncharged("solar_divergence", "strength", "Solar Divergence is cast with the Ability Stone.");
        }
    }

    /** Waiting out a cooldown the stone started would not let the command cast it, so it is not told to wait. */
    @Test
    void onCooldownFromTheStone_heIsStillToldToUseTheStone() {
        as("ranger", "fire", "solar_flare", "recall", "gunslinger");
        cooldowns.trigger(HIM, "gunslinger", 600);
        assertEquals(0, cast("gunslinger"));
        assertEquals(List.of("Gunslinger is cast with the Ability Stone."), lines());
        assertEquals(600, cooldowns.ticksRemaining(HIM, "gunslinger"), "and it is left as it was");
    }

    @Test
    void anUnknownIdAndAnAbilityHeHasNotEquippedAreRefusedAsBefore() {
        as("ranger", "fire", "solar_flare", "recall", "solar_lance");
        assertEquals(0, cast("gunslinger"));
        assertEquals(0, cast("no_such_thing"));
        assertEquals(List.of("gunslinger is not in your loadout.", "Unknown ability: no_such_thing"), lines());
        profiles.onQuit(HIM);
        told.clear();
        assertEquals(0, cast("gunslinger"));
        assertEquals(1, told.size());
        assertTrue(!lines().getFirst().contains("Ability Stone"), "no profile: the older refusal comes first, " + lines());
    }

    @Test
    void anAbilityTheEngineRunsIsChargedAndHandedOverAsBefore() {
        as("ranger", "fire", "solar_flare", "recall", "gunslinger");
        assertEquals(1, cast("recall"));
        assertEquals(List.of("Cast Recall"), lines());
        assertEquals(65.0, pool.current(HIM, "mana"), "35 mana");
        assertEquals(360, cooldowns.ticksRemaining(HIM, "recall"));
        assertEquals(1, handed.size(), "one hand-off to the region the engine runs on");

        assertEquals(0, cast("recall"));
        assertEquals("On cooldown for 18.0s", lines().getLast());

        dev = true;
        as("ranger", "fire", "solar_flare", "recall", "gunslinger");
        assertEquals(1, cast("recall"));
        assertEquals(100.0, pool.current(HIM, "mana"), "a dev's costs nothing");
        assertTrue(cooldowns.isReady(HIM, "recall"));
        assertEquals(1, handed.size());
    }

    /** The three the engine also refuses are a weapon trigger's; no shipped ability carries one, so the command never meets one. */
    @Test
    void noShippedAbilityCarriesAWeaponTriggersCast() {
        var all = new AbilityLoader(quiet).loadAll(new File(CONTENT, "abilities")).all();
        assertEquals(List.of(), all.stream().filter(a -> a.cast() instanceof CastSpec.Summon || a.cast() instanceof CastSpec.DirectSummon
                || a.cast() instanceof CastSpec.Pounce).map(a -> a.id()).toList());
        assertEquals(List.of("gunslinger", "levitate", "solar_divergence"),
                all.stream().filter(a -> CastSpec.stoneOnly(a.cast())).map(a -> a.id()).sorted().toList());
    }
}
