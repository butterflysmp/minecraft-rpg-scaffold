package io.github.butterflysmp.rpg.core.fight;

import java.util.List;

/**
 * F10 PART 1: ONE GROUP OF THE WAVE TABLE (the seat's brief W1, 2026-12-18, M1). Ben, 2026-11-19: "We will design
 * several different groups of mobs with a mixture of endermen, knells, skreels, phages, and phalanx". The groups
 * themselves are content (part 2); this is only their shape.
 *
 * <p>A {@code record} is an immutable data class: Java writes the constructor, the getters ({@code id()},
 * {@code members()}), {@code equals} and {@code toString}. The block under the header is the "compact constructor",
 * which runs before the fields are set and is where the values are checked.
 *
 * @param id      the group's id, unique in its table
 * @param members what it spawns, in order
 */
public record WaveGroup(String id, List<Member> members) {

    /**
     * One kind of mob in a group, and how many of it.
     *
     * @param mobId the mob's id (a {@code content/mobs} id, or {@code enderman})
     * @param count how many, at least 1
     */
    public record Member(String mobId, int count) {
        public Member {
            if (mobId == null || mobId.isBlank()) {
                throw new IllegalArgumentException("a wave member's mobId must not be blank");
            }
            if (count < 1) {
                throw new IllegalArgumentException("a wave member's count must be >= 1: " + count + " (mobId "
                        + mobId + ")");
            }
        }
    }

    public WaveGroup {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("a wave group's id must not be blank");
        if (members == null || members.isEmpty()) {
            throw new IllegalArgumentException("wave group '" + id + "' has no members");
        }
        members = List.copyOf(members);
    }

    /** Every body the group spawns, its fodder included. */
    public int totalCount() {
        int total = 0;
        for (Member m : members) total += m.count();
        return total;
    }
}
