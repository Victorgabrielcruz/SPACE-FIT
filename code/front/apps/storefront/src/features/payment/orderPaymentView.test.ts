import type { OrderPaymentResponse } from '@space-fit/contracts';
import { describe, expect, it } from 'vitest';

import { isOrderTerminal, isPixExpired, nextPollDelay, orderPaymentDescription } from './orderPaymentView';

const order = (overrides: Partial<OrderPaymentResponse> = {}): OrderPaymentResponse => ({
  orderId: 'order-1', orderNumber: '1001', orderStatus: 'PENDING_PAYMENT', total: 50,
  currency: 'BRL', paymentId: 'payment-1', paymentProvider: 'MERCADO_PAGO',
  paymentStatus: 'PENDING', attempt: null, ...overrides,
});

describe('order payment view', () => {
  it('keeps polling until the Order reaches a terminal state', () => {
    expect(isOrderTerminal(order({ paymentStatus: 'APPROVED' }))).toBe(false);
    expect(isOrderTerminal(order({ orderStatus: 'PAID' }))).toBe(true);
    expect(isOrderTerminal(order({ orderStatus: 'IN_PREPARATION' }))).toBe(true);
    expect(isOrderTerminal(order({ orderStatus: 'SHIPPED' }))).toBe(true);
    expect(isOrderTerminal(order({ orderStatus: 'DELIVERED' }))).toBe(true);
    expect(isOrderTerminal(order({ orderStatus: 'CANCELLED' }))).toBe(true);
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
    expect(isOrderTerminal(order({ attempt }))).toBe(false);
  });
});
