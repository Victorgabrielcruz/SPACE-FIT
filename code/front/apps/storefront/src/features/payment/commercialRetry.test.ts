import type { OrderPaymentResponse, PaymentMethod } from '@space-fit/contracts';
import { describe, expect, it } from 'vitest';

import { canShowPaymentForm, canStartCommercialAttempt, isSameRetryCandidate,
  requestIdForAttempt } from './commercialRetry';

const firstId = '11111111-1111-4111-8111-111111111111';
const secondId = '22222222-2222-4222-8222-222222222222';
const previousAttemptId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
const finishedAttemptId = 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';

function order(status: OrderPaymentResponse['attempt']): OrderPaymentResponse {
  return {
    orderId: 'order-1', orderNumber: '1001', orderStatus: 'PENDING_PAYMENT', total: 50,
    currency: 'BRL', paymentId: 'payment-1', paymentProvider: 'MERCADO_PAGO',
    paymentStatus: 'PENDING', attempt: status,
  };
}

function attempt(status: NonNullable<OrderPaymentResponse['attempt']>['status']) {
  return {
    attemptId: previousAttemptId, method: 'PIX' as PaymentMethod, status,
    failureCode: null, expiresAt: null, lastUpdatedAt: '2026-09-13T12:00:00Z', pix: null,
  };
}

describe('commercial retry', () => {
  it('offers retry only after a terminal attempt with a pending Order and Payment', () => {
    expect(canStartCommercialAttempt(order(null))).toBe(true);
    expect(canStartCommercialAttempt(order(attempt('REJECTED')))).toBe(true);
    expect(canStartCommercialAttempt(order(attempt('CANCELLED')))).toBe(true);
    expect(canStartCommercialAttempt(order(attempt('PENDING_PROVIDER')))).toBe(false);
    expect(canStartCommercialAttempt(order(attempt('RETRYABLE_ERROR')))).toBe(false);
    expect(canStartCommercialAttempt({ ...order(attempt('REJECTED')), paymentStatus: 'APPROVED' })).toBe(false);
    expect(canStartCommercialAttempt({ ...order(attempt('REJECTED')), orderStatus: 'CANCELLED' })).toBe(false);
    expect(canShowPaymentForm(order(attempt('REJECTED')), true)).toBe(true);
    expect(canShowPaymentForm(order(attempt('CANCELLED')), true)).toBe(true);
    expect(canShowPaymentForm(order(null), true)).toBe(false);
    expect(isSameRetryCandidate(order(attempt('REJECTED')), previousAttemptId)).toBe(true);
    expect(isSameRetryCandidate(order(attempt('REJECTED')), finishedAttemptId)).toBe(false);
    expect(isSameRetryCandidate(order(attempt('PENDING_PROVIDER')), previousAttemptId)).toBe(false);
  });

  it('reuses an uncertain request and rotates after its own attempt finishes', () => {
    const entries = new Map<string, string>();
    const storage = {
      getItem: (key: string) => entries.get(key) ?? null,
      setItem: (key: string, value: string) => { entries.set(key, value); },
    };
    const first = requestIdForAttempt(storage, 'order-1', 'PIX', previousAttemptId, () => firstId);
    expect(first).toBe(firstId);
    expect(requestIdForAttempt(storage, 'order-1', 'PIX', previousAttemptId,
      () => { throw new Error('must reuse'); })).toBe(firstId);
    expect(requestIdForAttempt(storage, 'order-1', 'PIX', finishedAttemptId, () => secondId))
      .toBe(secondId);
    expect(requestIdForAttempt(storage, 'order-1', 'CREDIT_CARD', finishedAttemptId,
      () => firstId)).toBe(firstId);
    expect(entries.size).toBe(2);
  });
});
