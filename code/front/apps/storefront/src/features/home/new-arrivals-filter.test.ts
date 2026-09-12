import type {
  PublicProductResponse,
  StorefrontNewArrivalsFilterResponse,
} from '@space-fit/contracts';
import { describe, expect, it } from 'vitest';

import {
  ALL_NEW_ARRIVALS_FILTER,
  filterNewArrivals,
  getAvailableNewArrivalsFilters,
} from './new-arrivals-filter';

const filters: StorefrontNewArrivalsFilterResponse[] = [
  {
    categoryId: 'sets',
    label: 'Conjuntos',
    publicPath: '/catalogo/conjuntos',
  },
  {
    categoryId: 'tops',
    label: 'Tops',
    publicPath: '/catalogo/tops',
  },
];

function product(id: string, categoryId: string): PublicProductResponse {
  return {
    id,
    categoryId,
    name: id,
    description: null,
    brand: null,
    price: 100,
    promotionalPrice: null,
    tags: [],
    featured: false,
    variants: [],
    images: [],
  };
}

describe('new arrivals filters', () => {
  it('uses only the filters consolidated by the home endpoint', () => {
    expect(getAvailableNewArrivalsFilters(filters.slice(0, 1))).toEqual([
      { id: ALL_NEW_ARRIVALS_FILTER, label: 'Todos', publicPath: null },
      { id: 'sets', label: 'Conjuntos', publicPath: '/catalogo/conjuntos' },
    ]);
  });

  it('filters by category and keeps the four-card section limit', () => {
    const products = [
      product('one', 'sets'),
      product('two', 'tops'),
      product('three', 'sets'),
      product('four', 'sets'),
      product('five', 'sets'),
      product('six', 'sets'),
    ];

    expect(filterNewArrivals(products, 'sets').map(({ id }) => id)).toEqual([
      'one',
      'three',
      'four',
      'five',
    ]);
    expect(filterNewArrivals(products, ALL_NEW_ARRIVALS_FILTER)).toHaveLength(4);
  });
});
