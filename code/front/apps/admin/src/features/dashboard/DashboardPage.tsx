import { Button } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { CriticalStock, DashboardMetrics, QuickActions, RecentOrders } from './DashboardSections';
import { MonthlyGoalModal, OrderDetailsModal, ProductDetailsModal } from './DashboardModal';
import { dashboardRepository } from './dashboard-repository';
import type {
  CriticalStockItem,
  DashboardOrder,
  DashboardOrderFilters,
  DashboardSummary,
  DashboardPaymentSummaryStatus,
} from './dashboard-model';

const DEFAULT_DASHBOARD_DATE = '2026-10-24';

export function DashboardPage() {
  const { can } = useAuth();
  const queryClient = useQueryClient();
  const [selectedOrder, setSelectedOrder] = useState<DashboardOrder | null>(null);
  const [selectedStock, setSelectedStock] = useState<CriticalStockItem | null>(null);
  const [selectedDate, setSelectedDate] = useState(DEFAULT_DASHBOARD_DATE);
  const [goalOpen, setGoalOpen] = useState(false);
  const [orderSearch, setOrderSearch] = useState('');
  const [debouncedOrderSearch, setDebouncedOrderSearch] = useState('');
  const [orderStatus, setDashboardPaymentSummaryStatus] = useState<'ALL' | DashboardPaymentSummaryStatus>('ALL');
  useEffect(() => {
    const timer = globalThis.setTimeout(() => setDebouncedOrderSearch(orderSearch.trim()), 250);
    return () => globalThis.clearTimeout(timer);
  }, [orderSearch]);
  const orderFilters = useMemo<DashboardOrderFilters>(
    () => ({
      date: selectedDate,
      page: 0,
      size: 5,
      ...(debouncedOrderSearch ? { search: debouncedOrderSearch } : {}),
      ...(orderStatus !== 'ALL' ? { status: orderStatus } : {}),
    }),
    [debouncedOrderSearch, orderStatus, selectedDate],
  );
  const summary = useQuery({
    queryKey: ['dashboard', 'summary', selectedDate],
    queryFn: ({ signal }) => dashboardRepository.getSummary({ date: selectedDate }, signal),
    placeholderData: (previous) => previous,
  });
  const orders = useQuery({
    queryKey: ['dashboard', 'orders', orderFilters],
    queryFn: ({ signal }) => dashboardRepository.listRecentOrders(orderFilters, signal),
    enabled: can('ORDER_READ_ALL'),
    placeholderData: (previous) => previous,
  });
  const stock = useQuery({
    queryKey: ['stock', 'low'],
    queryFn: ({ signal }) => api.admin.listLowStock(signal),
    enabled: can('STOCK_READ'),
  });
  const products = useQuery({
    queryKey: ['products', 'dashboard-stock'],
    queryFn: ({ signal }) => api.admin.listProducts({ size: 100 }, signal),
    enabled: can('CATALOG_READ') && can('STOCK_READ'),
  });
  const categories = useQuery({
    queryKey: ['categories'],
    queryFn: ({ signal }) => api.admin.listCategories(signal),
    enabled: can('CATALOG_READ'),
  });
  const orderDetails = useQuery({
    queryKey: ['dashboard', 'order', selectedOrder?.id],
    queryFn: ({ signal }) => dashboardRepository.getOrder(selectedOrder?.id ?? '', signal),
    enabled: Boolean(selectedOrder),
  });
  const productDetails = useQuery({
    queryKey: ['products', selectedStock?.product?.id],
    queryFn: ({ signal }) => api.admin.getProduct(selectedStock?.product?.id ?? '', signal),
    enabled: Boolean(selectedStock?.product?.id),
  });
  const updateGoal = useMutation({
    mutationFn: (amount: number) =>
      dashboardRepository.updateMonthlyGoal({ month: selectedDate.slice(0, 7), amount }),
    onSuccess: (goal) => {
      queryClient.setQueryData<DashboardSummary>(
        ['dashboard', 'summary', selectedDate],
        (current) => (current ? { ...current, monthGoal: goal.amount } : current),
      );
      setGoalOpen(false);
    },
  });
  const criticalItems = useMemo<CriticalStockItem[]>(
    () =>
      (stock.data ?? []).map((stockItem) => {
        const product =
          products.data?.content.find((candidate) =>
            candidate.variants.some((variant) => variant.id === stockItem.productVariantId),
          ) ?? null;
        return {
          stock: stockItem,
          product,
          variant:
            product?.variants.find((variant) => variant.id === stockItem.productVariantId) ?? null,
        };
      }),
    [products.data, stock.data],
  );

  const initialLoading =
    summary.isLoading ||
    (can('STOCK_READ') && stock.isLoading) ||
    (can('ORDER_READ_ALL') && orders.isLoading);
  if (initialLoading) return <LoadingState label="Preparando sua visão geral" />;
  if (summary.error)
    return <QueryError error={summary.error} retry={() => void summary.refetch()} />;

  return (
    <div className="sf-dashboard-page">
      <header className="sf-dashboard-header">
        <div>
          <span className="sf-eyebrow">OUSE FLOW Boutique · Painel Diretor</span>
          <h1>Visão Geral</h1>
          <p>Acompanhamento em tempo real das vendas, estoque crítico e pedidos da boutique.</p>
        </div>
        <div className="sf-dashboard-header-actions">
          <label className="sf-dashboard-date">
            <span className="material-symbols-outlined" aria-hidden="true">
              calendar_today
            </span>
            <span className="sr-only">Filtrar painel por data</span>
            <input
              type="date"
              value={selectedDate}
              onChange={(event) => {
                if (event.target.value) setSelectedDate(event.target.value);
              }}
              aria-label="Filtrar painel por data"
            />
          </label>
          {can('SALE_CREATE') && (
            <Link to="/sales/new">
              <Button>
                <span className="material-symbols-outlined" aria-hidden="true">
                  add_shopping_cart
                </span>
                Nova Venda Balcão
              </Button>
            </Link>
          )}
        </div>
      </header>
      {summary.data && (
        <DashboardMetrics
          summary={summary.data}
          lowStockCount={stock.data?.length ?? 0}
          onConfigureGoal={() => {
            updateGoal.reset();
            setGoalOpen(true);
          }}
        />
      )}
      <div className="sf-dashboard-grid">
        {orders.error ? (
          <QueryError error={orders.error} retry={() => void orders.refetch()} />
        ) : !can('ORDER_READ_ALL') ? (
          <EmptyState
            title="Pedidos restritos"
            description="Sua permissão atual não permite consultar pedidos."
          />
        ) : !orders.data?.content.length && !orderFilters.search && !orderFilters.status ? (
          <EmptyState title="Nenhum pedido recente" description="Novos pedidos aparecerão aqui." />
        ) : (
          <RecentOrders
            orders={orders.data?.content ?? []}
            search={orderSearch}
            status={orderStatus}
            updating={orders.isFetching}
            onSearchChange={setOrderSearch}
            onStatusChange={setDashboardPaymentSummaryStatus}
            onSelect={setSelectedOrder}
          />
        )}
        <div id="critical-stock" className="sf-critical-region" tabIndex={-1}>
          {stock.error || products.error ? (
            <QueryError
              error={(stock.error ?? products.error)!}
              retry={() => {
                void stock.refetch();
                void products.refetch();
              }}
            />
          ) : !can('STOCK_READ') ? (
            <EmptyState
              title="Estoque restrito"
              description="Sua permissão atual não permite consultar o estoque."
            />
          ) : !criticalItems.length ? (
            <EmptyState
              title="Estoque em dia"
              description="Nenhuma variante está abaixo do mínimo."
            />
          ) : (
            <CriticalStock items={criticalItems} onSelect={setSelectedStock} />
          )}
        </div>
      </div>
      <QuickActions />
      <MonthlyGoalModal
        open={goalOpen}
        month={selectedDate.slice(0, 7)}
        revenue={summary.data?.monthRevenue ?? 0}
        currentGoal={summary.data?.monthGoal ?? 0}
        saving={updateGoal.isPending}
        error={updateGoal.error}
        onSave={(amount) => updateGoal.mutate(amount)}
        onClose={() => setGoalOpen(false)}
      />
      <OrderDetailsModal
        order={selectedOrder}
        query={orderDetails}
        onClose={() => setSelectedOrder(null)}
      />
      <ProductDetailsModal
        productId={
          selectedStock ? (selectedStock.product?.id ?? selectedStock.stock.productVariantId) : null
        }
        categoryName={
          categories.data?.find((category) => category.id === selectedStock?.product?.categoryId)
            ?.name ?? null
        }
        stock={selectedStock?.stock ?? null}
        query={productDetails}
        onClose={() => setSelectedStock(null)}
      />
    </div>
  );
}
