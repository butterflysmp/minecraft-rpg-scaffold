package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.combat.FireKill;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.combat.stat.HealthListener;
import org.bukkit.Bukkit;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.logging.Logger;

/**
 * The death consumer on the {@link HealthChange} seam: when a MOB's custom HP crosses to 0 it finally
 * dies for real (vanilla death animation, drops, XP, kill credit), instead of sitting alive at the
 * puppet-health floor. This is the first consumer of {@code reachedZero}, the death hook built
 * unconsumed since damage pass 1a. Like the popup it is a pure {@link HealthListener} -- it reads
 * everything off the seam event, so no store binding and no mob-lifecycle hooks.
 *
 * Threading: {@code onChange} runs synchronously on the TARGET entity's owning thread (applyDamage ->
 * scheduler.onEntity(target) -> stats.damage -> onChange), the same contract {@link DamagePopupManager}
 * relies on, so resolving and killing the mob here is legal. The dealer is only a UUID; {@link
 * Bukkit#getPlayer} returns the online Player or null (mirrors the popup's resolution -- no
 * package-private Attribution reach).
 *
 * KILL CREDIT is split, and the split is narrower than it first looked. setKiller sets the mob's
 * lastHurtByPlayer, and vanilla reads that for DROPS, XP ORBS and -- MEASURED, see below -- ADVANCEMENT
 * CRITERIA. All three always worked. Only the kill STATISTICS come from elsewhere: vanilla awards those
 * from the killer it resolves off the DamageSource, and setHealth(0) carries no player-attributed
 * source, so the stats page showed zero kills for a player who had plainly killed things. They are
 * awarded explicitly below, and they are the ONLY thing this class awards by hand.
 *
 * > 2026-08-28: the statistics fix originally recorded here that the Monster Hunter advancement was
 * > "still uncredited" for the same reason. That was an INFERENCE from one measured fact -- the
 * > statistics being zero -- reasoning that vanilla awards both from the same resolved killer. It is
 * > WRONG, and the boot said so: revoke minecraft:adventure/kill_a_mob, kill a zombie, and the toast
 * > appears. The advancement criterion fires off lastHurtByPlayer, which setKiller had been setting all
 * > along. Two things vanilla awards near each other are not thereby awarded from the same place, and
 * > the shape of the mistake is worth keeping: a single measurement was generalised into a second
 * > claim that was never itself measured.
 *
 * A fuller change remains AVAILABLE, but it is no longer a fix for anything known to be broken: killing
 * through a player-attributed non-ENTITY_ATTACK DamageSource would let vanilla credit the statistics
 * naturally instead of by hand, and would cover anything future that keys on the DamageSource rather
 * than on lastHurtByPlayer. Wanted for tidiness and for unknown-unknowns, not to repair a symptom. It
 * is a real behaviour change to the death path -- it would re-enter the damage pipeline, which the melee
 * rider tokens -- so it stays its own decision. If it is ever taken, the explicit increment below must
 * be removed in the same change, or every kill counts twice.
 *
 * Scope: MOB death only. A player reaching 0 is skipped ({@code targetIsPlayer}) and still sits at the
 * half-heart floor, alive -- the respawn lifecycle is its own follow-up pass.
 *
 * <p><b>2026-12-20, THE FULLER CHANGE ABOVE WAS TAKEN</b> (the seat's Looting brief, amendments 1 and 2; Ben chose "Both,
 * as the normal game"). A mob with a CREDITED player killer now dies by {@code kill(source)}, a {@code PLAYER_ATTACK}
 * source whose causing and direct entity are that player, so vanilla's loot table reads the player's main hand (Looting)
 * and vanilla credits the kill. {@code setKiller} still runs first: the loot table's {@code killed_by_player} condition and
 * the XP drop read last-hurt-by-player, as before. A death with NO credited player keeps {@code setHealth(0)} exactly.
 * The hand-awarded statistics were REMOVED in the same change, as the paragraph above requires: in 26.3 vanilla awards
 * {@code MOB_KILLS} through last-hurt-by-player (READ, {@code LivingEntity.die}'s kill credit and
 * {@code ServerPlayer.awardKillScore}), so it was counted twice before this change (INFERRED, not measured), and
 * {@code KILL_ENTITY} through the source's player ({@code Player.killedEntity}). The 2026-08-28 note above that the
 * statistics sat at zero is kept as the record; it was measured before 26.3.
 */
public final class MobDeathSystem implements HealthListener {

    /** For the Looting kill line (L7); never null. */
    private final Logger log;

    public MobDeathSystem(Logger log) {
        this.log = java.util.Objects.requireNonNull(log);
    }

    /**
     * L7 (the seat's brief of 2026-12-20): the line a player-credited kill writes when the weapon in the killer's main hand
     * carries vanilla's Looting, naming the level vanilla's loot table then reads. Pure, so a test pins its shape.
     */
    static String lootingLine(String player, String mobType, int level) {
        return "LOOTING kill player=" + player + " mob=" + mobType + " level=" + level;
    }

    /**
     * THE SOURCE A CREDITED KILL DIES BY (amendment 1, M2): {@code PLAYER_ATTACK}, the player as causing AND direct
     * entity. Paper refuses a causing entity without a direct one (READ, {@code CraftDamageSourceBuilder.build}). Needs a
     * running server; the call site is pinned by {@code CreditedKillWiringSignatureTest}.
     */
    private static DamageSource byPlayer(Player killer) {
        return DamageSource.builder(DamageType.PLAYER_ATTACK).withCausingEntity(killer).withDirectEntity(killer).build();
    }

    /** W3: the credited killer, readable by a death handler while {@code setHealth(0)} raises the death. */
    private final DeathCredit<Player> credit = new DeathCredit<>();

