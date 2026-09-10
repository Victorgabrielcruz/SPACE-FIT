/**
 * SectionHeading.tsx
 *
 * Cabecalho reutilizado por praticamente todas as secoes da home
 * (categorias, lancamentos, musas, favoritos, etc.): um "kicker" pequeno,
 * um titulo (h2) e uma descricao opcional.
 */
import type { SectionHeadingProps } from '../../types/home.types';

export function SectionHeading({ kicker, title, description }: SectionHeadingProps) {
  return (
    <header className="sf-section-heading">
      <p className="sf-kicker">✦ {kicker}</p>
      <h2>{title}</h2>
      {description && <p>{description}</p>}
    </header>
  );
}
