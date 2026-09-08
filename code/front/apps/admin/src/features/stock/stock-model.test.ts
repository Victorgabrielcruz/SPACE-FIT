import { describe, expect, it } from 'vitest';
import { categoryHierarchyIds, ean13Bars, nextPhysicalQuantity } from './stock-model';

describe('stock model', () => {
  it('applies only the server movement semantics', () => {
    expect(nextPhysicalQuantity(5, 'ENTRY', 2)).toBe(7);
    expect(nextPhysicalQuantity(5, 'RETURN', 2)).toBe(7);
    expect(nextPhysicalQuantity(5, 'DAMAGE', 2)).toBe(3);
    expect(nextPhysicalQuantity(5, 'ADJUSTMENT', 2)).toBe(2);
  });

  it('encodes a valid EAN-13 without changing its value', () => {
    expect(ean13Bars('7898910240011')).toHaveLength(95);
    expect(ean13Bars('7898910240012')).toBeNull();
    expect(ean13Bars('ABC')).toBeNull();
  });

  it('includes every descendant when a parent category is selected', () => {
    const ids = categoryHierarchyIds([
      { id: 'root', parentId: null },
      { id: 'child', parentId: 'root' },
      { id: 'grandchild', parentId: 'child' },
      { id: 'sibling', parentId: null },
    ], 'root');

    expect([...ids]).toEqual(['root', 'child', 'grandchild']);
  });
});
