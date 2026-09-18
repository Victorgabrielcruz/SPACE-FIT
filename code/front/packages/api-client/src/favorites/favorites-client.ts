import type {
  FavoriteListResponse,
  FavoriteResponse,
  FavoriteStatusResponse,
  UUID,
} from '@space-fit/contracts';

import type { HttpClient } from '../core/http-client';

const FAVORITES_PATH = '/customers/me/favorites';

export class FavoritesClient {
  constructor(private readonly http: HttpClient) {}

  list(page = 0, size = 20, signal?: AbortSignal): Promise<FavoriteListResponse> {
    return this.http.request(FAVORITES_PATH, { query: { page, size }, signal });
  }

  status(productIds: UUID[], signal?: AbortSignal): Promise<FavoriteStatusResponse> {
    return this.http.request(`${FAVORITES_PATH}/status`, {
      query: { productIds: productIds.join(',') },
      signal,
    });
  }

  add(productId: UUID, signal?: AbortSignal): Promise<FavoriteResponse> {
    return this.http.request(`${FAVORITES_PATH}/${encodeURIComponent(productId)}`, {
      method: 'PUT',
      signal,
    });
  }

  remove(productId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(`${FAVORITES_PATH}/${encodeURIComponent(productId)}`, {
      method: 'DELETE',
      signal,
    });
  }
}
