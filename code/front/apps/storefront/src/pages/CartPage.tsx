import { ApiClientError, RequestAbortedError } from '@space-fit/api-client';
import type { CartResponse } from '@space-fit/contracts';
import { useEffect, useState } from 'react';

import { Icon } from '../components/Icon';
import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { AccountHeading, AccountLoginState, AccountNav } from './FavoritesPage';
import { commerceApi, notifyCommerceChanged } from '../services/commerceService';
import { money } from '../utils/format';

export function CartPage() {
  const [cart, setCart] = useState<CartResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState('');
  const [error, setError] = useState('');
  const [needsLogin, setNeedsLogin] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    commerceApi.checkout.getCart(controller.signal).then(setCart).catch((cause) => {
      if (controller.signal.aborted || cause instanceof RequestAbortedError) return;
      if (cause instanceof ApiClientError && cause.status === 401) {
        setNeedsLogin(true);
        return;
      }
      setError('Não foi possível carregar sua sacola.');
    }).finally(() => {
      if (!controller.signal.aborted) setLoading(false);
    });
    return () => controller.abort();
  }, []);

  async function quantity(itemId: string, value: number) {
    if (busyId || value < 1) return;
    setBusyId(itemId);
    setError('');
    try {
      setCart(await commerceApi.checkout.updateCartItem(itemId, { quantity: value }));
      notifyCommerceChanged('cart');
    } catch {
      setError('Não foi possível atualizar a quantidade.');
    } finally {
      setBusyId('');
    }
  }

  async function remove(itemId: string) {
    if (busyId) return;
    setBusyId(itemId);
    try {
      await commerceApi.checkout.removeCartItem(itemId);
      setCart(await commerceApi.checkout.getCart());
      notifyCommerceChanged('cart');
    } catch {
      setError('Não foi possível remover esta peça.');
    } finally {
      setBusyId('');
    }
  }

  return <>
    <a className="sf-skip-link" href="#sacola">Pular para o conteúdo</a>
    <StorefrontHeader />
    <main className="sf-account-page sf-container" id="sacola" tabIndex={-1}>
      <AccountHeading eyebrow="Sua seleção" title="Minha sacola" text="Revise tamanhos e quantidades antes de seguir para entrega e pagamento." />
      <AccountNav active="cart" />
      {error && <p className="sf-account-error" role="alert">{error}</p>}
      {loading ? <p role="status">Carregando sua sacola…</p> : needsLogin ? <AccountLoginState text="Entre para revisar sua sacola e continuar a compra." returnTo="/sacola" /> : cart && cart.items.length > 0 ? <div className="sf-cart-layout">
        <section className="sf-cart-items" aria-label="Itens na sacola">
          {cart.items.map((item) => <article className="sf-cart-item" key={item.itemId}>
            <a className="sf-cart-item-image" href={`/produtos/${item.productId}`}>{item.imageUrl ? <img src={item.imageUrl} alt={item.productName} /> : <Icon>checkroom</Icon>}</a>
            <div className="sf-cart-item-copy"><span>{item.sku}</span><h2><a href={`/produtos/${item.productId}`}>{item.productName}</a></h2>{(!item.sellable || item.availableQuantity < item.quantity) && <em>Quantidade indisponível. Ajuste antes de continuar.</em>}<button type="button" onClick={() => void remove(item.itemId)} disabled={Boolean(busyId)}>Remover</button></div>
            <div className="sf-cart-quantity" aria-label={`Quantidade de ${item.productName}`}><button type="button" onClick={() => void quantity(item.itemId, item.quantity - 1)} disabled={Boolean(busyId) || item.quantity <= 1}>−</button><output>{item.quantity}</output><button type="button" onClick={() => void quantity(item.itemId, item.quantity + 1)} disabled={Boolean(busyId) || item.quantity >= item.availableQuantity}>+</button></div>
            <strong>{money.format(Number(item.lineTotal))}</strong>
          </article>)}
        </section>
        <aside className="sf-cart-summary"><span>Resumo do pedido</span><div><small>Subtotal</small><strong>{money.format(Number(cart.subtotal))}</strong></div><p>Escolha como receber na próxima etapa. A entrega é tratada separadamente do pagamento dos itens.</p><a className={cart.items.some((item) => !item.sellable || item.availableQuantity < item.quantity) ? 'is-disabled' : ''} href="/checkout">Ir para o checkout <Icon>arrow_forward</Icon></a><a href="/catalogo">Continuar comprando</a></aside>
      </div> : <section className="sf-favorites-empty"><Icon>shopping_bag</Icon><h2>Sua sacola está leve.</h2><p>Descubra peças criadas para acompanhar cada movimento.</p><a href="/catalogo">Explorar a coleção <Icon>arrow_forward</Icon></a></section>}
    </main>
  </>;
}
