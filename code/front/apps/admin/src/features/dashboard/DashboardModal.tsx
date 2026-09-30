import { Button, Modal, StatusBadge } from '@space-fit/ui';
import { dashboardPaymentBadge } from './dashboard-payment-adapter';
import type { AdminProductResponse, AdminStockResponse } from '@space-fit/contracts';
import type { UseQueryResult } from '@tanstack/react-query';
import { useEffect, useState, type FormEvent } from 'react';
import { money, formatInstant } from '../../view-models/format';
import { LoadingState, QueryError } from '../../components/AsyncState';
import type { DashboardOrder } from './dashboard-model';

export function MonthlyGoalModal({
  open,
  month,
  revenue,
  currentGoal,
  saving,
  error,
  onSave,
  onClose,
}: {
  open: boolean;
  month: string;
  revenue: number;
  currentGoal: number;
  saving: boolean;
  error: Error | null;
  onSave: (amount: number) => void;
  onClose: () => void;
}) {
  const [amount, setAmount] = useState(String(currentGoal));
  const [validationError, setValidationError] = useState<string | null>(null);
  useEffect(() => {
    if (!open) return;
    setAmount(String(currentGoal));
    setValidationError(null);
  }, [currentGoal, open]);
  const progress = currentGoal > 0 ? Math.min(100, Math.round((revenue / currentGoal) * 100)) : 0;
  const monthLabel = new Intl.DateTimeFormat('pt-BR', {
    month: 'long',
    year: 'numeric',
    timeZone: 'America/Sao_Paulo',
  }).format(new Date(`${month}-01T12:00:00-03:00`));

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const parsedAmount = Number(amount);
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0) {
      setValidationError('Informe uma meta maior que zero.');
      return;
    }
    setValidationError(null);
    onSave(parsedAmount);
  }

  return (
    <Modal
      open={open}
      title="Meta de vendas do mês"
      surfaceClassName="sf-goal-modal"
      onClose={onClose}
      actions={
        <>
          <Button type="button" variant="secondary" onClick={onClose} disabled={saving}>
            Cancelar
          </Button>
          <Button type="submit" form="monthly-goal-form" busy={saving}>
            Salvar meta
          </Button>
        </>
      }
    >
      <form id="monthly-goal-form" className="sf-goal-form" onSubmit={submit}>
        <span className="sf-eyebrow">{monthLabel}</span>
        <div className="sf-goal-visual" aria-label={`${progress}% da meta mensal alcançada`}>
          <div>
            <span>Vendas acumuladas</span>
            <strong>{money.format(revenue)}</strong>
          </div>
          <div>
            <span>Meta atual</span>
            <strong>{money.format(currentGoal)}</strong>
          </div>
          <div className="sf-goal-progress" role="progressbar" aria-valuenow={progress} aria-valuemin={0} aria-valuemax={100}>
            <i style={{ width: `${progress}%` }} />
          </div>
          <small>{progress}% alcançado</small>
        </div>
        <label className="sf-goal-field">
          <span>Nova meta mensal</span>
          <span>
            <b>R$</b>
            <input
              type="number"
              min="0.01"
              step="0.01"
              inputMode="decimal"
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
              aria-invalid={Boolean(validationError || error)}
              aria-describedby={validationError || error ? 'monthly-goal-error' : undefined}
            />
          </span>
        </label>
        {(validationError || error) && (
          <p id="monthly-goal-error" className="sf-field-error" role="alert">
            {validationError ?? 'Não foi possível salvar a meta. Tente novamente.'}
          </p>
        )}
        <p className="sf-goal-hint">
          A alteração ficará registrada para o mês selecionado no painel.
        </p>
      </form>
    </Modal>
  );
}

