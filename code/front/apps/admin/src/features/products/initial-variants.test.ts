import { describe, expect, it } from 'vitest';

import { buildVariantRows, mergeVariantOptions, variantSelectionKey } from './initial-variants';

describe('initial variants', () => {
  it('creates one unique SKU for every selected color and size combination', () => {
    const rows = buildVariantRows('Top Essential', [
      { color: 'Preto', size: 'P', initialQuantity: 8 },
      { color: 'Preto', size: 'M', initialQuantity: 5 },
    ]);

    expect(rows).toEqual([
      { color: 'Preto', size: 'P', initialQuantity: 8, sku: 'SF-TOPESS-PRE-P' },
      { color: 'Preto', size: 'M', initialQuantity: 5, sku: 'SF-TOPESS-PRE-M' },
    ]);
  });

  it('merges catalog and standard options without case-insensitive duplicates', () => {
    expect(mergeVariantOptions(['Preto', 'Branco', 'Off White'], ['preto', 'Oliva', 'OFF-WHITE'])).toEqual([
      'preto',
      'Branco',
      'OFF-WHITE',
      'Oliva',
    ]);
  });

  it('uses a stable key for the combination', () => {
    expect(variantSelectionKey(' Off White ', ' Único ')).toBe('off white::único');
  });
});
