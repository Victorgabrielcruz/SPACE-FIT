import { describe, expect, it, vi } from 'vitest';

import { createSpaceFitApiClient } from '../index';

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('AuthClient', () => {
  it('registers a customer and follows the asynchronous registration status', async () => {
    const fetchFn = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      void init;
      const url = String(input);
      if (url.endsWith('/auth/csrf')) {
        return jsonResponse({ token: 'csrf-token', headerName: 'X-XSRF-TOKEN', parameterName: '_csrf' });
      }
      if (url.endsWith('/auth/register')) {
        return jsonResponse({
          requestId: 'request-id',
          userId: 'user-id',
          customerId: null,
          status: 'PENDING',
        }, 202);
      }
      return jsonResponse({
        requestId: 'request-id',
        userId: 'user-id',
        customerId: 'customer-id',
        status: 'ACTIVE',
      });
    });
    const api = createSpaceFitApiClient({ fetchFn });

    const pending = await api.auth.register({
      email: 'cliente@example.com',
      password: 'correct horse battery staple',
      fullName: 'Cliente Space Fit',
      phone: null,
    });
    const active = await api.auth.registrationStatus(pending.userId);

    expect(active.status).toBe('ACTIVE');
    expect(fetchFn).toHaveBeenCalledTimes(3);
    expect(String(fetchFn.mock.calls[1]?.[0])).toBe('/api/v1/auth/register');
    expect(fetchFn.mock.calls[1]?.[1]).toMatchObject({
      method: 'POST',
      credentials: 'include',
    });
    expect(new Headers(fetchFn.mock.calls[1]?.[1]?.headers).get('X-XSRF-TOKEN')).toBe('csrf-token');
    expect(String(fetchFn.mock.calls[2]?.[0])).toBe('/api/v1/auth/registrations/user-id');
  });

  it('logs in with CSRF, caches the session and clears it on logout', async () => {
    const session = {
      userId: 'user-id',
      customerId: 'customer-id',
      roles: ['CUSTOMER'],
      permissions: ['CART_MANAGE_OWN'],
      authenticated: true,
    };
    const fetchFn = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      void init;
      const url = String(input);
      if (url.endsWith('/auth/csrf')) {
        return jsonResponse({ token: 'csrf-token', headerName: 'X-XSRF-TOKEN', parameterName: '_csrf' });
      }
      if (url.endsWith('/auth/logout')) return new Response(null, { status: 204 });
      return jsonResponse(session);
    });
    const api = createSpaceFitApiClient({ fetchFn });

    await expect(api.auth.login({
      email: 'cliente@example.com',
      password: 'correct horse battery staple',
    })).resolves.toEqual(session);
    expect(api.auth.peekSession()).toEqual(session);

    await api.auth.logout();

    expect(api.auth.peekSession()).toBeNull();
    expect(fetchFn).toHaveBeenCalledTimes(4);
    expect(String(fetchFn.mock.calls[1]?.[0])).toBe('/api/v1/auth/login');
    expect(String(fetchFn.mock.calls[3]?.[0])).toBe('/api/v1/auth/logout');
  });
});
