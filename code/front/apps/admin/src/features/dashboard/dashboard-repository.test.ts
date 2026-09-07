import { afterEach, describe, expect, it, vi } from 'vitest';
import { dashboardRepository } from './dashboard-repository';

const defaultFilters = { date: '2026-10-24', page: 0, size: 5 };

describe('dashboardRepository', () => {
  afterEach(() => vi.useRealTimers());

  it('returns the isolated dashboard summary and recent orders', async () => {
    vi.useFakeTimers();
    const summaryPromise = dashboardRepository.getSummary({ date: defaultFilters.date });
    const ordersPromise = dashboardRepository.listRecentOrders(defaultFilters);
    await vi.runAllTimersAsync();

    await expect(summaryPromise).resolves.toMatchObject({ todayRevenue: 4890, todayOrders: 18 });
    await expect(ordersPromise).resolves.toMatchObject({ totalElements: 5, totalPages: 1 });
  });

  it('applies the selected date to the summary and orders contracts', async () => {
    vi.useFakeTimers();
    const summaryPromise = dashboardRepository.getSummary({ date: '2026-10-23' });
    const ordersPromise = dashboardRepository.listRecentOrders({
      ...defaultFilters,
      date: '2026-10-23',
    });
    await vi.runAllTimersAsync();

    await expect(summaryPromise).resolves.toMatchObject({ todayRevenue: 0, todayOrders: 0 });
    await expect(ordersPromise).resolves.toMatchObject({ content: [], totalElements: 0 });
  });

  it('updates a monthly goal behind the repository contract', async () => {
    vi.useFakeTimers();
    const updatePromise = dashboardRepository.updateMonthlyGoal({
      month: '2026-11',
      amount: 125000,
    });
    await vi.runAllTimersAsync();

    await expect(updatePromise).resolves.toMatchObject({ month: '2026-11', amount: 125000 });
  });

  it('applies the future API filters behind the repository contract', async () => {
    vi.useFakeTimers();
    const ordersPromise = dashboardRepository.listRecentOrders({
      ...defaultFilters,
      search: 'beatriz',
      status: 'AWAITING',
    });
    await vi.runAllTimersAsync();

    await expect(ordersPromise).resolves.toMatchObject({
      content: [{ id: '1041', status: 'AWAITING' }],
      totalElements: 1,
    });
  });

  it('returns null when a mocked order does not exist', async () => {
    vi.useFakeTimers();
    const detailPromise = dashboardRepository.getOrder('missing');
    await vi.runAllTimersAsync();
    await expect(detailPromise).resolves.toBeNull();
  });
});
