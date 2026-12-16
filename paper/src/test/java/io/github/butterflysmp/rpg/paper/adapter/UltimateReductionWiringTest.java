package io.github.butterflysmp.rpg.paper.adapter;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE MELEE ULTIMATE'S REDUCTION, ITS SEAM, read from the source (the seat's groundwork brief, 2026-12-15, A1, A3, A5, A7,
 * A8). The seam needs a live player and a server, which no unit test here has: the RULE is core's {@code DamageReduction}
 * (DamageReductionTest, the worked row included), the ORDER and the WIRING are pinned here, SoulBondWiringTest's way.
 */
class UltimateReductionWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space (SoulBondWiringTest's flat). */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static String flat(String... parts) throws IOException {
        return flat(PAPER.resolve(Path.of("", parts)));
    }

    private static String body(String code, String head) {
        int at = code.indexOf(head);
        assertTrue(at >= 0, "not found: " + head);
        int depth = 0;
        for (int i = code.indexOf('{', at); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(at, i + 1);
        }
        throw new AssertionError("unbalanced: " + head);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    /** Every main Java file of the paper module, flattened. */
    private static String allMain() throws IOException {
        StringBuilder all = new StringBuilder();
        try (Stream<Path> files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) all.append(flat(p)).append('\n');
        }
        return all.toString();
    }

    private static final String CUT = "amount = io.github.butterflysmp.rpg.core.combat.DamageReduction.cut(live.getAsDouble(), sort, origin, in);";

    /**
     * A5: in applyNow, after the sides guard and the mob-only gates, and BEFORE Soul Bond's redirect and the store. Once.
     * The shield's exchange runs upstream in the listener, so "after the shield" holds by construction.
     */
    @Test
    void a5_theCutIsAfterTheSidesGuardAndBeforeSoulBondsRedirectAndTheStore() throws IOException {
        String now = body(flat("adapter", "BukkitCombatant.java"), "private DamageOutcome applyNow(");
        int guard = now.indexOf("if (refusedBySides(sourceId, attackerSide, \"damage\")) return null;");
        int mageGate = now.indexOf("if (ctx.gate().refuses(entity.getUniqueId(), amount,");
        int cut = now.indexOf(CUT);
        int redirect = now.indexOf("takenByBond(rider, attackerSide, amount, sourceId, crit, defense, element, accrual, voidTick)");
        int store = now.indexOf("outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,");
        assertTrue(guard > 0 && mageGate > guard && cut > mageGate && redirect > cut && store > redirect,
                "guard, gates, cut, redirect, store: " + guard + " " + mageGate + " " + cut + " " + redirect + " " + store);
        assertEquals(1, count(now, "DamageReduction.cut("), "one cut");
        assertEquals(1, count(allMain(), "DamageReduction.cut("), "and no other in the module");
    }

    /** A1: the cut reads Soul Bond's own sort, with the same arguments the redirect gives it, and only for a player. */
    @Test
    void a1_theCutReadsSoulBondsSort_andHisLiveReduction() throws IOException {
        String now = body(flat("adapter", "BukkitCombatant.java"), "private DamageOutcome applyNow(");
        String[] order = {
                "if (entity instanceof Player victim) {",
                "java.util.OptionalDouble live = ctx.reductions().live(victim.getUniqueId());",
                "if (live.isPresent()) {",
                "io.github.butterflysmp.rpg.core.summon.SoulBond.classify( voidTick, CombatSides.attackerOf(attackerSide,"
                        + " () -> CombatSides.ofSource(sourceId, ctx.keys())), victim.getUniqueId().equals(sourceId), sourceId == null);",
                "if (io.github.butterflysmp.rpg.core.combat.DamageReduction.cuts(sort, origin)) {",
                "double in = amount;",
                CUT,
                // A8: one line per cut hit, under the existing trace switch, no tick
                "if (ctx.mobTrace().getAsBoolean()) {",
                "ctx.log().info(io.github.butterflysmp.rpg.core.combat.DamageReduction.traceLine( victim.getName(), sort, in, amount));"};
        int at = 0;
        for (String step : order) {
            int i = now.indexOf(step, at);
            assertTrue(i >= at, "in order, after " + at + ": " + step + "\n" + now);
            at = i;
        }
        assertEquals(1, count(now, "DamageReduction.traceLine("), "A8: one trace site");
    }

    /** A3: the Storm declares its origin; since R8 (2026-12-15) the powered kill does too, and nothing else in the module. */
    @Test
    void a3_theStormAndThePoweredKillAloneAreDeclaredEnvironmental_andTheAdapterCarriesTheOriginToTheSeam() throws IOException {
        String strike = body(flat("fight", "BukkitFightPort.java"), "public void damage(UUID player, double amount)");
        assertTrue(strike.contains("amount, player, CritState.NORMAL, DefenseRule.APPLIES,"
                + " io.github.butterflysmp.rpg.core.combat.HitOrigin.DECLARED_ENVIRONMENT);"), strike);
        // R8 (Solar Divergence part 2, 2026-12-15): the fight's powered kill is declared too. Was 1, "the Storm, and nothing else".
        String kill = body(flat("fight", "FightInstance.java"), "private void killParticipants(RingFixture ring)");
        assertTrue(kill.contains("io.github.butterflysmp.rpg.core.combat.DefenseRule.BYPASSED,"
                + " io.github.butterflysmp.rpg.core.combat.HitOrigin.DECLARED_ENVIRONMENT);"), kill);
        assertEquals(2, count(allMain(), "HitOrigin.DECLARED_ENVIRONMENT"), "the Storm and the powered kill, and nothing else");
        String cond = body(flat("adapter", "BukkitCombatant.java"), "@Override public void applyDamageIf(");
        assertTrue(cond.contains("HitOrigin origin) {")
                && cond.contains("applyNow(null, amount, sourceId, crit, defense, null, HitAccrual.weapon(), origin, false);"), cond);
        assertEquals(1, count(flat("adapter", "BukkitCombatant.java"), "@Override public void applyDamageIf("),
                "one override: the six-argument form is core's default, which passes SORTED");
    }

    /** A7: his reduction is closed on his quit and on his death (a fight's DOWN passes through the same handler). */
    @Test
    void a7_theStateIsClearedOnQuitAndOnDeath() throws IOException {
        String listeners = flat("listener", "RpgListeners.java");
        assertEquals(1, count(body(listeners, "public void onQuit(PlayerQuitEvent event)"), "adapters.reductions().close(playerId);"));
        assertEquals(1, count(body(listeners, "public void onPlayerDeath(PlayerDeathEvent event)"),
                "adapters.reductions().close(event.getPlayer().getUniqueId());"));
    }

    /** A7: NOTHING OPENS IT IN PLAY IN THIS PR. The door exists; no main code calls it. */
    @Test
    void a7_nothingOpensAReductionYet() throws IOException {
        assertEquals(0, count(allMain(), "openUltimate("));
        // CONTROL: the needle sees a call when there is one.
        assertEquals(1, count("adapters.reductions().openUltimate(id);", "openUltimate("));
    }

    /** A6: the plugin binds the fraction melee.yml carries, read through the pool loader, and binds nothing else. */
    @Test
    void a6_thePluginBindsMeleeYmlsFraction() throws IOException {
        String plugin = flat("RpgPlugin.java");
        assertEquals(1, count(plugin, "this.meleeUltimateReduction = poolLoader.meleeUltimateDamageReduction();"));
        assertEquals(1, count(plugin, "adapters.reductions().bindUltimate(meleeUltimateReduction);"));
        assertEquals(1, count(allMain(), "bindUltimate("), "one binding");
    }

    /** B1's wiring: the Strength check runs after the pools load, and a refusal reloads the pools against what is left. */
    @Test
    void b1_thePluginChecksStrengthCostsAfterThePoolsAndReloadsThemOnARefusal() throws IOException {
        String plugin = flat("RpgPlugin.java");
        int first = plugin.indexOf("this.pools = loadPools.get();");
        int check = plugin.indexOf("AbilityRegistry strengthChecked = new AbilityLoader(getLogger()).refuseStrengthOutsideMelee(abilities, pools);");
        int again = plugin.indexOf("if (strengthChecked != abilities) { this.abilities = strengthChecked; this.pools = loadPools.get(); }");
        int aspects = plugin.indexOf("this.aspects = aspectLoader.checkAgainstPools(parsedAspects, pools,");
        assertTrue(first > 0 && check > first && again > check && aspects > again,
                "pools, check, reload, then the aspects: " + first + " " + check + " " + again + " " + aspects);
    }
}
