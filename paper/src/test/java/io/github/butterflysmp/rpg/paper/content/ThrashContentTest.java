package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.AspectApplication;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.AspectRegistry;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SHIPPED THRASH (the seat's U5, 2026-11-29), loaded and checked against the SHIPPED pools and abilities, the plugin's
 * order: it survives the pool check (Sunder is in the Undead Melee's merged pool), and its two declared fields carry
 * Ben's words onto Sunder.
 */
class ThrashContentTest {

    private final List<String> warnings = new ArrayList<>();

    private Logger log() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    private static File content(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    @Test
    void thrashLoads_survivesThePools_andCarriesBensWordsOntoSunder() {
        Logger log = log();
        AbilityRegistry abilities = new AbilityLoader(log).loadAll(content("abilities"));
        AspectRegistry parsed = new AspectLoader(log).loadAll(content("aspects"));
        var fragments = new FragmentLoader(log, name -> true).loadAll(content("fragments"));
        PoolRegistry pools = new PoolLoader(log).loadAll(content("builds"), id -> abilities.find(id).isPresent(),
                id -> fragments.find(id).isPresent(), id -> parsed.find(id).map(AspectDefinition::target),
                id -> fragments.find(id).map(f -> f.target()));
        AspectRegistry kept = new AspectLoader(log).checkAgainstPools(parsed, pools, abilities::find, s -> true);
        assertTrue(warnings.isEmpty(), warnings.toString());
        AspectDefinition thrash = kept.find("thrash").orElseThrow(() -> new AssertionError(warnings.toString()));

        assertEquals("sunder", thrash.target(), "Ben: \"For Sunder\"");
        assertEquals(new ResourceCost("souls", 20), thrash.replaceCost(), "Ben: \"Changes the cost to 20 souls\"");
        assertEquals(new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(200, "undead"))), thrash.addOnLand().get(0),
                "Ben: \"a mini explosion dealing 200 Damage\"; radius 3.0 SEAT PLACEHOLDER");

        var sunder = abilities.find("sunder").orElseThrow();
        var derived = AspectApplication.deriveUncached(sunder, List.of(thrash));
        var ownLanding = ((CastSpec.Dash) sunder.cast()).onLand();
        var landing = assertInstanceOf(CastSpec.Dash.class, derived.cast()).onLand();
        assertEquals(ownLanding, landing.subList(0, ownLanding.size()), "Ben: \"On Top\": Sunder's own landing first");
        assertEquals(ownLanding.size() + 2, landing.size(), "the burst and its visual appended");
        assertEquals(new ResourceCost("mana", 30), sunder.cost(), "without Thrash: Sunder's own 30 mana");
    }
}
