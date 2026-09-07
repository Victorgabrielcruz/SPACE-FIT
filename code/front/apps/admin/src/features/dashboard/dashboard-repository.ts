import type { PageResponse } from '@space-fit/contracts';
import { MOCK_DASHBOARD_ORDERS, MOCK_DASHBOARD_SUMMARY } from './dashboard-mocks';
import type {
  DashboardOrder,
  DashboardOrderFilters,
  DashboardSummary,
  DashboardSummaryFilters,
  MonthlyGoal,
  MonthlyGoalUpdate,
} from './dashboard-model';

export interface DashboardRepository {
  getSummary(filters: DashboardSummaryFilters, signal?: AbortSignal): Promise<DashboardSummary>;
  updateMonthlyGoal(input: MonthlyGoalUpdate, signal?: AbortSignal): Promise<MonthlyGoal>;
  listRecentOrders(
    filters: DashboardOrderFilters,
    signal?: AbortSignal,
  ): Promise<PageResponse<DashboardOrder>>;
  getOrder(id: string, signal?: AbortSignal): Promise<DashboardOrder | null>;
}

const monthlyGoals = new Map<string, number>([['2026-10', MOCK_DASHBOARD_SUMMARY.monthGoal]]);

function mockResponse<T>(value: T, signal?: AbortSignal): Promise<T> {
  return new Promise((resolve, reject) => {
    const timer = globalThis.setTimeout(() => resolve(value), 180);
    signal?.addEventListener(
      'abort',
      () => {
        globalThis.clearTimeout(timer);
        reject(new DOMException('Request aborted', 'AbortError'));
      },
      { once: true },
    );
  });
}

export const dashboardRepository: DashboardRepository = {
  getSummary: (filters, signal) => {
    const month = filters.date.slice(0, 7);
    const isReferenceDay = filters.date === '2026-10-24';
    const isReferenceMonth = month === '2026-10';
    return mockResponse(
      {
        ...MOCK_DASHBOARD_SUMMARY,
        todayRevenue: isReferenceDay ? MOCK_DASHBOARD_SUMMARY.todayRevenue : 0,
        todayOrders: isReferenceDay ? MOCK_DASHBOARD_SUMMARY.todayOrders : 0,
        monthRevenue: isReferenceMonth ? MOCK_DASHBOARD_SUMMARY.monthRevenue : 0,
        ordersToDispatch: isReferenceDay ? MOCK_DASHBOARD_SUMMARY.ordersToDispatch : 0,
        monthGoal: monthlyGoals.get(month) ?? 100000,
      },
      signal,
    );
  },
  updateMonthlyGoal: async (input, signal) => {
    await mockResponse(undefined, signal);
    monthlyGoals.set(input.month, input.amount);
    return {
      month: input.month,
      amount: input.amount,
      updatedAt: new Date().toISOString(),
    };
  },
  listRecentOrders: (filters, signal) => {
    const normalizedSearch = filters.search?.trim().toLocaleLowerCase('pt-BR');
    const start = filters.page * filters.size;
    const filtered = MOCK_DASHBOARD_ORDERS.filter(
      (order) =>
        order.placedAt.slice(0, 10) === filters.date &&
        (!filters.status || order.status === filters.status) &&
        (!normalizedSearch ||
          `${order.id} ${order.customerName} ${order.customerEmail}`
            .toLocaleLowerCase('pt-BR')
            .includes(normalizedSearch)),
    );
    return mockResponse(
      {
        content: filtered.slice(start, start + filters.size),
        page: filters.page,
        size: filters.size,
        totalElements: filtered.length,
        totalPages: Math.ceil(filtered.length / filters.size),
      },
      signal,
    );
  },
  getOrder: (id, signal) =>
    mockResponse(MOCK_DASHBOARD_ORDERS.find((order) => order.id === id) ?? null, signal),
};
