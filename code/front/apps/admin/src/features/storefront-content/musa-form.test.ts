import { describe, expect, it } from 'vitest';
import { createMusaForm, toMusaDraft } from './musa-form';

describe('cadastro simplificado de musas', () => {
  it('preenche nome interno e acessibilidade e mantém a posição de inserção', () => {
    const form = { ...createMusaForm(null, 8), name: '  Laura  ', desktopMediaId: 'photo' };
    expect(toMusaDraft(form)).toMatchObject({
      name: 'Laura',
      internalName: 'Laura',
      imageAlt: 'Laura',
      position: 8,
      mobileMediaId: null,
    });
  });
  it('não envia texto alternativo em imagens decorativas', () => {
    expect(
      toMusaDraft({
        ...createMusaForm(null),
        name: 'Laura',
        imageAlt: 'Uma atleta',
        decorativeImage: true,
      }).imageAlt,
    ).toBeNull();
  });
  it('remove referências antigas ao escolher sem botão', () => {
    const form = {
      ...createMusaForm(null),
      link: {
        type: 'NONE' as const,
        targetId: 'old-product',
        internalPath: '/old',
        ctaLabel: 'Anterior',
      },
    };
    expect(toMusaDraft(form).link).toEqual({
      type: 'NONE',
      targetId: null,
      internalPath: null,
      ctaLabel: null,
    });
  });
  it('define CTA do look e limpa o caminho interno ao vincular um produto', () => {
    const form = {
      ...createMusaForm(null),
      link: { type: 'PRODUCT' as const, targetId: 'product', internalPath: '/old' },
    };
    expect(toMusaDraft(form).link).toEqual({
      type: 'PRODUCT',
      targetId: 'product',
      internalPath: null,
      ctaLabel: 'Ver look',
    });
  });
});
