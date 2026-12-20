package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.storage.FilePlayerRepository;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A LEVEL-UP, TOLD TO THE WHOLE SERVER (Ben, 2026-12-19), through the real {@code ProfileService} over a real file
 * repository and the real {@code LevelUpAnnouncer}; only the server's three doors are a recorder. One announcement per
 * gain that raises the EFFECTIVE level, with the final level; the sound to him alone; and nothing for
 * {@code setLifetimeXp} (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN).
 */
class LevelUpAnnouncementTest {

    private static final UUID HIM = new UUID(0, 0x1e7e1);
    private static final UUID OTHER = new UUID(0, 0x07e2);

    @TempDir Path folder;

    private final List<String> broadcasts = new ArrayList<>();
    private final List<UUID> sounds = new ArrayList<>();
    private final List<String> traces = new ArrayList<>();
    private ProfileService profiles;

    @BeforeEach
    void setUp() {
        profiles = new ProfileService(new FilePlayerRepository(folder, Runnable::run),
                Logger.getLogger("LevelUpAnnouncementTest"), () -> 1L);
        LevelUpAnnouncer.Server server = new LevelUpAnnouncer.Server() {
            @Override public Optional<String> nameOf(UUID id) {
                return Optional.ofNullable(id.equals(HIM) ? "Ben_91" : id.equals(OTHER) ? "Ann" : null);
            }
            @Override public void broadcast(Component line) {
                broadcasts.add(PlainTextComponentSerializer.plainText().serialize(line));
            }
            @Override public void playLevelUpSound(UUID id) { sounds.add(id); }
        };
        profiles.bindLevelUps(new LevelUpAnnouncer(server, traces::add, () -> 777L));
        profiles.onJoin(HIM);
        profiles.onJoin(OTHER);
    }

    @Test
    void aGainThatCrossesNoLevelSaysNothing() {
        profiles.addLifetimeXp(HIM, 999L);
        assertEquals(List.of(), broadcasts);
        assertEquals(List.of(), sounds);
        assertEquals(List.of(), traces);
    }

    @Test
    void aGainThatCrossesOneLevelIsToldOnce_soundToHimAlone() {
        profiles.addLifetimeXp(HIM, 999L);
        profiles.addLifetimeXp(HIM, 1L);
        assertEquals(List.of("\u2726 Ben_91 reached Level 2!"), broadcasts);
        assertEquals(List.of(HIM), sounds, "the sound goes to the levelling player and nobody else");
        assertEquals(List.of("LEVELUP player=Ben_91 from=1 to=2 tick=777"), traces);
    }

    @Test
    void aGainThatCrossesSeveralLevelsIsToldONCE_withTheFinalLevel() {
        profiles.addLifetimeXp(HIM, PlayerLevel.totalForLevel(4));   // 1 -> 4 in one gain
        assertEquals(List.of("\u2726 Ben_91 reached Level 4!"), broadcasts);
        assertEquals(List.of(HIM), sounds);
        assertEquals(List.of("LEVELUP player=Ben_91 from=1 to=4 tick=777"), traces);
    }

    @Test
    void atTheActiveCapTheCurveMovesAndNothingIsTold() {
        long cap = PlayerLevel.totalForLevel(PlayerLevel.ACTIVE_CAP);
        profiles.addLifetimeXp(HIM, cap - 1);
        broadcasts.clear(); sounds.clear(); traces.clear();

        profiles.addLifetimeXp(HIM, 1L);   // 49 -> 50
        assertEquals(List.of("\u2726 Ben_91 reached Level 50!"), broadcasts);

        profiles.addLifetimeXp(HIM, PlayerLevel.totalForLevel(51) - cap);   // curve 51, effective still 50
        assertEquals(51, PlayerLevel.levelFor(profiles.profile(HIM).orElseThrow().lifetimeXp()), "the curve did move");
        assertEquals(List.of("\u2726 Ben_91 reached Level 50!"), broadcasts, "and nothing more was told");
        assertEquals(1, sounds.size());
    }

    @Test
    void aGainPastTheCapFromBelowItIsToldAsFifty() {
        profiles.addLifetimeXp(HIM, PlayerLevel.totalForLevel(48));
        broadcasts.clear(); traces.clear();
        profiles.addLifetimeXp(HIM, PlayerLevel.totalForLevel(53) - PlayerLevel.totalForLevel(48));
        assertEquals(List.of("\u2726 Ben_91 reached Level 50!"), broadcasts);
        assertEquals(List.of("LEVELUP player=Ben_91 from=48 to=50 tick=777"), traces);
    }

    @Test
    void setLifetimeXpTellsNobody_anOperatorSettingALevelIsNotAPlayerLevellingUp() {
        assertTrue(profiles.setLifetimeXp(HIM, PlayerLevel.totalForLevel(20)));
        assertEquals(20, PlayerLevel.effectiveLevel(profiles.profile(HIM).orElseThrow().lifetimeXp()), "the level did move");
        assertEquals(List.of(), broadcasts);
        assertEquals(List.of(), sounds);
        assertEquals(List.of(), traces);
    }

    @Test
    void eachPlayersLevelUpIsHisOwn() {
        profiles.addLifetimeXp(OTHER, 1000L);
        assertEquals(List.of("\u2726 Ann reached Level 2!"), broadcasts);
        assertEquals(List.of(OTHER), sounds);
    }
}
