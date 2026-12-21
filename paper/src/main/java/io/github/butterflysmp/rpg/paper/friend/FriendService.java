package io.github.butterflysmp.rpg.paper.friend;

import io.github.butterflysmp.rpg.core.friend.FriendBook;
import io.github.butterflysmp.rpg.core.friend.FriendWords;
import io.github.butterflysmp.rpg.storage.FriendRepository;
import io.github.butterflysmp.rpg.storage.FriendsDocument;
import io.github.butterflysmp.rpg.storage.FriendsLoad;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * THE FRIEND BOOK'S PAPER SIDE (the seat's brief K5, K6 and K8, 2026-12-21). It holds the live {@link FriendBook} and
 * nothing else about friends.
 *
 * <p><b>THE LIVE BOOK IS ONE {@code volatile} REFERENCE TO AN IMMUTABLE BOOK.</b> Every change is made on the main thread
 * (the commands and the join), replaces the reference whole, and issues a save of the whole book. So {@link #areFriends}
 * and {@link #book} may be read from ANY thread (a region thread, the next piece's damage check) with no lock: a reader
 * holds a book nothing will ever change. ({@code volatile} means every thread sees the newest reference at once.)
 *
 * <p><b>SAVING NEVER BLOCKS THE MAIN THREAD.</b> A save is handed to the repository's I/O executor (the plugin's one
 * {@code storageIo}, which runs its writes in order and is drained at disable, so the last book written is the last
 * book made). A save that fails is logged and the live book is kept; the next change writes it whole.
 *
 * <p><b>THE LOAD, ONCE, AT ENABLE</b>, before any player can join: a set-aside file is said in one loud line and the
 * book starts empty. A load that fails outright (the file could be neither read nor moved aside) starts empty too, and
 * then NOTHING is saved this session, so the file is never written over.
 */
public final class FriendService {

    private final FriendRepository repository;
    private final Logger log;
    private final Function<UUID, String> fallbackName;

    private volatile FriendBook book = FriendBook.EMPTY;
    private volatile boolean saving = true;

    /**
     * @param fallbackName a name for an id the book has never named (the paper side: the server's cache by id, else the
     *                     id itself)
     */
    public FriendService(FriendRepository repository, Logger log, Function<UUID, String> fallbackName) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.log = Objects.requireNonNull(log, "log");
        this.fallbackName = Objects.requireNonNull(fallbackName, "fallbackName");
    }

    /** At enable only: blocks up to {@code timeoutSeconds} for the file, before any player is on. */
    public void load(long timeoutSeconds) {
        try {
            FriendsLoad loaded = repository.load().get(timeoutSeconds, TimeUnit.SECONDS);
            loaded.setAside().ifPresent(log::severe);
            book = loaded.document().toBook();
            log.info("Friends: loaded " + book.friendships().size() + " friendships, " + book.requests().size()
                    + " waiting requests, " + book.names().size() + " known names");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            refuse(e);
        } catch (ExecutionException | TimeoutException | RuntimeException e) {
            refuse(e);
        }
    }

    private void refuse(Exception e) {
        saving = false;
        book = FriendBook.EMPTY;
        log.log(Level.SEVERE, "Refusing to save the friends file this session: it could not be loaded, so the server"
                + " starts with an empty friends list and leaves the file as it is", e);
    }

    /** The live book: a whole, unchanging snapshot. Any thread. */
    public FriendBook book() {
        return book;
    }

    /** Are these two friends? Any thread, no lock (the next piece's question). */
    public boolean areFriends(UUID a, UUID b) {
        return book.areFriends(a, b);
    }

    /** Ask the book one verb; a change is published and saved, a refusal changes nothing. Main thread. */
    public synchronized FriendBook.Result apply(Function<FriendBook, FriendBook.Result> verb) {
        FriendBook.Result r = verb.apply(book);
        if (r.changed()) publish(r.after());
        return r;
    }

    /** K4: his name, recorded; saved only when it changed. Main thread. */
    public synchronized void seen(UUID player, String name) {
        FriendBook next = book.seen(player, name);
        if (next != book) publish(next);
    }

    /** K4 and K5: at his join, his name is recorded, and he is reminded of requests waiting on him in one line. */
    public void joined(UUID player, String name, Consumer<FriendWords.Msg> tell) {
        seen(player, name);
        FriendBook now = book;
        FriendWords.loginReminder(now.incoming(player).stream().map(this::displayName).toList()).ifPresent(tell);
    }

    public void joined(Player player) {
        joined(player.getUniqueId(), player.getName(), m -> player.sendMessage(component(m)));
    }

    /** The book's last known name; else the fallback. */
    public String displayName(UUID id) {
        return book.nameOf(id).orElseGet(() -> fallbackName.apply(id));
    }

    private void publish(FriendBook next) {
        book = next;
        if (!saving) return;
        repository.save(FriendsDocument.from(next)).whenComplete((ignored, error) -> {
            if (error != null) {
                log.log(Level.SEVERE, "Failed to save the friends file (" + next.friendships().size() + " friendships, "
                        + next.requests().size() + " waiting requests); the live book is kept and the next change"
                        + " writes it whole", error);
            }
        });
    }

    /** Send a friend line to one player, if he is online. Main thread. */
    public static void tell(UUID id, FriendWords.Msg msg) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) p.sendMessage(component(msg));
    }

    public static Component component(FriendWords.Msg msg) {
        NamedTextColor c = switch (msg.tone()) {
            case RED -> NamedTextColor.RED;
            case GREEN -> NamedTextColor.GREEN;
            case YELLOW -> NamedTextColor.YELLOW;
            case GOLD -> NamedTextColor.GOLD;
            case GRAY -> NamedTextColor.GRAY;
        };
        return Component.text(msg.text(), c);
    }
}
