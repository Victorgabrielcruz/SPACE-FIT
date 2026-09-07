import { MOCK_ADMIN_NOTIFICATIONS } from './notification-mocks';
import type { AdminNotification } from './notification-model';

export interface NotificationRepository {
  list(signal?: AbortSignal): Promise<AdminNotification[]>;
  markAsRead(id: string, signal?: AbortSignal): Promise<void>;
}

let notifications = MOCK_ADMIN_NOTIFICATIONS.map((notification) => ({ ...notification }));

function mockResponse<T>(value: T, signal?: AbortSignal): Promise<T> {
  return new Promise((resolve, reject) => {
    const timer = globalThis.setTimeout(() => resolve(value), 140);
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

export const notificationRepository: NotificationRepository = {
  list: (signal) => mockResponse(notifications.map((notification) => ({ ...notification })), signal),
  markAsRead: async (id, signal) => {
    await mockResponse(undefined, signal);
    notifications = notifications.map((notification) =>
      notification.id === id ? { ...notification, read: true } : notification,
    );
  },
};
