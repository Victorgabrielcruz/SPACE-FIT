import { Button, Field, PageHeader, Pagination, StatusBadge } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { productQueries } from './queries';
import { productRow } from './view-model';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';

export function ProductsPage() {
  const { can } = useAuth();
  const qc = useQueryClient();
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const result = useQuery({
    queryKey: ['products', query, page],
    queryFn: ({ signal }) => productQueries.list(query, page, signal),
  });
  const rows = result.data?.content.map(productRow) ?? [];
  const status = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) =>
      api.admin.updateProductStatus(id, { active }),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['products'] }),
  });
  const featured = useMutation({
    mutationFn: ({ id, value }: { id: string; value: boolean }) =>
      api.admin.updateProductFeatured(id, { featured: value }),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['products'] }),
  });
  return (
    <>
      <PageHeader
        eyebrow="Gestão de acervo"
        title="Catálogo de produtos"
        description={
          result.data
            ? `${result.data.totalElements} produtos cadastrados no inventário.`
            : 'Consulte e mantenha o catálogo da boutique.'
        }
        actions={
          can('PRODUCT_CREATE') ? (
            <Link to="/products/new">
              <Button>Novo produto</Button>
            </Link>
          ) : undefined
        }
      />
      <div className="sf-toolbar sf-surface">
        <Field label="Buscar por nome">
          <input
            value={query}
            onChange={(e) => {
              setQuery(e.target.value);
              setPage(0);
            }}
            placeholder="Nome do produto"
          />
        </Field>
      </div>
      {(status.error || featured.error) && <QueryError error={(status.error ?? featured.error)!} />}
      {result.isLoading ? (
        <LoadingState label="Carregando produtos" />
      ) : result.error ? (
        <QueryError error={result.error} retry={() => void result.refetch()} />
      ) : !rows.length ? (
        <EmptyState />
      ) : (
        <>
          <div className="sf-table-wrap">
            <table className="sf-table">
              <thead>
                <tr>
                  <th>Produto</th>
                  <th>Categoria</th>
                  <th>Status</th>
                  <th>Destaque</th>
                  <th>Variantes</th>
                  <th>Preço base</th>
                  <th>Ações</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((row) => {
                  const product = result.data!.content.find((item) => item.id === row.id)!;
                  const canStatus = can(product.active ? 'PRODUCT_DEACTIVATE' : 'PRODUCT_ACTIVATE');
                  return (
                    <tr key={row.id}>
                      <td>
                        <strong>{row.name}</strong>
                      </td>
                      <td className="sf-code">{row.categoryId.slice(0, 8)}…</td>
                      <td>
                        <StatusBadge tone={row.status === 'Ativo' ? 'success' : 'neutral'}>
                          {row.status}
                        </StatusBadge>
                      </td>
                      <td>
                        {row.featured ? <StatusBadge tone="accent">Destaque</StatusBadge> : '—'}
                      </td>
                      <td>{row.variants}</td>
                      <td>{row.price}</td>
                      <td>
                        <div className="sf-row-actions">
                          {can('PRODUCT_UPDATE') && (
                            <Link to={`/products/${row.id}/edit`}>Editar</Link>
                          )}
                          {canStatus && (
                            <Button
                              variant="secondary"
                              onClick={() => status.mutate({ id: row.id, active: !product.active })}
                            >
                              {product.active ? 'Desativar' : 'Ativar'}
                            </Button>
                          )}
                          {can('PRODUCT_UPDATE') && (
                            <Button
                              variant="ghost"
                              onClick={() =>
                                featured.mutate({ id: row.id, value: !product.featured })
                              }
                            >
                              {product.featured ? 'Remover destaque' : 'Destacar'}
                            </Button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            <div className="sf-card-list">
              {rows.map((row) => {
                const product = result.data!.content.find((item) => item.id === row.id)!;
                const canStatus = can(product.active ? 'PRODUCT_DEACTIVATE' : 'PRODUCT_ACTIVATE');
                return (
                  <article className="sf-mobile-row" key={row.id}>
                    <header>
                      <strong>{row.name}</strong>
                      <StatusBadge tone={row.status === 'Ativo' ? 'success' : 'neutral'}>
                        {row.status}
                      </StatusBadge>
                    </header>
                    <dl>
                      <div>
                        <dt>Preço</dt>
                        <dd>{row.price}</dd>
                      </div>
                      <div>
                        <dt>Variantes</dt>
                        <dd>{row.variants}</dd>
                      </div>
                    </dl>
                    <div className="sf-row-actions">
                      {can('PRODUCT_UPDATE') && (
                        <Link to={`/products/${row.id}/edit`}>Editar produto</Link>
                      )}
                      {canStatus && (
                        <Button
                          variant="secondary"
                          onClick={() => status.mutate({ id: row.id, active: !product.active })}
                        >
                          {product.active ? 'Desativar' : 'Ativar'}
                        </Button>
                      )}
                    </div>
                  </article>
                );
              })}
            </div>
            <Pagination page={page} totalPages={result.data?.totalPages ?? 0} onChange={setPage} />
          </div>
        </>
      )}
    </>
  );
}
