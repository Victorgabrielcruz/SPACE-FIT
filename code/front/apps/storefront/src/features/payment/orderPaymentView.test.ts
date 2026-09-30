import type { OrderPaymentResponse } from '@space-fit/contracts';
import { describe, expect, it } from 'vitest';

import { isPaymentPollingComplete, isPixExpired, nextPollDelay, orderPaymentDescription, isLegacyPaidOrder, orderFulfillmentFacts } from './orderPaymentView';

const order = (overrides: Partial<OrderPaymentResponse> = {}): OrderPaymentResponse => ({
  orderId: 'order-1', orderNumber: '1001', orderStatus: 'PENDING_PAYMENT', total: 50,
  currency: 'BRL', paymentId: 'payment-1', paymentProvider: 'MERCADO_PAGO',
  paymentStatus: 'PENDING', attempt: null, ...overrides,
});

describe('order payment view', () => {
  it('adapts historical PAID without fabricating fulfillment facts', () => {
    const legacy = order({ orderStatus: 'PAID', paymentStatus: 'APPROVED' });
    expect(isLegacyPaidOrder(legacy)).toBe(true);
    expect(orderFulfillmentFacts(legacy)).toEqual([]);
    expect(orderPaymentDescription(legacy)).toContain('histórico');
    expect(orderPaymentDescription(legacy)).not.toContain('entregue');
  });

  it('presents only server-recorded valid timestamps and keeps delivery distinct from payment approval', () => {
    expect(orderFulfillmentFacts(order({ inPreparationAt: '2026-09-30T10:00:00Z', shippedAt: 'invalid' })))
      .toEqual([{ label: 'Em preparação', at: '2026-09-30T10:00:00Z' }]);
    expect(orderPaymentDescription(order({ orderStatus: 'SHIPPED', paymentStatus: 'APPROVED' }))).toContain('enviado');
    expect(orderPaymentDescription(order({ orderStatus: 'DELIVERED', paymentStatus: 'APPROVED' }))).toContain('entregue');
  });
  it('ends financial polling on confirmation without claiming fulfillment is terminal', () => {
    expect(isPaymentPollingComplete(order({ paymentStatus: 'APPROVED' }))).toBe(false);
    expect(isPaymentPollingComplete(order({ orderStatus: 'PAID' }))).toBe(true);
    expect(isPaymentPollingComplete(order({ orderStatus: 'IN_PREPARATION' }))).toBe(true);
    expect(isPaymentPollingComplete(order({ orderStatus: 'SHIPPED' }))).toBe(true);
    expect(isPaymentPollingComplete(order({ orderStatus: 'DELIVERED' }))).toBe(true);
    expect(isPaymentPollingComplete(order({ orderStatus: 'CANCELLED' }))).toBe(true);
    expect(orderPaymentDescription(order({ orderStatus: 'IN_PREPARATION', paymentStatus: 'APPROVED' })))
      .toContain('em preparação');
    expect(orderPaymentDescription(order({ orderStatus: 'PAID', paymentStatus: 'APPROVED' })))
      .toContain('confirmado');
    expect(orderPaymentDescription(order({ orderStatus: 'CANCELLED', paymentStatus: 'APPROVED' })))
      .toBe('Este pedido foi cancelado.');
  });

  it('backs off, then polls pending Pix at a lower frequency', () => {
    expect([1, 2, 3, 4, 5].map((count) => nextPollDelay(count, false)))
      .toEqual([1000, 2000, 3000, 5000, 5000]);
    expect(nextPollDelay(1, true)).toBe(5000);
  });

  it('never treats an elapsed Pix deadline or temporary error as approval', () => {
    const attempt = {
      attemptId: 'attempt-1', method: 'PIX' as const, status: 'RETRYABLE_ERROR' as const,
      failureCode: null, expiresAt: null, lastUpdatedAt: '2026-09-13T12:00:00Z', pix: null,
    };
    expect(isPixExpired('2026-09-13T12:00:00Z', Date.parse('2026-09-13T12:00:01Z'))).toBe(true);
    expect(orderPaymentDescription(order({ attempt }))).toContain('Ainda estamos processando');
    expect(isPaymentPollingComplete(order({ attempt }))).toBe(false);
  });
});