    /** The credit a death handler reads (the world drops' death hook). */
    public DeathCredit<Player> credit() {
        return credit;
    }

    /** A kill this system credited to an online player (S4). Called on the MOB's thread, the victim still alive. */
    @FunctionalInterface
    public interface CreditedKill {
        void onCreditedKill(Player killer, LivingEntity victim);
    }

    private volatile CreditedKill creditedKill;

    /** Bound once in onEnable, after the souls service exists (built after this system). */
    public void bindCreditedKill(CreditedKill creditedKill) {
        this.creditedKill = creditedKill;
    }

    @Override
    public void onChange(HealthChange change) {
        if (!shouldKill(change)) return;

        Entity target = Bukkit.getEntity(change.target());
        // isDead guard: belt-and-suspenders against a second delivery (reachedZero already fires once).
        if (!(target instanceof LivingEntity mob) || mob.isDead()) return;

        // Kill credit: an online player dealer gets the drops and XP orbs. Resolved exactly as
        // DamagePopupManager does -- a mob or offline dealer simply leaves the kill uncredited.
        Player killer = change.dealerIsPlayer() ? Bukkit.getPlayer(change.dealer()) : null;
        // setKiller still runs for a credited kill (2026-12-20): last-hurt-by-player is what vanilla's killed_by_player
        // loot condition and the XP drop read, and what vanilla's kill credit (awardKillScore) names.
        if (killer != null) mob.setKiller(killer);

        // THE ONE CREDIT, HANDED ON (the seat's S4, 2026-11-28): the souls gain reads THIS killer, never a second notion of
        // one. On the mob's thread, before setHealth(0), so the victim is still alive to be read (its summon tag).
        CreditedKill onKill = creditedKill;
        if (killer != null && onKill != null) onKill.onCreditedKill(killer, mob);

        // REAL vanilla death via setHealth(0), NOT damage(): our own onPlayerMeleeAttack rider tokens
        // every player->mob EntityDamageByEntityEvent to 0.01, so a "lethal" damage kill gets neutered
        // and the mob survives. setHealth(0) fires EntityDeathEvent without a damage event, bypassing the
        // rider entirely. Cleanup is free: death -> EntityRemoveFromWorldEvent -> onMobRemove clears the
        // nameplate AND the custom HP store.
        // W3 (the seat's loot brief, 2026-12-15): the SAME killer is held for the length of this call, which raises
        // EntityDeathEvent inside it, so a world drop asks OUR credit and never vanilla's lastHurtByPlayer.
        // A FIRE KILL DIES ALIGHT (Ben's bug, 2026-12-18; SEAT PLACEHOLDER, OPEN FOR BEN): a fire-element killing hit
        // sets an unlit mob alight immediately before setHealth(0), so vanilla's loot table cooks its food. The rule and
        // its restore (a death that does not happen puts the fire back) are core's FireKill.
        //
        // 2026-12-20 (the seat's Looting brief, amendments 1 and 2): A CREDITED KILL DIES BY ITS PLAYER. kill(source) is
        // setHealth(0) followed by die(source), with no damage event (READ, CraftLivingEntity.kill), so the rider above is
        // still bypassed; the source names the player, so vanilla's loot table reads his main hand (Looting, L2) and
        // vanilla awards the kill statistics. An UNCREDITED death keeps setHealth(0), i.e. die(generic), exactly as before.
        // THE HAND-AWARDED STATISTICS ARE GONE (N3): vanilla now awards MOB_KILLS (awardKillScore, off last-hurt-by-player,
        // which it already did before this change) and KILL_ENTITY (Player.killedEntity, off the source), each once.
        boolean cooks = FireKill.cooks(change);
        if (killer != null) {
            // L7: the level vanilla's loot table is about to read, off the same main hand, on the same thread it reads it.
            // FOLIA SITE 1 OF 2 (Update 6 tidy, T3, 2026-12-20; from the review of #636): this is the MOB's thread, and
            // the hand read here is the KILLER's. On Paper both are the main thread. On Folia a killer in another region
            // would be read from a thread that does not own him, for this line and by vanilla's own loot table.
            int looting = killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.LOOTING);
            if (looting > 0) log.info(lootingLine(killer.getName(), mob.getType().getKey().getKey(), looting));
        }
        // FOLIA SITE 2 OF 2 (Update 6 tidy, T3, 2026-12-20; from the review of #636): inside mob.kill(byPlayer(killer))
        // below, the normal game writes the kill statistics and the advancement trigger to the KILLER, from the MOB's
        // thread. On Paper that is the main thread. On Folia it is a write to a player this thread may not own.
        // (Written above the statement, not beside the call: WorldDropWiringSignatureTest pins these lines as one text.)
        credit.during(mob.getUniqueId(), killer, () -> {
            FireKill.die(cooks, fireOf(mob), () -> {
                if (killer == null) mob.setHealth(0);
                else mob.kill(byPlayer(killer));
            });
        });
    }

    /**
     * The pure gate: kill only on the DAMAGE hit that zeroed a MOB's custom HP. HEAL / MAX_CHANGE never
     * carry {@code reachedZero}; a player target is skipped (player death is the follow-up pass). Pure and
     * static so it is reddening-testable without Bukkit types.
     */
    static boolean shouldKill(HealthChange change) {
        return change.reachedZero() && !change.targetIsPlayer();
    }

    /** The mob's fire, as {@link FireKill#die} reads and sets it. On the mob's own thread, as onChange runs. */
    private static FireKill.Body fireOf(LivingEntity mob) {
        return new FireKill.Body() {
            @Override public int fireTicks() { return mob.getFireTicks(); }
            @Override public void fireTicks(int ticks) { mob.setFireTicks(ticks); }
            @Override public boolean dead() { return mob.isDead(); }
        };
    }
}
