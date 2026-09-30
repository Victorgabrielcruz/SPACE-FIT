import type { OrderPaymentResponse, UUID } from '@space-fit/contracts';
import { type FormEvent, useCallback, useEffect, useRef, useState } from 'react';

import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { CardPaymentBrick } from '../features/payment/CardPaymentBrick';
import { canShowPaymentForm, canStartCommercialAttempt, requestIdForAttempt } from '../features/payment/commercialRetry';
import { isPaymentPollingComplete, isPixExpired, nextPollDelay, orderPaymentDescription, orderFulfillmentFacts } from '../features/payment/orderPaymentView';
import { checkoutClient } from '../services/checkoutService';
import { money } from '../utils/format';

const publicKey = import.meta.env.VITE_MERCADO_PAGO_PUBLIC_KEY?.trim() ?? '';

export function OrderPaymentPage({ orderId }: { orderId: UUID }) {
  const [order, setOrder] = useState<OrderPaymentResponse | null>(null);
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [copied, setCopied] = useState(false);
  const [copyError, setCopyError] = useState(false);
  const [checkedAt, setCheckedAt] = useState(Date.now());
  const [methodChoice, setMethodChoice] = useState<'PIX' | 'CARD'>('PIX');
  const [cardSubmitted, setCardSubmitted] = useState(false);
  const busy = useRef(false);
  const refreshRef = useRef<() => void>(() => {});

  useEffect(() => {
    setOrder(null);
    setLoading(true);
    setError('');
    let disposed = false;
    let timer: number | undefined;
    let controller: AbortController | undefined;
    let consecutiveRequests = 0;
    let terminal = false;

    function cancel() {
      window.clearTimeout(timer);
      timer = undefined;
      controller?.abort();
      controller = undefined;
    }

    async function refresh() {
      if (disposed || document.hidden || terminal) return;
      const request = new AbortController();
      controller = request;
      let current: OrderPaymentResponse | null = null;
      try {
        current = await checkoutClient.getOrder(orderId, request.signal);
        if (disposed || request.signal.aborted) return;
        setOrder(current);
        setError('');
        setCheckedAt(Date.now());
        consecutiveRequests += 1;
        terminal = isPaymentPollingComplete(current);
      } catch {
        if (!disposed && !request.signal.aborted) {
          setError('Não foi possível atualizar o pedido. Tentaremos novamente.');
          consecutiveRequests += 1;
        }
      } finally {
        if (!disposed && !request.signal.aborted) {
          setLoading(false);
          controller = undefined;
          if (!terminal && !document.hidden) {
            const pixPending = current?.attempt?.method === 'PIX'
              && current.attempt.status === 'PENDING_PROVIDER';
            timer = window.setTimeout(() => void refresh(),
              nextPollDelay(consecutiveRequests, pixPending));
          }
        }
      }
    }

    function refreshNow() {
      cancel();
      terminal = false;
      consecutiveRequests = 0;
      void refresh();
    }

    function onVisibilityChange() {
      if (document.hidden) cancel();
      else refreshNow();
    }

    refreshRef.current = refreshNow;
    void refresh();
    document.addEventListener('visibilitychange', onVisibilityChange);
    return () => {
      disposed = true;
      cancel();
      refreshRef.current = () => {};
      document.removeEventListener('visibilitychange', onVisibilityChange);
    };
  }, [orderId]);

  async function startAttempt(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!order || busy.current || !canStartCommercialAttempt(order)) return;
    busy.current = true;
    setSubmitting(true);
    setError('');
    let postStarted = false;
    try {
      const latest = await checkoutClient.getOrder(orderId);
      setOrder(latest);
      if (!canStartCommercialAttempt(latest)) return;
      const method = latest.paymentProvider === 'FAKE' ? 'FAKE' : 'PIX';
      const requestId = requestIdForAttempt(sessionStorage, orderId, method,
        latest.attempt?.attemptId ?? null);
      postStarted = true;
      if (latest.paymentProvider === 'FAKE') {
        await checkoutClient.createAttempt(orderId, { clientRequestId: requestId, method: 'FAKE' });
      } else {
        await checkoutClient.createAttempt(orderId, {
          clientRequestId: requestId,
          method: 'PIX',
          payer: { email: email.trim() },
        });
      }
      refreshRef.current();
    } catch {
      setError(postStarted
        ? 'Não foi possível confirmar a tentativa. Tente novamente; a mesma solicitação será reutilizada.'
        : 'Não foi possível verificar o pedido. Tente novamente.');
    } finally {
      busy.current = false;
      setSubmitting(false);
    }
  }

  const canPay = !!order && canShowPaymentForm(order, cardSubmitted);
  const isCommercialRetry = order?.attempt?.status === 'REJECTED'
    || order?.attempt?.status === 'CANCELLED';
  const pix = order?.attempt?.pix;
  const pixPending = order?.paymentStatus === 'PENDING'
    && order.attempt?.method === 'PIX' && order.attempt.status === 'PENDING_PROVIDER';
  const pixExpired = isPixExpired(pix?.expiresAt ?? order?.attempt?.expiresAt ?? null, checkedAt);
  useEffect(() => {
    setCopied(false);
    setCopyError(false);
  }, [pix?.copyAndPaste]);
  const cardAccepted = useCallback((latest: OrderPaymentResponse | null) => {
    setCardSubmitted(true);
    if (latest) setOrder(latest);
    refreshRef.current();
  }, []);
  const orderChanged = useCallback((latest: OrderPaymentResponse) => {
    setOrder(latest);
    refreshRef.current();
  }, []);

  async function copyPixCode(code: string) {
    try {
      await navigator.clipboard.writeText(code);
      setCopied(true);
      setCopyError(false);
    } catch {
      setCopied(false);
      setCopyError(true);
    }
  }

  return (
    <>
      <a className="sf-skip-link" href="#conteudo">Pular para o conteúdo</a>
      <StorefrontHeader />
      <main className="sf-checkout sf-container" id="conteudo" tabIndex={-1}>
        <div className="sf-checkout-heading">
          <span className="sf-checkout-eyebrow">OUSE FLOW · Seu pedido</span>
          <h1>{order ? `Pedido ${order.orderNumber}` : 'Acompanhando pedido'}</h1>
          <p>O resultado do pagamento é confirmado pelo servidor.</p>
        </div>
        {loading && <p role="status">Carregando pedido…</p>}
        {error && <p className="sf-checkout-error" role="alert">{error}</p>}
        {error && <button className="sf-order-refresh" type="button"
          onClick={() => refreshRef.current()}>Atualizar pedido agora</button>}
        {order && (
          <div className="sf-order-card">
            <div className="sf-order-card-top">
              <span>Total do pedido</span><strong>{money.format(order.total)}</strong>
            </div>
            <h2 tabIndex={-1}>Status do pagamento</h2>
            <p className="sf-order-status" aria-live="polite">{orderPaymentDescription(order)}</p>
            <button className="sf-order-refresh" type="button" onClick={() => refreshRef.current()}>
              Atualizar pedido
            </button>
            {orderFulfillmentFacts(order).length > 0 && (
              <dl aria-label="Histórico de entrega">
                {orderFulfillmentFacts(order).map((fact) => <div key={fact.label}>
                  <dt>{fact.label}</dt><dd><time dateTime={fact.at}>{new Date(fact.at).toLocaleString('pt-BR')}</time></dd>
                </div>)}
              </dl>
            )}
            {order.deliveryAcceptance && (
              <section aria-label="Aviso de entrega aceito">
                <h2>Aviso de entrega aceito</h2>
                {order.deliveryAcceptance.provisional && <p>Aviso provisório de homologação</p>}
                <p>{order.deliveryAcceptance.notice}</p>
                <small>Versão {order.deliveryAcceptance.version} · Aceito em{' '}
                  <time dateTime={order.deliveryAcceptance.acceptedAt}>
                    {new Date(order.deliveryAcceptance.acceptedAt).toLocaleString('pt-BR')}
                  </time>
                </small>
              </section>
            )}
            {canPay && order.paymentProvider === 'MERCADO_PAGO' && (
              <fieldset className="sf-payment-methods">
                <legend>Forma de pagamento</legend>
                <label><input type="radio" name="payment-method" checked={methodChoice === 'PIX'}
                  onChange={() => setMethodChoice('PIX')} /> Pix</label>
                <label><input type="radio" name="payment-method" checked={methodChoice === 'CARD'}
                  onChange={() => setMethodChoice('CARD')} /> Cartão de crédito ou débito</label>
              </fieldset>
            )}
            {canPay && (order.paymentProvider === 'FAKE' || methodChoice === 'PIX') && (
              <form onSubmit={(event) => void startAttempt(event)}>
                {order.paymentProvider === 'MERCADO_PAGO' && (
                  <label className="sf-checkout-field">
                    E-mail do pagador para Pix
                    <input type="email" required maxLength={254} autoComplete="email"
                      value={email} onChange={(event) => setEmail(event.target.value)} />
                  </label>
                )}
                <button type="submit" disabled={submitting}>
                  {submitting ? 'Enviando…' : order.paymentProvider === 'FAKE'
                    ? isCommercialRetry ? 'Tentar pagamento de teste novamente'
                      : 'Confirmar pagamento de teste'
                    : isCommercialRetry ? 'Gerar novo Pix' : 'Gerar Pix'}
                </button>
              </form>
            )}
            {canPay && order.paymentProvider === 'MERCADO_PAGO' && methodChoice === 'CARD' && (
              publicKey
                ? <CardPaymentBrick orderId={orderId} total={order.total} publicKey={publicKey}
                    previousAttemptId={order.attempt?.attemptId ?? null}
                    onAccepted={cardAccepted} onOrderChanged={orderChanged} />
                : <p className="sf-checkout-warning" role="status">
                    Pagamento com cartão indisponível nesta instalação. Escolha Pix.
                  </p>
            )}
            {cardSubmitted && !order.attempt && (
              <p role="status">Pagamento recebido. Aguardando atualização do pedido…</p>
            )}
            {pixPending && !pix && (
              <p role="status">{pixExpired
                ? 'O prazo indicado para este Pix terminou. Estamos confirmando o estado com o servidor.'
                : 'Gerando as instruções Pix. Esta página será atualizada automaticamente.'}</p>
            )}
            {pixPending && pix && (
              <div className="sf-pix-panel">
                <h3>Pague com Pix</h3>
                {pixExpired ? (
                  <p role="status">O prazo indicado para este Pix terminou. Estamos confirmando o estado com o servidor.</p>
                ) : (
                  <>
                    {pix.qrCodeBase64 && <img src={`data:image/png;base64,${pix.qrCodeBase64}`}
                      alt="QR Code do Pix" />}
                    <p>Copie o código ou leia o QR Code no aplicativo do seu banco.</p>
                    {pix.copyAndPaste && <>
                      <label className="sf-pix-code-label" htmlFor="sf-pix-code">Código Pix copia e cola</label>
                      <textarea id="sf-pix-code" value={pix.copyAndPaste} readOnly rows={3}
                        onFocus={(event) => event.currentTarget.select()} />
                      <button type="button" onClick={() => void copyPixCode(pix.copyAndPaste ?? '')}>
                        {copied ? 'Código copiado' : 'Copiar código Pix'}
                      </button>
                      {copyError && <p role="alert">Não foi possível copiar automaticamente. Selecione o código acima e copie manualmente.</p>}
                    </>}
                    {pix.ticketUrl && <a href={pix.ticketUrl} target="_blank" rel="noopener noreferrer">
                      Abrir instruções de pagamento
                    </a>}
                  </>
                )}
                {pix.expiresAt && <small>Expira em {new Date(pix.expiresAt).toLocaleString('pt-BR')}.</small>}
              </div>
            )}
            <a href="/">Voltar à loja</a>
          </div>
        )}
      </main>
    </>
  );
}
