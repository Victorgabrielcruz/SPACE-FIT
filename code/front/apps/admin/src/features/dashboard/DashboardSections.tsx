import { StatusBadge } from '@space-fit/ui';
import { dashboardPaymentBadge } from './dashboard-payment-adapter';
import { Link } from 'react-router-dom';
import type {
  CriticalStockItem,
  DashboardOrder,
  DashboardSummary,
  DashboardPaymentSummaryStatus,
} from './dashboard-model';
import { money, formatInstant } from '../../view-models/format';

function Icon({ children }: { children: string }) {
  return (
    <span className="material-symbols-outlined" aria-hidden="true">
      {children}
    </span>
  );
}

export function DashboardMetrics({
  summary,
  lowStockCount,
  onConfigureGoal,
}: {
  summary: DashboardSummary;
  lowStockCount: number;
  onConfigureGoal: () => void;
}) {
  const goal = Math.round((summary.monthRevenue / summary.monthGoal) * 100);
  const cards: Array<{
    label: string;
    value: string;
    icon: string;
    detail: string;
    tone: 'success' | 'neutral' | 'error' | 'warning';
    href?: string;
    to?: string;
    action?: 'configure-goal';
    actionLabel?: string;
  }> = [
    {
      label: 'Faturamento hoje',
      value: money.format(summary.todayRevenue),
      icon: 'account_balance_wallet',
      detail: `${summary.todayOrders} pedidos`,
      tone: 'success',
    },
    {
      label: 'Vendas do mês',
      value: money.format(summary.monthRevenue),
      icon: 'pie_chart',
      detail: `${goal}% da meta de ${money.format(summary.monthGoal)}`,
      tone: 'neutral',
      action: 'configure-goal',
      actionLabel: 'Configurar meta mensal',
    },
    {
      label: 'Alerta de reposição',
      value: `${String(lowStockCount).padStart(2, '0')} itens`,
      icon: 'warning',
      detail: 'Abaixo do estoque mínimo',
      tone: 'error',
      href: '#critical-stock',
      actionLabel: 'Ir para estoque crítico',
    },
    {
      label: 'Pedidos a despachar',
      value: `${String(summary.ordersToDispatch).padStart(2, '0')} pedidos`,
      icon: 'inventory_2',
      detail: 'Aguardando separação',
      tone: 'warning',
      to: '/orders',
      actionLabel: 'Ir para pedidos',
    },
  ];
  return (
    <section className="sf-dashboard-metrics" aria-label="Indicadores da boutique">
      {cards.map((card) => {
        const content = (
          <>
            <div>
              <span>{card.label}</span>
              <Icon>{card.icon}</Icon>
            </div>
            <strong>{card.value}</strong>
            <small>{card.detail}</small>
          </>
        );
        const accessibleLabel = `${card.label}: ${card.value}. ${card.detail}.${card.actionLabel ? ` ${card.actionLabel}` : ''}`;
        return card.action === 'configure-goal' ? (
          <button
            type="button"
            className={`sf-dashboard-metric is-${card.tone} is-clickable`}
            key={card.label}
            aria-label={accessibleLabel}
            onClick={onConfigureGoal}
          >
            {content}
          </button>
        ) : card.to ? (
          <Link
            className={`sf-dashboard-metric is-${card.tone} is-clickable`}
            to={card.to}
            key={card.label}
            aria-label={accessibleLabel}
          >
            {content}
          </Link>
        ) : card.href ? (
          <a
            className={`sf-dashboard-metric is-${card.tone} is-clickable`}
            href={card.href}
            key={card.label}
            aria-label={accessibleLabel}
          >
            {content}
          </a>
        ) : (
          <article className={`sf-dashboard-metric is-${card.tone}`} key={card.label}>
            {content}
          </article>
        );
      })}
    </section>
  );
}

function orderTotal(order: DashboardOrder) {
  return order.items.reduce((sum, item) => sum + item.quantity * item.unitPrice, 0);
}

