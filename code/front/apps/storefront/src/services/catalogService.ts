import { createSpaceFitApiClient, RequestAbortedError } from '@space-fit/api-client';
import type { PublicCatalogColorFacetResponse, PublicCategoryResponse, PublicProductResponse } from '@space-fit/contracts';
import type { PublicProductQuery } from '@space-fit/contracts';

const api = createSpaceFitApiClient({ fetchFn: (input, init) => fetch(input, init) });
const PAGE_SIZE = 100;

export type CatalogPayload = {
  categories: PublicCategoryResponse[];
  colors: PublicCatalogColorFacetResponse[];
  products: PublicProductResponse[];
};

export async function getCatalog(
  query: string | undefined,
  categoryId: string | undefined,
  signal: AbortSignal,
): Promise<CatalogPayload> {
  const filters: PublicProductQuery = { page: 0, size: PAGE_SIZE };
  if (query) filters.query = query;
  if (categoryId) filters.categoryId = categoryId;
  const [facets, firstPage] = await Promise.all([
    api.catalog.getFacets(signal),
    api.catalog.listProducts(filters, signal),
  ]);
  const remainingPages = await Promise.all(
    Array.from({ length: Math.max(0, firstPage.totalPages - 1) }, (_, index) =>
      api.catalog.listProducts({ ...filters, page: index + 1 }, signal),
    ),
  );

  return {
    categories: facets.categories,
    colors: facets.colors,
    products: [firstPage, ...remainingPages].flatMap((page) => page.content),
  };
}

export { RequestAbortedError };
