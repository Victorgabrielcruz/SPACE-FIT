import type { CsrfResponse } from '@space-fit/contracts';

import type { CsrfTokenProvider } from './types';
import type { HttpClient } from './http-client';

export class CsrfTokenManager implements CsrfTokenProvider {
  private token: CsrfResponse | null = null;

  constructor(private readonly client: HttpClient) {}

  async getToken(signal?: AbortSignal): Promise<CsrfResponse> {
    if (this.token) return this.token;
    this.token = await this.client.request<CsrfResponse>('/auth/csrf', { signal, csrf: false });
    return this.token;
  }

  clear(): void {
    this.token = null;
  }
}
