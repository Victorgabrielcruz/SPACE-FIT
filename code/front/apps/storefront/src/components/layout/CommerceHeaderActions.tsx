import type { CartResponse } from '@space-fit/contracts';
import { useCallback, useEffect, useState } from 'react';

import { commerceApi, getFavoriteProducts, notifyCommerceChanged, type FavoriteProduct } from '../../services/commerceService';
import { money, productImage } from '../../utils/format';
import { Icon } from '../Icon';

export function CommerceHeaderActions() {
  const [authenticated, setAuthenticated] = useState<boolean | null>(null);
  const [favorites, setFavorites] = useState<FavoriteProduct[]>([]);
  const [favoriteTotal, setFavoriteTotal] = useState(0);
  const [cart, setCart] = useState<CartResponse | null>(null);

  const load = useCallback(async (signal?: AbortSignal) => {
    try {
      const cached = commerceApi.auth.peekSession();
      const session = cached ?? await commerceApi.auth.session(signal);
      const active = Boolean(session.authenticated && session.customerId);
      setAuthenticated(active);
      if (!active) return;
      const [favoritePage, currentCart] = await Promise.all([
        getFavoriteProducts(0, 3, signal),
        commerceApi.checkout.getCart(signal),
      ]);
      setFavorites(favoritePage.content);
      setFavoriteTotal(favoritePage.totalElements);
      setCart(currentCart);
    } catch {
      // Header previews are progressive enhancement and never block navigation.
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    void load(controller.signal);
    const refresh = () => void load();
    window.addEventListener('spacefit:favorites-changed', refresh);
    window.addEventListener('spacefit:cart-changed', refresh);
    return () => {
      controller.abort();
      window.removeEventListener('spacefit:favorites-changed', refresh);
      window.removeEventListener('spacefit:cart-changed', refresh);
    };
  }, [load]);

  async function removeFavorite(productId: string) {
    await commerceApi.favorites.remove(productId);
    setFavorites((current) => current.filter((item) => item.favorite.productId !== productId));
    setFavoriteTotal((current) => Math.max(0, current - 1));
    notifyCommerceChanged('favorites');
  }

  async function removeCartItem(itemId: string) {
    await commerceApi.checkout.removeCartItem(itemId);
    setCart(await commerceApi.checkout.getCart());
    notifyCommerceChanged('cart');
  }

  return <>
    <QuickPreview icon="favorite" label="Favoritos" count={favoriteTotal} href="/favoritos">
      {authenticated === false ? <PreviewLogin text="Entre para ver suas peças salvas." /> : favorites.length ? favorites.map(({ favorite, product }) => <div className="sf-quick-item" key={favorite.id}>
        <a href={product ? `/produtos/${product.id}` : '/favoritos'}>{product && productImage(product) ? <img src={productImage(product)!} alt="" /> : <Icon>checkroom</Icon>}<span><strong>{product?.name ?? 'Peça indisponível'}</strong>{product && <small>{money.format(Number(product.promotionalPrice ?? product.price))}</small>}</span></a>
        <button type="button" aria-label="Remover dos favoritos" onClick={() => void removeFavorite(favorite.productId)}><Icon>close</Icon></button>
      </div>) : <p className="sf-quick-empty">Nenhum favorito por aqui ainda.</p>}
    </QuickPreview>
    <QuickPreview icon="shopping_bag" label="Sacola de compras" count={cart?.items.reduce((sum, item) => sum + item.quantity, 0) ?? 0} href="/sacola">
      {authenticated === false ? <PreviewLogin text="Entre para acessar sua sacola." /> : cart?.items.length ? <>{cart.items.slice(0, 3).map((item) => <div className="sf-quick-item" key={item.itemId}>
        <a href={`/produtos/${item.productId}`}>{item.imageUrl ? <img src={item.imageUrl} alt="" /> : <Icon>checkroom</Icon>}<span><strong>{item.productName}</strong><small>{item.quantity} × {money.format(Number(item.unitPrice))}</small></span></a>
        <button type="button" aria-label={`Remover ${item.productName}`} onClick={() => void removeCartItem(item.itemId)}><Icon>close</Icon></button>
      </div>)}<div className="sf-quick-total"><span>Subtotal</span><strong>{money.format(Number(cart.subtotal))}</strong></div></> : <p className="sf-quick-empty">Sua sacola está vazia.</p>}
    </QuickPreview>
  </>;
}

function QuickPreview({ icon, label, count, href, children }: { icon: string; label: string; count: number; href: string; children: React.ReactNode }) {
  return <details className={`sf-quick-preview ${label === 'Favoritos' ? 'is-favorites' : 'is-cart'}`}>
    <summary className="sf-icon-button" aria-label={label} title={label}><Icon>{icon}</Icon>{count > 0 && <span className="sf-header-count">{count > 99 ? '99+' : count}</span>}</summary>
    <section className="sf-quick-panel"><header><strong>{label}</strong><a href={href}>Ver tudo</a></header><div>{children}</div><a className="sf-quick-cta" href={href}>{label === 'Favoritos' ? 'Abrir favoritos' : 'Revisar sacola'} <Icon>arrow_forward</Icon></a></section>
  </details>;
}

function PreviewLogin({ text }: { text: string }) {
  return <p className="sf-quick-empty">{text} <a href={`/login?returnTo=${encodeURIComponent(window.location.pathname)}`}>Entrar</a></p>;
}
