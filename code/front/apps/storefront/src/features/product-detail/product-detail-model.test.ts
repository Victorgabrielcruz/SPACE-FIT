import type { PublicProductResponse } from '@space-fit/contracts';
import { describe, expect, it } from 'vitest';

import { findVariant, initialVariant, productSizes, variantForColor } from './product-detail-model';

const product: PublicProductResponse = {
  id: 'product', categoryId: 'category', name: 'Aura', description: null, brand: null,
  price: 300, promotionalPrice: null, tags: [], featured: false, images: [],
  variants: [
    { id: 'navy-p', sku: 'NP', color: 'Navy', size: 'P', barcode: null, price: 300, availableQuantity: 0 },
    { id: 'navy-m', sku: 'NM', color: 'Navy', size: 'M', barcode: null, price: 300, availableQuantity: 3 },
    { id: 'white-p', sku: 'WP', color: 'Off White', size: 'P', barcode: null, price: 320, availableQuantity: 2 },
    { id: 'white-one', sku: 'WU', color: 'Off White', size: 'Único', barcode: null, price: 320, availableQuantity: 1 },
  ],
};

describe('product detail variants', () => {
  it('starts with the first variant that has stock', () => {
    expect(initialVariant(product)?.id).toBe('navy-m');
  });

  it('keeps the preferred size when changing color and falls back to an available one', () => {
    expect(variantForColor(product, 'Off White', 'P')?.id).toBe('white-p');
    expect(variantForColor(product, 'Navy', 'P')?.id).toBe('navy-m');
  });

  it('matches accents and orders standard sizes before tamanho único', () => {
    expect(findVariant(product, 'off white', 'unico')?.id).toBe('white-one');
    expect(productSizes(product)).toEqual(['P', 'M', 'Único']);
  });
});
