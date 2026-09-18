import { describe, expect, it, vi } from 'vitest';

import { createSpaceFitApiClient } from '../index';

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('CustomerClient', () => {
  it('creates the primary registration address through the authenticated customer endpoint', async () => {
    const fetchFn = vi.fn(async (input: RequestInfo | URL) => {
      if (String(input).endsWith('/auth/csrf')) {
        return jsonResponse({ token: 'csrf-token', headerName: 'X-XSRF-TOKEN', parameterName: '_csrf' });
      }
      return jsonResponse({ id: 'address-id', primary: true }, 201);
    });
    const api = createSpaceFitApiClient({ fetchFn });
    const address = {
      label: 'Casa', recipientName: 'Cliente OUSE FLOW', postalCode: '01310-100',
      street: 'Avenida Paulista', number: '1000', complement: null,
      neighborhood: 'Bela Vista', city: 'São Paulo', state: 'SP', country: 'BR', primary: true,
    };

    await api.customer.createAddress(address);

    expect(String(fetchFn.mock.calls[1]?.[0])).toBe('/api/v1/customers/me/addresses');
    expect(fetchFn.mock.calls[1]?.[1]).toMatchObject({
      method: 'POST',
      body: JSON.stringify(address),
      credentials: 'include',
    });
    expect(new Headers(fetchFn.mock.calls[1]?.[1]?.headers).get('X-XSRF-TOKEN')).toBe('csrf-token');
  });
});
