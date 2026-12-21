package io.github.butterflysmp.rpg.paper.adapter;

import java.util.Locale;
import java.util.UUID;

/**
 * One addition to a burn pool, as the {@code BURN add} trace line reports it (the seat's R13, 2026-12-20), so a gate can
 * read a pool's size from the server log: every hit that feeds Scorch or Wither writes one, under {@code /rpg mobtrace}.
 *
 * @param dealt          the damage the share was taken of (the hit's damage after Defense, crit included), or the
 *                       status route's declared damage
 * @param effectiveShare the share actually applied, Mana Burn included ({@code share x (1 + percent / 100)})
 * @param added          what went into the pool
 * @param poolAfter      the pool after the addition
 * @param ticksLeft      the ticks left after the addition (the window, reset)
 * @param applier        the applier's uuid, or null
 */
public record BurnAdd(String victimType, String statusId, double dealt, double effectiveShare, double added,
                      double poolAfter, int ticksLeft, UUID applier) {

    /**
     * The log line, at server tick {@code tick}, with the applier written as {@code applierName} (a player's name, else
     * the uuid, else {@code -}):
     * {@code BURN add victim=<type> status=<id> dealt=<x> share=<x> added=<x> pool=<x> ticks=<n> applier=<name|-> tick=<n>}.
     */
    public String line(String applierName, long tick) {
        return String.format(Locale.ROOT,
                "BURN add victim=%s status=%s dealt=%.3f share=%.3f added=%.3f pool=%.3f ticks=%d applier=%s tick=%d",
                victimType, statusId, dealt, effectiveShare, added, poolAfter, ticksLeft,
                applierName == null ? "-" : applierName, tick);
    }
}
