package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.DomainValidationException;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CausalStockMovementTest {
    @Test void onlyCanonicalCausesAndSnapshotsCreateNewEffects() {
        UUID variant=UUID.randomUUID(),original=UUID.randomUUID();
        var reversal=StockMovement.causal(UUID.randomUUID(),variant,StockMovementType.ONLINE_SALE_REVERSAL,
                2,3,5,1,1,StockReference.cancellation(UUID.randomUUID()),original,null,null,Instant.now());
        assertEquals(original,reversal.originalMovementId());
        assertEquals("CANCELLATION",reversal.referenceType());
        assertThrows(DomainValidationException.class,()->StockMovement.causal(UUID.randomUUID(),variant,
                StockMovementType.ONLINE_SALE_REVERSAL,2,3,5,1,1,StockReference.cancellation(UUID.randomUUID()),null,null,null,Instant.now()));
        assertThrows(DomainValidationException.class,()->StockMovement.causal(UUID.randomUUID(),variant,
                StockMovementType.EXCHANGE_FULFILLMENT,2,5,3,2,2,StockReference.exchange(UUID.randomUUID()),null,null,null,Instant.now()));
        var exchange=StockMovement.causal(UUID.randomUUID(),variant,StockMovementType.EXCHANGE_FULFILLMENT,
                2,5,3,2,0,StockReference.exchange(UUID.randomUUID()),null,null,null,Instant.now());
        assertEquals(0,exchange.newReservedQuantity());
    }
    @Test void newReturnsRejectGenericReferencesWhileHistoricalRowsRemainReadable() {
        UUID id=UUID.randomUUID(),variant=UUID.randomUUID(),reference=UUID.randomUUID();
        assertThrows(DomainValidationException.class,()->StockMovement.record(id,variant,StockMovementType.RETURN,
                1,3,4,0,0,"ORDER",reference,"historic reason",null,Instant.now()));
        var historic=StockMovement.restore(id,variant,StockMovementType.RETURN,1,3,4,0,0,"ORDER",reference,
                "historic reason",null,Instant.now(),null);
        assertEquals("ORDER",historic.referenceType());
        assertEquals("RETURN_ITEM",StockMovement.record(UUID.randomUUID(),variant,StockMovementType.RETURN,
                1,3,4,0,0,"RETURN_ITEM",reference,"physical inspection",null,Instant.now()).referenceType());
    }
}
