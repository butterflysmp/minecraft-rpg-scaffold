import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.combat.ManaArrival;
import io.github.butterflysmp.rpg.core.combat.ManaTransition;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthArrival;
import io.github.butterflysmp.rpg.core.combat.stat.HeartScale;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.storage.FilePlayerRepository;
import io.github.butterflysmp.rpg.storage.PlayerProfile;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/**
 * GATE-login-mana's numbers, EXECUTED on this branch's core and storage classes, from a COPY of his files.
 * args: <players dir copy> <V to stage, or "-" to read the file as is>
 */
public class GATE_login_mana_numbers {
    public static void main(String[] args) throws Exception {
        UUID him = UUID.fromString("b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5");
        FilePlayerRepository repo = new FilePlayerRepository(Path.of(args[0]), Runnable::run);
        PlayerProfile p = repo.load(him).join().orElseThrow();
        System.out.println("loaded lifetimeXp=" + p.lifetimeXp() + " savedHealth=" + p.savedHealth() + " savedMana=" + p.savedMana());

        // The pool exactly as RpgPlugin resolves it: MAX_MANA 100 + his max-mana stat; MANA_PER_TICK + ManaRegen of his bonus.
        final double MAX_MANA = 100.0;
        final double MANA_PER_TICK = MAX_MANA / (100 * 20);
        CombatantStats stats = new CombatantStats();
        long[] tick = {1000};
        ResourcePool pool = new ResourcePool(() -> tick[0], (o, r) -> MAX_MANA + stats.maxManaBonusValue(o),
                (o, r) -> MANA_PER_TICK + io.github.butterflysmp.rpg.core.combat.ManaRegen.perTick(stats.manaRegenBonusValue(o)));

        stats.register(him, CombatantStats.DEFAULT_PLAYER_BASE, true);
        double registered = pool.current(him, "mana");
        LevelBonus level = LevelBonus.forLifetimeXp(p.lifetimeXp());
        stats.reconcileMaxModifiers(him, level.sources(AccessoryStat.MAX_HEALTH));
        // His max-mana sources, from the files: no worn armour (no Mana Bank), no accessories, no mage/fire cell (no
        // fragments); LevelBonus's MAX_MANA and MANA_REGEN are each printed so their emptiness is read, not assumed.
        Map<String, Double> maxMana = level.sources(AccessoryStat.MAX_MANA);
        Map<String, Double> manaRegen = level.sources(AccessoryStat.MANA_REGEN);
        System.out.println("level MAX_HEALTH=" + level.sources(AccessoryStat.MAX_HEALTH) + " MAX_MANA=" + maxMana
                + " MANA_REGEN=" + manaRegen);
        ManaTransition.reconcile(stats, pool, him, "mana", maxMana, manaRegen);
        double mMana = pool.max(him, "mana");
        double mHealth = stats.max(him);
        double now = pool.current(him, "mana");
        System.out.println("registered=" + registered + " M_mana=" + mMana + " base=" + MAX_MANA + " M_health=" + mHealth
                + " rate/tick=" + pool.regen(him, "mana"));

        double v = args[1].equals("-") ? Double.NaN : Double.parseDouble(args[1]);
        java.util.OptionalDouble target = Double.isNaN(v) ? p.savedMana() : java.util.OptionalDouble.of(v);
        double result = ManaArrival.resolve(target, mMana, registered, now);
        System.out.println(ManaArrival.line("BaronVonYeetus", HealthArrival.Cause.JOIN, target, mMana,
                ManaArrival.net(registered, now, mMana), result, 0));
        double health = HealthArrival.arrival(p.savedHealth(), mHealth, 0.0);
        System.out.println("health arrival (no key)=" + health + " hearts=" + HeartScale.heartCount(mHealth)
                + " filled*2=" + HeartScale.filledHearts(health, mHealth) * 2);

        // THE SAVE AT HIS STOP: the pool restored at ta, read at ts = ta + k ticks; the line's figure, for each k.
        pool.setCurrent(him, "mana", result);
        StringBuilder grid = new StringBuilder("S(k):");
        long ta = tick[0];
        for (long k : new long[]{0, 1, 20, 200, 799, 800, 801, 1032, 2000}) {
            tick[0] = ta + k;
            grid.append(" k=").append(k).append("->").append(HealthArrival.fmt(pool.current(him, "mana")));
        }
        System.out.println(grid);
    }
}
