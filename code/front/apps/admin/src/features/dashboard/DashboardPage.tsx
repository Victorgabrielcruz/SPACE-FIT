import { DataState, MetricCard, PageHeader, StatusBadge, Surface } from '@space-fit/ui';
import { useQuery } from '@tanstack/react-query';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import {
  EmptyState,
  LoadingState,
  QueryError,
  UnavailableState,
} from '../../components/AsyncState';

export function DashboardPage() {
  const { can } = useAuth();
  const stock = useQuery({
    queryKey: ['stock', 'low'],
    queryFn: ({ signal }) => api.admin.listLowStock(signal),
    enabled: can('STOCK_READ'),
  });
  const products = useQuery({
    queryKey: ['products', 'dashboard'],
    queryFn: ({ signal }) => api.admin.listProducts({ size: 5 }, signal),
    enabled: can('CATALOG_READ'),
  });
  return (
    <>
      <PageHeader
        eyebrow="Saúde da boutique · Painel direto"
        title="Visão geral"
        description="Acompanhamento operacional com dados disponíveis no backend atual."
      />
      <section className="sf-metrics" aria-label="Indicadores">
        <MetricCard label="Faturamento hoje" value="Indisponível" detail="Aguardando Reporting" />
        <MetricCard label="Vendas do mês" value="Indisponível" detail="Aguardando Sales" />
        <MetricCard
          label="Estoque crítico"
          value={stock.data ? String(stock.data.length) : '—'}
          detail="variantes abaixo do mínimo"
          tone={stock.data?.length ? 'error' : undefined}
        />
        <MetricCard
          label="Produtos encontrados"
          value={products.data ? String(products.data.totalElements) : '—'}
          detail="consulta real do catálogo"
          tone="success"
        />
      </section>
      <div className="sf-grid-two">
        <Surface>
          <div style={{ padding: 20 }}>
            <h2>Produtos recentes</h2>
            {!can('CATALOG_READ') ? (
              <DataState
                kind="denied"
                title="Catálogo restrito"
                description="Sem permissão CATALOG_READ."
              />
            ) : products.isLoading ? (
              <LoadingState />
            ) : products.error ? (
              <QueryError error={products.error} retry={() => void products.refetch()} />
            ) : !products.data?.content.length ? (
              <EmptyState />
            ) : (
              <ul>
                {products.data.content.map((p) => (
                  <li
                    key={p.id}
                    style={{ padding: '12px 0', borderBottom: '1px solid var(--sf-border)' }}
                  >
                    <strong>{p.name}</strong> ·{' '}
                    <StatusBadge tone={p.active ? 'success' : 'neutral'}>
                      {p.active ? 'Ativo' : 'Inativo'}
                    </StatusBadge>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </Surface>
        <Surface>
          <div style={{ padding: 20 }}>
            <h2>Estoque crítico</h2>
            {!can('STOCK_READ') ? (
              <DataState
                kind="denied"
                title="Estoque restrito"
                description="Sem permissão STOCK_READ."
              />
            ) : stock.isLoading ? (
              <LoadingState />
            ) : stock.error ? (
              <QueryError error={stock.error} retry={() => void stock.refetch()} />
            ) : !stock.data?.length ? (
              <EmptyState
                title="Estoque em dia"
                description="Nenhuma variante está abaixo do mínimo."
              />
            ) : (
              <ul>
                {stock.data.map((item) => (
                  <li
                    key={item.id}
                    style={{ padding: '12px 0', borderBottom: '1px solid var(--sf-border)' }}
                  >
                    Variante <span className="sf-code">{item.productVariantId}</span> ·{' '}
                    <StatusBadge tone="error">{item.availableQuantity} disponível</StatusBadge>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </Surface>
      </div>
      <div style={{ marginTop: 20 }}>
        <UnavailableState module="Métricas financeiras e pedidos" />
      </div>
    </>
  );
}
