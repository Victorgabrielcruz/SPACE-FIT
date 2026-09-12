import type { StorefrontNewArrivalsResponse } from '@space-fit/contracts';
import { useMemo, useState } from 'react';

import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';
import {
  ALL_NEW_ARRIVALS_FILTER,
  filterNewArrivals,
  getAvailableNewArrivalsFilters,
  type NewArrivalsFilter,
} from './new-arrivals-filter';
import { ProductCard } from './ProductCard';

type NewArrivalsProps = {
  value: StorefrontNewArrivalsResponse;
};

/**
 * Vitrine de novidades com filtros derivados apenas das categorias que possuem
 * produtos no recorte retornado pelo backend.
 */
export function NewArrivals({ value }: NewArrivalsProps) {
  const [selectedFilter, setSelectedFilter] =
    useState<NewArrivalsFilter['id']>(ALL_NEW_ARRIVALS_FILTER);
  const filters = useMemo(
    () => getAvailableNewArrivalsFilters(value.filters ?? []),
    [value.filters],
  );
  const activeFilter = filters.some((filter) => filter.id === selectedFilter)
    ? selectedFilter
    : ALL_NEW_ARRIVALS_FILTER;
  const products = useMemo(
    () => filterNewArrivals(value.products, activeFilter),
    [activeFilter, value.products],
  );
  const isWeeklySelection = value.selectionWindow === 'LAST_7_DAYS';
  const selectedCategory = filters.find((filter) => filter.id === activeFilter);

  if (!value.products.length) return null;

  return (
    <section className="sf-section sf-arrivals" id="novidades" aria-labelledby="novidades-title">
      <div className="sf-container">
        <div className="sf-arrivals-heading-row">
          <div id="novidades-title">
            <SectionHeading
              kicker={isWeeklySelection ? 'Curadoria semanal' : 'Seleção recente'}
              title={value.title || 'Lançamentos da semana'}
              description="Modelagens anatômicas pensadas para desenhar e sustentar com naturalidade."
            />
          </div>
          {filters.length > 1 && (
            <div className="sf-filter-chips" aria-label="Filtrar novidades por categoria">
              {filters.map((filter) => (
                <button
                  className={filter.id === activeFilter ? 'is-selected' : ''}
                  key={filter.id}
                  type="button"
                  onClick={() => setSelectedFilter(filter.id)}
                  aria-pressed={filter.id === activeFilter}
                >
                  {filter.label}
                </button>
              ))}
            </div>
          )}
        </div>
        <div className="sf-product-grid" aria-live="polite">
          {products.map((product) => (
            <ProductCard
              key={product.id}
              product={product}
              badgeLabel={isWeeklySelection ? 'Novo' : 'Lançamento'}
            />
          ))}
        </div>
        <div className="sf-section-action">
          <a
            className="sf-text-link"
            href={
              !selectedCategory?.publicPath
                ? '/catalogo?sort=latest'
                : `${selectedCategory.publicPath}${selectedCategory.publicPath.includes('?') ? '&' : '?'}sort=latest`
            }
          >
            Ver todos os lançamentos <Icon>north_east</Icon>
          </a>
        </div>
      </div>
    </section>
  );
}
