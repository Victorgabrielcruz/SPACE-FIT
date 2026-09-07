export type AdminNotificationTone = 'info' | 'warning' | 'success';

export interface AdminNotification {
  id: string;
  title: string;
  description: string;
  createdAt: string;
  href: string;
  icon: string;
  tone: AdminNotificationTone;
  read: boolean;
}
