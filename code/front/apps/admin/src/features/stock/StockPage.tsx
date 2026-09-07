import { Button, PageHeader, StatusBadge } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function StockPage() {
  const { can } = useAuth();
  const query = useQuery({
    queryKey: ['stock', 'low'],
    queryFn: ({ signal }) => api.admin.listLowStock(signal),
  });
  return (
    <>
      <PageHeader
        eyebrow="Inventário operacional"
        title="Estoque crítico"
        description="A API atual expõe posição por variante e a lista real abaixo do mínimo."
        actions={
          can('CATALOG_READ') ? (
            <Link to="/labels">
              <Button variant="secondary">Consultar etiquetas</Button>
            </Link>
          ) : undefined
        }
      />
      {query.isLoading ? (
        <LoadingState />
      ) : query.error ? (
        <QueryError error={query.error} retry={() => void query.refetch()} />
      ) : !query.data?.length ? (
        <EmptyState
          title="Estoque em dia"
          description="Nenhuma variante está abaixo do estoque mínimo."
        />
      ) : (
        <div className="sf-table-wrap">
          <table className="sf-table">
            <thead>
              <tr>
                <th>Variante</th>
                <th>Disponível</th>
                <th>Reservado</th>
                <th>Total</th>
                <th>Mínimo</th>
                <th>Atualizado</th>
                <th>Ação</th>
              </tr>
            </thead>
            <tbody>
              {query.data.map((s) => (
                <tr key={s.id}>
                  <td className="sf-code">{s.productVariantId}</td>
                  <td>
                    <StatusBadge tone="error">{s.availableQuantity}</StatusBadge>
                  </td>
                  <td>{s.reservedQuantity}</td>
                  <td>{s.quantity}</td>
                  <td>{s.minimumStock}</td>
                  <td>{formatInstant(s.updatedAt)}</td>
                  <td>
                    <Link to={`/stock/${s.productVariantId}`}>Detalhar</Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="sf-card-list">
            {query.data.map((s) => (
              <article className="sf-mobile-row" key={s.id}>
                <header>
                  <span className="sf-code">{s.productVariantId.slice(0, 12)}…</span>
                  <StatusBadge tone="error">Baixo</StatusBadge>
                </header>
                <dl>
                  <div>
                    <dt>Disponível</dt>
                    <dd>{s.availableQuantity}</dd>
                  </div>
                  <div>
                    <dt>Mínimo</dt>
                    <dd>{s.minimumStock}</dd>
                  </div>
                </dl>
                <Link to={`/stock/${s.productVariantId}`}>Ver movimentações</Link>
              </article>
            ))}
          </div>
        </div>
      )}
    </>
  );
}
