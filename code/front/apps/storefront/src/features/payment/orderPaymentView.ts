import type { OrderPaymentResponse } from '@space-fit/contracts';

/** PAID is historical payment confirmation, never evidence of shipment/delivery. */
export function isLegacyPaidOrder(order: OrderPaymentResponse): boolean {
  return order.orderStatus === 'PAID';
}

/** Ends financial polling; IN_PREPARATION/SHIPPED do not finish the fulfillment lifecycle. */
export function isPaymentPollingComplete(order: OrderPaymentResponse): boolean {
  return isLegacyPaidOrder(order) || ['IN_PREPARATION', 'SHIPPED', 'DELIVERED', 'CANCELLED']
    .includes(order.orderStatus);
}

export function orderFulfillmentFacts(order: OrderPaymentResponse): { label: string; at: string }[] {
  return [
    { label: 'Em preparação', at: order.inPreparationAt },
    { label: 'Enviado', at: order.shippedAt },
    { label: 'Entregue', at: order.deliveredAt },
  ].filter((fact): fact is { label: string; at: string } => Boolean(fact.at) && Number.isFinite(Date.parse(fact.at!)));
}

export function nextPollDelay(consecutiveRequests: number, pixPending: boolean): number {
  if (pixPending) return 5000;
  return [1000, 2000, 3000, 5000][Math.min(Math.max(consecutiveRequests - 1, 0), 3)] ?? 5000;
}

export function isPixExpired(expiresAt: string | null, now: number): boolean {
  if (!expiresAt) return false;
  const deadline = Date.parse(expiresAt);
  return Number.isFinite(deadline) && now >= deadline;
}

export function orderPaymentDescription(order: OrderPaymentResponse): string {
  if (order.orderStatus === 'DELIVERED')
    return 'Pagamento aprovado. Seu pedido foi entregue.';
  if (order.orderStatus === 'SHIPPED')
    return 'Pagamento aprovado. Seu pedido foi enviado.';
  if (order.orderStatus === 'IN_PREPARATION')
    return 'Pagamento aprovado. Seu pedido está em preparação.';
  if (isLegacyPaidOrder(order))
    return 'Pagamento aprovado. Seu pedido histórico foi confirmado.';
  if (order.orderStatus === 'CANCELLED' || order.paymentStatus === 'CANCELLED')
    return 'Este pedido foi cancelado.';
  if (order.paymentStatus === 'APPROVED')
    return 'Pagamento aprovado. Aguardando confirmação do pedido.';
  switch (order.attempt?.status) {
    case 'QUEUED': return 'Pagamento recebido. Preparando processamento…';
    case 'PROCESSING': return 'Processando com segurança…';
    case 'RETRYABLE_ERROR': return 'Ainda estamos processando. Você pode voltar mais tarde.';
    case 'PENDING_PROVIDER': return order.attempt.method === 'PIX'
      ? 'Aguardando o pagamento do Pix.' : 'Pagamento em análise.';
    case 'REJECTED': return order.attempt.failureCode === 'EXPIRED'
      ? 'Esta tentativa expirou. Você pode tentar novamente.'
      : 'Pagamento não aprovado. Você pode tentar novamente.';
    case 'CANCELLED': return 'Esta tentativa foi cancelada.';
    default: return 'Seu pedido foi criado. Escolha como pagar.';
  }
}
