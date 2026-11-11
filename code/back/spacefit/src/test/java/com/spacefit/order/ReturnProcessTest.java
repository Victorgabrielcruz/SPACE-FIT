package com.spacefit.order;

import com.spacefit.order.domain.ReturnProcess;
import com.spacefit.order.domain.ReturnProcess.Item;
import com.spacefit.order.domain.ReturnProcess.ItemStatus;
import com.spacefit.order.domain.ReturnProcess.Status;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.spacefit.order.domain.ReturnProcess.Category.COMMERCIAL;
import static org.junit.jupiter.api.Assertions.*;

class ReturnProcessTest {
    @Test
    void requiresUniquePositiveHistoricalLinesAndConsistentProjection() {
        UUID orderItem = UUID.randomUUID();
        var requested = new Item(UUID.randomUUID(), orderItem, 1, ItemStatus.REQUESTED);
        var duplicate = new Item(UUID.randomUUID(), orderItem, 2, ItemStatus.REQUESTED);
        assertThrows(IllegalArgumentException.class, () -> new Item(UUID.randomUUID(), orderItem, -1, ItemStatus.REQUESTED));
        assertThrows(IllegalArgumentException.class, () -> process(Status.REQUESTED, requested, duplicate));
        assertThrows(IllegalArgumentException.class, () -> process(Status.AWAITING_RETURN, requested));
        assertThrows(IllegalArgumentException.class, () -> process(Status.WITHDRAWN, requested));
    }

    @Test
    void distinguishesCompetingStatesFromHistoricalWithdrawalAndReview() {
        var received = item(ItemStatus.RECEIVED);
        var awaiting = item(ItemStatus.AWAITING_RETURN);
        var withdrawn = item(ItemStatus.WITHDRAWN);
        var mixed = process(Status.AWAITING_RETURN, received, awaiting, withdrawn);
        assertEquals(List.of(received, awaiting), mixed.items().stream().filter(Item::usesEligibility).toList());
        assertDoesNotThrow(() -> process(Status.UNDER_REVIEW, withdrawn));
        assertDoesNotThrow(() -> process(Status.WITHDRAWN, withdrawn));
    }

    private static Item item(ItemStatus status) {
        return new Item(UUID.randomUUID(), UUID.randomUUID(), 1, status);
    }

    private static ReturnProcess process(Status status, Item... items) {
        return new ReturnProcess(UUID.randomUUID(), UUID.randomUUID(), COMMERCIAL, status,
                UUID.randomUUID(), Instant.EPOCH, List.of(items));
    }
}
