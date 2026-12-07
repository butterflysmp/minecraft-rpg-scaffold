package io.github.butterflysmp.rpg.core.weapon;

/**
 * THE AMMUNITION EFFECTS' DECISIONS (S6, the seat's brief, 2026-12-06), pure. {@code paper}'s port performs them.
 *
 * <h2>THE EGG: VANILLA'S OWN CHANCE, READ</h2>
 *
 * <p>READ, {@code ThrownEgg.onHit} on the 26.3 server jar ({@code 26.3-273}):
 * <pre>
 *  16: random.nextInt(8);  ifne 33 -> hatching = (it == 0)
 *  38: random.nextInt(32); ifne 53 -> count = 4, else 1      (rolled whether or not it hatches)
 *  53: if !hatching -> count = 0
 *  ... PlayerEggThrowEvent (a player thrower), ThrownEggHatchEvent, then for each: EntityType.create, setBaby,
 *      snapTo(egg's x, y, z, yRot, 0), the egg item's CHICKEN_VARIANT, fudgePositionAfterSizeChange, and
 *      addFreshEntity(chicken, SpawnReason.EGG); then the egg-break entity event (particles) and discard.
 * </pre>
 * <p>{@link #chicks} is the two rolls. Reproduced by the API in {@code paper}: baby chickens at the impact point, spawn
 * reason {@code EGG}, the plain egg's variant. <b>What cannot be matched:</b> the two egg events (there is no thrown
 * {@code Egg} entity to give them); the egg's yaw (a shot carries none; 0 is used); {@code fudgePositionAfterSizeChange}
 * (a chicken spawned by the API is placed where asked); and the egg-break particles. A shot that runs out of flight
 * lands where it stopped, which a vanilla egg never does.
 *
 * <h2>THE DYE: A HAND-HELD DYE'S CHECKS, READ</h2>
 *
 * <p>READ, {@code DyeItem.interactLivingEntity} on the same jar: the target is a {@code Sheep}, {@code isAlive()},
 * {@code !isSheared()}, the stack carries a {@code DYE} component, and the sheep's colour differs; then the dye-use
 * sound, a {@code SheepDyeWoolEvent(sheep, colour, player)}, PASS if it is cancelled, else {@code setColor} with THE
 * EVENT'S colour and the stack shrinks. {@link #dyes} is the checks. A shot's dye is spent by the shot either way
 * (S6), so the shrink is not repeated here.
 */
public final class AmmoImpacts {

    private AmmoImpacts() {}

    /** How many baby chickens an egg hatches, from vanilla's two rolls ({@code nextInt(8)}, then {@code nextInt(32)}). */
    public static int chicks(int rollOf8, int rollOf32) {
        if (rollOf8 != 0) return 0;
        return rollOf32 == 0 ? 4 : 1;
    }

    /** A dye item's colour token ({@code light_blue_dye} is {@code light_blue}), or null for anything not a dye. */
    public static String dyeColor(String material) {
        String token = CraftResultToken.token(material);
        if (token == null || !token.endsWith("_dye")) return null;
        return token.substring(0, token.length() - "_dye".length());
    }

    /** Would a hand-held dye of {@code dyeColor} dye this sheep? (READ above.) */
    public static boolean dyes(boolean alive, boolean sheared, String sheepColor, String dyeColor) {
        return alive && !sheared && dyeColor != null && !dyeColor.equals(sheepColor);
    }
}
