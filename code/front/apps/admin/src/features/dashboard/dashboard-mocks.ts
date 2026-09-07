import type { DashboardOrder, DashboardSummary } from './dashboard-model';

export const MOCK_DASHBOARD_SUMMARY: DashboardSummary = {
  todayRevenue: 4890,
  monthRevenue: 84320,
  monthGoal: 100000,
  todayOrders: 18,
  ordersToDispatch: 5,
};

export const MOCK_DASHBOARD_ORDERS: DashboardOrder[] = [
  {
    id: '1042',
    placedAt: '2026-10-24T15:42:00-03:00',
    customerName: 'Mariana V. Siqueira',
    customerEmail: 'mariana.v@email.com',
    channel: 'COUNTER',
    status: 'PAID',
    paymentMethod: 'Pagamento confirmado no balcão',
    notes: 'Separar embalagem para presente.',
    items: [
      {
        id: '1042-1',
        name: 'Conjunto Aura Navy',
        variant: 'Azul marinho / M',
        quantity: 1,
        unitPrice: 389,
      },
      {
        id: '1042-2',
        name: 'Top Ribbed Champagne',
        variant: 'Champagne / G',
        quantity: 1,
        unitPrice: 200,
      },
    ],
  },
  {
    id: '1041',
    placedAt: '2026-10-24T14:18:00-03:00',
    customerName: 'Beatriz Alcântara',
    customerEmail: 'beatriz.a@icloud.com',
    channel: 'ECOMMERCE',
    status: 'AWAITING',
    paymentMethod: 'Aguardando confirmação do provedor',
    notes: null,
    items: [
      {
        id: '1041-1',
        name: 'Legging Sculpt Preta',
        variant: 'Preto / P',
        quantity: 2,
        unitPrice: 279,
      },
      { id: '1041-2', name: 'Top Essential', variant: 'Preto / P', quantity: 1, unitPrice: 282 },
    ],
  },
  {
    id: '1040',
    placedAt: '2026-10-24T12:05:00-03:00',
    customerName: 'Helena Montenegro',
    customerEmail: 'h.montenegro@adv.br',
    channel: 'ECOMMERCE',
    status: 'PAID',
    paymentMethod: 'Pagamento confirmado',
    notes: null,
    items: [
      {
        id: '1040-1',
        name: 'Macacão Fit Olive',
        variant: 'Oliva / M',
        quantity: 1,
        unitPrice: 310,
      },
    ],
  },
  {
    id: '1039',
    placedAt: '2026-10-24T10:45:00-03:00',
    customerName: 'Juliana Paes Ramos',
    customerEmail: 'juliaramos@gmail.com',
    channel: 'COUNTER',
    status: 'PAID',
    paymentMethod: 'Pagamento confirmado no balcão',
    notes: null,
    items: [
      {
        id: '1039-1',
        name: 'Conjunto Aura Navy',
        variant: 'Azul marinho / P',
        quantity: 2,
        unitPrice: 389,
      },
      {
        id: '1039-2',
        name: 'Top Ribbed Champagne',
        variant: 'Champagne / M',
        quantity: 2,
        unitPrice: 171,
      },
    ],
  },
  {
    id: '1038',
    placedAt: '2026-10-24T09:20:00-03:00',
    customerName: 'Carolina Prado',
    customerEmail: 'c.prado@uol.com.br',
    channel: 'ECOMMERCE',
    status: 'AWAITING',
    paymentMethod: 'Aguardando confirmação do provedor',
    notes: null,
    items: [
      {
        id: '1038-1',
        name: 'Legging Sculpt Preta',
        variant: 'Preto / G',
        quantity: 1,
        unitPrice: 290,
      },
    ],
  },
];
