import { describe, expect, it, vi } from 'vitest';
import { createSpaceFitApiClient } from '../index';

const csrf = () => new Response(JSON.stringify({
  headerName: 'X-XSRF-TOKEN', token: 'csrf-test', parameterName: '_csrf',
}));

describe('checkout client', () => {
  it('adds a selected product variant to the cart', async () => {
    const fetchFn = vi.fn()
      .mockResolvedValueOnce(csrf())
      .mockResolvedValueOnce(new Response(JSON.stringify({ id: 'cart-1', items: [] })));

    await createSpaceFitApiClient({ fetchFn }).checkout.addCartItem({
      productVariantId: 'variant-1', quantity: 2,
    });

    expect(fetchFn).toHaveBeenLastCalledWith('/api/v1/cart/items', expect.objectContaining({
      method: 'POST', body: JSON.stringify({ productVariantId: 'variant-1', quantity: 2 }),
    }));
  });

  it('sends only the selected cart lines and request id to checkout', async () => {
    const fetchFn = vi.fn()
      .mockResolvedValueOnce(csrf())
      .mockResolvedValueOnce(new Response(JSON.stringify({ orderId: 'order-1' }), { status: 201 }));
    const body = {
      requestId: 'request-1', cartVersion: 3, cartItemIds: ['line-1'],
      fulfillmentType: 'PICKUP' as const, addressId: null,
    };

    await createSpaceFitApiClient({ fetchFn }).checkout.createCheckout(body);

    expect(fetchFn).toHaveBeenLastCalledWith('/api/v1/checkout', expect.objectContaining({
      method: 'POST', body: JSON.stringify(body), credentials: 'include',
    }));
    expect(new Headers(fetchFn.mock.calls[1]?.[1]?.headers).get('X-XSRF-TOKEN')).toBe('csrf-test');
  });

  it('reads order status and queues a Fake attempt through the Order boundary', async () => {
    const fetchFn = vi.fn()
      .mockResolvedValueOnce(new Response(JSON.stringify({ orderId: 'order-1' })))
      .mockResolvedValueOnce(new Response(JSON.stringify({
        headerName: 'X-XSRF-TOKEN', token: 'csrf-test', parameterName: '_csrf',
      })))
      .mockResolvedValueOnce(new Response(JSON.stringify({ status: 'QUEUED' }), { status: 202 }));
    const client = createSpaceFitApiClient({ fetchFn }).checkout;

    await client.getOrder('order-1');
    await client.createAttempt('order-1', { clientRequestId: 'attempt-1', method: 'FAKE' });

    expect(fetchFn.mock.calls[0]?.[0]).toBe('/api/v1/orders/order-1');
    expect(fetchFn.mock.calls[2]?.[0]).toBe('/api/v1/orders/order-1/payment-attempts');
    expect(fetchFn.mock.calls[2]?.[1]?.body).toBe(JSON.stringify({
      clientRequestId: 'attempt-1', method: 'FAKE',
    }));
  });
});
