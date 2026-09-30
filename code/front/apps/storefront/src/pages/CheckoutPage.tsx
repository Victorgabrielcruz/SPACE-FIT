import type {
  AddressResponse,
  CartResponse,
  CreateCheckoutRequest,
  FulfillmentType,
  UUID,
} from '@space-fit/contracts';
import { ApiClientError, RequestAbortedError } from '@space-fit/api-client';
import { type FormEvent, useEffect, useRef, useState } from 'react';

import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { checkoutClient, customerClient } from '../services/checkoutService';
import { money } from '../utils/format';

const REQUEST_KEY = 'spacefit.checkout.request';

function checkoutRequestId(fingerprint: string): UUID {
  try {
    const saved = JSON.parse(sessionStorage.getItem(REQUEST_KEY) ?? 'null') as {
      fingerprint?: string;
      requestId?: string;
    } | null;
    if (saved?.fingerprint === fingerprint && saved.requestId) return saved.requestId;
  } catch {
    // A bad browser cache must not prevent checkout.
  }
  const requestId = crypto.randomUUID();
  return requestId;
}

function pendingCheckout(): CreateCheckoutRequest | null {
  try {
    const saved = JSON.parse(sessionStorage.getItem(REQUEST_KEY) ?? 'null') as {
      request?: CreateCheckoutRequest;
    } | null;
    return saved?.request ?? null;
  } catch {
    return null;
  }
}

