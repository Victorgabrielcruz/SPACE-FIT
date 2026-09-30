// Synthetic loopback-only UI fixture. Does not exercise real providers or backend security.
import { createServer } from 'node:http';
const id = '11111111-1111-4111-8111-111111111111';
const requests = [];
const policy = { policyId: 'external-store-delivery', version: 'homologation-2026-09-30-v1',
  notice: 'As condições e eventual custo da entrega são combinados diretamente com a loja. O valor pago neste checkout corresponde aos produtos; a entrega é tratada separadamente.', provisional: true };
createServer(async (req, res) => {
  res.setHeader('Content-Type', 'application/json');
  const send = (body, status = 200) => { res.statusCode = status; res.end(JSON.stringify(body)); };
  if (req.url === '/api/v1/auth/session') return send({ authenticated: false });
  if (req.url === '/api/v1/auth/csrf') return send({ headerName: 'X-XSRF-TOKEN', token: 'synthetic-test', parameterName: '_csrf' });
  if (req.url === '/api/v1/cart') return send({ id, version: 1, subtotal: 24, currency: 'BRL',
    updatedAt: '2026-09-30T12:00:00Z', items: [{ itemId: id, productId: id, productVariantId: id,
      productName: 'Peça sintética de teste', sku: 'TEST-ONLY', imageUrl: null, quantity: 2,
      unitPrice: 12, lineTotal: 24, availableQuantity: 10, sellable: true }] });
  if (req.url === '/api/v1/customers/me/addresses') return send([{ id, primary: true, recipientName: 'Cliente sintético',
    street: 'Rua de teste', number: '1', city: 'Cidade de teste', state: 'MG', postalCode: '00000000', country: 'BR' }]);
  if (req.url === '/api/v1/checkout/delivery-policy') return send(policy);
  if (req.url === '/api/v1/checkout' && req.method === 'POST') {
    let raw = ''; for await (const chunk of req) raw += chunk;
    const body = JSON.parse(raw); requests.push(body);
    console.log(JSON.stringify({ syntheticCheckout: body, attempt: requests.length }));
    if (body.fulfillmentType !== 'DELIVERY' || !body.deliveryAccepted || body.deliveryPolicyVersion !== policy.version
        || 'acceptedAt' in body || 'notice' in body || 'actorId' in body) return send({ error: 'TEST_CONTRACT_MISMATCH' }, 400);
    if (requests.length === 1) return send({ error: 'SYNTHETIC_RESPONSE_LOSS' }, 503);
    if (JSON.stringify(requests[0]) !== JSON.stringify(body)) return send({ error: 'TEST_REPLAY_CHANGED' }, 409);
    console.log('PASS: versioned acceptance and replay identical; no trusted server fields supplied');
    return send({ orderId: id }, 201);
  }
  if (req.url === `/api/v1/orders/${id}`) return send({ orderId: id, orderNumber: 'SF-TEST', orderStatus: 'PENDING_PAYMENT',
    total: 24, currency: 'BRL', paymentId: id, paymentProvider: 'FAKE', paymentStatus: 'PENDING', attempt: null });
  return send({ error: 'SYNTHETIC_ROUTE_NOT_CONFIGURED' }, 404);
}).listen(9188, '127.0.0.1', () => console.log('Synthetic UI API listening on 127.0.0.1:9188'));
