import type { PublicProductResponse } from '@space-fit/contracts';
import { describe, expect, it } from 'vitest';

import { EMPTY_FILTERS, filterAndSortProducts } from './catalog-model';

function product(id: string, price: number, color: string, size: string, featured = false) {
  return {
    id,
    categoryId: id === 'one' ? 'tops' : 'leggings',
    name: id,
    description: null,
    brand: null,
    price,
    promotionalPrice: null,
    tags: [],
    featured,
    images: [],
    variants: [{ id: `${id}-variant`, sku: id, color, size, barcode: null, price, availableQuantity: 1 }],
  } satisfies PublicProductResponse;
}

describe('filterAndSortProducts', () => {
  const products = [product('one', 130, 'Navy', 'P'), product('two', 320, 'Olive', 'M', true)];

  it('combina filtros de categoria, tamanho, cor e preço', () => {
    expect(filterAndSortProducts(products, { categoryIds: ['tops'], sizes: ['P'], colors: ['Navy'], priceRange: 'under-150' }, 'latest').map(({ id }) => id)).toEqual(['one']);
  });

  it('ordena pelo preço promocional exibido', () => {
    expect(filterAndSortProducts(products, EMPTY_FILTERS, 'price-desc').map(({ id }) => id)).toEqual(['two', 'one']);
  });

  it('reconhece tamanho único com ou sem acento', () => {
    const uniqueSize = product('unique', 99, 'Preto', 'Único');
    expect(filterAndSortProducts([uniqueSize], { ...EMPTY_FILTERS, sizes: ['UNICO'] }, 'latest'))
      .toHaveLength(1);
  });
});
