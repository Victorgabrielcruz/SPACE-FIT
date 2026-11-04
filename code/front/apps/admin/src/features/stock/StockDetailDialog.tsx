import { ApiClientError } from '@space-fit/api-client';
import type { StockMovementType } from '@space-fit/contracts';
import { Button, Field, Modal, Pagination, StatusBadge } from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';
import { ProductThumb } from './ProductThumb';
import { StockMovementForm } from './StockMovementForm';
import { StockStatusBadge } from './StockStatusBadge';
import {
  movementLabel,
  movementQuantityLabel,
  stockStatus,
  type InventoryItem,
} from './stock-model';

const HISTORY_TYPES: Array<{ value: StockMovementType | ''; label: string }> = [
  { value: '', label: 'Todos os tipos' },
  { value: 'ENTRY', label: 'Entrada (+)' },
  { value: 'ONLINE_SALE', label: 'Venda online (-)' },
  { value: 'ONLINE_SALE_REVERSAL', label: 'Reversão de venda online (+)' },
  { value: 'EXCHANGE_FULFILLMENT', label: 'Envio de troca (-)' },
  { value: 'COUNTER_SALE', label: 'Venda no balcão (-)' },
  { value: 'RETURN', label: 'Devolução (+)' },
  { value: 'MANUAL_EXIT', label: 'Saída manual (-)' },
  { value: 'DAMAGE', label: 'Dano (-)' },
  { value: 'ADJUSTMENT', label: 'Ajuste (=)' },
  { value: 'RESERVATION', label: 'Reserva' },
  { value: 'RESERVATION_RELEASE', label: 'Liberação de reserva' },
];

