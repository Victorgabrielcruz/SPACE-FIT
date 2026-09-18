import type { OrderPaymentResponse, PaymentMethod, UUID } from '@space-fit/contracts';

type RequestStorage = Pick<Storage, 'getItem' | 'setItem'>;

interface StoredRequest {
  requestId: UUID;
  startedAfterAttemptId: UUID | null;
}

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function canStartCommercialAttempt(order: OrderPaymentResponse): boolean {
  return order.orderStatus === 'PENDING_PAYMENT' && order.paymentStatus === 'PENDING'
    && (!order.attempt || order.attempt.status === 'REJECTED'
      || order.attempt.status === 'CANCELLED');
}

export function canShowPaymentForm(order: OrderPaymentResponse, cardSubmitted: boolean): boolean {
  return canStartCommercialAttempt(order)
    && (!cardSubmitted || order.attempt?.status === 'REJECTED'
      || order.attempt?.status === 'CANCELLED');
}

export function isSameRetryCandidate(order: OrderPaymentResponse,
  previousAttemptId: UUID | null): boolean {
  return canStartCommercialAttempt(order)
    && (order.attempt?.attemptId ?? null) === previousAttemptId;
}

/** Keep an uncertain POST idempotent; rotate only after the latest observed attempt changes. */
export function requestIdForAttempt(
  storage: RequestStorage,
  orderId: UUID,
  method: PaymentMethod,
  startedAfterAttemptId: UUID | null,
  createId: () => UUID = () => crypto.randomUUID(),
): UUID {
  const key = `spacefit.order.${orderId}.attempt.v2.${method}`;
  const raw = storage.getItem(key);
  if (raw) {
    try {
      const stored = JSON.parse(raw) as StoredRequest;
      if (uuidPattern.test(stored.requestId)
          && stored.startedAfterAttemptId === startedAfterAttemptId) {
        return stored.requestId;
      }
    } catch {
      // Invalid browser storage cannot authorize a replay.
    }
  }
  const requestId = createId();
  storage.setItem(key, JSON.stringify({ requestId, startedAfterAttemptId } satisfies StoredRequest));
  return requestId;
}
