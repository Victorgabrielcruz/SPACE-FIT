import { describe, expect, it } from 'vitest';
import { generateSku } from './sku';

describe('generateSku', () => {
  it('gera um SKU legível e normalizado a partir do produto, cor e tamanho', () => {
    expect(generateSku({ productName: 'Legging Cós Alto', color: 'Azul-marinho', size: 'M' }))
      .toBe('SF-LEGCOS-AZUMAR-M');
  });

  it('acrescenta um sufixo quando a combinação já existe', () => {
    expect(generateSku({
      productName: 'Top Essential',
      color: 'Preto',
      size: 'P',
      existingSkus: ['SF-TOPESS-PRE-P', 'SF-TOPESS-PRE-P-2'],
    })).toBe('SF-TOPESS-PRE-P-3');
  });

  it('aguarda todos os dados essenciais antes de gerar', () => {
    expect(generateSku({ productName: 'Top Essential', color: '', size: 'P' })).toBe('');
  });
});
