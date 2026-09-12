import { describe, expect, it } from 'vitest';
import { pageHelpFor } from './page-help';

describe('pageHelpFor', () => {
  it('diferencia listagem e detalhe de estoque', () => {
    expect(pageHelpFor('/stock').title).toBe('Estoque e Reposição');
    expect(pageHelpFor('/stock/variant-123').title).toBe('Detalhe do estoque');
  });

  it('diferencia catálogo e edição de produto', () => {
    expect(pageHelpFor('/products').title).toBe('Catálogo de Produtos');
    expect(pageHelpFor('/products/product-123/edit').title).toBe('Editar produto');
  });

  it('fornece ajuda segura para rotas não mapeadas', () => {
    expect(pageHelpFor('/rota-futura')).toEqual({
      title: 'Administração OUSE FLOW',
      description: 'Área operacional para acompanhar e administrar as atividades da boutique.',
    });
  });
});
