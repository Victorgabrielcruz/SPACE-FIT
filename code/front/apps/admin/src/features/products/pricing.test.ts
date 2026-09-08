import { describe, expect, it } from 'vitest';
import { calculateMarkupPercentage, calculateProfit, calculateSalePrice } from './pricing';

describe('cálculo de preço', () => {
  it('aplica o percentual de acréscimo sobre o custo com duas casas decimais', () => {
    expect(calculateSalePrice('80', '50')).toBe('120.00');
    expect(calculateSalePrice('59.90', '35')).toBe('80.87');
  });

  it('deriva o percentual a partir do custo e do preço existentes', () => {
    expect(calculateMarkupPercentage('80', '120')).toBe('50.00');
  });

  it('calcula o lucro unitário e rejeita dados incompletos', () => {
    expect(calculateProfit('80', '120')).toBe(40);
    expect(calculateSalePrice('', '50')).toBe('');
    expect(calculateProfit('', '120')).toBeNull();
  });
});
