import { afterEach, describe, expect, it, vi } from 'vitest';
import { notificationRepository } from './notification-repository';

describe('notificationRepository', () => {
  afterEach(() => vi.useRealTimers());

  it('lists notifications and marks one as read behind the future API contract', async () => {
    vi.useFakeTimers();
    const initialPromise = notificationRepository.list();
    await vi.runAllTimersAsync();
    const initial = await initialPromise;
    const unread = initial.find((notification) => !notification.read);

    expect(unread).toBeDefined();
    if (!unread) throw new Error('Expected at least one unread notification');
    const markPromise = notificationRepository.markAsRead(unread.id);
    await vi.runAllTimersAsync();
    await markPromise;
    const updatedPromise = notificationRepository.list();
    await vi.runAllTimersAsync();

    await expect(updatedPromise).resolves.toContainEqual(
      expect.objectContaining({ id: unread.id, read: true }),
    );
  });
});
