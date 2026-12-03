package io.github.butterflysmp.rpg.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * One JSON file per player under {@code discoveries/}, written to a temp file and moved into place: the
 * {@link FileVaultRepository} body with the record swapped, line for line.
 */
public final class FileDiscoveryRepository implements DiscoveryRepository {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path root;
    private final Executor io;

    public FileDiscoveryRepository(Path root, Executor io) {
        this.root = Objects.requireNonNull(root, "root");
        this.io = Objects.requireNonNull(io, "io executor");
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path fileFor(UUID id) { return root.resolve(id + ".json"); }

    @Override
    public CompletableFuture<Optional<PlayerDiscoveries>> load(UUID playerId) {
        return CompletableFuture.supplyAsync(() -> {
            Path f = fileFor(playerId);
            if (!Files.exists(f)) return Optional.empty();
            String json;
            try {
                json = Files.readString(f, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }

            PlayerDiscoveries raw;
            try {
                raw = GSON.fromJson(json, PlayerDiscoveries.class);
            } catch (JsonParseException e) {
                throw refusal(playerId, "is not valid JSON", e);
            } catch (RuntimeException e) {
                // Gson wraps an exception thrown by the record's constructor; the vault's note on why the cause's
                // message is promoted applies here unchanged (FileVaultRepository.load).
                if (e.getCause() instanceof IllegalArgumentException structural) {
                    throw refusal(playerId, "is structurally invalid -- " + structural.getMessage(), structural);
                }
                throw e;
            }

            return Optional.ofNullable(raw).map(DiscoveryMigrations::migrate);
        }, io);
    }

    private static IllegalStateException refusal(UUID playerId, String problem, Throwable cause) {
        return new IllegalStateException(
                "Discoveries file for " + playerId + " " + problem + ". Refusing to load it rather than"
                        + " presenting an empty catalogue that would overwrite it.",
                cause);
    }

    @Override
    public CompletableFuture<Void> save(PlayerDiscoveries discoveries) {
        return CompletableFuture.runAsync(() -> {
            Path f = fileFor(discoveries.playerId());
            Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
            try {
                Files.writeString(tmp, GSON.toJson(discoveries), StandardCharsets.UTF_8);
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, io);
    }
}
