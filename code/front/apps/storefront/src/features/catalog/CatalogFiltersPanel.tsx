import type { PublicCatalogColorFacetResponse, PublicCategoryResponse } from '@space-fit/contracts';

import { colorValue, type CatalogFilters, type PriceRange } from './catalog-model';

type Props = {
  categories: PublicCategoryResponse[];
  colors: PublicCatalogColorFacetResponse[];
  filters: CatalogFilters;
  onChange: (filters: CatalogFilters) => void;
};

const sizes = [
  ['PP', 'PP'],
  ['P', 'P'],
  ['M', 'M'],
  ['G', 'G'],
  ['GG', 'GG'],
  ['UNICO', 'Único'],
] as const;
const prices: Array<[PriceRange, string]> = [
  ['all', 'Todos os preços'],
  ['under-150', 'Até R$ 150,00'],
  ['150-300', 'R$ 150,00 a R$ 300,00'],
  ['over-300', 'Acima de R$ 300,00'],
];

function toggle(values: string[], value: string) {
  return values.includes(value) ? values.filter((item) => item !== value) : [...values, value];
}

export function CatalogFiltersPanel({ categories, colors, filters, onChange }: Props) {
  return (
    <div className="sf-catalog-filters-fields">
      <details open>
        <summary>Categoria <span>⌄</span></summary>
        <div className="sf-catalog-filter-options">
          {categories.map((category) => (
            <label key={category.id}>
              <span><input type="checkbox" checked={filters.categoryIds.includes(category.id)} onChange={() => onChange({ ...filters, categoryIds: toggle(filters.categoryIds, category.id) })} /> {category.name}</span>
              <small>{category.productCount}</small>
            </label>
          ))}
        </div>
      </details>
      <details open>
        <summary>Tamanho <span>⌄</span></summary>
        <div className="sf-catalog-size-options">
          {sizes.map(([value, label]) => <button type="button" className={filters.sizes.includes(value) ? 'is-active' : ''} onClick={() => onChange({ ...filters, sizes: toggle(filters.sizes, value) })} key={value}>{label}</button>)}
        </div>
      </details>
      <details open>
        <summary>Cor <span>⌄</span></summary>
        <div className="sf-catalog-color-options">
          {colors.map((color) => <button type="button" className={filters.colors.includes(color.value) ? 'is-active' : ''} onClick={() => onChange({ ...filters, colors: toggle(filters.colors, color.value) })} key={color.value}><i style={{ background: colorValue(color.value) }} /><span>{color.value}</span><small>{color.productCount}</small></button>)}
        </div>
      </details>
      <details open>
        <summary>Preço <span>⌄</span></summary>
        <div className="sf-catalog-filter-options">
          {prices.map(([value, label]) => <label key={value}><span><input type="radio" name="catalog-price" checked={filters.priceRange === value} onChange={() => onChange({ ...filters, priceRange: value })} /> {label}</span></label>)}
        </div>
      </details>
    </div>
  );
}
