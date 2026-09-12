/**
 * home.types.ts
 *
 * Tipos locais usados apenas pelos componentes da home da storefront.
 * Os tipos de dados vindos da API ficam em `@space-fit/contracts`; aqui
 * ficam apenas os "props" de apoio dos componentes de apresentacao.
 */

/** Props do cabecalho de secao (kicker + titulo + descricao opcional). */
export type SectionHeadingProps = {
  id?: string;
  kicker: string;
  title: string;
  description?: string;
};
