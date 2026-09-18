import type { PublicProductResponse } from '@space-fit/contracts';

export type CatalogSort = 'latest' | 'price-asc' | 'price-desc' | 'featured';
export type PriceRange = 'all' | 'under-150' | '150-300' | 'over-300';

export type CatalogFilters = {
  categoryIds: string[];
  sizes: string[];
  colors: string[];
  priceRange: PriceRange;
};

export const EMPTY_FILTERS: CatalogFilters = {
  categoryIds: [],
  sizes: [],
  colors: [],
  priceRange: 'all',
};

export function currentPrice(product: PublicProductResponse) {
  return Number(product.promotionalPrice ?? product.price);
}

export function productColors(product: PublicProductResponse) {
  return [...new Set(product.variants.map((variant) => variant.color).filter(Boolean))];
}

export function filterAndSortProducts(
  products: PublicProductResponse[],
  filters: CatalogFilters,
  sort: CatalogSort,
) {
  const filtered = products.filter((product) => {
    if (filters.categoryIds.length && !filters.categoryIds.includes(product.categoryId)) return false;
    if (
      filters.sizes.length &&
      !product.variants.some((variant) =>
        filters.sizes.some((size) => normalizeSize(size) === normalizeSize(variant.size)),
      )
    )
      return false;
    if (
      filters.colors.length &&
      !product.variants.some((variant) =>
        filters.colors.some((color) => normalizeColor(variant.color) === normalizeColor(color)),
      )
    )
      return false;

    const price = currentPrice(product);
    if (filters.priceRange === 'under-150' && price > 150) return false;
    if (filters.priceRange === '150-300' && (price < 150 || price > 300)) return false;
    if (filters.priceRange === 'over-300' && price <= 300) return false;
    return true;
  });

  return [...filtered].sort((left, right) => {
    if (sort === 'price-asc') return currentPrice(left) - currentPrice(right);
    if (sort === 'price-desc') return currentPrice(right) - currentPrice(left);
    if (sort === 'featured') return Number(right.featured) - Number(left.featured);
    return 0;
  });
}

function normalizeSize(size: string) {
  return size
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toUpperCase();
}

function normalizeColor(color: string) {
  return color
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .trim()
    .toLowerCase();
}

export function colorValue(color: string) {
  const normalized = color.toLowerCase();
  if (normalized.includes('navy') || normalized.includes('azul')) return '#13243a';
  if (normalized.includes('olive') || normalized.includes('oliva')) return '#4b5320';
  if (normalized.includes('white') || normalized.includes('branco') || normalized.includes('off'))
    return '#f0eee9';
  if (normalized.includes('preto') || normalized.includes('black') || normalized.includes('carbon'))
    return '#1b1c1c';
  if (normalized.includes('terracota')) return '#a85842';
  if (normalized.includes('champagne') || normalized.includes('caramel')) return '#d8b98a';
  return color.startsWith('#') ? color : '#9b9b96';
}
