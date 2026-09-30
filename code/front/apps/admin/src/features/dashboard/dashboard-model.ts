import type { AdminProductResponse, AdminStockResponse } from '@space-fit/contracts';

/** Demo-only legacy payment summary. Not the canonical Order lifecycle contract. */
export type DashboardPaymentSummaryStatus = 'PAID' | 'AWAITING';
export type OrderChannel = 'COUNTER' | 'ECOMMERCE';

export interface DashboardOrderFilters {
  search?: string;
  status?: DashboardPaymentSummaryStatus;
  date: string;
  page: number;
  size: number;
}

export interface DashboardSummaryFilters {
  date: string;
}

export interface MonthlyGoalUpdate {
  month: string;
  amount: number;
}

export interface MonthlyGoal {
  month: string;
  amount: number;
  updatedAt: string;
}

export interface DashboardSummary {
  todayRevenue: number;
  monthRevenue: number;
  monthGoal: number;
  todayOrders: number;
  ordersToDispatch: number;
}

export interface DashboardOrderItem {
  id: string;
  name: string;
  variant: string;
  quantity: number;
  unitPrice: number;
}

export interface DashboardOrder {
  id: string;
  placedAt: string;
  customerName: string;
  customerEmail: string;
  channel: OrderChannel;
  status: DashboardPaymentSummaryStatus;
  paymentMethod: string;
  notes: string | null;
  items: DashboardOrderItem[];
}

export interface CriticalStockItem {
  stock: AdminStockResponse;
  product: AdminProductResponse | null;
  variant: AdminProductResponse['variants'][number] | null;
}
