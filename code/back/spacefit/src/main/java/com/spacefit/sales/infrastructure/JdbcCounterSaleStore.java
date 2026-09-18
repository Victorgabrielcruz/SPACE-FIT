package com.spacefit.sales.infrastructure;

import com.spacefit.sales.CounterSaleView;
import com.spacefit.sales.application.port.CounterSaleStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcCounterSaleStore implements CounterSaleStore {
    private final JdbcTemplate jdbc;

    JdbcCounterSaleStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockRequest(UUID requestId) {
        long key = 0x53414c4553000000L ^ requestId.getMostSignificantBits()
                ^ Long.rotateLeft(requestId.getLeastSignificantBits(), 1);
        jdbc.queryForObject("select pg_advisory_xact_lock(?)", Object.class, key);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<StoredSale> findByRequest(UUID requestId) {
        return jdbc.query("""
                select id, sale_number, actor_user_id, payment_id, subtotal, total,
                       status, request_fingerprint
                from sales.counter_sale where request_id = ?
                """, (rs, row) -> new StoredSale(new CounterSaleView(
                rs.getObject("id", UUID.class), rs.getString("sale_number"),
                rs.getObject("payment_id", UUID.class), rs.getObject("actor_user_id", UUID.class),
                rs.getBigDecimal("subtotal"), rs.getBigDecimal("total"),
                rs.getString("status")), rs.getString("request_fingerprint")),
                requestId).stream().findFirst();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public String nextSaleNumber() {
        Long number = jdbc.queryForObject("select nextval('sales.sale_number_seq')", Long.class);
        return "VD-%08d".formatted(number);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(NewSale sale) {
        jdbc.update("""
                insert into sales.counter_sale
                    (id, request_id, request_fingerprint, sale_number, actor_user_id,
                     payment_id, status, subtotal, discount, total, cost_total_snapshot,
                     payment_method, completed_at, created_at, updated_at, version)
                values (?, ?, ?, ?, ?, ?, 'COMPLETED', ?, 0, ?, ?, 'FAKE', now(), now(), now(), 0)
                """, sale.saleId(), sale.requestId(), sale.fingerprint(), sale.saleNumber(),
                sale.actorId(), sale.paymentId(), sale.subtotal(), sale.total(),
                sale.items().stream().map(item -> item.unitCost()
                        .multiply(java.math.BigDecimal.valueOf(item.quantity())))
                        .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        for (Item item : sale.items()) {
            jdbc.update("""
                    insert into sales.counter_sale_item
                        (sale_id, product_variant_id, product_id, product_name, sku,
                         color, size, quantity, unit_price, unit_cost_snapshot, line_total)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, sale.saleId(), item.variantId(), item.productId(),
                    item.productName(), item.sku(), item.color(), item.size(),
                    item.quantity(), item.unitPrice(), item.unitCost(), item.lineTotal());
        }
    }
}
