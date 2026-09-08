import { StatusBadge } from '@space-fit/ui';
import { statusIcon, statusLabel, type StockStatus } from './stock-model';

export function StockStatusBadge({ status }: { status: StockStatus }) {
  const tone = status === 'AVAILABLE' ? 'success' : status === 'LOW' ? 'warning' : status === 'OUT' ? 'error' : 'neutral';
  return (
    <StatusBadge tone={tone}>
      <span className="material-symbols-outlined" aria-hidden="true">{statusIcon(status)}</span>
      {statusLabel(status)}
    </StatusBadge>
  );
}
