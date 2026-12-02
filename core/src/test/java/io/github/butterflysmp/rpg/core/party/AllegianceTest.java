package io.github.butterflysmp.rpg.core.party;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A1: the same player or the same party; a summon is its owner; nobody else. */
class AllegianceTest {

    private static final UUID BEN = new UUID(0, 1), ANN = new UUID(0, 2), CY = new UUID(0, 3),
            BENS_WOLF = new UUID(1, 1), ANNS_WOLF = new UUID(1, 2), CYS_WOLF = new UUID(1, 3), ZOMBIE = new UUID(2, 1);

    private final PartyBook book = new PartyBook(() -> 0, n -> 0, c -> { });
    private final Map<UUID, UUID> owners = Map.of(BENS_WOLF, BEN, ANNS_WOLF, ANN, CYS_WOLF, CY);
    private final Allegiance allegiance = Allegiance.of(book, id -> Optional.ofNullable(owners.get(id)));

    @Test
    void inNoPartyHeIsAlliedWithHimselfAndHisOwnSummonOnly() {
        assertTrue(allegiance.allied(BEN, BEN));
        assertTrue(allegiance.allied(BEN, BENS_WOLF));
        assertTrue(allegiance.allied(BENS_WOLF, BEN));
        assertFalse(allegiance.allied(BEN, ANN));
        assertFalse(allegiance.allied(BEN, ANNS_WOLF));
        assertFalse(allegiance.allied(BEN, ZOMBIE));
    }

    @Test
    void aPartyIsOneSideAndItsSummonsWithIt() {
        book.create(BEN);
        book.invite(BEN, ANN);
        book.join(ANN, BEN);
        assertTrue(allegiance.allied(BEN, ANN));
        assertTrue(allegiance.allied(ANN, BEN));
        assertTrue(allegiance.allied(BEN, ANNS_WOLF), "a member's summon");
        assertTrue(allegiance.allied(ANNS_WOLF, BENS_WOLF), "two members' summons");
        assertFalse(allegiance.allied(BEN, CY), "an outsider");
        assertFalse(allegiance.allied(BEN, CYS_WOLF), "an outsider's summon");
        assertFalse(allegiance.allied(BEN, ZOMBIE), "a mob");
    }

    @Test
    void selfOnlyIsTheDefaultBeforeBinding() {
        Allegiance.Late late = new Allegiance.Late();
        assertTrue(late.allied(BEN, BEN));
        assertFalse(late.allied(BEN, BENS_WOLF), "unbound: not even his summon (no owner lookup yet)");
        late.bind(allegiance);
        assertTrue(late.allied(BEN, BENS_WOLF));
        assertFalse(Allegiance.SELF_ONLY.allied(null, null));
    }
}
