package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantCurve;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.QuiverRefill;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.OnlinePlayerTaskTarget;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.nexus.NexusMirror;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * THE PASS THAT REFILLS EVERY ONLINE PLAYER'S QUIVER (u8/e-bow-refill, 2026-12-23), once a tick, each on his own thread.
 * Ben: <i>"The quiver refills itself: 2 arrows a second." "The quiver does not refill while I am drawing a bow." "The quiver
 * refills whatever I am holding." "Deft Hands only counts while that bow is in my hand." "The quiver never holds more than its
 * size. Taking off Expanded Quiver leggings removes the extra arrows at once."</i>
 *
 * <p>MODELLED ON {@code HealthRegenSystem}: one {@link RepeatingTask} a player on {@link OnlinePlayerTaskTarget}, so it runs
 * from his join to his quit in every game mode, and a death does not end it. A join and a respawn ALWAYS replace his loop,
 * so he never has two (two would refill at double the rate). This class reads his hands and redraws the Nexus slot; the
 * arithmetic and the order of the rules are core's ({@link QuiverRefill}), and the store is {@link PlayerQuivers}.
 *
 * <p><b>"AT ONCE" IS ABOUT 0.3 SECONDS.</b> Taking the leggings off changes his capacity at the next gear reconcile, at most 5
 * ticks later ({@code PlayerHealthSystem.RECONCILE_PERIOD_TICKS}), and this pass removes the extra arrows by its next tick:
 * at most about 6 ticks (the seat's R3).
 *
 * <p><b>THE HAZARD.</b> After a join or a respawn his capacity reads the bare 24 for up to 5 ticks, whatever he wears. This
 * pass neither clamps nor refills until it is ready ({@code PlayerQuivers.readyCapacity}; {@code PlayerQuiver}'s header).
 *
 * <p><b>FOLIA.</b> It runs on each player's own entity scheduler, which is where his inventory may be read and written, so it
 * needs no change there. The tick it prints is {@code Bukkit.getCurrentTick}, which Folia counts per region: the refill does
 * not use it (it counts its own calls), only the log lines do.
 */
public final class QuiverRefillSystem {

    /** Every tick: {@link QuiverRefill}'s credit is a tick's, and a rate of r is r arrows in 20 of them. */
    static final int REFILL_PERIOD_TICKS = 1;

    private final Scheduler scheduler;
    private final AdapterContext adapters;
    private final Map<UUID, TaskHandle> tasks = new ConcurrentHashMap<>();

    public QuiverRefillSystem(Scheduler scheduler, AdapterContext adapters) {
        this.scheduler = scheduler;
        this.adapters = adapters;
    }

    public void onJoin(Player player) {
        start(player);
    }

    /** Replaces his loop, running or not, as {@code HealthRegenSystem.onRespawn} does. His quiver is not touched. */
    public void onRespawn(Player player) {
        start(player);
    }

    /** Ends his loop. BEFORE {@code PlayerQuivers.onQuit}, so no later step can seed him again. */
    public void onQuit(UUID playerId) {
        TaskHandle task = tasks.remove(playerId);
        if (task != null) task.cancel();
    }

    /** The old handle is removed and cancelled FIRST, and only then is the new one put: {@code HealthRegenSystem.start}. */
    private void start(Player player) {
        UUID id = player.getUniqueId();
        TaskHandle old = tasks.remove(id);
        if (old != null) old.cancel();
        TaskHandle task = RepeatingTask.start(new OnlinePlayerTaskTarget(player, scheduler, adapters.log()),
                REFILL_PERIOD_TICKS, "quiver-refill", () -> {
                    step(player);
                    return true;   // never done: runs until he quits
                }, () -> tasks.remove(id));
        tasks.put(id, task);
    }

    private void step(Player player) {
        QuiverRefill.Change change = adapters.quivers().refill(player.getUniqueId(), player.getName(),
                Bukkit.getCurrentTick(), () -> drawing(player), () -> rate(player, adapters));
        // B8: the Nexus slot shows the count, so it is redrawn when the count moved, and not otherwise.
        if (change != QuiverRefill.Change.NONE) NexusMirror.redraw(player, adapters);
    }

    /**
     * IS HE DRAWING ONE OF OUR BOWS NOW, in either hand? READ (the 26.3 server jar): {@code CraftLivingEntity.hasActiveItem}
     * is {@code LivingEntity.isUsingItem}, true from the tick {@code BowItem.use} starts the draw until the release, a slot
     * change or {@code clearActiveItem}, and it stays true when a full draw is held (the Plume). A slingshot's wind-up, a
     * shield and food are active items too, so the item is asked whether it is a bow.
     */
    private boolean drawing(Player player) {
        return player.hasActiveItem() && isBow(definition(player.getActiveItem()).orElse(null));
    }

    /** B3's decision about the active item: a bow of ours, and nothing else. */
    static boolean isBow(WeaponDefinition weapon) {
        return weapon != null && weapon.roundStore().players();
    }

    /** HIS RATE NOW, in arrows a second, read from his MAIN hand. The stats sheet prints this same number. */
    public static int rate(Player player, AdapterContext adapters) {
        ItemStack held = player.getInventory().getItemInMainHand();
        WeaponDefinition weapon = WeaponItems.weaponId(held, adapters.keys()).flatMap(adapters.weapons()::find).orElse(null);
        return isBow(weapon) ? rate(weapon, EnchantItems.read(held, adapters.keys()), adapters.enchants())
                : QuiverRefill.rate(0);
    }

    /**
     * B4's decision: the base, plus {@code bow_refill_by_level} of the active Deft Hands on {@code mainHand} WHEN THAT IS A BOW.
     * Deft Hands on a crossbow adds nothing here (it shortens the crossbow's reload, as before), and neither does a bow that
     * is not in his main hand, because only the main hand is passed.
     */
    static int rate(WeaponDefinition mainHand, EnchantState enchants, EnchantRegistry registry) {
        if (!isBow(mainHand) || enchants == null) return QuiverRefill.rate(0);
        int bonus = 0;
        for (var active : enchants.effective()) {
            EnchantDefinition definition = registry.find(active.enchantId()).orElse(null);
            if (definition == null || definition.effect() != EnchantEffect.RELOAD_TIME
                    || definition.bowRefillByLevel().isEmpty()) continue;
            bonus += (int) EnchantCurve.valueAt(definition.bowRefillByLevel(), active.level());
        }
        return QuiverRefill.rate(bonus);
    }

    private Optional<WeaponDefinition> definition(ItemStack item) {
        return WeaponItems.weaponId(item, adapters.keys()).flatMap(adapters.weapons()::find);
    }
}
