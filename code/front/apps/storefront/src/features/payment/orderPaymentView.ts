import type { OrderPaymentResponse } from '@space-fit/contracts';

export function isOrderTerminal(order: OrderPaymentResponse): boolean {
  return ['PAID', 'IN_PREPARATION', 'SHIPPED', 'DELIVERED', 'CANCELLED']
    .includes(order.orderStatus);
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
  if (order.orderStatus === 'PAID')
    return 'Pagamento aprovado. Seu pedido foi confirmado.';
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
