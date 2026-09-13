import type {
  NewsletterSubscriptionRequest,
  StorefrontHomeResponse,
  UUID,
} from '@space-fit/contracts';

import type { HttpClient } from '../core/http-client';

export class StorefrontClient {
  constructor(private readonly http: HttpClient) {}

  getHome(signal?: AbortSignal): Promise<StorefrontHomeResponse> {
    return this.http.request('/storefront/home', { signal });
  }

  subscribeNewsletter(body: NewsletterSubscriptionRequest, signal?: AbortSignal): Promise<void> {
    return this.http.request('/newsletter/subscriptions', { method: 'POST', body, signal });
  }

  mediaContentUrl(mediaId: UUID): string {
    return `${this.http.baseUrl}/storefront-content/media/${encodeURIComponent(mediaId)}/content`;
  }
}