export function OrderDetailsModal({
  order,
  query,
  onClose,
}: {
  order: DashboardOrder | null;
  query: UseQueryResult<DashboardOrder | null, Error>;
  onClose: () => void;
}) {
  const total =
    query.data?.items.reduce((sum, item) => sum + item.unitPrice * item.quantity, 0) ?? 0;
  return (
    <Modal
      open={Boolean(order)}
      title={order ? `Pedido #${order.id}` : 'Detalhes do pedido'}
      surfaceClassName="sf-order-details-modal"
      onClose={onClose}
    >
      {query.isLoading ? (
        <LoadingState />
      ) : query.error ? (
        <QueryError error={query.error} retry={() => void query.refetch()} />
      ) : !query.data ? (
        <p>Os detalhes deste pedido não estão disponíveis.</p>
      ) : (
        <div className="sf-dashboard-modal-content">
          <div className="sf-modal-summary">
            <div>
              <span>Cliente</span>
              <strong>{query.data.customerName}</strong>
              <small>{query.data.customerEmail}</small>
            </div>
            <div>
              <span>Data e horário</span>
              <strong>{formatInstant(query.data.placedAt)}</strong>
            </div>
            <div>
              <span>Forma de pagamento</span>
              <strong>{query.data.paymentMethod}</strong>
            </div>
            <div>
              <span>Status</span>
              <StatusBadge tone={dashboardPaymentBadge(query.data.status).tone}>
                {dashboardPaymentBadge(query.data.status).label}
              </StatusBadge>
            </div>
          </div>
          <h3>Itens do pedido</h3>
          <ul className="sf-order-items">
            {query.data.items.map((item) => (
              <li key={item.id}>
                <div>
                  <strong>{item.name}</strong>
                  <small>
                    {item.variant} · {item.quantity} un.
                  </small>
                </div>
                <span>{money.format(item.unitPrice * item.quantity)}</span>
              </li>
            ))}
          </ul>
          <div className="sf-order-total">
            <span>Total</span>
            <strong>{money.format(total)}</strong>
          </div>
          {query.data.notes && (
            <p className="sf-order-note">
              <strong>Observações:</strong> {query.data.notes}
            </p>
          )}
        </div>
      )}
    </Modal>
  );
}

export function ProductDetailsModal({
  productId,
  categoryName,
  stock,
  query,
  onClose,
}: {
  productId: string | null;
  categoryName: string | null;
  stock: AdminStockResponse | null;
  query: UseQueryResult<AdminProductResponse, Error>;
  onClose: () => void;
}) {
  const product = query.data;
  const variant = product?.variants.find((item) => item.id === stock?.productVariantId);
  const image = product?.images.find((item) => item.primary) ?? product?.images[0];
  return (
    <Modal
      open={Boolean(productId)}
      title={product?.name ?? 'Detalhes do produto'}
      onClose={onClose}
    >
      {query.isLoading ? (
        <LoadingState />
      ) : query.error ? (
        <QueryError error={query.error} retry={() => void query.refetch()} />
      ) : !product || !stock ? (
        <p>Os detalhes deste produto não estão disponíveis.</p>
      ) : (
        <div className="sf-product-modal-content">
          <div className="sf-product-modal-hero">
            {image ? (
              <img src={image.url} alt="" />
            ) : (
              <span className="material-symbols-outlined" aria-hidden="true">
                checkroom
              </span>
            )}
            <div>
              <span className="sf-eyebrow">Estoque crítico</span>
              <h3>{product.name}</h3>
              <p>{product.description ?? 'Sem descrição cadastrada.'}</p>
            </div>
          </div>
          <dl className="sf-product-facts">
            <div>
              <dt>SKU</dt>
              <dd>{variant?.sku ?? stock.productVariantId}</dd>
            </div>
            <div>
              <dt>Categoria</dt>
              <dd>{categoryName ?? 'Categoria não identificada'}</dd>
            </div>
            <div>
              <dt>Variação</dt>
              <dd>{variant ? `${variant.color} · ${variant.size}` : 'Não identificada'}</dd>
            </div>
            <div>
              <dt>Quantidade atual</dt>
              <dd>{stock.quantity} un.</dd>
            </div>
            <div>
              <dt>Estoque mínimo</dt>
              <dd>{stock.minimumStock} un.</dd>
            </div>
            <div>
              <dt>Disponível</dt>
              <dd>{stock.availableQuantity} un.</dd>
            </div>
            <div>
              <dt>Status</dt>
              <dd>
                <StatusBadge tone="error">Reposição necessária</StatusBadge>
              </dd>
            </div>
            <div>
              <dt>Última atualização</dt>
              <dd>{formatInstant(stock.updatedAt)}</dd>
            </div>
          </dl>
          <p className="sf-order-note">
            A quantidade disponível está abaixo do mínimo configurado. Consulte a movimentação da
            variante antes de registrar a reposição.
          </p>
        </div>
      )}
    </Modal>
  );
}
