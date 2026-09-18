import { ApiClientError, RequestAbortedError } from '@space-fit/api-client';
import { useEffect, useState } from 'react';

import { Icon } from '../components/Icon';
import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { getFavoriteProducts, commerceApi, notifyCommerceChanged, type FavoriteProduct } from '../services/commerceService';
import { money, productImage } from '../utils/format';

export function FavoritesPage() {
  const [items, setItems] = useState<FavoriteProduct[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [busyId, setBusyId] = useState('');
  const [needsLogin, setNeedsLogin] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    getFavoriteProducts(0, 50, controller.signal).then((page) => {
      if (!controller.signal.aborted) setItems(page.content);
    }).catch((cause) => {
      if (controller.signal.aborted || cause instanceof RequestAbortedError) return;
      if (cause instanceof ApiClientError && cause.status === 401) {
        setNeedsLogin(true);
        return;
      }
      setError('Não foi possível carregar seus favoritos agora.');
    }).finally(() => {
      if (!controller.signal.aborted) setLoading(false);
    });
    return () => controller.abort();
  }, []);

  async function remove(item: FavoriteProduct) {
    if (busyId) return;
    setBusyId(item.favorite.productId);
    setError('');
    try {
      await commerceApi.favorites.remove(item.favorite.productId);
      setItems((current) => current.filter((value) => value.favorite.productId !== item.favorite.productId));
      setMessage('Removido dos favoritos.');
      notifyCommerceChanged('favorites');
    } catch {
      setError('Não foi possível remover esta peça. Tente novamente.');
    } finally {
      setBusyId('');
    }
  }

  async function moveToCart(item: FavoriteProduct) {
    const variant = item.product?.variants.find((value) => value.availableQuantity > 0);
    if (!variant || busyId) return;
    setBusyId(item.favorite.productId);
    setError('');
    try {
      await commerceApi.checkout.addCartItem({ productVariantId: variant.id, quantity: 1 });
      await commerceApi.favorites.remove(item.favorite.productId);
      setItems((current) => current.filter((value) => value.favorite.productId !== item.favorite.productId));
      setMessage('Peça movida para a sua sacola.');
      notifyCommerceChanged('cart');
      notifyCommerceChanged('favorites');
    } catch {
      setError('Não foi possível mover esta peça para a sacola.');
    } finally {
      setBusyId('');
    }
  }

  return <>
    <a className="sf-skip-link" href="#favoritos">Pular para o conteúdo</a>
    <StorefrontHeader />
    <main className="sf-account-page sf-container" id="favoritos" tabIndex={-1}>
      <AccountHeading eyebrow="Sua curadoria" title="Seus favoritos" text="Peças que você separou para olhar de novo, sempre com preço e disponibilidade atualizados." />
      <AccountNav active="favorites" />
      <div className="sf-live-region" aria-live="polite">{message}</div>
      {error && <p className="sf-account-error" role="alert">{error}</p>}
      {loading ? <FavoritesLoading /> : needsLogin ? <AccountLoginState text="Entre na sua conta para acessar as peças que você salvou." returnTo="/favoritos" /> : items.length === 0 ? <section className="sf-favorites-empty">
        <Icon>favorite_border</Icon>
        <h2>Seus favoritos começam aqui.</h2>
        <p>Explore a curadoria e salve os looks que combinam com o seu movimento.</p>
        <a href="/catalogo?sort=latest">Ver novidades <Icon>arrow_forward</Icon></a>
      </section> : <section className="sf-favorites-grid" aria-label={`${items.length} favoritos`}>
        {items.map((item) => <FavoriteCard item={item} busy={busyId === item.favorite.productId} onRemove={remove} onMove={moveToCart} key={item.favorite.id} />)}
      </section>}
    </main>
  </>;
}

function FavoriteCard({ item, busy, onRemove, onMove }: { item: FavoriteProduct; busy: boolean; onRemove: (item: FavoriteProduct) => Promise<void>; onMove: (item: FavoriteProduct) => Promise<void> }) {
  const product = item.product;
  const available = Boolean(product?.variants.some((variant) => variant.availableQuantity > 0));
  const image = product ? productImage(product) : null;
  const price = product ? Number(product.promotionalPrice ?? product.price) : 0;
  return <article className="sf-favorite-card">
    <div className="sf-favorite-card-media">
      {product ? <a href={`/produtos/${product.id}`}>{image ? <img src={image} alt={product.name} /> : <span><Icon>checkroom</Icon></span>}</a> : <span className="sf-favorite-unavailable"><Icon>image_not_supported</Icon></span>}
      <button type="button" onClick={() => void onRemove(item)} disabled={busy} aria-label="Remover dos favoritos"><Icon>favorite</Icon></button>
    </div>
    <div className="sf-favorite-card-copy">
      <span>{available ? 'Disponível' : 'Indisponível no momento'}</span>
      <h2>{product?.name ?? 'Peça fora do catálogo'}</h2>
      {product && <strong>{money.format(price)}</strong>}
      <small>Salvo em {new Intl.DateTimeFormat('pt-BR').format(new Date(item.favorite.favoritedAt))}</small>
      <button type="button" onClick={() => void onMove(item)} disabled={!available || busy}>{busy ? 'Atualizando...' : 'Mover para a sacola'} <Icon>shopping_bag</Icon></button>
    </div>
  </article>;
}

function FavoritesLoading() {
  return <div className="sf-favorites-loading" aria-label="Carregando favoritos">{[0, 1, 2, 3].map((item) => <span key={item} />)}</div>;
}

export function AccountHeading({ eyebrow, title, text }: { eyebrow: string; title: string; text: string }) {
  return <header className="sf-account-heading"><span>{eyebrow} ✦ OUSE FLOW</span><h1>{title}</h1><p>{text}</p></header>;
}

export function AccountNav({ active }: { active: 'profile' | 'favorites' | 'cart' }) {
  return <nav className="sf-account-nav" aria-label="Minha conta">
    <a href="/minha-conta" aria-current={active === 'profile' ? 'page' : undefined}>Meu perfil</a>
    <a href="/favoritos" aria-current={active === 'favorites' ? 'page' : undefined}>Meus favoritos</a>
    <a href="/sacola" aria-current={active === 'cart' ? 'page' : undefined}>Minha sacola</a>
  </nav>;
}

export function AccountLoginState({ text, returnTo }: { text: string; returnTo: string }) {
  return <section className="sf-favorites-empty"><Icon>lock</Icon><h2>Seu espaço é reservado.</h2><p>{text}</p><a href={`/login?returnTo=${encodeURIComponent(returnTo)}`}>Entrar na minha conta <Icon>arrow_forward</Icon></a></section>;
}
