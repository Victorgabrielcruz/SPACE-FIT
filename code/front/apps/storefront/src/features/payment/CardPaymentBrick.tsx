import type { OrderPaymentResponse, UUID } from '@space-fit/contracts';
import { useEffect, useId, useRef, useState } from 'react';

import { checkoutClient } from '../../services/checkoutService';
import { cardAttemptFromBrick } from './cardAttempt';
import { isSameRetryCandidate, requestIdForAttempt } from './commercialRetry';
import { type CardBrickController, loadMercadoPagoSdk } from './mercadoPagoSdk';

interface CardPaymentBrickProps {
  orderId: UUID;
  total: number;
  publicKey: string;
  previousAttemptId: UUID | null;
  onAccepted(order: OrderPaymentResponse | null): void;
  onOrderChanged(order: OrderPaymentResponse): void;
}

/** The Brick owns card entry; only its tokenized, allowlisted result crosses into our client. */
export function CardPaymentBrick({ orderId, total, publicKey, previousAttemptId,
  onAccepted, onOrderChanged }: CardPaymentBrickProps) {
  const reactId = useId();
  const containerId = `mp-card-${reactId.replace(/[^a-zA-Z0-9_-]/g, '')}`;
  const [ready, setReady] = useState(false);
  const [error, setError] = useState('');
  const submitting = useRef(false);

  useEffect(() => {
    setReady(false);
    setError('');
    let disposed = false;
    let controller: CardBrickController | null = null;
    async function mount() {
      try {
        await loadMercadoPagoSdk();
        if (disposed || !window.MercadoPago) return;
        const sdk = new window.MercadoPago(publicKey, { locale: 'pt-BR' });
        const created = await sdk.bricks().create('cardPayment', containerId, {
          initialization: { amount: total },
          customization: { paymentMethods: { types: { excluded: ['prepaid_card'] } } },
          callbacks: {
            onReady: () => { if (!disposed) setReady(true); },
            onError: () => { if (!disposed) setError('Confira os dados do cartão e tente novamente.'); },
            onSubmit: async (formData, additionalData) => {
              if (disposed) throw new Error('Card form is no longer active');
              if (submitting.current) throw new Error('Card attempt already submitting');
              const type = (additionalData as { paymentTypeId?: unknown } | null)?.paymentTypeId;
              const method = type === 'credit_card' ? 'CREDIT_CARD'
                : type === 'debit_card' ? 'DEBIT_CARD' : null;
              if (!method) {
                setError('Este tipo de cartão não está disponível.');
                throw new Error('Unsupported card method');
              }
              submitting.current = true;
              let current: OrderPaymentResponse;
              try {
                current = await checkoutClient.getOrder(orderId);
              } catch {
                submitting.current = false;
                if (!disposed) setError('Não foi possível verificar o pedido. Tente novamente.');
                throw new Error('Order status could not be verified');
              }
              if (!isSameRetryCandidate(current, previousAttemptId)) {
                submitting.current = false;
                if (!disposed) {
                  onOrderChanged(current);
                  setError('O pedido mudou. Confira o status antes de tentar novamente.');
                }
                throw new Error('Order status changed before card attempt');
              }
              try {
                const requestId = requestIdForAttempt(sessionStorage, orderId, method,
                  previousAttemptId);
                const request = cardAttemptFromBrick(formData, additionalData, requestId);
                await checkoutClient.createAttempt(orderId, request);
                const latest = await checkoutClient.getOrder(orderId).catch(() => null);
                if (!disposed) onAccepted(latest);
              } catch {
                // An HTTP response may be lost after the server accepted the attempt.
                const latest = await checkoutClient.getOrder(orderId).catch(() => null);
                if (latest?.attempt?.method === method
                    && latest.attempt.attemptId !== previousAttemptId
                    && latest.attempt.status !== 'REJECTED'
                    && latest.attempt.status !== 'CANCELLED') {
                  if (!disposed) onAccepted(latest);
                  return;
                }
                if (!disposed) setError('Não foi possível enviar o pagamento. Tente novamente.');
                throw new Error('Card attempt was not confirmed');
              } finally {
                submitting.current = false;
              }
            },
          },
        });
        if (disposed) created.unmount();
        else controller = created;
      } catch {
        if (!disposed) setError('Não foi possível carregar o formulário de cartão.');
      }
    }
    void mount();
    return () => {
      disposed = true;
      controller?.unmount();
    };
  }, [containerId, orderId, total, publicKey, previousAttemptId, onAccepted, onOrderChanged]);

  return (
    <div className="sf-card-payment">
      {!ready && !error && <p role="status">Carregando pagamento com cartão…</p>}
      {error && <p className="sf-checkout-error" role="alert">{error}</p>}
      <div id={containerId} />
    </div>
  );
}
