import { ApiClientError } from '@space-fit/api-client';
import type { StockMovementType } from '@space-fit/contracts';
import { Button, Field } from '@space-fit/ui';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { MANUAL_MOVEMENT_TYPES, movementLabel, nextPhysicalQuantity, type InventoryItem } from './stock-model';

type MovementMode = StockMovementType | 'ADJUSTMENT';

export function StockMovementForm({ item, onSuccess, onCancel, onPendingChange }: {
  item: InventoryItem;
  onSuccess: () => void;
  onCancel: () => void;
  onPendingChange: (pending: boolean) => void;
}) {
  const { can } = useAuth();
  const queryClient = useQueryClient();
  const allowed = useMemo<MovementMode[]>(() => [
    ...(can('STOCK_ENTRY') ? MANUAL_MOVEMENT_TYPES.filter((type) => type === 'ENTRY' || type === 'RETURN') : []),
    ...(can('STOCK_EXIT') ? (['DAMAGE'] as const) : []),
    ...(can('STOCK_ADJUST') ? (['ADJUSTMENT'] as const) : []),
  ], [can]);
  const [type, setType] = useState<MovementMode>(allowed[0] ?? 'ENTRY');
  const [quantity, setQuantity] = useState('1');
  const [reason, setReason] = useState('');
  const [conflict, setConflict] = useState(false);
  const current = item.stock?.quantity ?? 0;
  const numericQuantity = Number(quantity);
  const next = Number.isFinite(numericQuantity) ? nextPhysicalQuantity(current, type, numericQuantity) : current;
  const reasonRequired = type === 'ADJUSTMENT';
  const insufficient = type === 'DAMAGE' && numericQuantity > (item.stock?.availableQuantity ?? 0);
  const validation = !Number.isInteger(numericQuantity) || numericQuantity < (type === 'ADJUSTMENT' ? 0 : 1)
    ? 'Informe uma quantidade inteira válida.'
    : insufficient
      ? 'A saída por dano não pode superar o saldo disponível.'
      : reasonRequired && !reason.trim()
        ? 'Informe a razão formal do ajuste.'
        : null;

  const save = useMutation({
    mutationFn: () => type === 'ADJUSTMENT'
      ? api.admin.adjustStock({ productVariantId: item.id, targetQuantity: numericQuantity, reason: reason.trim() })
      : api.admin.recordStockMovement({
          productVariantId: item.id,
          type,
          quantity: numericQuantity,
          referenceType: null,
          referenceId: null,
          reason: reason.trim() || null,
        }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['inventory'] }),
        queryClient.invalidateQueries({ queryKey: ['stock', item.id] }),
        queryClient.invalidateQueries({ queryKey: ['movements', item.id] }),
      ]);
      onSuccess();
    },
    onError: (error) => {
      if (error instanceof ApiClientError && error.status === 409) {
        setConflict(true);
        void queryClient.invalidateQueries({ queryKey: ['inventory'] });
        void queryClient.invalidateQueries({ queryKey: ['stock', item.id] });
      }
    },
  });

  useEffect(() => {
    onPendingChange(save.isPending);
    return () => onPendingChange(false);
  }, [onPendingChange, save.isPending]);

  function submit(event: FormEvent) {
    event.preventDefault();
    if (!validation && !save.isPending) save.mutate();
  }

  if (!allowed.length) return <div className="sf-alert" role="status">Sua conta não possui permissão para movimentar estoque.</div>;
  return (
    <form className="sf-stock-movement-form" onSubmit={submit} noValidate>
      {conflict && (
        <div className="sf-stock-conflict" role="alert">
          <span className="material-symbols-outlined" aria-hidden="true">sync_problem</span>
          <div><strong>Conflito de atualização</strong><p>O saldo mudou durante o preenchimento. Os dados foram recarregados; revise os valores antes de tentar novamente.</p></div>
          <Button type="button" variant="ghost" onClick={() => setConflict(false)}>Revisar</Button>
        </div>
      )}
      <fieldset className="sf-movement-types">
        <legend>Tipo de movimentação *</legend>
        {allowed.map((movementType) => (
          <button
            key={movementType}
            type="button"
            className={type === movementType ? 'is-active' : ''}
            aria-pressed={type === movementType}
            onClick={() => setType(movementType)}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              {movementType === 'ENTRY' ? 'add_circle' : movementType === 'RETURN' ? 'assignment_return' : movementType === 'DAMAGE' ? 'broken_image' : 'balance'}
            </span>
            {movementType === 'ADJUSTMENT' ? 'Ajuste (=)' : movementLabel(movementType)}
          </button>
        ))}
      </fieldset>
      <div className="sf-adjustment-context">
        <span>{type === 'ADJUSTMENT' ? 'Quantidade física contada' : 'Quantidade da movimentação'}</span>
        <strong>Saldo atual: {current} un</strong>
      </div>
      <Field label={type === 'ADJUSTMENT' ? 'Nova quantidade real *' : 'Quantidade *'} error={validation ?? undefined}>
        <div className="sf-number-stepper">
          <button type="button" aria-label="Diminuir quantidade" onClick={() => setQuantity(String(Math.max(type === 'ADJUSTMENT' ? 0 : 1, numericQuantity - 1)))}>−</button>
          <input type="number" min={type === 'ADJUSTMENT' ? 0 : 1} step="1" value={quantity} onChange={(event) => setQuantity(event.target.value)} aria-invalid={Boolean(validation)} />
          <button type="button" aria-label="Aumentar quantidade" onClick={() => setQuantity(String((Number.isFinite(numericQuantity) ? numericQuantity : 0) + 1))}>+</button>
        </div>
      </Field>
      <Field label={reasonRequired ? 'Motivo formal do ajuste *' : 'Motivo / observação'} help="O texto ficará registrado no histórico de auditoria.">
        <textarea value={reason} onChange={(event) => setReason(event.target.value)} maxLength={500} required={reasonRequired} />
      </Field>
      <section className="sf-movement-preview" aria-live="polite">
        <span className="material-symbols-outlined" aria-hidden="true">preview</span>
        <div><small>Saldo físico atual</small><strong>{current} un</strong></div>
        <div><small>Operação proposta</small><strong>{next - current > 0 ? '+' : ''}{next - current} un</strong></div>
        <div><small>Novo saldo total</small><strong>{next} un</strong></div>
      </section>
      {save.isError && !conflict && (
        <div className="sf-alert" role="alert">
          {save.error instanceof ApiClientError ? save.error.response?.message ?? save.error.message : 'Não foi possível registrar a movimentação. Os dados foram preservados.'}
        </div>
      )}
      <div className="sf-modal-actions">
        <Button type="button" variant="secondary" disabled={save.isPending} onClick={onCancel}>Cancelar</Button>
        <Button type="submit" busy={save.isPending} disabled={Boolean(validation)}>
          Confirmar e gravar auditoria
        </Button>
      </div>
    </form>
  );
}
