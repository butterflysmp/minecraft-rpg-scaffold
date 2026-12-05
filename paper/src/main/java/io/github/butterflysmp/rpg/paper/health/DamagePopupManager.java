package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.paper.content.ElementDefinition;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.core.combat.stat.HealthListener;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.concurrent.ThreadLocalRandom;

/**
 * The THIRD display on the {@link HealthChange} seam (after the heart bar and the mob nameplate): a
 * floating damage number shown to the DEALER only, over the target, for ~0.75s, as a fake client-side
 * TEXT_DISPLAY. It reads everything it needs off the seam event, so unlike the nameplate it needs no
 * store binding and no mob-lifecycle hooks -- it is a pure {@link HealthListener}.
 *
 * Threading: {@code onChange} runs synchronously on the TARGET entity's owning thread (applyDamage ->
 * onEntity(target) -> stats.damage -> onChange), so reading the target's {@link Location} here is legal.
 * The dealer is only a UUID and may live on another thread, but PacketEvents sends are thread-agnostic
 * (only Bukkit-world reads are thread-bound), and the destroy is scheduled on the dealer's own thread.
 */
public final class DamagePopupManager implements HealthListener {

    /** How long a number lives before it is destroyed. ~0.75s at 20 tps. */
    static final long LIFETIME_TICKS = 15L;
    /** Spawn the number at this fraction of the target's height -- mid-body reads best, not up at the
     *  nameplate. Tuned at boot. */
    private static final double CENTER_MASS_FRACTION = 0.5;
    /** Half-block horizontal scatter so rapid multi-hits cluster instead of stacking. Widen at boot if a
     *  one-tick burst still overlaps. (Old project: {@code (Math.random() - 0.5) * 0.6}, i.e. +/-0.3.) */
    private static final double HORIZONTAL_JITTER = 0.3;
    /** How many crit particles to burst on a crit. Enough to read at a glance, not a fog. */
    private static final int CRIT_PARTICLE_COUNT = 12;

    private final Scheduler scheduler;
    private final DamagePopupSender sender;
    private final PopupEntityIds ids;
    private final ElementRegistry elements;

    public DamagePopupManager(Scheduler scheduler, DamagePopupSender sender,
                              ElementRegistry elements) {
        this(scheduler, sender, elements, new PopupEntityIds());
    }

    /** @param ids the plugin's ONE packet-entity id counter, shared with mining's displays (F-M7) */
    public DamagePopupManager(Scheduler scheduler, DamagePopupSender sender,
                              ElementRegistry elements, PopupEntityIds ids) {
        this.scheduler = scheduler;
        this.sender = sender;
        this.elements = elements;
        this.ids = ids;
    }

    @Override
    public void onChange(HealthChange change) {
        if (!shouldShow(change)) return;
        // Dealer's screen to draw on. Offline -> nothing to show.
        Player dealer = Bukkit.getPlayer(change.dealer());
        if (dealer == null) return;
        // Target position: legal to read here (this runs on the target's owning thread).
        Entity target = Bukkit.getEntity(change.target());
        if (target == null) return;
        // Scatter each number horizontally so a rapid multi-hit reads as a cluster, not one overlapping
        // number. X and Z jitter INDEPENDENTLY (two draws -> a cloud; one shared draw would scatter on a
        // diagonal). Y is left alone -- a vertical bob reads worse. ThreadLocalRandom, not Math.random():
        // onChange can fire on many region threads at once and Math.random() is a synchronized global.
        Location base = target.getLocation();
        double x = base.getX() + jitter(ThreadLocalRandom.current().nextDouble());
        double z = base.getZ() + jitter(ThreadLocalRandom.current().nextDouble());
        double y = base.getY() + target.getHeight() * CENTER_MASS_FRACTION;

        Component text = DamageNumberText.of(change.amount(), change.wasCrit(),
                symbolFor(elements, change.element()));
        // The crit's second channel: vanilla's own crit particle, spawned by us on OUR crit. Legal
        // here -- this runs on the target's owning thread, the same standing that makes the Location
        // read above legal. Shown to everyone, not just the dealer, because a crit landing is a fact
        // about the fight rather than a private readout like the number.
        if (change.wasCrit()) {
            target.getWorld().spawnParticle(Particle.CRIT, x, y, z, CRIT_PARTICLE_COUNT, 0.2, 0.2, 0.2, 0.0, null, true);
        }
        int id = ids.next();
        sender.spawn(dealer, id, x, y, z, text);
        // Destroy through the project Scheduler (never a BukkitRunnable), tied to the dealer: if they
        // log off the destroy never fires -- and the fake entity only existed on their now-gone client,
        // so there is nothing to leak.
        scheduler.onEntityLater(dealer, () -> sender.destroy(dealer, id), LIFETIME_TICKS);
    }


