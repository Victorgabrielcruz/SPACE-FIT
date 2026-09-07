import type { AdminNotification } from './notification-model';

export const MOCK_ADMIN_NOTIFICATIONS: AdminNotification[] = [
  {
    id: 'dispatch-5',
    title: '5 pedidos aguardam despacho',
    description: 'A fila de separação possui novos pedidos.',
    createdAt: '2026-10-24T15:45:00-03:00',
    href: '/orders',
    icon: 'local_shipping',
    tone: 'info',
    read: false,
  },
  {
    id: 'critical-stock-1',
    title: 'Reposição necessária',
    description: 'Um SKU está abaixo do estoque mínimo.',
    createdAt: '2026-10-24T14:30:00-03:00',
    href: '/#critical-stock',
    icon: 'warning',
    tone: 'warning',
    read: false,
  },
  {
    id: 'monthly-goal',
    title: 'Meta mensal em andamento',
    description: 'A boutique atingiu 84% da meta atual.',
    createdAt: '2026-10-24T09:00:00-03:00',
    href: '/',
    icon: 'monitoring',
    tone: 'success',
    read: true,
  },
];
