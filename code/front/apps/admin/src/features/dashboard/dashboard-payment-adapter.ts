import type { DashboardPaymentSummaryStatus } from './dashboard-model';

/** Isolated demo payment summary; never converts PAID into canonical Order fulfillment. */
export function dashboardPaymentBadge(status: DashboardPaymentSummaryStatus): {
  tone: 'success' | 'warning'; label: string;
} {
  return status === 'PAID' ? { tone: 'success', label: 'Pago' } : { tone: 'warning', label: 'Aguardando' };
}
