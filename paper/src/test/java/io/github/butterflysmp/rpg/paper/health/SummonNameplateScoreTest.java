package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Blaze;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BEN'S BUG REPORT, 2026-12-20: <i>"Blaze Lantern summoned in the nether has the 200 gs in it's name"</i>.
 *
 * <p><b>EXECUTED:</b> the real {@code MobNameplateManager.scoringOf}, the seed's one score decision, on FAKE BODIES
 * (proxies, as {@code CombatSidesTest} stubs entities) with a map-backed data container and a real {@link SummonStore}.
 * A summon's body is placed in the store BEFORE the add, with no {@code summonOwner} tag yet
 * ({@code SummonService.spawn}'s pre-spawn consumer; the tag is written after the add): that is the state the add-time
 * seed meets. Both hostile summon kinds are pinned by name: the Blaze Lantern's {@code blaze} in the Nether, and the
 * Voidren set's Eye, a {@code guardian}, in the End. A wild body of the same type in the same dimension is the control.
 *
 * <p><b>SOURCE SCAN, and why:</b> the rest of the seed (its health and attack, and {@code onMobAppear}'s plate) reads
 * {@code Attribute.MAX_HEALTH}, whose class cannot initialise without a server ("No RegistryAccess implementation
 * found", EXECUTED on this branch's first harness). So the joint from {@code scoringOf} to the plate and to the scaling is
 * read from the source, each bounded by its method's own body (from its declaration to the next member's).
 */
class SummonNameplateScoreTest {

    private final Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
            new Class<?>[]{Plugin.class}, (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));
    private final SummonStore store = new SummonStore();
    private final MobNameplateManager manager = manager();

    private MobNameplateManager manager() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        NameplateSender sender = (viewer, entityId, name, visible) -> { };
        MobNameplateManager m = new MobNameplateManager(null, sender, keys, new MobRegistry(), log);
        m.bind(new CombatantStats());
        m.bindSummons(store);
        return m;
    }

    private static World world(World.Environment environment) {
        World[] self = new World[1];
        self[0] = (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class}, (p, m, a) -> switch (m.getName()) {
            case "getEnvironment" -> environment;
            case "getSpawnLocation" -> new Location(self[0], 0, 64, 0);
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == a[0];
            default -> null;
        });
        return self[0];
    }

    /** A living body of {@code type}: its own id, a map-backed data container, standing 40 blocks out from the origin. */
    private static <T extends LivingEntity> T body(Class<T> type, UUID id, World world, Map<NamespacedKey, Object> data) {
        PersistentDataContainer pdc = (PersistentDataContainer) Proxy.newProxyInstance(
                PersistentDataContainer.class.getClassLoader(), new Class<?>[]{PersistentDataContainer.class}, (p, m, a) -> switch (m.getName()) {
                    case "has" -> data.containsKey((NamespacedKey) a[0]);
                    case "get" -> data.get((NamespacedKey) a[0]);
                    case "set" -> data.put((NamespacedKey) a[0], a[2]);
                    default -> null;
                });
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> switch (m.getName()) {
            case "getPersistentDataContainer" -> pdc;
            case "getUniqueId" -> id;
            case "getWorld" -> world;
            case "getLocation" -> new Location(world, 40, 70, 40);
            case "hashCode" -> id.hashCode();
            case "equals" -> p == a[0];
            default -> m.getReturnType() == boolean.class ? false
                    : m.getReturnType() == double.class ? 0.0
                    : m.getReturnType() == int.class ? 0 : null;
        }));
    }

    /** What SummonService.spawn's pre-spawn consumer leaves before the add: the store owns the body. */
    private void placeSummon(UUID body, String summonId) {
        store.place(new SummonStore.Summon(UUID.randomUUID(), "w", body, summonId, 100, 160, 30, 30, "fire"));
    }

    private void assertUnscored(MobNameplateManager.Scoring scoring, Map<NamespacedKey, Object> data, String who) {
        assertFalse(scoring.scored(), who + ": not scored");
        assertEquals(OptionalInt.empty(), scoring.score(), who + ": no score, so its plate's base name is the bare name");
        assertEquals("summon", scoring.source(), who + ": its MOBSEED source");
        assertFalse(data.containsKey(keys.mobGearScore), who + ": no mob gear score is written to its body");
    }

    @Test
    void theBlazeLanternsBlazeInTheNetherIsNotScored() {
        UUID id = UUID.randomUUID();
        Map<NamespacedKey, Object> data = new HashMap<>();
        Blaze blaze = body(Blaze.class, id, world(World.Environment.NETHER), data);
        placeSummon(id, "blaze_lantern_blaze");

        // the add-time seed: the store owns it, and the summonOwner tag is not written yet
        assertFalse(data.containsKey(keys.summonOwner), "the fixture: no tag at the add");
        assertUnscored(manager.scoringOf(blaze), data, "the Blaze Lantern's blaze");
    }

    @Test
    void theVoidrenEyesGuardianInTheEndIsNotScored() {
        UUID id = UUID.randomUUID();
        Map<NamespacedKey, Object> data = new HashMap<>();
        Guardian eye = body(Guardian.class, id, world(World.Environment.THE_END), data);
        placeSummon(id, "voidren_eye_guardian");

        assertUnscored(manager.scoringOf(eye), data, "the Voidren Eye's guardian");
    }

    /** Any LATER seed of the same body (the melee rider's, /rpg mobdamage's, a re-appear), once it is tagged: none either. */
    @Test
    void aLaterSeedOfTheTaggedSummonStillGivesItNoScore() {
        UUID id = UUID.randomUUID();
        Map<NamespacedKey, Object> data = new HashMap<>();
        Blaze blaze = body(Blaze.class, id, world(World.Environment.NETHER), data);
        placeSummon(id, "blaze_lantern_blaze");
        assertUnscored(manager.scoringOf(blaze), data, "at the add");
        data.put(keys.summonOwner, UUID.randomUUID().toString());   // SummonService writes the tag AFTER the add

        assertUnscored(manager.scoringOf(blaze), data, "a later seed");
        assertUnscored(manager.scoringOf(blaze), data, "and the one after");
    }

    /** N4, the control: a WILD blaze in the Nether is still rolled, stored and shown at 200; the next seed reads it back. */
    @Test
    void aWildBlazeInTheNetherIsStillScored() {
        UUID id = UUID.randomUUID();
        Map<NamespacedKey, Object> data = new HashMap<>();
        Blaze blaze = body(Blaze.class, id, world(World.Environment.NETHER), data);

        MobNameplateManager.Scoring first = manager.scoringOf(blaze);
        assertEquals(new MobNameplateManager.Scoring(true, OptionalInt.of(200), "rolled"), first);
        assertEquals(200, data.get(keys.mobGearScore), "and stored on its body");
        assertEquals(new MobNameplateManager.Scoring(true, OptionalInt.of(200), "stored"), manager.scoringOf(blaze),
                "a later seed reads it back (M5)");
    }

    /** N4, the control: a WILD guardian in the End (within 1,000 blocks of the origin: 300) is still scored. */
    @Test
    void aWildGuardianInTheEndIsStillScored() {
        UUID id = UUID.randomUUID();
        Map<NamespacedKey, Object> data = new HashMap<>();
        Guardian guardian = body(Guardian.class, id, world(World.Environment.THE_END), data);

        assertEquals(new MobNameplateManager.Scoring(true, OptionalInt.of(300), "rolled"), manager.scoringOf(guardian));
        assertEquals(300, data.get(keys.mobGearScore), "and stored on its body");
        assertTrue(store.all().isEmpty(), "the control: the store owns nothing in this test");
    }

    // ------------------------------------------------------------------------------------------------ the joints, read

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The code lines of one member's body: from the line holding {@code start} up to the line holding {@code next}. */
    private static String body(String start, String next) throws IOException {
        String src = Files.readString(MAIN.resolve(Path.of("health", "MobNameplateManager.java")), StandardCharsets.UTF_8);
        int from = src.indexOf(start);
        int to = src.indexOf(next, from + 1);
        assertTrue(from >= 0 && to > from, "bounded: " + start + " .. " + next + " (" + from + ", " + to + ")");
        return src.substring(from, to).lines()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .reduce("", (a, b) -> a + b.trim() + "\n");
    }

    @Test
    void theSeedTakesItsScoreFromScoringOfAndScalesByItsVerdict() throws IOException {
        String seed = body("private Seeded seed(LivingEntity mob) {", "record Scoring(boolean scored, OptionalInt score, String source) {}");
        assertEquals(1, count(seed, "scoringOf(mob)"), seed);
        assertTrue(seed.contains("Scoring scoring = scoringOf(mob);\nOptionalInt score = scoring.score();\n"
                + "String source = scoring.source();\n"), "the score and source are scoringOf's");
        assertTrue(seed.contains("MobScaling.maxHealth(base, custom, scoring.scored(), score.orElse(0));"), "health");
        assertTrue(seed.contains("MobScaling.attackDamage(attackDamageOf(mob), custom, scoring.scored(), score.orElse(0));"),
                "attack");
        assertFalse(seed.contains("isHostile"), "the seed no longer asks hostility for itself");
        assertTrue(seed.contains("return new Seeded(state, score, source);"), "the seed hands scoringOf's score onward");
    }

    @Test
    void thePlateIsBuiltFromTheSeedsScore() throws IOException {
        String appear = body("public void onMobAppear(LivingEntity mob) {", "public boolean toggleTrace() {");
        assertTrue(appear.contains("Seeded seeded = seed(mob);"), appear);
        assertTrue(appear.contains("NameplateText.nameWithScore(seeded.gearScore(), mob.name())"), appear);
    }

    /** The store is bound after the AdapterContext that builds it, and before any listener or the loaded-mob sweep seeds. */
    @Test
    void theStoreIsBoundBeforeAnythingCanSeed() throws IOException {
        String plugin = Files.readString(MAIN.resolve("RpgPlugin.java"), StandardCharsets.UTF_8);
        int built = plugin.indexOf("this.adapters = new AdapterContext(");
        int bound = plugin.indexOf("this.nameplates.bindSummons(adapters.summons());");
        int events = plugin.indexOf("getServer().getPluginManager().registerEvents(listeners, this);");
        int sweep = plugin.indexOf("nameplates.onMobAppear(mob);");
        assertEquals(bound, plugin.lastIndexOf("this.nameplates.bindSummons(adapters.summons());"), "bound once");
        assertTrue(built > 0 && bound > built && events > bound && sweep > bound,
                "built " + built + " < bound " + bound + " < registerEvents " + events + ", sweep " + sweep);
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
