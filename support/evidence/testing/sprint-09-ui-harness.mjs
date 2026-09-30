// Synthetic loopback-only tracking fixture; no payment endpoint and no provider connection.
import { createServer } from 'node:http';
const id = '11111111-1111-4111-8111-111111111111';
let reads = 0;
createServer((req, res) => {
  res.setHeader('Content-Type', 'application/json');
  if (req.url === '/api/v1/auth/session') return res.end(JSON.stringify({ authenticated: false }));
  if (req.url === `/api/v1/orders/${id}`) {
    const stage = Math.min(reads++, 2);
    const body = { orderId: id, orderNumber: 'SF-TRACKING-TEST', orderStatus: ['IN_PREPARATION', 'SHIPPED', 'DELIVERED'][stage],
      total: 24, currency: 'BRL', paymentId: id, paymentProvider: 'FAKE', paymentStatus: 'APPROVED', attempt: null,
      inPreparationAt: '2026-09-30T10:00:00Z', shippedAt: stage >= 1 ? '2026-09-30T11:00:00Z' : null,
      deliveredAt: stage >= 2 ? '2026-09-30T12:00:00Z' : null,
      deliveryAcceptance: { policyId: 'external-store-delivery', version: 'historical-homologation-v0',
        notice: 'Condições originais aceitas no checkout sintético; preservar este conteúdo histórico.',
        provisional: true, acceptedAt: '2026-09-30T09:00:00Z' } };
    console.log(JSON.stringify({ trackingRead: reads, status: body.orderStatus }));
    return res.end(JSON.stringify(body));
  }
  res.statusCode = 404; res.end(JSON.stringify({ error: 'SYNTHETIC_ROUTE_NOT_CONFIGURED' }));
}).listen(9199, '127.0.0.1', () => console.log('Synthetic tracking API listening on 127.0.0.1:9199'));
