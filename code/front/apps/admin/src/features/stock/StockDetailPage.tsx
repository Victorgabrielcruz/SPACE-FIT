import { ApiClientError } from '@space-fit/api-client';
import type { StockMovementType } from '@space-fit/contracts';
import {
  Button,
  DataState,
  Field,
  MetricCard,
  PageHeader,
  Pagination,
  Surface,
} from '@space-fit/ui';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { useParams } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { EmptyState, LoadingState, QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function StockDetailPage() {
  const { can } = useAuth();
  const { variantId = '' } = useParams();
  const qc = useQueryClient();
  const [page, setPage] = useState(0);
  const [type, setType] = useState<StockMovementType>('ENTRY');
  const [quantity, setQuantity] = useState('1');
  const [reason, setReason] = useState('');
  const [targetQuantity, setTargetQuantity] = useState('');
  const [minimumStock, setMinimumStock] = useState('');
  const stock = useQuery({
    queryKey: ['stock', variantId],
    queryFn: ({ signal }) => api.admin.getStock(variantId, signal),
  });
  const movements = useQuery({
    queryKey: ['movements', variantId, page],
    queryFn: ({ signal }) => api.admin.listStockMovements({ variantId, page, size: 20 }, signal),
    enabled: can('STOCK_MOVEMENT_READ'),
  });
  const movementTypes: StockMovementType[] = [
    ...(can('STOCK_ENTRY') ? (['ENTRY'] as StockMovementType[]) : []),
    ...(can('STOCK_EXIT') ? (['MANUAL_EXIT', 'DAMAGE'] as StockMovementType[]) : []),
  ];
  const effectiveType = movementTypes.includes(type) ? type : (movementTypes[0] ?? type);
  const move = useMutation({
    mutationFn: () =>
      api.admin.recordStockMovement({
        requestId: globalThis.crypto.randomUUID(),
        expectedUpdatedAt: stock.data!.updatedAt,
        productVariantId: variantId,
        type: effectiveType,
        quantity: Number(quantity),
        referenceType: null,
        referenceId: null,
        reason: reason || null,
      }),
    onSuccess: () => {
      setReason('');
      void qc.invalidateQueries({ queryKey: ['stock'] });
      void qc.invalidateQueries({ queryKey: ['movements', variantId] });
    },
  });
  const adjust = useMutation({
    mutationFn: () =>
      api.admin.adjustStock({
        requestId: globalThis.crypto.randomUUID(),
        expectedUpdatedAt: stock.data!.updatedAt,
        productVariantId: variantId,
        targetQuantity: Number(targetQuantity),
        reason,
      }),
    onSuccess: () => {
      setTargetQuantity('');
      setReason('');
      void qc.invalidateQueries({ queryKey: ['stock', variantId] });
      void qc.invalidateQueries({ queryKey: ['movements', variantId] });
    },
  });
  const minimum = useMutation({
    mutationFn: () =>
      api.admin.updateMinimumStock(variantId, {
        minimumStock: Number(minimumStock),
        expectedUpdatedAt: stock.data!.updatedAt,
      }),
    onSuccess: () => {
      setMinimumStock('');
      void qc.invalidateQueries({ queryKey: ['stock', variantId] });
    },
  });
  function submit(e: FormEvent) {
    e.preventDefault();
    move.mutate();
  }
  if (stock.isLoading) return <LoadingState />;
  if (stock.error) return <QueryError error={stock.error} retry={() => void stock.refetch()} />;
  return (
    <>
      <PageHeader
        eyebrow="Detalhe da variante"
        title="Posição e movimentações"
        description={`Variante ${variantId}`}
      />
      {stock.data && (
        <section className="sf-metrics">
          <MetricCard label="Disponível" value={String(stock.data.availableQuantity)} />
          <MetricCard label="Reservado" value={String(stock.data.reservedQuantity)} />
          <MetricCard label="Total físico" value={String(stock.data.quantity)} />
          <MetricCard
            label="Estoque mínimo"
            value={String(stock.data.minimumStock)}
            tone={stock.data.lowStock ? 'error' : undefined}
          />
        </section>
      )}
      <div className="sf-grid-two">
        <div>
          {!can('STOCK_MOVEMENT_READ') ? (
            <DataState
              kind="denied"
              title="Movimentações restritas"
              description="Sua conta pode consultar o saldo, mas não o histórico de movimentações."
            />
          ) : movements.isLoading ? (
            <LoadingState />
          ) : movements.error ? (
            <QueryError error={movements.error} retry={() => void movements.refetch()} />
          ) : !movements.data?.content.length ? (
            <EmptyState
              title="Sem movimentações"
              description="Nenhuma movimentação registrada para esta variante."
            />
          ) : (
            <div className="sf-table-wrap">
              <table className="sf-table">
                <thead>
                  <tr>
                    <th>Data</th>
                    <th>Tipo</th>
                    <th>Quantidade</th>
                    <th>Antes → depois</th>
                    <th>Motivo</th>
                  </tr>
                </thead>
                <tbody>
                  {movements.data.content.map((m) => (
                    <tr key={m.id}>
                      <td>{formatInstant(m.createdAt)}</td>
                      <td>{m.type}</td>
                      <td>{m.quantity}</td>
                      <td>
                        {m.previousQuantity} → {m.newQuantity}
                      </td>
                      <td>{m.reason || '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <Pagination page={page} totalPages={movements.data.totalPages} onChange={setPage} />
            </div>
          )}
        </div>
        {(movementTypes.length > 0 || can('STOCK_ADJUST')) && (
          <form onSubmit={submit}>
            <Surface className="sf-form" style={{ gridTemplateColumns: '1fr' }}>
              {movementTypes.length > 0 && (
                <>
                  <h2>Registrar movimentação</h2>
                  <Field label="Tipo">
                    <select
                      value={effectiveType}
                      onChange={(e) => setType(e.target.value as StockMovementType)}
                    >
                      {movementTypes.map((x) => (
                        <option key={x}>{x}</option>
                      ))}
                    </select>
                  </Field>
                  <Field label="Quantidade">
                    <input
                      type="number"
                      min="1"
                      value={quantity}
                      onChange={(e) => setQuantity(e.target.value)}
                      required
                    />
                  </Field>
                  <Field label="Motivo / observação">
                    <textarea
                      value={reason}
                      onChange={(e) => setReason(e.target.value)}
                      maxLength={500}
                    />
                  </Field>
                  {move.isError && (
                    <div className="sf-alert" role="alert">
                      {move.error instanceof ApiClientError
                        ? move.error.response?.message
                        : 'Falha de rede.'}
                    </div>
                  )}
                  <Button type="submit" busy={move.isPending}>
                    Confirmar movimento
                  </Button>
                </>
              )}
              {can('STOCK_ADJUST') && (
                <>
                  {movementTypes.length > 0 && <hr />}
                  <h2>Ajustes administrativos</h2>
                  <Field label="Quantidade física alvo">
                    <input
                      type="number"
                      min="0"
                      value={targetQuantity}
                      onChange={(e) => setTargetQuantity(e.target.value)}
                    />
                  </Field>
                  <Button
                    type="button"
                    variant="secondary"
                    busy={adjust.isPending}
                    disabled={!targetQuantity || !reason}
                    onClick={() => adjust.mutate()}
                  >
                    Ajustar saldo
                  </Button>
                  <Field label="Novo estoque mínimo">
                    <input
                      type="number"
                      min="0"
                      value={minimumStock}
                      onChange={(e) => setMinimumStock(e.target.value)}
                    />
                  </Field>
                  <Button
                    type="button"
                    variant="secondary"
                    busy={minimum.isPending}
                    disabled={minimumStock === ''}
                    onClick={() => minimum.mutate()}
                  >
                    Atualizar mínimo
                  </Button>
                  {(adjust.isError || minimum.isError) && (
                    <div className="sf-alert" role="alert">
                      Não foi possível aplicar o ajuste.
                    </div>
                  )}
                </>
              )}
            </Surface>
          </form>
        )}
      </div>
    </>
  );
}