export function CheckoutPage() {
  const [cart, setCart] = useState<CartResponse | null>(null);
  const [addresses, setAddresses] = useState<AddressResponse[]>([]);
  const [selected, setSelected] = useState<UUID[]>([]);
  const [fulfillment, setFulfillment] = useState<FulfillmentType>('PICKUP');
  const [addressId, setAddressId] = useState<UUID>('');
  const [loading, setLoading] = useState(true);
  const [addressesFailed, setAddressesFailed] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [pending, setPending] = useState<CreateCheckoutRequest | null>(pendingCheckout);
  const busy = useRef(false);

  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const current = await checkoutClient.getCart(controller.signal);
        if (controller.signal.aborted) return;
        setCart(current);
        setSelected(current.items.map((item) => item.itemId));
      } catch (cause) {
        if (!controller.signal.aborted && !(cause instanceof RequestAbortedError)) {
          setError(cause instanceof ApiClientError && cause.status === 401
            ? 'Entre na sua conta para finalizar a compra.'
            : 'Não foi possível carregar sua sacola. Tente novamente.');
        }
      } finally {
        if (!controller.signal.aborted) setLoading(false);
      }
    }
    async function loadAddresses() {
      try {
        const list = await customerClient.listAddresses(controller.signal);
        if (!controller.signal.aborted) {
          setAddresses(list);
          setAddressId(list.find((address) => address.primary)?.id ?? list[0]?.id ?? '');
        }
      } catch {
        if (!controller.signal.aborted) setAddressesFailed(true);
      }
    }
    void load();
    void loadAddresses();
    return () => controller.abort();
  }, []);

  const chosen = cart?.items.filter((item) => selected.includes(item.itemId)) ?? [];
  const estimatedSubtotal = chosen.reduce((sum, item) => sum + item.lineTotal, 0);
  const unavailable = chosen.some((item) => !item.sellable || item.availableQuantity < item.quantity);
  const canSubmit = !loading && !submitting && chosen.length > 0 && !unavailable
    && (fulfillment === 'PICKUP' || Boolean(addressId));

  function toggle(itemId: UUID) {
    setSelected((current) => current.includes(itemId)
      ? current.filter((id) => id !== itemId)
      : [...current, itemId]);
    setError('');
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!cart || !canSubmit || busy.current) return;
    busy.current = true;
    setSubmitting(true);
    setError('');
    const cartItemIds = chosen.map((item) => item.itemId).sort();
    const selectedAddress = fulfillment === 'DELIVERY' ? addressId : null;
    const fingerprint = JSON.stringify([cart.version, cartItemIds, fulfillment, selectedAddress]);
    const request: CreateCheckoutRequest = {
      requestId: checkoutRequestId(fingerprint),
      cartVersion: cart.version,
      cartItemIds,
      fulfillmentType: fulfillment,
      addressId: selectedAddress,
    };
    sessionStorage.setItem(REQUEST_KEY, JSON.stringify({ fingerprint, requestId: request.requestId, request }));
    setPending(request);
    try {
      const order = await checkoutClient.createCheckout(request);
      sessionStorage.removeItem(REQUEST_KEY);
      setPending(null);
      window.location.assign(`/pedidos/${encodeURIComponent(order.orderId)}`);
    } catch (cause) {
      setError(cause instanceof ApiClientError && cause.status === 409
        ? 'Sua sacola mudou ou um item ficou indisponível. Atualize a página antes de continuar.'
        : 'Não foi possível criar o pedido. Tente novamente; sua solicitação será reutilizada.');
    } finally {
      busy.current = false;
      setSubmitting(false);
    }
  }

  async function resume() {
    if (!pending || busy.current) return;
    busy.current = true;
    setSubmitting(true);
    setError('');
    try {
      const order = await checkoutClient.createCheckout(pending);
      sessionStorage.removeItem(REQUEST_KEY);
      setPending(null);
      window.location.assign(`/pedidos/${encodeURIComponent(order.orderId)}`);
    } catch {
      setError('Não foi possível recuperar o pedido agora. Você pode tentar novamente.');
    } finally {
      busy.current = false;
      setSubmitting(false);
    }
  }

  return (
    <>
      <a className="sf-skip-link" href="#conteudo">Pular para o conteúdo</a>
      <StorefrontHeader />
      <main className="sf-checkout sf-container" id="conteudo" tabIndex={-1}>
        <div className="sf-checkout-heading">
          <span className="sf-checkout-eyebrow">OUSE FLOW · Compra segura</span>
          <h1>Sua sacola</h1>
          <p>Revise seus itens e escolha como receber. O valor final é confirmado pelo servidor.</p>
        </div>
        {loading && <p role="status">Carregando sua sacola…</p>}
        {error && <p className="sf-checkout-error" role="alert">{error}</p>}
        {pending && (
          <div className="sf-checkout-resume">
            <span>Há uma solicitação de pedido que pode ser retomada.</span>
            <button type="button" onClick={() => void resume()} disabled={submitting}>
              Retomar pedido
            </button>
          </div>
        )}
        {!loading && cart && cart.items.length === 0 && (
          <div className="sf-checkout-empty">
            <h2>Sua sacola está vazia</h2>
            <p>Escolha suas peças favoritas para continuar.</p>
            <a href="/">Voltar à loja</a>
          </div>
        )}
        {cart && cart.items.length > 0 && (
          <form className="sf-checkout-grid" onSubmit={(event) => void submit(event)}>
            <div className="sf-checkout-main">
              <section className="sf-checkout-panel" aria-labelledby="checkout-items-heading">
                <div className="sf-checkout-panel-heading">
                  <span className="sf-checkout-step">01</span>
                  <h2 id="checkout-items-heading">Peças selecionadas</h2>
                </div>
                <div className="sf-checkout-items">
                  {cart.items.map((item) => (
                    <label className="sf-checkout-item" key={item.itemId}>
                      <input type="checkbox" checked={selected.includes(item.itemId)}
                        onChange={() => toggle(item.itemId)} />
                      <div className="sf-checkout-thumb">
                        {item.imageUrl
                          ? <img src={item.imageUrl} alt="" />
                          : <span aria-hidden="true">OUSE FLOW</span>}
                      </div>
                      <div className="sf-checkout-item-info">
                        <strong>{item.productName}</strong>
                        <span>SKU {item.sku} · Quantidade {item.quantity}</span>
                        {!item.sellable || item.availableQuantity < item.quantity
                          ? <em>Indisponível nesta quantidade</em> : null}
                      </div>
                      <strong>{money.format(item.lineTotal)}</strong>
                    </label>
                  ))}
                </div>
              </section>
              <section className="sf-checkout-panel" aria-labelledby="checkout-delivery-heading">
                <div className="sf-checkout-panel-heading">
                  <span className="sf-checkout-step">02</span>
                  <h2 id="checkout-delivery-heading">Como receber</h2>
                </div>
                <div className="sf-checkout-options">
                  <label><input type="radio" name="fulfillment" value="PICKUP"
                    checked={fulfillment === 'PICKUP'} onChange={() => setFulfillment('PICKUP')} />
                    Retirar na loja</label>
                  <label><input type="radio" name="fulfillment" value="DELIVERY"
                    checked={fulfillment === 'DELIVERY'} onChange={() => setFulfillment('DELIVERY')} />
                    Receber no endereço</label>
                </div>
                {fulfillment === 'DELIVERY' && (
                  <div className="sf-checkout-addresses">
                    {addressesFailed && <p>Não foi possível carregar seus endereços.</p>}
                    {!addressesFailed && addresses.length === 0 &&
                      <p>Cadastre um endereço na sua conta para escolher entrega.</p>}
                    {addresses.map((address) => (
                      <label key={address.id}>
                        <input type="radio" name="address" value={address.id}
                          checked={addressId === address.id}
                          onChange={() => setAddressId(address.id)} />
                        <span><strong>{address.label ?? address.recipientName}</strong><br />
                          {address.street}, {address.number} · {address.city}/{address.state}</span>
                      </label>
                    ))}
                  </div>
                )}
              </section>
            </div>
            <aside className="sf-checkout-summary" aria-labelledby="checkout-summary-heading">
              <h2 id="checkout-summary-heading">Resumo</h2>
              <div><span>{chosen.length} {chosen.length === 1 ? 'peça' : 'peças'}</span>
                <strong>{money.format(estimatedSubtotal)}</strong></div>
              <p>Subtotal estimado dos itens. O servidor confirma o total da compra; entrega é tratada separadamente.</p>
              {unavailable && <p className="sf-checkout-warning">Desmarque os itens indisponíveis.</p>}
              <button type="submit" disabled={!canSubmit}>
                {submitting ? 'Criando pedido…' : 'Continuar para pagamento'}
              </button>
              <small>Você revisará o pagamento no próximo passo.</small>
            </aside>
          </form>
        )}
      </main>
    </>
  );
}
