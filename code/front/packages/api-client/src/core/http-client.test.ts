import { describe, expect, it, vi } from 'vitest';

import { createSpaceFitApiClient } from '..';
import { RequestAbortedError, RequestTimeoutError } from './errors';
import { HttpClient, parseResponseBody } from './http-client';
import { buildUrl } from './url';

function jsonResponse(body: unknown, init: ResponseInit = {}): Response {
  return new Response(JSON.stringify(body), {
    status: 200,
    headers: { 'Content-Type': 'application/json' },
    ...init,
  });
}

describe('URL construction', () => {
  it('joins the base path and serializes typed query parameters', () => {
    expect(
      buildUrl('/api/v1/', '/products', {
        query: 'legging preta',
        featured: true,
        page: 0,
        omitted: undefined,
      }),
    ).toBe('/api/v1/products?query=legging+preta&featured=true&page=0');
  });
});

describe('response parsing', () => {
  it('parses a JSON response', async () => {
    await expect(parseResponseBody(jsonResponse({ ok: true }))).resolves.toEqual({ ok: true });
  });

  it('returns undefined for a 204 response', async () => {
    await expect(parseResponseBody(new Response(null, { status: 204 }))).resolves.toBeUndefined();
  });
});

describe('HttpClient', () => {
  it('always includes cookies and omits Content-Type when no body exists', async () => {
    const fetchFn = vi.fn(async (_input: RequestInfo | URL, init?: RequestInit) => {
      expect(init?.credentials).toBe('include');
      const headers = new Headers(init?.headers);
      expect(headers.get('Accept')).toBe('application/json');
      expect(headers.has('Content-Type')).toBe(false);
      return jsonResponse({ ok: true });
    });
    const client = new HttpClient({ fetchFn });

    await client.request('/health');
    expect(fetchFn).toHaveBeenCalledOnce();
  });

  it('converts backend failures to ApiClientError', async () => {
    const payload = {
      timestamp: '2026-09-06T12:00:00Z',
      status: 422,
      error: 'VALIDATION_ERROR',
      message: 'Invalid request',
      path: '/api/v1/products',
      correlationId: '5da06fbd-75a3-4cb0-84ec-f123f966cc4e',
      fieldErrors: [{ field: 'name', message: 'must not be blank' }],
    };
    const client = new HttpClient({
      fetchFn: vi.fn(async () => jsonResponse(payload, { status: 422 })),
    });

    await expect(client.request('/products')).rejects.toMatchObject({
      name: 'ApiClientError',
      status: 422,
      response: payload,
    });
  });

  it('obtains CSRF and uses the returned header name on a mutation', async () => {
    const calls: Array<{ url: string; init: RequestInit | undefined }> = [];
    const fetchFn = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      calls.push({ url: String(input), init });
      if (calls.length === 1) {
        return jsonResponse({
          token: 'csrf-value',
          headerName: 'X-XSRF-TOKEN',
          parameterName: '_csrf',
        });
      }
      return jsonResponse({
        userId: 'user-id',
        customerId: null,
        roles: ['OWNER'],
        permissions: [],
        authenticated: true,
      });
    });
    const api = createSpaceFitApiClient({ fetchFn });

    await api.auth.login({ email: 'owner@example.com', password: 'not-logged-by-client' });

    expect(calls.map((call) => call.url)).toEqual(['/api/v1/auth/csrf', '/api/v1/auth/login']);
    const mutationHeaders = new Headers(calls[1]?.init?.headers);
    expect(mutationHeaders.get('X-XSRF-TOKEN')).toBe('csrf-value');
    expect(mutationHeaders.get('Content-Type')).toBe('application/json');
    expect(calls[1]?.init?.credentials).toBe('include');
  });

  it('sends multipart form data without overriding its generated content type', async () => {
    const fetchFn = vi.fn(async (_input: RequestInfo | URL, init?: RequestInit) => {
      const headers = new Headers(init?.headers);
      expect(headers.has('Content-Type')).toBe(false);
      expect(init?.body).toBeInstanceOf(FormData);
      return jsonResponse({ ok: true });
    });
    const client = new HttpClient({ fetchFn });
    client.setCsrfProvider({
      getToken: async () => ({ token: 'csrf', headerName: 'X-XSRF-TOKEN', parameterName: '_csrf' }),
      clear: () => undefined,
    });
    const formData = new FormData();
    formData.append('position', '0');

    await client.request('/images/upload', { method: 'POST', formData });

    expect(fetchFn).toHaveBeenCalledOnce();
  });

  it('cancels with a caller AbortSignal', async () => {
    const fetchFn = vi.fn(
      (_input: RequestInfo | URL, init?: RequestInit) =>
        new Promise<Response>((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () =>
            reject(new DOMException('Aborted', 'AbortError')),
          );
        }),
    );
    const client = new HttpClient({ fetchFn });
    const controller = new AbortController();
    const request = client.request('/slow', { signal: controller.signal });
    controller.abort();

    await expect(request).rejects.toBeInstanceOf(RequestAbortedError);
  });

  it('aborts when the timeout expires', async () => {
    const fetchFn = vi.fn(
      (_input: RequestInfo | URL, init?: RequestInit) =>
        new Promise<Response>((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () =>
            reject(new DOMException('Aborted', 'AbortError')),
          );
        }),
    );
    const client = new HttpClient({ fetchFn, timeoutMs: 1 });

    await expect(client.request('/slow')).rejects.toBeInstanceOf(RequestTimeoutError);
  });
});

describe('typed endpoint clients', () => {
  it('uses the public catalog products path', async () => {
    const fetchFn = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      void input;
      void init;
      return jsonResponse({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
    });
    const api = createSpaceFitApiClient({ fetchFn });

    await api.catalog.listProducts({ categoryId: 'category-id', page: 2 });

    expect(String(fetchFn.mock.calls[0]?.[0])).toBe(
      '/api/v1/products?categoryId=category-id&page=2',
    );
  });

  it('uses the authentication session path without an automatic request at startup', async () => {
    const fetchFn = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      void input;
      void init;
      return jsonResponse({
        userId: null,
        customerId: null,
        roles: [],
        permissions: [],
        authenticated: false,
      });
    });
    const api = createSpaceFitApiClient({ fetchFn });
    expect(fetchFn).not.toHaveBeenCalled();

    await api.auth.session();

    expect(String(fetchFn.mock.calls[0]?.[0])).toBe('/api/v1/auth/session');
  });
});
