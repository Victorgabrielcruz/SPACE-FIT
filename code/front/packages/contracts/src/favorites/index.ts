import type { InstantString, UUID } from '../common';

export interface FavoriteResponse {
  id: UUID;
  productId: UUID;
  favoritedAt: InstantString;
}

export interface FavoriteListResponse {
  content: FavoriteResponse[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface FavoriteStatusResponse {
  favoriteProductIds: UUID[];
}
