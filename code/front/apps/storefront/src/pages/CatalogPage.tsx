import type { StorefrontFeaturedCategoryResponse } from '@space-fit/contracts';
import { useEffect, useMemo, useState } from 'react';

import { Icon } from '../components/Icon';
import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { CatalogFiltersPanel } from '../features/catalog/CatalogFiltersPanel';
import { CatalogProductCard } from '../features/catalog/CatalogProductCard';
import { EMPTY_FILTERS, type CatalogSort } from '../features/catalog/catalog-model';
import { useCatalog } from '../features/catalog/useCatalog';

const MOBILE_BATCH = 6;

export function CatalogPage() {
  const catalog = useCatalog();
  const [filterOpen, setFilterOpen] = useState(false);
  const [sortOpen, setSortOpen] = useState(false);
  const [mobileLimit, setMobileLimit] = useState(MOBILE_BATCH);
  const [page, setPage] = useState(0);
  const pageSize = 24;

  useEffect(() => {
    document.body.style.overflow = filterOpen || sortOpen ? 'hidden' : '';
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setFilterOpen(false);
        setSortOpen(false);
      }
    };
    window.addEventListener('keydown', closeOnEscape);
    return () => {
      document.body.style.overflow = '';
      window.removeEventListener('keydown', closeOnEscape);
    };
  }, [filterOpen, sortOpen]);

  useEffect(() => {
    setPage(0);
    setMobileLimit(MOBILE_BATCH);
  }, [catalog.filters, catalog.sort]);

  const navCategories = useMemo<StorefrontFeaturedCategoryResponse[]>(
    () => catalog.categories.map((category, position) => ({ ...category, publicPath: `/catalogo?category=${category.id}`, position })),
    [catalog.categories],
  );
  const pageCount = Math.max(1, Math.ceil(catalog.products.length / pageSize));
  const desktopProducts = catalog.products.slice(page * pageSize, (page + 1) * pageSize);
  const activeFilterCount = catalog.filters.categoryIds.length + catalog.filters.sizes.length + catalog.filters.colors.length + (catalog.filters.priceRange === 'all' ? 0 : 1);

  return (
    <>
      <a className="sf-skip-link" href="#catalogo">Pular para o catálogo</a>
      <StorefrontHeader categories={navCategories} />
      <main className="sf-catalog" id="catalogo" tabIndex={-1}>
        <section className="sf-catalog-intro sf-container">
          <nav aria-label="Navegação estrutural"><a href="/">Home</a><span>/</span><a href="/catalogo">Coleções</a><span>/</span><strong>Todos os produtos</strong></nav>
          <p className="sf-catalog-eyebrow">Edição Essencial &amp; Performance <b>✦</b></p>
          <h1>{catalog.query ? `Resultados para “${catalog.query}”` : 'Todos os produtos'}</h1>
          <p>Modelagens anatômicas, alfaiataria técnica e compressão precisa para elevar o seu ritual de movimento e elegância.</p>
        </section>

        <section className="sf-catalog-mobile-controls" aria-label="Controles do catálogo">
          <button type="button" onClick={() => setFilterOpen(true)}><Icon>tune</Icon><span>Filtrar</span>{activeFilterCount > 0 && <b>{activeFilterCount}</b>}</button>
          <button type="button" onClick={() => setSortOpen(true)}><Icon>swap_vert</Icon><span>Ordenar</span></button>
        </section>

        <section className="sf-catalog-body sf-container">
          <div className="sf-catalog-toolbar">
            <span>Exibindo <strong>{catalog.products.length}</strong> de {catalog.totalProducts} peças</span>
            <label htmlFor="catalog-sort">Ordenar por:</label>
            <select id="catalog-sort" value={catalog.sort} onChange={(event) => catalog.setSort(event.target.value as CatalogSort)}>
              <option value="latest">Mais recentes</option><option value="price-asc">Menor preço</option><option value="price-desc">Maior preço</option><option value="featured">Destaques</option>
            </select>
          </div>
          <div className="sf-catalog-layout">
            <aside className="sf-catalog-sidebar">
              <div><h2>Filtros selecionados</h2><button type="button" onClick={() => catalog.setFilters(EMPTY_FILTERS)}>Limpar filtros</button></div>
              <CatalogFiltersPanel categories={catalog.categories} colors={catalog.colors} filters={catalog.filters} onChange={catalog.setFilters} />
            </aside>
            <div className="sf-catalog-results" aria-live="polite">
              {catalog.loading ? <CatalogSkeleton /> : catalog.error ? <CatalogError onRetry={catalog.retry} /> : catalog.products.length === 0 ? <CatalogEmpty /> : (
                <>
                  <div className="sf-catalog-grid sf-catalog-grid--desktop">{desktopProducts.map((product) => <CatalogProductCard product={product} key={product.id} />)}</div>
                  <div className="sf-catalog-grid sf-catalog-grid--mobile">{catalog.products.slice(0, mobileLimit).map((product) => <CatalogProductCard product={product} key={product.id} />)}</div>
                  {pageCount > 1 && <nav className="sf-catalog-pagination" aria-label="Paginação do catálogo"><button type="button" disabled={page === 0} onClick={() => setPage((value) => value - 1)}><Icon>arrow_back</Icon>Anterior</button>{Array.from({ length: pageCount }, (_, index) => <button type="button" className={page === index ? 'is-active' : ''} aria-current={page === index ? 'page' : undefined} onClick={() => setPage(index)} key={index}>{index + 1}</button>)}<button type="button" disabled={page + 1 >= pageCount} onClick={() => setPage((value) => value + 1)}>Próxima<Icon>arrow_forward</Icon></button></nav>}
                  {mobileLimit < catalog.products.length && <div className="sf-catalog-load-more"><progress max={catalog.products.length} value={mobileLimit} /><span>Exibindo {Math.min(mobileLimit, catalog.products.length)} de {catalog.products.length} produtos</span><button type="button" onClick={() => setMobileLimit((value) => value + MOBILE_BATCH)}>Carregar mais looks <Icon>expand_more</Icon></button></div>}
                </>
              )}
            </div>
          </div>
        </section>
      </main>

      {filterOpen && <div className="sf-catalog-drawer-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setFilterOpen(false); }}><section className="sf-catalog-drawer" role="dialog" aria-modal="true" aria-labelledby="filter-title"><header><h2 id="filter-title"><Icon>tune</Icon> Filtros</h2><button type="button" aria-label="Fechar filtros" onClick={() => setFilterOpen(false)}><Icon>close</Icon></button></header><CatalogFiltersPanel categories={catalog.categories} colors={catalog.colors} filters={catalog.filters} onChange={catalog.setFilters} /><footer><button type="button" onClick={() => catalog.setFilters(EMPTY_FILTERS)}>Limpar</button><button type="button" onClick={() => setFilterOpen(false)}>Aplicar ({catalog.products.length})</button></footer></section></div>}
      {sortOpen && <div className="sf-catalog-drawer-backdrop sf-catalog-sort-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setSortOpen(false); }}><section className="sf-catalog-sort-sheet" role="dialog" aria-modal="true" aria-labelledby="sort-title"><header><h2 id="sort-title">Ordenar por</h2><button type="button" aria-label="Fechar ordenação" onClick={() => setSortOpen(false)}><Icon>close</Icon></button></header>{([['latest','Mais recentes'],['price-asc','Menor preço'],['price-desc','Maior preço'],['featured','Destaques']] as Array<[CatalogSort,string]>).map(([value,label]) => <button type="button" className={catalog.sort === value ? 'is-active' : ''} onClick={() => { catalog.setSort(value); setSortOpen(false); }} key={value}>{label}{catalog.sort === value && <Icon>check</Icon>}</button>)}</section></div>}
    </>
  );
}

function CatalogSkeleton() { return <div className="sf-catalog-grid sf-catalog-skeleton" aria-label="Carregando produtos">{Array.from({ length: 8 }, (_, index) => <span key={index} />)}</div>; }
function CatalogError({ onRetry }: { onRetry: () => void }) { return <div className="sf-catalog-state"><Icon>cloud_off</Icon><h2>Não foi possível carregar os looks</h2><p>Verifique sua conexão e tente novamente.</p><button type="button" onClick={onRetry}>Tentar novamente</button></div>; }
function CatalogEmpty() { return <div className="sf-catalog-state"><Icon>search_off</Icon><h2>Nenhum look encontrado</h2><p>Remova alguns filtros para ampliar sua busca.</p></div>; }
