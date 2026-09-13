import type { StorefrontHomeResponse } from '@space-fit/contracts';
import { describe, expect, it } from 'vitest';
import { getHomeContent } from './home-model';

describe('conteúdo da home', () => {
  it('respeita a ordem editorial sem alterar a resposta da API', () => {
    const home: StorefrontHomeResponse = {
      generatedAt: '',
      preview: false,
      warnings: [],
      sections: [
        { type: 'MUSA_FIT', position: 3, title: null, payload: { features: [] } },
        { type: 'HERO', position: 0, title: null, payload: { hero: null } },
      ],
    };
    expect(getHomeContent(home).sections.map((section) => section.type)).toEqual([
      'HERO',
      'MUSA_FIT',
    ]);
    expect(home.sections[0]?.type).toBe('MUSA_FIT');
  });
  it('filtra categorias filhas antes de limitar a navegação e evita fotos repetidas', () => {
    const categories = Array.from({ length: 6 }, (_, i) => ({
      id: String(i),
      name: String(i),
      position: i,
      parentId: i < 2 ? 'parent' : null,
      publicPath: '/categoria/' + i,
      imageUrl: '/same.jpg',
      imageAlt: null,
    }));
    const home: StorefrontHomeResponse = {
      generatedAt: '',
      preview: false,
      warnings: [],
      sections: [
        { type: 'FEATURED_CATEGORIES', position: 0, title: null, payload: { categories } },
      ],
    };
    expect(getHomeContent(home).navigationCategories.map((category) => category.id)).toEqual([
      '2',
      '3',
      '4',
      '5',
    ]);
    expect(getHomeContent(home).socialImages).toEqual(['/same.jpg']);
  });
});
