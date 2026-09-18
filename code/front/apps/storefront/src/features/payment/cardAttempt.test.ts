import { describe, expect, it } from 'vitest';
import { cardAttemptFromBrick } from './cardAttempt';

const form = {
  token: 'one-use-token',
  payment_method_id: 'visa',
  installments: 2,
  payer: { email: 'buyer@example.com', identification: { type: 'CPF', number: '123' } },
  transaction_amount: 999999,
  cardNumber: 'never-forwarded',
};

describe('Card Payment Brick request mapping', () => {
  it('forwards only the allowed credit card fields', () => {
    expect(cardAttemptFromBrick(form, { paymentTypeId: 'credit_card', bin: '123456' }, 'request-1'))
      .toEqual({
        clientRequestId: 'request-1', method: 'CREDIT_CARD', cardToken: 'one-use-token',
        paymentMethodId: 'visa', installments: 2, payer: { email: 'buyer@example.com' },
      });
  });

  it('maps debit without accepting an amount or status from the Brick', () => {
    const request = cardAttemptFromBrick(form, { paymentTypeId: 'debit_card' }, 'request-2');
    expect(request.method).toBe('DEBIT_CARD');
    expect(request).not.toHaveProperty('transaction_amount');
    expect(request).not.toHaveProperty('cardNumber');
    expect(request).not.toHaveProperty('identification');
  });

  it('rejects unsupported or incomplete card results', () => {
    expect(() => cardAttemptFromBrick(form, { paymentTypeId: 'prepaid_card' }, 'request-3'))
      .toThrow();
    expect(() => cardAttemptFromBrick({ ...form, token: '' },
      { paymentTypeId: 'credit_card' }, 'request-3')).toThrow();
    expect(() => cardAttemptFromBrick({ ...form, installments: 25 },
      { paymentTypeId: 'credit_card' }, 'request-3')).toThrow();
  });
});
