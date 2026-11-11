package com.spacefit.catalog.application;

import com.spacefit.catalog.*;
import com.spacefit.catalog.application.port.*;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.stock.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.util.*;

/** One transaction: authoritative Order lock, validated sale/reservation, ordered stock locks,
 * physical balance and append-only reversal ledger. No consumer or external delivery is implied.
 */
@Service
public class CancellationStockCompensationService implements CatalogCancellationCompensationApi {
    private final CancellationStockAuthority authority;
    private final StockReservationRepository reservations;
    private final StockMovementRepository movements;
    private final StockRepository stocks;
    private final CatalogIdGenerator ids;
    private final Clock clock;
    public CancellationStockCompensationService(CancellationStockAuthority authority,
            StockReservationRepository reservations,StockMovementRepository movements,
            StockRepository stocks,CatalogIdGenerator ids,Clock clock) {
        this.authority=authority;this.reservations=reservations;this.movements=movements;
        this.stocks=stocks;this.ids=ids;this.clock=clock;
    }

    @Override @Transactional
    public List<CatalogInventoryMovement> compensateCancellation(UUID orderId,UUID cancellationId) {
        var cause=authority.lockConfirmed(orderId,cancellationId).orElseThrow(this::invalidCause);
        if (!Objects.equals(orderId,cause.orderId()) || !Objects.equals(cancellationId,cause.cancellationId())
                || cause.items().isEmpty()) throw invalidCause();
        var orderReference=new StockReference("ORDER",orderId);
        var reservation=reservations.findByReference(orderReference).orElseThrow(this::invalidCause);
        if (!reservation.id().equals(cause.reservationId())
                || reservation.status()!=StockReservationStatus.CONSUMED
                || reservation.consumedAt().isAfter(cause.confirmedAt())) throw invalidCause();
        var expected=new TreeMap<UUID,Long>(Comparator.comparing(UUID::toString));
        for (var item:cause.items()) {
            if (item.quantity()<=0 || expected.put(item.variantId(),item.quantity())!=null) throw invalidCause();
        }
        var reserved=new TreeMap<UUID,Long>(Comparator.comparing(UUID::toString));
        reservation.items().forEach(item->reserved.put(item.productVariantId(),item.quantity()));
        if (!expected.equals(reserved)) throw invalidCause();
        var sales=movements.findByReference(orderReference).stream()
                .filter(m->m.type()==StockMovementType.ONLINE_SALE)
                .sorted(Comparator.comparing(m->m.productVariantId().toString())).toList();
        if (sales.size()!=expected.size()) throw invalidCause();
        Set<UUID> seen=new HashSet<>();
        for (var sale:sales) {
            if (!seen.add(sale.productVariantId())
                    || !Objects.equals(expected.get(sale.productVariantId()),sale.quantity())
                    || sale.createdAt().isAfter(cause.confirmedAt())) throw invalidCause();
        }
        var reference=new StockReference("CANCELLATION",cancellationId);
        var existing=movements.findByReference(reference);
        if (!existing.isEmpty()) {
            validateResult(existing,sales);
            return result(existing);
        }
        var locked=stocks.findByVariantIdsForUpdate(new ArrayList<>(expected.keySet()));
        var byVariant=new HashMap<UUID,Stock>();
        locked.forEach(stock->byVariant.put(stock.productVariantId(),stock));
        if (byVariant.size()!=expected.size() || !byVariant.keySet().equals(expected.keySet())) throw invalidCause();
        var created=new ArrayList<StockMovement>();
        var now=clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        for (var sale:sales) {
            created.add(byVariant.get(sale.productVariantId()).reverseOnlineSale(ids.generate(),sale,
                    reference,cause.actorId(),now));
        }
        stocks.saveAll(locked);
        movements.saveAll(created);
        return result(created);
    }

    private void validateResult(List<StockMovement> existing,List<StockMovement> sales) {
        if (existing.size()!=sales.size()) throw invalidCause();
        var byVariant=new HashMap<UUID,StockMovement>();
        for (var movement:existing) {
            if (movement.type()!=StockMovementType.ONLINE_SALE_REVERSAL
                    || byVariant.put(movement.productVariantId(),movement)!=null) throw invalidCause();
        }
        for (var sale:sales) {
            var reversal=byVariant.get(sale.productVariantId());
            if (reversal==null || !sale.id().equals(reversal.originalMovementId())
                    || reversal.quantity()!=sale.quantity()) throw invalidCause();
        }
    }
    private static List<CatalogInventoryMovement> result(List<StockMovement> source) {
        return source.stream().sorted(Comparator.comparing(m->m.productVariantId().toString()))
                .map(m->new CatalogInventoryMovement(m.id(),m.productVariantId(),m.type().name(),m.quantity(),
                        m.previousQuantity(),m.newQuantity(),m.previousReservedQuantity(),m.newReservedQuantity(),
                        m.referenceType(),m.referenceId(),m.createdAt())).toList();
    }
    private DomainValidationException invalidCause() {
        return new DomainValidationException("Confirmed cancellation and matching consumed online sale required");
    }
}
