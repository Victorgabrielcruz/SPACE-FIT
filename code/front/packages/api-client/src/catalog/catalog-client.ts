import type {
  PageResponse,
  PublicCatalogFacetsResponse,
  PublicCategoryResponse,
  PublicCategoryTreeResponse,
  PublicProductQuery,
  PublicProductResponse,
  UUID,
} from '@space-fit/contracts';

import type { HttpClient } from '../core/http-client';

export class CatalogClient {
  constructor(private readonly http: HttpClient) {}

  listCategories(signal?: AbortSignal): Promise<PublicCategoryResponse[]> {
    return this.http.request('/categories', { signal });
  }

  getCategoryTree(signal?: AbortSignal): Promise<PublicCategoryTreeResponse[]> {
    return this.http.request('/categories/tree', { signal });
  }

  getCategory(categoryId: UUID, signal?: AbortSignal): Promise<PublicCategoryResponse> {
    return this.http.request(`/categories/${encodeURIComponent(categoryId)}`, { signal });
  }

  getFacets(signal?: AbortSignal): Promise<PublicCatalogFacetsResponse> {
    return this.http.request('/products/facets', { signal });
  }

  listProducts(
    query: PublicProductQuery = {},
    signal?: AbortSignal,
  ): Promise<PageResponse<PublicProductResponse>> {
    return this.http.request('/products', { query, signal });
  }

  getProduct(productId: UUID, signal?: AbortSignal): Promise<PublicProductResponse> {
    return this.http.request(`/products/${encodeURIComponent(productId)}`, { signal });
  }
}