export function StockDetailDialog({
  item,
  onClose,
}: {
  item: InventoryItem | null;
  onClose: () => void;
}) {
  const { can } = useAuth();
  const queryClient = useQueryClient();
  const [movementOpen, setMovementOpen] = useState(false);
  const [movementSaving, setMovementSaving] = useState(false);
  const [historyPage, setHistoryPage] = useState(0);
  const [historyType, setHistoryType] = useState<StockMovementType | ''>('');
  const [days, setDays] = useState('30');
  const [minimumStock, setMinimumStock] = useState('');
  const variantId = item?.id ?? '';
  const stock = useQuery({
    queryKey: ['stock', variantId],
    queryFn: ({ signal }) => api.admin.getStock(variantId, signal),
    enabled: Boolean(variantId),
  });
  const from = days ? new Date(Date.now() - Number(days) * 86_400_000).toISOString() : undefined;
  const movements = useQuery({
    queryKey: ['movements', variantId, historyPage, historyType, days],
    queryFn: ({ signal }) =>
      api.admin.listStockMovements(
        {
          variantId,
          page: historyPage,
          size: 10,
          ...(historyType ? { type: historyType } : {}),
          ...(from ? { from } : {}),
        },
        signal,
      ),
    enabled: Boolean(variantId) && can('STOCK_MOVEMENT_READ'),
    placeholderData: (previous) => previous,
  });
  const minimum = useMutation({
    mutationFn: () =>
      api.admin.updateMinimumStock(variantId, {
        minimumStock: Number(minimumStock),
        expectedUpdatedAt: stock.data!.updatedAt,
      }),
    onSuccess: async () => {
      setMinimumStock('');
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['inventory'] }),
        queryClient.invalidateQueries({ queryKey: ['stock', variantId] }),
        queryClient.invalidateQueries({ queryKey: ['inventory-item', variantId] }),
      ]);
    },
    onError: (error) => {
      if (error instanceof ApiClientError && error.status === 409) {
        void Promise.all([
          queryClient.invalidateQueries({ queryKey: ['inventory'] }),
          queryClient.invalidateQueries({ queryKey: ['stock', variantId] }),
          queryClient.invalidateQueries({ queryKey: ['inventory-item', variantId] }),
        ]);
      }
    },
  });

  useEffect(() => {
    setMovementOpen(false);
    setMovementSaving(false);
    setHistoryPage(0);
    setHistoryType('');
    setDays('30');
    setMinimumStock('');
  }, [variantId]);

  const liveItem = item && stock.data ? { ...item, stock: stock.data } : item;
  const saving = minimum.isPending || movementSaving;
  function close() {
    if (!saving) onClose();
  }

  return (
    <Modal
      open={Boolean(item)}
      title={movementOpen ? 'Registrar movimentação de estoque' : 'Detalhe da variante'}
      surfaceClassName="sf-stock-detail-modal"
      onClose={close}
    >
      {!liveItem || stock.isLoading ? (
        <LoadingState />
      ) : stock.error ? (
        <QueryError error={stock.error} retry={() => void stock.refetch()} />
      ) : movementOpen ? (
        <>
          <div className="sf-dialog-kicker">Auditoria ativa · SKU {liveItem.variant.sku}</div>
          <StockMovementForm
            item={liveItem}
            onCancel={() => setMovementOpen(false)}
            onSuccess={() => setMovementOpen(false)}
            onPendingChange={setMovementSaving}
          />
        </>
      ) : (
        <div className="sf-stock-detail">
          <header className="sf-variant-hero">
            <ProductThumb item={liveItem} />
            <div>
              <span className="sf-eyebrow">Variante específica</span>
              <h3>
                {liveItem.product.name} — {liveItem.variant.color} (Tam {liveItem.variant.size})
              </h3>
              <p>
                SKU: <strong>{liveItem.variant.sku}</strong> · Código de barras:{' '}
                {liveItem.variant.barcode ?? 'não cadastrado'}
              </p>
              <StockStatusBadge status={stockStatus(liveItem)} />
            </div>
            {(can('STOCK_ENTRY') || can('STOCK_EXIT') || can('STOCK_ADJUST')) && (
              <Button onClick={() => setMovementOpen(true)}>
                <span className="material-symbols-outlined" aria-hidden="true">
                  swap_horiz
                </span>
                Registrar movimentação
              </Button>
            )}
          </header>
          <section className="sf-stock-balance" aria-label="Posição atual do estoque">
            <article>
              <span className="material-symbols-outlined" aria-hidden="true">
                check_circle
              </span>
              <small>Disponível para venda</small>
              <strong>{liveItem.stock?.availableQuantity ?? '—'} un</strong>
            </article>
            <article>
              <span className="material-symbols-outlined" aria-hidden="true">
                pending
              </span>
              <small>Reservado em pedidos</small>
              <strong>{liveItem.stock?.reservedQuantity ?? '—'} un</strong>
            </article>
            <article>
              <span className="material-symbols-outlined" aria-hidden="true">
                inventory_2
              </span>
              <small>Estoque físico total</small>
              <strong>{liveItem.stock?.quantity ?? '—'} un</strong>
            </article>
            <article>
              <span className="material-symbols-outlined" aria-hidden="true">
                warning
              </span>
              <small>Estoque mínimo</small>
              <strong>{liveItem.stock?.minimumStock ?? '—'} un</strong>
            </article>
          </section>
          {liveItem.stock?.lowStock && (
            <div className="sf-stock-warning" role="status">
              <span className="material-symbols-outlined" aria-hidden="true">
                report_problem
              </span>
              <div>
                <strong>Atenção: saldo abaixo do estoque mínimo.</strong>
                <p>
                  Déficit operacional de{' '}
                  {Math.max(0, liveItem.stock.minimumStock - liveItem.stock.availableQuantity)}{' '}
                  unidade(s) disponíveis.
                </p>
              </div>
            </div>
          )}
          <section className="sf-history-section">
            <div className="sf-section-heading">
              <div>
                <h3>Histórico imutável de auditoria</h3>
                <p>Registros de movimentação com saldo anterior, saldo posterior e responsável.</p>
              </div>
              <div className="sf-inline-filters">
                <label>
                  Tipo
                  <select
                    value={historyType}
                    onChange={(event) => {
                      setHistoryType(event.target.value as StockMovementType | '');
                      setHistoryPage(0);
                    }}
                  >
                    {HISTORY_TYPES.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Período
                  <select
                    value={days}
                    onChange={(event) => {
                      setDays(event.target.value);
                      setHistoryPage(0);
                    }}
                  >
                    <option value="30">Últimos 30 dias</option>
                    <option value="60">Últimos 60 dias</option>
                    <option value="90">Últimos 90 dias</option>
                    <option value="">Todo o período</option>
                  </select>
                </label>
              </div>
            </div>
            {!can('STOCK_MOVEMENT_READ') ? (
              <div className="sf-alert" role="status">
                Sua conta pode consultar o saldo, mas não o histórico.
              </div>
            ) : movements.isLoading ? (
              <LoadingState />
            ) : movements.error ? (
              <QueryError error={movements.error} retry={() => void movements.refetch()} />
            ) : !movements.data?.content.length ? (
              <EmptyState
                title="Sem movimentações"
                description="Nenhum registro encontrado para os filtros selecionados."
              />
            ) : (
              <div className="sf-table-wrap">
                <table className="sf-table sf-history-table">
                  <thead>
                    <tr>
                      <th>Data/hora</th>
                      <th>Tipo</th>
                      <th>Qtd.</th>
                      <th>Saldo</th>
                      <th>Razão / referência</th>
                      <th>Responsável</th>
                    </tr>
                  </thead>
                  <tbody>
                    {movements.data.content.map((movement) => (
                      <tr key={movement.id}>
                        <td>{formatInstant(movement.createdAt)}</td>
                        <td>
                          <StatusBadge
                            tone={
                              movement.newQuantity > movement.previousQuantity
                                ? 'success'
                                : movement.newQuantity < movement.previousQuantity
                                  ? 'error'
                                  : 'neutral'
                            }
                          >
                            {movementLabel(movement.type)}
                          </StatusBadge>
                        </td>
                        <td>
                          <strong>{movementQuantityLabel(movement)}</strong>
                        </td>
                        <td>
                          {movement.previousQuantity} → {movement.newQuantity} un
                        </td>
                        <td>
                          {movement.reason || movement.referenceType || 'Sem observação'}
                          {movement.referenceId && (
                            <small className="sf-block-code">{movement.referenceId}</small>
                          )}
                        </td>
                        <td className="sf-code">{movement.createdBy ?? 'Sistema'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                <div className="sf-history-cards">
                  {movements.data.content.map((movement) => (
                    <article key={movement.id}>
                      <header>
                        <StatusBadge
                          tone={
                            movement.newQuantity >= movement.previousQuantity ? 'success' : 'error'
                          }
                        >
                          {movementLabel(movement.type)}
                        </StatusBadge>
                        <time>{formatInstant(movement.createdAt)}</time>
                      </header>
                      <strong>
                        {movementQuantityLabel(movement)} · {movement.previousQuantity} →{' '}
                        {movement.newQuantity} un
                      </strong>
                      <p>{movement.reason || movement.referenceType || 'Sem observação'}</p>
                    </article>
                  ))}
                </div>
                <Pagination
                  page={historyPage}
                  totalPages={movements.data.totalPages}
                  onChange={setHistoryPage}
                />
              </div>
            )}
          </section>
          {can('STOCK_ADJUST') && liveItem.stock && (
            <section className="sf-minimum-editor">
              <div>
                <span className="material-symbols-outlined" aria-hidden="true">
                  tune
                </span>
                <h3>Editar estoque mínimo</h3>
                <p>O novo limite passa a orientar imediatamente o status de estoque crítico.</p>
              </div>
              <Field
                label={`Novo limite (atual: ${liveItem.stock.minimumStock} un)`}
                error={
                  minimum.isError
                    ? minimum.error instanceof ApiClientError
                      ? (minimum.error.response?.message ?? minimum.error.message)
                      : 'Não foi possível atualizar.'
                    : undefined
                }
              >
                <input
                  type="number"
                  min="0"
                  step="1"
                  value={minimumStock}
                  onChange={(event) => setMinimumStock(event.target.value)}
                />
              </Field>
              <Button
                busy={minimum.isPending}
                disabled={!/^\d+$/.test(minimumStock)}
                onClick={() => minimum.mutate()}
              >
                Salvar mínimo
              </Button>
            </section>
          )}
        </div>
      )}
    </Modal>
  );
}
