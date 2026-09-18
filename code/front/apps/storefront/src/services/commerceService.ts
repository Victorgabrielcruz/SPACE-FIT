import { ApiClientError, createSpaceFitApiClient } from '@space-fit/api-client';
import type { FavoriteResponse, PublicProductResponse } from '@space-fit/contracts';

export const commerceApi = createSpaceFitApiClient();

export type FavoriteProduct = {
  favorite: FavoriteResponse;
  product: PublicProductResponse | null;
};

export async function getFavoriteProducts(page = 0, size = 20, signal?: AbortSignal) {
  const favorites = await commerceApi.favorites.list(page, size, signal);
  const content = await Promise.all(favorites.content.map(async (favorite): Promise<FavoriteProduct> => {
    try {
      return { favorite, product: await commerceApi.catalog.getProduct(favorite.productId, signal) };
    } catch (cause) {
      if (cause instanceof ApiClientError && cause.status === 404) return { favorite, product: null };
      throw cause;
    }
  }));
  return { ...favorites, content };
}

export function notifyCommerceChanged(kind: 'cart' | 'favorites') {
  window.dispatchEvent(new CustomEvent(`spacefit:${kind}-changed`));
}
