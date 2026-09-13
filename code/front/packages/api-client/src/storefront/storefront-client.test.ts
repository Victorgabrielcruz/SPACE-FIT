import { describe, expect, it, vi } from 'vitest';
import { createSpaceFitApiClient } from '../index';

describe('cadastro público na newsletter', () => {
  it('usa o cliente compartilhado e só conclui após o servidor aceitar', async () => {
    const fetchFn = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            headerName: 'X-XSRF-TOKEN',
            token: 'test-csrf',
            parameterName: '_csrf',
          }),
        ),
      )
      .mockResolvedValueOnce(new Response(null, { status: 204 }));
    const client = createSpaceFitApiClient({ fetchFn });
    await client.storefront.subscribeNewsletter({ email: 'musa@example.com', consent: true });
    expect(fetchFn).toHaveBeenLastCalledWith(
      '/api/v1/newsletter/subscriptions',
      expect.objectContaining({
        method: 'POST',
        credentials: 'include',
        body: JSON.stringify({ email: 'musa@example.com', consent: true }),
      }),
    );
    const headers = new Headers(fetchFn.mock.calls[1]?.[1]?.headers);
    expect(headers.get('X-XSRF-TOKEN')).toBe('test-csrf');
  });
  it('propaga a falha do servidor para que a tela permita tentar novamente', async () => {
    const fetchFn = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            headerName: 'X-XSRF-TOKEN',
            token: 'test-csrf',
            parameterName: '_csrf',
          }),
        ),
      )
      .mockResolvedValueOnce(new Response('{}', { status: 503 }));
    await expect(
      createSpaceFitApiClient({ fetchFn }).storefront.subscribeNewsletter({
        email: 'musa@example.com',
        consent: true,
      }),
    ).rejects.toMatchObject({ status: 503 });
  });
});
