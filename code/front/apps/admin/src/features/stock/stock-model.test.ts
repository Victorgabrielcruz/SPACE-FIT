import { describe, expect, it } from 'vitest';
import {
  barcodeBars,
  categoryHierarchyIds,
  code128Bars,
  ean13Bars,
  nextPhysicalQuantity,
  MANUAL_MOVEMENT_TYPES,
  movementLabel,
  movementSign,
} from './stock-model';

describe('stock model', () => {
  it('reads causal history without offering protected types as manual operations', () => {
    expect(movementLabel('ONLINE_SALE_REVERSAL')).toBe('Reversão de venda online');
    expect(movementSign('ONLINE_SALE_REVERSAL')).toBe(1);
    expect(movementLabel('EXCHANGE_FULFILLMENT')).toBe('Envio de troca');
    expect(movementSign('EXCHANGE_FULFILLMENT')).toBe(-1);
    for (const type of ['RETURN', 'ONLINE_SALE_REVERSAL', 'EXCHANGE_FULFILLMENT']) {
      expect(MANUAL_MOVEMENT_TYPES).not.toContain(type);
    }
  });
  it('applies only the server movement semantics', () => {
    expect(nextPhysicalQuantity(5, 'ENTRY', 2)).toBe(7);
    expect(nextPhysicalQuantity(5, 'RETURN', 2)).toBe(7);
    expect(nextPhysicalQuantity(5, 'MANUAL_EXIT', 2)).toBe(3);
    expect(nextPhysicalQuantity(5, 'DAMAGE', 2)).toBe(3);
    expect(nextPhysicalQuantity(5, 'ADJUSTMENT', 2)).toBe(2);
  });

  it('encodes a valid EAN-13 without changing its value', () => {
    expect(ean13Bars('7898910240011')).toHaveLength(95);
    expect(ean13Bars('7898910240012')).toBeNull();
    expect(ean13Bars('ABC')).toBeNull();
  });

  it('encodes the official alphanumeric label value as Code 128', () => {
    expect(code128Bars('SF-00001234')).toMatch(/^0+1[01]+0+$/);
    expect(barcodeBars('SF-00001234')).toBe(code128Bars('SF-00001234'));
    expect(code128Bars('inválido')).toBeNull();
  });

  it('includes every descendant when a parent category is selected', () => {
    const ids = categoryHierarchyIds(
      [
        { id: 'root', parentId: null },
        { id: 'child', parentId: 'root' },
        { id: 'grandchild', parentId: 'child' },
        { id: 'sibling', parentId: null },
      ],
      'root',
    );

    expect([...ids]).toEqual(['root', 'child', 'grandchild']);
  });
});
