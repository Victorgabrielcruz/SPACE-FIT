import { describe, expect, it } from 'vitest';

import { getMusaFallbackImage, nextMusaIndex, randomMusaIndex } from './musa-rotation';

describe('auth Musa Fit rotation', () => {
  it('selects a variable initial Musa within the available range', () => {
    expect(randomMusaIndex(4, () => 0)).toBe(0);
    expect(randomMusaIndex(4, () => 0.99)).toBe(3);
    expect(randomMusaIndex(0, () => 0.99)).toBe(0);
  });

  it('cycles back to the first Musa after the last one', () => {
    expect(nextMusaIndex(0, 3)).toBe(1);
    expect(nextMusaIndex(2, 3)).toBe(0);
    expect(nextMusaIndex(0, 0)).toBe(0);
  });

  it('maps a published Musa name to its bundled editorial fallback', () => {
    expect(getMusaFallbackImage('Laura')).toContain('musa-laura');
    expect(getMusaFallbackImage('Maria P.')).toContain('musa-maria');
  });
});
