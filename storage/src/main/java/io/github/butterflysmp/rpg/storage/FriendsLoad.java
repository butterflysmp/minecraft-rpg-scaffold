package io.github.butterflysmp.rpg.storage;

import java.util.Objects;
import java.util.Optional;

/**
 * What {@link FriendRepository#load} found: the document, and, when the file could not be read and was moved aside, the
 * one loud line that says so (K6).
 *
 * @param document the book to start from (empty when the file was set aside)
 * @param setAside what was wrong and where the bad file now is; empty when the file read cleanly or did not exist
 */
public record FriendsLoad(FriendsDocument document, Optional<String> setAside) {
    public FriendsLoad {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(setAside, "setAside");
    }
}
