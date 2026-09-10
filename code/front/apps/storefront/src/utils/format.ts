/**
 * format.ts
 *
 * Funcoes utilitarias de formatacao e pequenas regras de apresentacao
 * usadas pelos componentes da home da storefront (precos, taglines de
 * categoria e escolha da imagem principal/secundaria de um produto).
 */
import type { PublicProductResponse } from '@space-fit/contracts';

/** Formatador de moeda em Real (BRL), reutilizado por todos os cards de preco. */
export const money = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
});

/** Frases curtas exibidas abaixo do nome de cada categoria em destaque. */
const CATEGORY_TAGLINES: Record<string, string> = {
  Conjuntos: 'Duo harmônico',
  Macacões: 'Linha inteira',
  Tops: 'Sustentação pura',
  Leggings: 'Cintura alta e zero transparência',
  Shorts: 'Liberdade para o movimento',
};

/** Retorna a tagline cadastrada para a categoria ou um texto padrao. */
export function categoryTagline(name: string): string {
  return CATEGORY_TAGLINES[name] ?? 'Essenciais do movimento';
}

/**
 * Seleciona a imagem principal (ou secundaria, para o efeito de hover) de um
 * produto, ordenando pelas flags `primary`/`position` vindas da API.
 */
export function productImage(product: PublicProductResponse, secondary = false): string | null {
  const ordered = [...product.images].sort(
    (a, b) => Number(b.primary) - Number(a.primary) || a.position - b.position,
  );
  return ordered[secondary ? 1 : 0]?.url ?? ordered[0]?.url ?? null;
}
