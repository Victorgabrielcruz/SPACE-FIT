package com.spacefit.sales;

import java.math.BigDecimal;
import java.util.UUID;

public record CounterSaleView(UUID saleId, String saleNumber, UUID paymentId,
        UUID actorId, BigDecimal subtotal, BigDecimal total, String status) { }
