package io.github.butterflysmp.rpg.paper.selftest;

import java.util.Optional;

/**
 * BREAK_BLOCK, ITS GRAMMAR AND ITS LINE (GATE-fourth-update, the seat's amendment 1 to brief G4, A2's driver D1,
 * 2026-12-19). Pure, so the suite holds both whole; {@code SelfTestDrivers.breakBlock} finds the block, breaks it and logs.
 *
 * <p>WHY IT EXISTS: {@code dig} raises a synthetic {@code BlockDamageEvent} and never breaks the block (READ,
 * {@code SelfTestDrivers.dig}), and vanilla's block wear on a sword or a tool ({@code ItemStack.mineBlock}) runs only when a
 * block is BROKEN. The tools-never-break rows (#599) and the sword's block wear (#604, #607) need a real break.
 *
 * <p>WHAT IT REACHES (READ, javap of the pinned 26.3 server jar): {@code CraftPlayer.breakBlock(Block)} builds the
 * {@code BlockPos} and calls {@code ServerPlayerGameMode.destroyBlock(BlockPos)}, which raises {@code BlockBreakEvent}
 * (offsets 82 to 187) and, the event not cancelled, removes the block, runs {@code ItemStack.mineBlock} on the main-hand
 * item (offset 510: vanilla's block wear, which raises {@code PlayerItemDamageEvent}) and drops the block's loot as the
 * event allows. WHAT IT SKIPS: the dig time (the break is at once), the reach check, the client's dig packets
 * ({@code START_DESTROY_BLOCK} and the rest), {@code BlockDamageEvent}, and the arm swing. A row that depends on any of
 * those is not witnessed by it.
 */
final class SelfTestBreakBlock {

    private SelfTestBreakBlock() {}

    /** The farthest a named block may lie from his block on any axis. The block is the row's own, placed and saved. */
    static final int MAX_OFFSET = 5;

    /** The block, as whole-block offsets east, up and south from the block his feet are in. */
    record Offset(int dx, int dy, int dz) {}

    /** {@code "<dx> <dy> <dz>"}, three whole numbers each within {@link #MAX_OFFSET}; anything else is refused at load. */
    static Optional<Offset> parse(String arg) {
        String a = arg == null ? "" : arg.trim();
        String[] f = a.split("\\s+");
        if (f.length != 3) return Optional.empty();
        int[] v = new int[3];
        for (int i = 0; i < 3; i++) {
            if (!f[i].matches("-?\\d{1,2}")) return Optional.empty();
            v[i] = Integer.parseInt(f[i]);
            if (Math.abs(v[i]) > MAX_OFFSET) return Optional.empty();
        }
        return Optional.of(new Offset(v[0], v[1], v[2]));
    }

    /**
     * {@code DRIVE break_block Player#breakBlock block=<x>,<y>,<z> was=<MATERIAL> item=<id> damage=<before>-><after>
     * broke=<true|false> now=<MATERIAL> tick=<t>}. {@code broke} is what {@code Player#breakBlock} returned (false when a
     * listener cancelled the break); {@code damage} is the held item's damage read before the call and after it, both on
     * the main hand as it then stands; {@code now} is the block after the call.
     */
    static String line(int x, int y, int z, String was, String item, int damageBefore, int damageAfter, boolean broke,
                       String now, long tick) {
        return "DRIVE break_block Player#breakBlock block=" + x + "," + y + "," + z + " was=" + was + " item=" + item
                + " damage=" + damageBefore + "->" + damageAfter + " broke=" + broke + " now=" + now + " tick=" + tick;
    }
}
