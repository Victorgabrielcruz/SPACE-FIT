import { describe, expect, it } from 'vitest';
import { dashboardPaymentBadge } from './dashboard-payment-adapter';

describe('demo dashboard payment adapter', () => {
  it('labels the isolated payment summary without claiming shipment or delivery', () => {
    expect(dashboardPaymentBadge('PAID')).toEqual({ tone: 'success', label: 'Pago' });
    expect(dashboardPaymentBadge('AWAITING')).toEqual({ tone: 'warning', label: 'Aguardando' });
    expect(dashboardPaymentBadge('PAID').label).not.toMatch(/entregue|enviado|preparação/i);
  });
});
