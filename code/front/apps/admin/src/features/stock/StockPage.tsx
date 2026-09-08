import { Button } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';
import { ProductThumb } from './ProductThumb';
import { StockDetailDialog } from './StockDetailDialog';
import { StockStatusBadge } from './StockStatusBadge';
import { stockStatus, type InventoryFilters, type StockSort } from './stock-model';
import type { InventoryStatus } from '@space-fit/contracts';
import { inventoryRepository } from './stock-repository';

const PAGE_SIZE = 20;
const VALID_STATUS = new Set(['ALL', 'AVAILABLE', 'LOW', 'OUT', 'INACTIVE']);
const VALID_SORT = new Set(['NAME_ASC', 'QUANTITY_ASC', 'QUANTITY_DESC', 'UPDATED_DESC']);

export function StockPage() {
  const { variantId } = useParams();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const [search, setSearch] = useState(params.get('q') ?? '');
  const statusParam = params.get('status') ?? 'ALL';
  const sortParam = params.get('sort') ?? 'NAME_ASC';
  const filters: InventoryFilters = {
    query: params.get('q') ?? '',
    categoryId: params.get('category') ?? '',
    status: (VALID_STATUS.has(statusParam) ? statusParam : 'ALL') as InventoryStatus,
    sort: (VALID_SORT.has(sortParam) ? sortParam : 'NAME_ASC') as StockSort,
  };
  const page = Math.max(0, Number(params.get('page') ?? 0) || 0);
  const query = useQuery({
    queryKey: ['inventory', filters.query, filters.categoryId, filters.status, filters.sort, page],
    queryFn: ({ signal }) =>
      inventoryRepository.getPage(
        {
          ...(filters.query ? { query: filters.query } : {}),
          ...(filters.categoryId ? { categoryId: filters.categoryId } : {}),
          status: filters.status,
          sort: filters.sort,
          page,
          size: PAGE_SIZE,
        },
        signal,
      ),
    placeholderData: (previous) => previous,
    staleTime: 30_000,
  });
  const detail = useQuery({
    queryKey: ['inventory-item', variantId],
    queryFn: ({ signal }) => inventoryRepository.getItem(variantId!, signal),
    enabled: Boolean(variantId),
  });

  useEffect(() => {
    const timer = globalThis.setTimeout(() => {
      const next = new URLSearchParams(params);
      if (search.trim()) next.set('q', search.trim());
      else next.delete('q');
      next.delete('page');
      if (next.toString() !== params.toString()) setParams(next, { replace: true });
    }, 300);
    return () => globalThis.clearTimeout(timer);
  }, [search, params, setParams]);

  const visible = query.data?.page.content ?? [];
  const totalElements = query.data?.page.totalElements ?? 0;
  const totalPages = query.data?.page.totalPages ?? 0;
  const safePage = totalPages ? Math.min(page, totalPages - 1) : 0;
  const firstRecord = totalElements ? safePage * PAGE_SIZE + 1 : 0;
  const lastRecord = Math.min((safePage + 1) * PAGE_SIZE, totalElements);
  const pageWindowStart = Math.max(0, Math.min(safePage - 1, Math.max(totalPages - 3, 0)));
  const visiblePages = Array.from(
    { length: Math.min(3, totalPages) },
    (_, index) => pageWindowStart + index,
  );
  const selected = detail.data ?? null;
  const summary = query.data?.summary;
  const metrics = {
    physical: summary?.physicalQuantity ?? 0,
    variants: summary?.totalVariants ?? 0,
    low: summary?.lowStockVariants ?? 0,
    out: summary?.outOfStockVariants ?? 0,
    reserved: summary?.reservedQuantity ?? 0,
  };

  function updateParam(name: string, value: string) {
    const next = new URLSearchParams(params);
    if (value && value !== 'ALL' && value !== 'NAME_ASC') next.set(name, value);
    else next.delete(name);
    if (name !== 'page') next.delete('page');
    setParams(next);
  }
  function openDetail(id: string) {
    navigate(`/stock/${id}${params.toString() ? `?${params.toString()}` : ''}`);
  }
  function closeDetail() {
    navigate(`/stock${params.toString() ? `?${params.toString()}` : ''}`);
  }
  function clearFilters() {
    setSearch('');
    setParams({}, { replace: true });
  }

  return (
    <section className="sf-stock-page sf-products-screen28">
      <header className="sf-products28-heading">
        <div>
          <span className="sf-eyebrow">Gestão de inventário</span>
          <h1>Estoque &amp; Reposição</h1>
          <p>
            Acompanhe saldos por variante, identifique reposições e registre movimentações
            auditáveis.
          </p>
        </div>
        <div className="sf-products28-heading-actions">
          <Link className="sf-button sf-button--secondary" to="/labels">
            <span className="material-symbols-outlined" aria-hidden="true">
              sell
            </span>
            Preparar etiquetas
          </Link>
        </div>
      </header>
      <nav className="sf-catalog-tabs" aria-label="Seções do estoque">
        <NavLink to="/stock" end>
          <span>Visão geral</span>
        </NavLink>
        <NavLink to="/labels">
          <span>Etiquetas &amp; impressão</span>
        </NavLink>
      </nav>
      {query.isLoading ? (
        <LoadingState />
      ) : query.error ? (
        <QueryError error={query.error} retry={() => void query.refetch()} />
      ) : (
        <>
          <section className="sf-products28-metrics" aria-label="Indicadores globais do estoque">
            <article>
              <header>
                <span>Saldo físico</span>
                <span className="material-symbols-outlined" aria-hidden="true">
                  inventory_2
                </span>
              </header>
              <strong>{metrics.physical.toLocaleString('pt-BR')}</strong>
              <small>{metrics.variants.toLocaleString('pt-BR')} variantes monitoradas</small>
            </article>
            <article>
              <header>
                <span>Estoque baixo</span>
                <span className="material-symbols-outlined" aria-hidden="true">
                  priority_high
                </span>
              </header>
              <strong>{String(metrics.low).padStart(2, '0')}</strong>
              <small>Abaixo do mínimo cadastrado</small>
            </article>
            <article>
              <header>
                <span>Itens esgotados</span>
                <span className="material-symbols-outlined" aria-hidden="true">
                  error
                </span>
              </header>
              <strong>{String(metrics.out).padStart(2, '0')}</strong>
              <small>Sem saldo disponível</small>
            </article>
            <article>
              <header>
                <span>Peças reservadas</span>
                <span className="material-symbols-outlined" aria-hidden="true">
                  lock
                </span>
              </header>
              <strong>{metrics.reserved.toLocaleString('pt-BR')}</strong>
              <small>Retidas em pedidos</small>
            </article>
          </section>
          <section
            className="sf-products28-filter-panel sf-products28-filter-panel--four"
            aria-label="Pesquisa e filtros de estoque"
          >
            <label className="sf-products28-search">
              <span className="sr-only">Buscar estoque</span>
              <span className="material-symbols-outlined" aria-hidden="true">
                search
              </span>
              <input
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Buscar produto, variante, SKU ou código de barras..."
              />
              {query.isFetching && !query.isLoading && (
                <span className="sf-inline-spinner" aria-label="Atualizando estoque" />
              )}
            </label>
            <label>
              <span className="sr-only">Filtrar por categoria</span>
              <select
                value={filters.categoryId}
                onChange={(event) => updateParam('category', event.target.value)}
              >
                <option value="">Categoria: Todas</option>
                {query.data?.categories.map((category) => (
                  <option key={category.id} value={category.id}>
                    {category.name}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <span className="sr-only">Filtrar por status</span>
              <select
                value={filters.status}
                onChange={(event) => updateParam('status', event.target.value)}
              >
                <option value="ALL">Status: Todos</option>
                <option value="AVAILABLE">Regular</option>
                <option value="LOW">Crítico</option>
                <option value="OUT">Esgotado</option>
                <option value="INACTIVE">Inativo</option>
              </select>
            </label>
            <label>
              <span className="sr-only">Ordenar estoque</span>
              <select
                value={filters.sort}
                onChange={(event) => updateParam('sort', event.target.value)}
              >
                <option value="NAME_ASC">Nome A–Z</option>
                <option value="QUANTITY_ASC">Menor saldo</option>
                <option value="QUANTITY_DESC">Maior saldo</option>
                <option value="UPDATED_DESC">Atualização recente</option>
              </select>
            </label>
            <button
              className="sf-products28-clear"
              disabled={
                !(
                  filters.query ||
                  filters.categoryId ||
                  filters.status !== 'ALL' ||
                  filters.sort !== 'NAME_ASC'
                )
              }
              onClick={clearFilters}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                close
              </span>
              Limpar filtros
            </button>
          </section>
          <div className="sf-filter-chips" role="group" aria-label="Filtros rápidos">
            {[
              { value: 'ALL', label: 'Todos' },
              { value: 'LOW', label: `Críticos (${metrics.low})` },
              { value: 'OUT', label: `Esgotados (${metrics.out})` },
              { value: 'AVAILABLE', label: 'Regulares' },
            ].map((option) => (
              <button
                key={option.value}
                className={filters.status === option.value ? 'is-active' : ''}
                aria-pressed={filters.status === option.value}
                onClick={() => updateParam('status', option.value)}
              >
                {option.label}
              </button>
            ))}
          </div>
          <div className="sf-results-heading">
            <span>
              <strong>{totalElements}</strong> variantes encontradas
            </span>
            {query.isFetching && <span role="status">Atualizando…</span>}
          </div>
          {!visible.length ? (
            <EmptyState
              title={filters.query ? 'Nenhum resultado encontrado' : 'Estoque vazio'}
              description={
                filters.query
                  ? 'Revise a pesquisa ou limpe os filtros para ver outras variantes.'
                  : 'Não há variantes de produto disponíveis para monitoramento.'
              }
            />
          ) : (
            <div className="sf-products28-table-wrap sf-stock-list-frame">
              <table className="sf-products28-table sf-stock-table">
                <thead>
                  <tr>
                    <th>Produto / variante</th>
                    <th>SKU / código</th>
                    <th>Disponível</th>
                    <th>Reservado</th>
                    <th>Total físico</th>
                    <th>Estoque mínimo</th>
                    <th>Status</th>
                    <th>
                      <span className="sf-sr-only">Ações</span>
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {visible.map((item) => {
                    const status = stockStatus(item);
                    return (
                      <tr
                        key={item.id}
                        className="is-clickable"
                        tabIndex={0}
                        aria-label={`Visualizar estoque de ${item.product.name}, ${item.variant.color}, tamanho ${item.variant.size}`}
                        onClick={() => openDetail(item.id)}
                        onKeyDown={(event) => {
                          if (event.target !== event.currentTarget) return;
                          if (event.key === 'Enter' || event.key === ' ') {
                            event.preventDefault();
                            openDetail(item.id);
                          }
                        }}
                      >
                        <td>
                          <div className="sf-stock-product">
                            <ProductThumb item={item} compact />
                            <div>
                              <strong>{item.product.name}</strong>
                              <span>
                                {item.variant.color} · Tam {item.variant.size}
                              </span>
                              <small>
                                {query.data?.categories.find(
                                  (category) => category.id === item.product.categoryId,
                                )?.name ?? 'Sem categoria'}
                              </small>
                            </div>
                          </div>
                        </td>
                        <td>
                          <strong className="sf-code">{item.variant.sku}</strong>
                          <span className="sf-code">
                            {item.variant.barcode ?? 'Sem código de barras'}
                          </span>
                        </td>
                        <td>
                          <strong>{item.stock?.availableQuantity ?? '—'}</strong> un
                        </td>
                        <td>{item.stock?.reservedQuantity ?? '—'} un</td>
                        <td>{item.stock?.quantity ?? '—'} un</td>
                        <td>{item.stock?.minimumStock ?? '—'} un</td>
                        <td>
                          <StockStatusBadge status={status} />
                        </td>
                        <td>
                          <button
                            className="sf-table-detail"
                            aria-label={`Detalhar ${item.product.name}, ${item.variant.color}, tamanho ${item.variant.size}`}
                            onClick={(event) => {
                              event.stopPropagation();
                              openDetail(item.id);
                            }}
                          >
                            <span className="material-symbols-outlined" aria-hidden="true">
                              chevron_right
                            </span>
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
              <div className="sf-stock-card-list">
                {visible.map((item) => {
                  const status = stockStatus(item);
                  return (
                    <article key={item.id} className="sf-stock-card">
                      <header>
                        <ProductThumb item={item} compact />
                        <div>
                          <h2>{item.product.name}</h2>
                          <span className="sf-code">#{item.variant.sku}</span>
                          <p>
                            Cor: {item.variant.color} · Tam: {item.variant.size}
                          </p>
                        </div>
                        <StockStatusBadge status={status} />
                      </header>
                      <dl>
                        <div>
                          <dt>Disponível</dt>
                          <dd>{item.stock?.availableQuantity ?? '—'} un</dd>
                        </div>
                        <div>
                          <dt>Reservado</dt>
                          <dd>{item.stock?.reservedQuantity ?? '—'} un</dd>
                        </div>
                        <div>
                          <dt>Total (mín {item.stock?.minimumStock ?? '—'})</dt>
                          <dd>{item.stock?.quantity ?? '—'} un</dd>
                        </div>
                      </dl>
                      <div className="sf-stock-card-actions">
                        <Button onClick={() => openDetail(item.id)}>
                          {status === 'OUT' ? 'Repor estoque' : 'Ajustar / movimentar'}
                        </Button>
                        <button onClick={() => openDetail(item.id)}>Ver histórico</button>
                      </div>
                      {item.stock && (
                        <small>
                          Última movimentação:{' '}
                          {item.lastMovementAt
                            ? formatInstant(item.lastMovementAt)
                            : 'sem movimentações'}
                        </small>
                      )}
                    </article>
                  );
                })}
              </div>
            </div>
          )}
          <div className="sf-products28-pagination">
            <span>
              Exibindo {firstRecord} a {lastRecord} de {totalElements} variantes
            </span>
            <span>{PAGE_SIZE} por página</span>
            <nav aria-label="Navegação da tabela de estoque">
              <button
                disabled={safePage <= 0}
                onClick={() => updateParam('page', String(safePage - 1))}
                aria-label="Página anterior"
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  chevron_left
                </span>
              </button>
              {visiblePages.map((index) => (
                <button
                  key={index}
                  className={index === safePage ? 'is-active' : ''}
                  aria-current={index === safePage ? 'page' : undefined}
                  onClick={() => updateParam('page', String(index))}
                >
                  {index + 1}
                </button>
              ))}
              <button
                disabled={safePage + 1 >= totalPages}
                onClick={() => updateParam('page', String(safePage + 1))}
                aria-label="Próxima página"
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  chevron_right
                </span>
              </button>
            </nav>
          </div>
        </>
      )}
      {variantId && detail.error && (
        <div className="sf-toast sf-toast--error" role="alert">
          A variante solicitada não existe ou não está disponível.
        </div>
      )}
      <StockDetailDialog item={selected} onClose={closeDetail} />
    </section>
  );
}
