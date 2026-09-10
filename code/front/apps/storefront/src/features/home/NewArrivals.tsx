/**
 * NewArrivals.tsx
 *
 * Secao "Lançamentos da semana": chips de filtro (visual, sem logica de
 * filtragem ainda) e o grid de produtos novos (`NEW_ARRIVALS`).
 */
import type { StorefrontNewArrivalsResponse } from '@space-fit/contracts';

import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';
import { ProductCard } from './ProductCard';

type NewArrivalsProps = {
  value: StorefrontNewArrivalsResponse;
};

const FILTERS = ['Todos', 'Conjuntos', 'Macacões', 'Tops', 'Leggings'];

export function NewArrivals({ value }: NewArrivalsProps) {
  if (!value.products.length) return null;
  return (
    <section className="sf-section sf-arrivals">
      <div className="sf-container">
        <SectionHeading
          kicker="Curadoria semanal"
          title={value.title || 'Lançamentos da semana'}
          description="Modelagens anatômicas pensadas para desenhar e sustentar com naturalidade."
        />
        <div className="sf-filter-chips" aria-label="Filtros de novidades">
          {FILTERS.map((filter, index) => (
            <span className={index === 0 ? 'is-selected' : ''} key={filter}>
              {filter}
            </span>
          ))}
        </div>
        <div className="sf-product-grid">
          {value.products.slice(0, 4).map((product) => (
            <ProductCard key={product.id} product={product} />
          ))}
        </div>
        <div className="sf-section-action">
          <a className="sf-text-link" href="/catalogo?sort=latest">
            Ver todos os lançamentos <Icon>north_east</Icon>
          </a>
        </div>
      </div>
    </section>
  );
}