    /**
     * The glyph this damage should be marked with, or null: no element, an unknown element, or an
     * element that declares none. Fails soft at all three -- a cosmetic lookup must never cost the
     * number, and boot validation has already NAMED a dangling element or a missing glyph.
     *
     * <p><b>Read straight from the registry, with no cached map, and the reason is not the obvious
     * one.</b> A {@code Map<String, Component>} built at construction was the first shape here,
     * justified as parsing once instead of per hit. <b>That justification was already false when it
     * was written:</b> {@code ElementLoader} parses {@code damage_symbol} at LOAD and
     * {@code ElementDefinition.damageSymbol} is a {@code Component}, not a string -- so the map would
     * have been a second copy of data the registry already holds in parsed form, defended by a cost
     * that a previous commit in this same slice had removed.
     *
     * <p>That is the falsified-comment class this slice has swept twice, and it would have been
     * introduced by the sweep's own author. The only honest argument left for a map is allocation --
     * one {@code Optional} per hit on a per-hit region-thread path -- which is not worth a second
     * source of truth that a content refresh could leave stale. So: no map, and no claim.
     *
     * <p><b>No explicit null check on {@code elementId}</b>, for the reason {@code ElementAccrual}
     * records: {@code ElementRegistry.find} is {@code Optional.ofNullable} over a {@code LinkedHashMap},
     * which permits a null key and returns null rather than throwing, so a null falls out through the
     * ordinary registry MISS. A check would be indistinguishable from that miss -- no row could
     * separate them. Declining it there and writing it here would have been the same dead guard twice
     * in one slice.
     *
     * <p>Package-private and static for the same reason {@code shouldShow} and {@code jitter} are:
     * pure, so it is reddening-testable without a server.
     */
    static Component symbolFor(ElementRegistry elements, String elementId) {
        Component symbol = elements.find(elementId)
                .map(ElementDefinition::damageSymbol).orElse(null);
        // AN EMPTY GLYPH IS A DECLARED "NO GLYPH", and downstream that is the same thing as none.
        // The distinction between ABSENT and EMPTY is real and lives one layer up -- ContentValidator
        // names an absent one as a legacy gap and accepts an empty one as a decision -- but by here
        // both mean "draw the number bare". Collapsing them HERE rather than in the loader is what
        // keeps the validator able to tell them apart at boot.
        //
        // Without this, kinetic would render an empty component plus the separating space, so every
        // unflavoured number in the game would gain a leading blank.
        if (symbol == null) return null;
        return PlainTextComponentSerializer.plainText().serialize(symbol).isEmpty() ? null : symbol;
    }
    /**
     * The pure gate: a number is shown only for player-dealt DAMAGE with a known dealer. HEAL / MAX_CHANGE
     * show nothing (no heal numbers this pass); a mob dealer (unattributed or non-player) shows nothing
     * until the mob->player pass decides the self-facing case.
     */
    static boolean shouldShow(HealthChange change) {
        return change.kind() == HealthChange.Kind.DAMAGE
                && change.dealerIsPlayer()
                && change.dealer() != null;
    }

    /**
     * Maps a unit random ({@code [0,1)}, from {@code ThreadLocalRandom.nextDouble()}) to a centred
     * horizontal offset in {@code [-HORIZONTAL_JITTER, +HORIZONTAL_JITTER)}. Pure and static so the
     * scatter is reddening-testable without a random source -- the old {@code (Math.random() - 0.5) * 0.6}.
     */
    static double jitter(double unitRandom) {
        return (unitRandom - 0.5) * 2 * HORIZONTAL_JITTER;
    }
}
