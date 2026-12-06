package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Caster;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.weapon.AmmoEffect;
import io.github.butterflysmp.rpg.core.weapon.AmmoImpacts;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.SheepDyeWoolEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A SLINGSHOT AMMUNITION'S IMPACT, PERFORMED (S6, the seat's brief, 2026-12-06). Every decision is core's
 * {@link AmmoImpacts}, whose javadoc carries both READS (the thrown egg, the hand-held dye) and what cannot be matched.
 * Called through {@code PaperCombatWorld.ammoImpact} on the thread that owns the impact, which for a body is the body's
 * own region (the flight hops there), so the sheep is read and written on its own thread.
 *
 * <p>Lines under {@code /rpg mobtrace}: {@code SLINGIMPACT effect=hatch_chicken chicks=<n>} and
 * {@code SLINGIMPACT effect=dye_sheep target=<type> result=<dyed|unchanged|refused|not_a_sheep> colour=<before>-><after>}.
 */
public final class SlingshotImpacts {

    private SlingshotImpacts() {}

    public static void apply(World world, AdapterContext ctx, Caster caster, Combatant target, AmmoEffect effect,
                             String item, Vec3 at) {
        switch (effect) {
            case HATCH_CHICKEN -> hatch(world, ctx, item, at);
            case DYE_SHEEP -> dye(ctx, caster, target, item);
        }
    }

    /** Vanilla's two rolls, then that many baby chickens at the impact, spawned for the EGG reason. */
    private static void hatch(World world, AdapterContext ctx, String item, Vec3 at) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int chicks = AmmoImpacts.chicks(random.nextInt(8), random.nextInt(32));
        // The variant the EGG ITEM carries, read as ThrownEgg reads it (its CHICKEN_VARIANT component), from a fresh
        // stack of the spent egg's own material; absent, the chicken keeps whatever its spawn gives it.
        Material material = Material.matchMaterial(item == null ? "egg" : item);
        Chicken.Variant variant = material == null ? null
                : new ItemStack(material).getData(DataComponentTypes.CHICKEN_VARIANT);
        Location spot = new Location(world, at.x(), at.y(), at.z(), 0f, 0f);
        for (int i = 0; i < chicks; i++) {
            world.spawn(spot, Chicken.class, CreatureSpawnEvent.SpawnReason.EGG, chicken -> {
                chicken.setBaby();
                if (variant != null) chicken.setVariant(variant);
            });
        }
        trace(ctx, "SLINGIMPACT effect=hatch_chicken chicks=" + chicks);
    }

    /**
     * A hand-held dye's checks and event, by the API. On anything but a sheep, nothing. The sound is played to everyone:
     * a hand-held dye's is played to all but the dyer, whose client predicted it; nothing predicts a shot.
     */
    private static void dye(AdapterContext ctx, Caster caster, Combatant target, String item) {
        Entity entity = target == null ? null : Bukkit.getEntity(target.id());
        if (!(entity instanceof Sheep sheep)) {
            trace(ctx, "SLINGIMPACT effect=dye_sheep target=" + (entity == null ? "none" : entity.getType().name()
                    .toLowerCase(Locale.ROOT)) + " result=not_a_sheep");
            return;
        }
        String colour = AmmoImpacts.dyeColor(item);
        String before = sheep.getColor() == null ? "none" : sheep.getColor().name().toLowerCase(Locale.ROOT);
        if (!AmmoImpacts.dyes(!sheep.isDead(), sheep.isSheared(), before, colour)) {
            trace(ctx, "SLINGIMPACT effect=dye_sheep target=sheep result=unchanged colour=" + before + "->" + before);
            return;
        }
        Player dyer = Bukkit.getPlayer(caster.id());
        SheepDyeWoolEvent event = new SheepDyeWoolEvent(sheep, DyeColor.valueOf(colour.toUpperCase(Locale.ROOT)), dyer);
        if (!event.callEvent()) {
            trace(ctx, "SLINGIMPACT effect=dye_sheep target=sheep result=refused colour=" + before + "->" + before);
            return;
        }
        sheep.setColor(event.getColor());
        sheep.getWorld().playSound(sheep, Sound.ITEM_DYE_USE, SoundCategory.PLAYERS, 1.0f, 1.0f);
        trace(ctx, "SLINGIMPACT effect=dye_sheep target=sheep result=dyed colour=" + before + "->"
                + event.getColor().name().toLowerCase(Locale.ROOT));
    }

    private static void trace(AdapterContext ctx, String line) {
        if (ctx.mobTrace().getAsBoolean()) ctx.log().info(line);
    }
}
