package io.github.butterflysmp.rpg.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * ONE JSON file for the whole server, {@code friends.json}, written to a temp file and moved into place: the
 * {@link FileDiscoveryRepository} body with one file instead of one per player.
 *
 * <p><b>A FILE THAT CANNOT BE READ IS SET ASIDE, NEVER OVERWRITTEN (K6).</b> Where the per-player files refuse to load
 * (so the player's own next save cannot write an empty file over his data), this one file is the whole server's book,
 * and refusing it would leave every command dead. So it is MOVED to {@code friends.json.unreadable-<n>}, at the first
 * {@code n} that names no file, the server starts with an empty book, and {@link FriendsLoad#setAside} carries one loud
 * line. Only when that move itself fails does the load fail, and then the caller must not save at all.
 */
public final class FileFriendRepository implements FriendRepository {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final Executor io;

    public FileFriendRepository(Path file, Executor io) {
        this.file = Objects.requireNonNull(file, "file");
        this.io = Objects.requireNonNull(io, "io executor");
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public CompletableFuture<FriendsLoad> load() {
        return CompletableFuture.supplyAsync(() -> {
            if (!Files.exists(file)) return new FriendsLoad(FriendsDocument.empty(), Optional.empty());
            String problem;
            try {
                String json = Files.readString(file, StandardCharsets.UTF_8);
                FriendsDocument raw = GSON.fromJson(json, FriendsDocument.class);
                FriendsDocument doc = FriendMigrations.migrate(raw == null ? FriendsDocument.empty() : raw);
                doc.toBook();   // the book's own checks, here, so a bad file is caught at the load and not later
                return new FriendsLoad(doc, Optional.empty());
            } catch (IOException e) {
                problem = "could not be read (" + e + ")";
            } catch (JsonParseException e) {
                problem = "is not valid JSON (" + e.getMessage() + ")";
            } catch (IllegalArgumentException e) {
                problem = "is structurally invalid -- " + e.getMessage();
            } catch (IllegalStateException e) {
                problem = "was refused -- " + e.getMessage();
            } catch (RuntimeException e) {
                // Gson wraps an exception thrown by a record's constructor; the vault's note on why the cause's message
                // is promoted applies here unchanged (FileVaultRepository.load).
                if (e.getCause() instanceof IllegalArgumentException structural) {
                    problem = "is structurally invalid -- " + structural.getMessage();
                } else {
                    problem = "could not be loaded (" + e + ")";
                }
            }
            Path aside = setAside();
            return new FriendsLoad(FriendsDocument.empty(), Optional.of("The friends file " + problem
                    + ". It was moved aside to " + aside.getFileName() + " and kept; the server starts with an empty"
                    + " friends list."));
        }, io);
    }

    /** Move the file to the first {@code .unreadable-<n>} that names nothing. A move never replaces a file. */
    private Path setAside() {
        for (int n = 1; ; n++) {
            Path aside = file.resolveSibling(file.getFileName() + ".unreadable-" + n);
            if (Files.exists(aside)) continue;
            try {
                Files.move(file, aside);   // no REPLACE_EXISTING: an existing name throws, and the next n is tried
                return aside;
            } catch (FileAlreadyExistsException raced) {
                // taken between the check and the move; try the next name
            } catch (IOException e) {
                throw new IllegalStateException("The friends file " + file + " could not be read and could not be moved"
                        + " aside. Refusing to save over it this session.", e);
            }
        }
    }

    @Override
    public CompletableFuture<Void> save(FriendsDocument document) {
        return CompletableFuture.runAsync(() -> {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try {
                Files.writeString(tmp, GSON.toJson(document), StandardCharsets.UTF_8);
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, io);
    }
}
