import type {
  PublicProductResponse,
  StorefrontNewArrivalsFilterResponse,
  UUID,
} from '@space-fit/contracts';

export const ALL_NEW_ARRIVALS_FILTER = 'all';

export type NewArrivalsFilter = {
  id: typeof ALL_NEW_ARRIVALS_FILTER | UUID;
  label: string;
  publicPath: string | null;
};

export function getAvailableNewArrivalsFilters(
  filters: StorefrontNewArrivalsFilterResponse[],
): NewArrivalsFilter[] {
  return [
    { id: ALL_NEW_ARRIVALS_FILTER, label: 'Todos', publicPath: null },
    ...filters.map((filter) => ({
      id: filter.categoryId,
      label: filter.label,
      publicPath: filter.publicPath,
    })),
  ];
}

export function filterNewArrivals(
  products: PublicProductResponse[],
  categoryId: NewArrivalsFilter['id'],
  limit = 4,
): PublicProductResponse[] {
  const matchingProducts =
    categoryId === ALL_NEW_ARRIVALS_FILTER
      ? products
      : products.filter((product) => product.categoryId === categoryId);

  return matchingProducts.slice(0, limit);
}
