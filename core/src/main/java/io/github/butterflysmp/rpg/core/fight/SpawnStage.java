package io.github.butterflysmp.rpg.core.fight;

import java.util.Optional;

/**
 * W5 (update 7, 2026-12-21): THE STAGE A WAVE'S STAGED MEMBER IS SPAWNED AT, {@code waves.stage_at_spawn} in the fight
 * file. Ben, 2026-12-21: "Phages should spawn at their largest size". Only a member whose mob file has {@code stages}
 * is affected; any other ignores it. A split child is not spawned by this: it arrives at its file's {@code child_stage}.
 *
 * <p>An {@code enum} is a fixed set of named values.
 */
public enum SpawnStage {
    /** Stage 1, what a staged mob given no stage gets. */
    FIRST,
    /** The mob's last stage: its stage count. */
    LAST;

    /**
     * The stage to spawn at, for a mob with {@code count} stages; {@code null} for a mob without stages (it is then given
     * no stage, as it always was). {@code Integer} rather than {@code int} so "no stage" can be {@code null}.
     */
    public Integer stageFor(Integer count) {
        if (count == null) return null;
        return this == LAST ? count : 1;
    }

    /** The word in the file: {@code first} or {@code last}. */
    public String fileName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The value a file's word names, exactly {@code first} or {@code last}; empty for anything else. */
    public static Optional<SpawnStage> of(String word) {
        for (SpawnStage s : values()) if (s.fileName().equals(word)) return Optional.of(s);
        return Optional.empty();
    }
}