export function RecentOrders({
  orders,
  search,
  status,
  updating,
  onSearchChange,
  onStatusChange,
  onSelect,
}: {
  orders: DashboardOrder[];
  search: string;
  status: 'ALL' | DashboardPaymentSummaryStatus;
  updating: boolean;
  onSearchChange: (value: string) => void;
  onStatusChange: (value: 'ALL' | DashboardPaymentSummaryStatus) => void;
  onSelect: (order: DashboardOrder) => void;
}) {
  return (
    <section
      className="sf-dashboard-panel sf-orders-panel"
      aria-labelledby="recent-orders-title"
      aria-busy={updating}
    >
      <header className="sf-panel-heading">
        <div>
          <h2 id="recent-orders-title">Últimos Pedidos da Loja &amp; Balcão</h2>
          <p>Sincronização instantânea com PDV e catálogo digital</p>
        </div>
        <div className="sf-order-tools">
          <label>
            <Icon>search</Icon>
            <input
              type="search"
              placeholder="Filtrar pedido..."
              aria-label="Filtrar pedidos recentes"
              value={search}
              onChange={(event) => onSearchChange(event.target.value)}
            />
          </label>
          <label className="sf-order-status">
            <Icon>tune</Icon>
            <select
              aria-label="Filtrar pedidos por status"
              value={status}
              onChange={(event) => onStatusChange(event.target.value as 'ALL' | DashboardPaymentSummaryStatus)}
            >
              <option value="ALL">Todos</option>
              <option value="PAID">Pagos</option>
              <option value="AWAITING">Aguardando</option>
            </select>
          </label>
        </div>
      </header>
      <div className="sf-dashboard-table-wrap">
        <table className="sf-dashboard-table">
          <thead>
            <tr>
              <th>ID pedido</th>
              <th>Data/hora</th>
              <th>Cliente</th>
              <th>Canal</th>
              <th>Itens</th>
              <th>Total</th>
              <th>Status</th>
              <th>
                <span className="sr-only">Ações</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {orders.map((order) => (
              <tr key={order.id} onClick={() => onSelect(order)}>
                <td>
                  <button className="sf-row-link" onClick={() => onSelect(order)}>
                    #{order.id}
                  </button>
                </td>
                <td>{formatInstant(order.placedAt)}</td>
                <td>
                  <strong>{order.customerName}</strong>
                  <small>{order.customerEmail}</small>
                </td>
                <td>
                  <span className="sf-channel">
                    <Icon>{order.channel === 'COUNTER' ? 'storefront' : 'shopping_bag'}</Icon>
                    {order.channel === 'COUNTER' ? 'Balcão' : 'E-commerce'}
                  </span>
                </td>
                <td>{order.items.reduce((sum, item) => sum + item.quantity, 0)} produtos</td>
                <td>
                  <strong>{money.format(orderTotal(order))}</strong>
                </td>
                <td>
                  <StatusBadge tone={dashboardPaymentBadge(order.status).tone}>
                    {dashboardPaymentBadge(order.status).label}
                  </StatusBadge>
                </td>
                <td>
                  <button
                    className="sf-table-detail"
                    aria-label={`Ver detalhes do pedido ${order.id}`}
                    onClick={(event) => {
                      event.stopPropagation();
                      onSelect(order);
                    }}
                  >
                    <Icon>visibility</Icon>
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="sf-dashboard-order-list">
        {orders.map((order) => (
          <button key={order.id} className="sf-order-card" onClick={() => onSelect(order)}>
            <span className="sf-order-card-top">
              <strong>#{order.id}</strong>
              <StatusBadge tone={dashboardPaymentBadge(order.status).tone}>
                {dashboardPaymentBadge(order.status).label}
              </StatusBadge>
            </span>
            <span className="sf-order-card-customer">
              {order.customerName}
              <small>
                {formatInstant(order.placedAt)} ·{' '}
                {order.channel === 'COUNTER' ? 'Balcão' : 'E-commerce'}
              </small>
            </span>
            <span className="sf-order-card-bottom">
              <span>
                {order.items.length} {order.items.length === 1 ? 'item' : 'itens'}
              </span>
              <strong>{money.format(orderTotal(order))}</strong>
              <Icon>chevron_right</Icon>
            </span>
          </button>
        ))}
      </div>
      {!orders.length && (
        <p className="sf-orders-empty">Nenhum pedido corresponde aos filtros.</p>
      )}
      <footer>
        <span role="status" aria-live="polite">
          {updating
            ? 'Atualizando pedidos...'
            : `Mostrando ${orders.length} ${orders.length === 1 ? 'pedido recente' : 'pedidos recentes'}`}
        </span>
        <Link to="/orders">
          Ver todos os pedidos <Icon>arrow_forward</Icon>
        </Link>
      </footer>
    </section>
  );
}

export function CriticalStock({
  items,
  onSelect,
}: {
  items: CriticalStockItem[];
  onSelect: (item: CriticalStockItem) => void;
}) {
  return (
    <section className="sf-dashboard-panel sf-critical-panel" aria-labelledby="critical-title">
      <header className="sf-panel-heading">
        <div className="sf-critical-heading-copy">
          <i aria-hidden="true" />
          <div>
            <h2 id="critical-title">Estoque Crítico</h2>
            <p>Peças com pronta-entrega em risco</p>
          </div>
        </div>
        <span className="sf-count-badge">{items.length} SKUs</span>
      </header>
      <div className="sf-critical-list">
        {items.slice(0, 4).map((item) => {
          const image = item.product?.images.find((x) => x.primary) ?? item.product?.images[0];
          return (
            <button key={item.stock.id} className="sf-critical-item" onClick={() => onSelect(item)}>
              {image ? (
                <img src={image.url} alt="" />
              ) : (
                <span className="sf-product-placeholder">
                  <Icon>checkroom</Icon>
                </span>
              )}
              <span className="sf-critical-copy">
                <span className="sf-critical-title-row">
                  <strong>{item.product?.name ?? 'Variante do catálogo'}</strong>
                  <span
                    className={`sf-critical-quantity ${item.stock.availableQuantity === 0 ? 'is-empty' : ''}`}
                  >
                    {item.stock.availableQuantity} un
                  </span>
                </span>
                <small>
                  {item.variant
                    ? `Tamanho: ${item.variant.size} • Ref: #${item.variant.sku}`
                    : `Ref: #${item.stock.productVariantId.slice(0, 12)}`}
                </small>
                <span className="sf-critical-meta">
                  <b>
                    {item.variant?.price
                      ? money.format(Number(item.variant.price))
                      : item.product
                        ? money.format(Number(item.product.price))
                        : 'Preço indisponível'}
                  </b>
                  <span className="sf-critical-adjust">
                    <Icon>edit_note</Icon>
                    Ajustar Estoque
                  </span>
                </span>
              </span>
            </button>
          );
        })}
      </div>
      <footer className="sf-replenish-footer">
        <Link className="sf-replenish" to="/stock">
          <Icon>inventory_2</Icon>Emitir Ordem de Reposição
        </Link>
      </footer>
    </section>
  );
}

export function QuickActions() {
  const actions = [
    {
      href: '/sales/new',
      icon: 'point_of_sale',
      title: 'Terminal de Balcão (PDV)',
      text: 'Abrir leitor de código de barras e emissão rápida',
    },
    {
      href: '/orders',
      icon: 'local_shipping',
      title: 'Fila de Despacho (5)',
      text: 'Preparar pedidos e etiquetas de envio',
    },
    {
      href: '/customers',
      icon: 'contact_support',
      title: 'Atendimento VIP',
      text: 'Consultar clientes e acompanhar solicitações',
    },
  ];
  return (
    <nav className="sf-quick-actions" aria-label="Atalhos operacionais">
      {actions.map((action) => (
        <Link to={action.href} key={action.href}>
          <Icon>{action.icon}</Icon>
          <span>
            <strong>{action.title}</strong>
            <small>{action.text}</small>
          </span>
          <Icon>chevron_right</Icon>
        </Link>
      ))}
    </nav>
  );
}
