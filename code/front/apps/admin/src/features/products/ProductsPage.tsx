import type { AdminProductResponse, AdminProductSearchQuery } from '@space-fit/contracts';
import { Button, Modal, StatusBadge } from '@space-fit/ui';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useState } from 'react';
import { Link, NavLink, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { money } from '../../view-models/format';

const pageSizes = [10, 20, 50] as const;
const productOrders = {
	CREATED_AT_DESC: { sortBy: 'CREATED_AT', sortDirection: 'DESC' },
	UPDATED_AT_DESC: { sortBy: 'UPDATED_AT', sortDirection: 'DESC' },
	NAME_ASC: { sortBy: 'NAME', sortDirection: 'ASC' },
	NAME_DESC: { sortBy: 'NAME', sortDirection: 'DESC' },
	PRICE_ASC: { sortBy: 'PRICE', sortDirection: 'ASC' },
	PRICE_DESC: { sortBy: 'PRICE', sortDirection: 'DESC' },
} as const;

function ProductImage({ product }: { product: AdminProductResponse }) {
  const image = product.images.find((item) => item.primary) ?? product.images[0];
  return image ? (
    <img className="sf-catalog-image" src={image.url} alt={`${product.name}, foto principal`} />
  ) : (
    <span className="sf-catalog-image sf-catalog-image--empty" aria-label={`${product.name}, sem foto`}>
      <span className="material-symbols-outlined" aria-hidden="true">image_not_supported</span>
    </span>
  );
}

function buildProductQuery(
  query: string,
  categoryId: string,
  status: string,
  featured: string,
	order: string,
  page: number,
  size: number,
): AdminProductSearchQuery {
  const request: AdminProductSearchQuery = { page, size };
  if (query) request.query = query;
  if (categoryId) request.categoryId = categoryId;
  if (status) request.active = status === 'active';
  if (featured) request.featured = featured === 'yes';
	const selectedOrder = productOrders[order as keyof typeof productOrders] ?? productOrders.CREATED_AT_DESC;
	request.sortBy = selectedOrder.sortBy;
	request.sortDirection = selectedOrder.sortDirection;
  return request;
}

async function fetchAllProducts(query: AdminProductSearchQuery = {}, signal?: AbortSignal) {
  const first = await api.admin.listProducts({ ...query, page: 0, size: 100 }, signal);
  const remaining = await Promise.all(
    Array.from({ length: Math.max(first.totalPages - 1, 0) }, (_, index) =>
      api.admin.listProducts({ ...query, page: index + 1, size: 100 }, signal),
    ),
  );
  return [first, ...remaining].flatMap((result) => result.content);
}

function downloadCsv(products: AdminProductResponse[], categoryNames: Map<string, string>) {
  const escape = (value: string | number | boolean) => `"${String(value).replaceAll('"', '""')}"`;
  const rows = products.map((product) => [
    product.name,
    product.variants[0]?.sku ?? '',
    categoryNames.get(product.categoryId) ?? '',
    product.active ? 'Ativo' : 'Inativo',
    product.featured ? 'Sim' : 'Não',
    product.variants.length,
    product.price,
  ]);
  const csv = [
    ['Nome', 'SKU base', 'Categoria', 'Status', 'Destaque', 'Variantes', 'Preço base'],
    ...rows,
  ].map((row) => row.map(escape).join(';')).join('\r\n');
  const url = URL.createObjectURL(new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8' }));
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = 'catalogo-space-fit.csv';
  anchor.click();
  URL.revokeObjectURL(url);
}

export function ProductsPage() {
  const { can } = useAuth();
  const qc = useQueryClient();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const query = params.get('query') ?? '';
  const categoryId = params.get('categoryId') ?? '';
  const statusFilter = params.get('status') ?? '';
  const featuredFilter = params.get('featured') ?? '';
	const order = params.get('order') ?? 'CREATED_AT_DESC';
  const page = Math.max(0, Number(params.get('page') ?? 0) || 0);
  const requestedSize = Number(params.get('size') ?? pageSizes[0]);
  const size = pageSizes.includes(requestedSize as (typeof pageSizes)[number]) ? requestedSize : pageSizes[0];
  const [search, setSearch] = useState(query);
  const [pendingStatus, setPendingStatus] = useState<AdminProductResponse | null>(null);
	const [pendingDuplicate, setPendingDuplicate] = useState<AdminProductResponse | null>(null);
	const [pendingDelete, setPendingDelete] = useState<AdminProductResponse | null>(null);

  function updateParams(values: Record<string, string | number | null>, resetPage = true) {
    const next = new URLSearchParams(params);
    Object.entries(values).forEach(([key, value]) => {
      if (value === null || value === '') next.delete(key);
      else next.set(key, String(value));
    });
    if (resetPage) next.delete('page');
    setParams(next, { replace: true });
  }

  useEffect(() => setSearch(query), [query]);
  useEffect(() => {
    const timer = window.setTimeout(() => {
      if (search !== query) updateParams({ query: search.trim() });
    }, 350);
    return () => window.clearTimeout(timer);
  }, [search, query]);

  const categories = useQuery({
    queryKey: ['categories'],
    queryFn: ({ signal }) => api.admin.listCategories(signal),
  });
  const products = useQuery({
    queryKey: ['products', query, categoryId, statusFilter, featuredFilter, order, page, size],
    queryFn: ({ signal }) => api.admin.listProducts(
      buildProductQuery(query, categoryId, statusFilter, featuredFilter, order, page, size),
      signal,
    ),
    placeholderData: keepPreviousData,
  });
  const catalogSummary = useQuery({
    queryKey: ['products', 'catalog-summary'],
    queryFn: ({ signal }) => api.admin.getCatalogSummary(signal),
  });
  const categoryNames = useMemo(
    () => new Map(categories.data?.map((item) => [item.id, item.name]) ?? []),
    [categories.data],
  );
  const exportCatalog = useMutation({
    mutationFn: async () => {
      downloadCsv(
        await fetchAllProducts(buildProductQuery(query, categoryId, statusFilter, featuredFilter, order, 0, 100)),
        categoryNames,
      );
    },
  });
  const changeStatus = useMutation({
    mutationFn: (product: AdminProductResponse) => api.admin.updateProductStatus(product.id, { active: !product.active }),
    onSuccess: () => {
      setPendingStatus(null);
      void qc.invalidateQueries({ queryKey: ['products'] });
    },
  });
	const duplicateProduct = useMutation({ mutationFn: (product: AdminProductResponse) => api.admin.duplicateProduct(product.id), onSuccess: () => { setPendingDuplicate(null); void qc.invalidateQueries({ queryKey: ['products'] }); } });
	const deleteProduct = useMutation({ mutationFn: (product: AdminProductResponse) => api.admin.deleteProduct(product.id), onSuccess: () => { setPendingDelete(null); void qc.invalidateQueries({ queryKey: ['products'] }); } });
  const items = products.data?.content ?? [];
  const total = products.data?.totalElements ?? 0;
  const totalPages = products.data?.totalPages ?? 0;
  const firstRecord = total ? page * size + 1 : 0;
  const lastRecord = Math.min((page + 1) * size, total);
  const pageWindowStart = Math.max(0, Math.min(page - 1, Math.max(totalPages - 3, 0)));
  const visiblePages = Array.from(
    { length: Math.min(3, totalPages) },
    (_, index) => pageWindowStart + index,
  );
  const activeFilters = Boolean(query || categoryId || statusFilter || featuredFilter || order !== 'CREATED_AT_DESC');

  return (
    <section className="sf-products-screen28">
      <header className="sf-products28-heading">
        <div>
          <span className="sf-eyebrow">Gestão de acervo</span>
          <h1>Catálogo de Produtos</h1>
          <p>Exibindo <strong>{items.length}</strong> de <strong>{total}</strong> produtos cadastrados no inventário online</p>
        </div>
        <div className="sf-products28-heading-actions">
          <Button variant="secondary" onClick={() => exportCatalog.mutate()} disabled={!items.length} busy={exportCatalog.isPending}>
            <span className="material-symbols-outlined" aria-hidden="true">file_download</span>Exportar CSV
          </Button>
          {can('PRODUCT_CREATE') && <Link className="sf-button sf-button--primary" to="/products/new"><span className="material-symbols-outlined" aria-hidden="true">add</span>Novo produto</Link>}
        </div>
      </header>
      <nav className="sf-catalog-tabs" aria-label="Seções do catálogo"><NavLink to="/products" end><span>Produtos</span></NavLink><NavLink to="/categories"><span>Categorias</span></NavLink></nav>
      {exportCatalog.error && <QueryError error={exportCatalog.error} />}

      <div className="sf-products28-metrics" aria-label="Resumo do catálogo">
        <article><header><span>Produtos ativos</span><span className="material-symbols-outlined" aria-hidden="true">check_circle</span></header><strong>{catalogSummary.isLoading ? '—' : (catalogSummary.data?.activeProducts ?? 0)}</strong><small>+{catalogSummary.data?.newThisMonth ?? 0} este mês</small></article>
        <article><header><span>Itens em destaque</span><span className="material-symbols-outlined" aria-hidden="true">stars</span></header><strong>{catalogSummary.isLoading ? '—' : (catalogSummary.data?.featuredProducts ?? 0)}</strong><small>Vitrine principal</small></article>
        <article><header><span>Variantes mapeadas</span><span className="material-symbols-outlined" aria-hidden="true">dataset</span></header><strong>{catalogSummary.isLoading ? '—' : (catalogSummary.data?.totalVariants ?? 0)}</strong><small>Tamanhos & cores</small></article>
        <article><header><span>Preço médio acervo</span><span className="material-symbols-outlined" aria-hidden="true">payments</span></header><strong>{catalogSummary.isLoading ? '—' : money.format(catalogSummary.data?.averagePrice ?? 0)}</strong><small>Média do acervo</small></article>
      </div>

      <div className="sf-products28-filter-panel">
        <label className="sf-products28-search">
          <span className="sr-only">Buscar por nome, SKU ou marca</span>
          <span className="material-symbols-outlined" aria-hidden="true">search</span>
          <input id="catalog-search" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Buscar por nome, SKU ou marca..." />
          {products.isFetching && !products.isLoading && <span className="sf-inline-spinner" aria-label="Pesquisando" />}
        </label>
        <label><span className="sr-only">Filtrar por categoria</span><select id="filter-category" value={categoryId} onChange={(event) => updateParams({ categoryId: event.target.value })}><option value="">Categoria: Todas</option>{categories.data?.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}</select></label>
        <label><span className="sr-only">Filtrar por status</span><select id="filter-status" value={statusFilter} onChange={(event) => updateParams({ status: event.target.value })}><option value="">Status: Todos</option><option value="active">Ativo</option><option value="inactive">Inativo</option></select></label>
        <label><span className="sr-only">Filtrar por destaque</span><select id="filter-featured" value={featuredFilter} onChange={(event) => updateParams({ featured: event.target.value })}><option value="">Destaque: Todos</option><option value="yes">Sim (Vitrine)</option><option value="no">Não</option></select></label>
		<label><span className="sr-only">Ordenar produtos</span><select id="sort-products" value={order} onChange={(event) => updateParams({ order: event.target.value })}><option value="CREATED_AT_DESC">Mais recentes</option><option value="UPDATED_AT_DESC">Atualizados recentemente</option><option value="NAME_ASC">Nome A–Z</option><option value="NAME_DESC">Nome Z–A</option><option value="PRICE_ASC">Menor preço</option><option value="PRICE_DESC">Maior preço</option></select></label>
        <button id="btn-reset-filters" className="sf-products28-clear" onClick={() => { setSearch(''); setParams({}, { replace: true }); }} disabled={!activeFilters}><span className="material-symbols-outlined" aria-hidden="true">close</span>Limpar filtros</button>
      </div>

      {products.isLoading ? <LoadingState label="Carregando catálogo" /> : products.error ? <QueryError error={products.error} retry={() => void products.refetch()} /> : !items.length ? <EmptyState title={activeFilters ? 'Nenhum produto encontrado' : 'Catálogo vazio'} description={activeFilters ? 'Revise ou limpe os filtros para ampliar a busca.' : 'Cadastre o primeiro produto para começar.'} /> : (
        <div className="sf-products28-table-wrap">
          <table className="sf-products28-table">
            <thead><tr><th>Foto</th><th>Nome & SKU base</th><th>Categoria</th><th>Status</th><th>Destaque</th><th>Variantes</th><th>Preço base</th><th>Ações</th></tr></thead>
            <tbody>{items.map((product) => <tr
              key={product.id}
              className={can('PRODUCT_UPDATE') ? 'is-clickable' : undefined}
              tabIndex={can('PRODUCT_UPDATE') ? 0 : undefined}
              aria-label={can('PRODUCT_UPDATE') ? `Editar produto ${product.name}` : undefined}
              onClick={() => { if (can('PRODUCT_UPDATE')) navigate(`/products/${product.id}/edit`); }}
              onKeyDown={(event) => {
                if (event.target !== event.currentTarget || !can('PRODUCT_UPDATE')) return;
                if (event.key === 'Enter' || event.key === ' ') {
                  event.preventDefault();
                  navigate(`/products/${product.id}/edit`);
                }
              }}
            >
              <td><ProductImage product={product} /></td>
              <td><div className="sf-products28-name"><strong>{product.name}</strong><small>SKU: {product.variants[0]?.sku ?? 'Não informado'}</small></div></td>
              <td><span className="sf-products28-category">{categoryNames.get(product.categoryId) ?? 'Sem categoria'}</span></td>
              <td><StatusBadge tone={product.active ? 'success' : 'neutral'}>{product.active ? 'Ativo' : 'Inativo'}</StatusBadge></td>
              <td>{product.featured ? <span className="sf-products28-featured"><span className="material-symbols-outlined" aria-hidden="true">star</span>Destaque</span> : '—'}</td>
              <td><span className="sf-products28-variants"><span className="material-symbols-outlined" aria-hidden="true">layers</span>{product.variants.length} {product.variants.length === 1 ? 'variação' : 'variações'}</span></td>
              <td><strong>{money.format(product.price)}</strong></td>
              <td><div className="sf-products28-actions" onClick={(event) => event.stopPropagation()}>
                {can('PRODUCT_UPDATE') && <Link to={`/products/${product.id}/edit`} aria-label={`Editar produto ${product.name}`} title="Editar Produto"><span className="material-symbols-outlined" aria-hidden="true">edit</span></Link>}
                {can('PRODUCT_UPDATE') && <Link to={`/products/${product.id}/edit#gestao-variantes`} aria-label={`Gerenciar variantes de ${product.name}`} title="Gerenciar Variantes"><span className="material-symbols-outlined" aria-hidden="true">tune</span></Link>}
				{can('PRODUCT_CREATE') && <button type="button" onClick={() => setPendingDuplicate(product)} aria-label={`Duplicar produto ${product.name}`} title="Duplicar Produto"><span className="material-symbols-outlined" aria-hidden="true">content_copy</span></button>}
				{can('PRODUCT_DELETE') && <button type="button" onClick={() => setPendingDelete(product)} aria-label={`Excluir produto ${product.name}`} title="Excluir Produto"><span className="material-symbols-outlined" aria-hidden="true">delete</span></button>}
                {can(product.active ? 'PRODUCT_DEACTIVATE' : 'PRODUCT_ACTIVATE') && <label className="sf-products28-switch" title={product.active ? 'Desativar Produto' : 'Ativar Produto'}><span className="sr-only">{product.active ? 'Desativar' : 'Ativar'} {product.name}</span><input type="checkbox" checked={product.active} onChange={() => setPendingStatus(product)} /><i aria-hidden="true" /></label>}
              </div></td>
            </tr>)}</tbody>
          </table>
        </div>
      )}

      <div id="catalog-pagination" className="sf-products28-pagination">
        <span>Exibindo {firstRecord} a {lastRecord} de {total} registros</span>
        <label>Linhas:<select id="items-per-page" value={size} onChange={(event) => updateParams({ size: Number(event.target.value) })}>{pageSizes.map((value) => <option key={value} value={value}>{value} por página</option>)}</select></label>
        <nav aria-label="Navegação da tabela">
          <button disabled={page <= 0} onClick={() => updateParams({ page: page - 1 }, false)} aria-label="Página anterior"><span className="material-symbols-outlined" aria-hidden="true">chevron_left</span></button>
          {visiblePages.map((index) => <button key={index} className={index === page ? 'is-active' : ''} aria-current={index === page ? 'page' : undefined} onClick={() => updateParams({ page: index }, false)}>{index + 1}</button>)}
          <button disabled={page + 1 >= totalPages} onClick={() => updateParams({ page: page + 1 }, false)} aria-label="Próxima página"><span className="material-symbols-outlined" aria-hidden="true">chevron_right</span></button>
        </nav>
      </div>

      <Modal open={Boolean(pendingStatus)} title={pendingStatus?.active ? 'Desativar produto' : 'Ativar produto'} onClose={() => !changeStatus.isPending && setPendingStatus(null)} actions={<><Button variant="secondary" onClick={() => setPendingStatus(null)} disabled={changeStatus.isPending}>Cancelar</Button><Button variant={pendingStatus?.active ? 'danger' : 'primary'} busy={changeStatus.isPending} onClick={() => pendingStatus && changeStatus.mutate(pendingStatus)}>Confirmar</Button></>}>
        <p>{pendingStatus?.active ? `“${pendingStatus.name}” deixará de ficar disponível nos canais de venda.` : `“${pendingStatus?.name}” voltará a ficar disponível, respeitando o estoque das variantes.`}</p>
        {changeStatus.error && <QueryError error={changeStatus.error} />}
      </Modal>
	  <Modal open={Boolean(pendingDuplicate)} title="Duplicar produto" onClose={() => !duplicateProduct.isPending && setPendingDuplicate(null)} actions={<><Button variant="secondary" onClick={() => setPendingDuplicate(null)} disabled={duplicateProduct.isPending}>Cancelar</Button><Button busy={duplicateProduct.isPending} onClick={() => pendingDuplicate && duplicateProduct.mutate(pendingDuplicate)}>Duplicar</Button></>}><p>A cópia será criada inativa, com novos SKUs e estoque zerado. Imagens e códigos de barras não serão copiados.</p>{duplicateProduct.error && <QueryError error={duplicateProduct.error} />}</Modal>
	  <Modal open={Boolean(pendingDelete)} title="Excluir produto" onClose={() => !deleteProduct.isPending && setPendingDelete(null)} actions={<><Button variant="secondary" onClick={() => setPendingDelete(null)} disabled={deleteProduct.isPending}>Cancelar</Button><Button variant="danger" busy={deleteProduct.isPending} onClick={() => pendingDelete && deleteProduct.mutate(pendingDelete)}>Excluir</Button></>}><p>O produto só será excluído se nenhuma variante possuir movimentação, reserva ou etiqueta emitida. Esta ação é permanente.</p>{deleteProduct.error && <QueryError error={deleteProduct.error} />}</Modal>
    </section>
  );
}
