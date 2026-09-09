import type { StorefrontHomeResponse, UUID } from '@space-fit/contracts';

import type { HttpClient } from '../core/http-client';

export class StorefrontClient {
  constructor(private readonly http: HttpClient) {}

  getHome(signal?: AbortSignal): Promise<StorefrontHomeResponse> {
    return this.http.request('/storefront/home', { signal });
  }

  mediaContentUrl(mediaId: UUID): string {
    return `${this.http.baseUrl}/storefront-content/media/${encodeURIComponent(mediaId)}/content`;
  }
}
