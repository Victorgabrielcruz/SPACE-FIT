import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  loginUrl,
  requireCustomer,
  safeReturnTo,
  storefrontAuthApi,
  takePendingAction,
} from './customer-actions';

const storage = new Map<string, string>();

beforeEach(() => {
  storage.clear();
  vi.stubGlobal('sessionStorage', {
    getItem: (key: string) => storage.get(key) ?? null,
    setItem: (key: string, value: string) => storage.set(key, value),
    removeItem: (key: string) => storage.delete(key),
  });
});

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

describe('customer authentication return path', () => {
  it('keeps an internal storefront path', () => {
    expect(safeReturnTo('/produtos/123?cor=navy')).toBe('/produtos/123?cor=navy');
    expect(loginUrl('/catalogo?featured=true')).toBe('/login?returnTo=%2Fcatalogo%3Ffeatured%3Dtrue');
  });

  it('rejects external, protocol-relative and recursive login destinations', () => {
    expect(safeReturnTo('https://example.com')).toBe('/');
    expect(safeReturnTo('//example.com')).toBe('/');
    expect(safeReturnTo('/login?returnTo=/login')).toBe('/');
  });

  it('allows the action when an authenticated customer is cached', async () => {
    vi.spyOn(storefrontAuthApi.auth, 'peekSession').mockReturnValue({
      authenticated: true,
      userId: 'user-id',
      customerId: 'customer-id',
      roles: ['CUSTOMER'],
      permissions: [],
    });
    const session = vi.spyOn(storefrontAuthApi.auth, 'session');

    await expect(requireCustomer({
      kind: 'favorite',
      productId: 'product-id',
      favorite: true,
      returnTo: '/produtos/product-id',
    })).resolves.toBe(true);
    expect(session).not.toHaveBeenCalled();
  });

  it('stores the action and redirects an anonymous visitor to login', async () => {
    const assign = vi.fn();
    vi.stubGlobal('window', { location: { assign } });
    vi.spyOn(storefrontAuthApi.auth, 'peekSession').mockReturnValue(null);
    vi.spyOn(storefrontAuthApi.auth, 'session').mockResolvedValue({
      authenticated: false,
      userId: null,
      customerId: null,
      roles: [],
      permissions: [],
    });

    await expect(requireCustomer({
      kind: 'cart',
      productVariantId: 'variant-id',
      quantity: 2,
      returnTo: '/produtos/product-id',
    })).resolves.toBe(false);
    expect(assign).toHaveBeenCalledWith('/login?returnTo=%2Fprodutos%2Fproduct-id');
    expect(takePendingAction()).toEqual({
      kind: 'cart',
      productVariantId: 'variant-id',
      quantity: 2,
      returnTo: '/produtos/product-id',
    });
  });
});
