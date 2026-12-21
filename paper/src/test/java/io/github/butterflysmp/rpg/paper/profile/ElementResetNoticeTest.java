package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import io.github.butterflysmp.rpg.storage.ProfileMigrations;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Update 6, piece one (K2, 2026-12-20). The notice's words and log line, and the clear through {@link ProfileService}.
 * {@link ElementResetNotice#deliver} itself sends a chat line to a {@code Player}, which no unit test here can build
 * (there is no MockBukkit); its wiring is pinned by SOURCE TEXT below, and a source pin cannot see a guard placed in
 * front of the pinned call.
 */
class ElementResetNoticeTest {

    @Test
    void theWordsAreTheSeatsPlaceholder() {
        assertEquals("The Kinetic element was removed. Choose a new element in the Nexus.",
                ElementResetNotice.chatLine("kinetic"));
    }

    @Test
    void theLogLineNamesHimHisClassAndTheTick() {
        assertEquals("ELEMENT RESET player=Ben class=mage from=kinetic to=none tick=4100",
                ElementResetNotice.logLine("Ben", "mage", "kinetic", 4100));
    }

    private static final class Repo implements PlayerRepository {
        final Map<UUID, PlayerProfile> saved = new ConcurrentHashMap<>();
        @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) {
            return CompletableFuture.completedFuture(Optional.ofNullable(saved.get(id)).map(ProfileMigrations::migrate));
        }
        @Override public CompletableFuture<Void> save(PlayerProfile p) {
            saved.put(p.playerId(), p);
            return CompletableFuture.completedFuture(null);
        }
        @Override public CompletableFuture<Boolean> tryAcquireLock(UUID p, String s) { return CompletableFuture.completedFuture(true); }
        @Override public CompletableFuture<Void> releaseLock(UUID p, String s) { return CompletableFuture.completedFuture(null); }
    }

    @Test
    void aResetProfileLoadsPendingAndTheClearIsWrittenThrough() {
        Repo repo = new Repo();
        UUID id = UUID.randomUUID();
        repo.saved.put(id, new PlayerProfile(5, id, "ranger", "kinetic", 1, 0, List.of(), 0L, 8, 10L, null, false));
        Logger quiet = Logger.getLogger("ElementResetNoticeTest");
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        ProfileService service = new ProfileService(repo, quiet, () -> 1L);

        service.onJoin(id);
        PlayerProfile loaded = service.profile(id).orElseThrow();
        assertEquals("ranger", loaded.archetypeId());
        assertEquals(PlayerProfile.NONE, loaded.elementId());
        assertEquals("kinetic", loaded.elementResetFromOrNull(), "pending until he is told");

        assertTrue(service.clearElementReset(id));
        assertNull(service.profile(id).orElseThrow().elementResetFromOrNull());
        assertNull(repo.saved.get(id).elementResetFromOrNull(), "written through, so the next login says nothing");
        assertEquals(PlayerProfile.NONE, repo.saved.get(id).elementId());
    }

    @Test
    void theJoinDeliversItOnHisThreadAfterTheProfileSettles() throws Exception {
        String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/listener/RpgListeners.java"));
        int settled = src.indexOf("profiles.whenSettled(joined.getUniqueId(), profile -> adapters.scheduler().onEntity(joined,");
        int deliver = src.indexOf("ElementResetNotice.deliver(joined, profile, profiles,");
        assertTrue(settled > 0, "the Nexus's settled hop");
        assertTrue(deliver > settled, "the notice is delivered inside the settled hop (SOURCE PIN)");
        String body = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/profile/ElementResetNotice.java"));
        assertTrue(body.indexOf("player.sendMessage(") < body.indexOf("profiles.clearElementReset("),
                "cleared only after the line is sent (SOURCE PIN)");
    }
}
