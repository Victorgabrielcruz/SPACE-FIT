import type { CreatePaymentAttemptRequest, UUID } from '@space-fit/contracts';

type CardAttempt = Extract<CreatePaymentAttemptRequest, { method: 'CREDIT_CARD' | 'DEBIT_CARD' }>;

function object(value: unknown): Record<string, unknown> {
  if (value === null || typeof value !== 'object' || Array.isArray(value)) {
    throw new Error('Invalid card form result');
  }
  return value as Record<string, unknown>;
}

function text(value: unknown, maxLength: number): string {
  if (typeof value !== 'string' || value.length === 0 || value.length > maxLength
      || value.trim() !== value || /\p{Cc}/u.test(value)) {
    throw new Error('Invalid card form result');
  }
  return value;
}

/** Whitelists the Brick result before forwarding a one-use token to our Order endpoint. */
export function cardAttemptFromBrick(
  formData: unknown,
  additionalData: unknown,
  clientRequestId: UUID,
): CardAttempt {
  const form = object(formData);
  const extra = object(additionalData);
  const type = extra.paymentTypeId;
  const method = type === 'credit_card' ? 'CREDIT_CARD'
    : type === 'debit_card' ? 'DEBIT_CARD' : null;
  if (!method) throw new Error('Unsupported card method');
  const installments = form.installments;
  if (typeof installments !== 'number' || !Number.isInteger(installments)
      || installments < 1 || installments > 24) {
    throw new Error('Invalid card installments');
  }
  const email = text(object(form.payer).email, 254);
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    throw new Error('Invalid payer email');
  }
  return {
    clientRequestId,
    method,
    cardToken: text(form.token, 256),
    paymentMethodId: text(form.payment_method_id, 40),
    installments,
    payer: { email },
  };
}
