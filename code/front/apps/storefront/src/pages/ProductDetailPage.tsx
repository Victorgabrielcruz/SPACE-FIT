import type { PublicVariantResponse, StorefrontFeaturedCategoryResponse } from '@space-fit/contracts';
import { ApiClientError } from '@space-fit/api-client';
import { type FormEvent, useEffect, useMemo, useRef, useState } from 'react';

import { Icon } from '../components/Icon';
import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { CatalogProductCard } from '../features/catalog/CatalogProductCard';
import { currentReturnTo, isProductFavorite, loadProductFavorite, requireCustomer, setProductFavorite } from '../features/auth/customer-actions';
import { ProductAccordions } from '../features/product-detail/ProductAccordions';
import { ProductGallery } from '../features/product-detail/ProductGallery';
import { SizeGuideModal } from '../features/product-detail/SizeGuideModal';
import { VariantSelector } from '../features/product-detail/VariantSelector';
import { initialVariant, productIsAvailable, variantPrice } from '../features/product-detail/product-detail-model';
import { useProductDetail } from '../features/product-detail/useProductDetail';
import { addProductToCart } from '../services/productDetailService';
import { money } from '../utils/format';

export function ProductDetailPage({ productId }: { productId: string }) {
  const detail = useProductDetail(productId);
  const [selected, setSelected] = useState<PublicVariantResponse | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [favorite, setFavorite] = useState(false);
  const [sizeGuideOpen, setSizeGuideOpen] = useState(false);
  const [adding, setAdding] = useState(false);
  const [cartMessage, setCartMessage] = useState('');
  const messageTimer = useRef<number | null>(null);

  useEffect(() => {
    if (!detail.product) return;
    setSelected(initialVariant(detail.product));
    setQuantity(1);
    setFavorite(isProductFavorite(detail.product.id));
    void loadProductFavorite(detail.product.id).then(setFavorite);
  }, [detail.product]);

  useEffect(() => () => {
    if (messageTimer.current) window.clearTimeout(messageTimer.current);
  }, []);

  useEffect(() => {
    document.body.style.overflow = sizeGuideOpen ? 'hidden' : '';
    return () => { document.body.style.overflow = ''; };
  }, [sizeGuideOpen]);

  const navCategories = useMemo<StorefrontFeaturedCategoryResponse[]>(
    () => detail.categories.map((category, position) => ({ ...category, publicPath: `/catalogo?category=${category.id}`, position })),
    [detail.categories],
  );

  async function toggleFavorite() {
    if (!detail.product) return;
    const nextFavorite = !favorite;
    const authenticated = await requireCustomer({
      kind: 'favorite', productId: detail.product.id, favorite: nextFavorite,
      returnTo: currentReturnTo(),
    });
    if (!authenticated) return;
    try {
      await setProductFavorite(detail.product.id, nextFavorite);
      setFavorite(nextFavorite);
    } catch {
      setCartMessage('Não foi possível atualizar seus favoritos. Tente novamente.');
    }
  }

  async function addToCart(event?: FormEvent) {
    event?.preventDefault();
    if (!selected || selected.availableQuantity <= 0 || adding) return;
    const authenticated = await requireCustomer({
      kind: 'cart', productVariantId: selected.id, quantity, returnTo: currentReturnTo(),
    });
    if (!authenticated) return;
    setAdding(true);
    setCartMessage('');
    try {
      await addProductToCart(selected.id, quantity);
      window.dispatchEvent(new CustomEvent('spacefit:cart-changed'));
      setCartMessage('Look adicionado à sua sacola.');
    } catch (cause) {
      setCartMessage(cause instanceof ApiClientError && cause.status === 401
        ? 'Entre na sua conta para adicionar este look.'
        : 'Não foi possível adicionar à sacola. Tente novamente.');
    } finally {
      setAdding(false);
      if (messageTimer.current) window.clearTimeout(messageTimer.current);
      messageTimer.current = window.setTimeout(() => setCartMessage(''), 5000);
    }
  }

  const content = detail.loading ? <ProductLoading />
    : detail.notFound ? <ProductState icon="search_off" title="Produto não encontrado" text="Este look não está mais disponível no catálogo." />
    : detail.error ? <ProductState icon="cloud_off" title="Não foi possível carregar o look" text={detail.error} action={<button type="button" onClick={detail.retry}>Tentar novamente</button>} />
    : detail.product ? (() => {
      const product = detail.product;
      const soldOut = !productIsAvailable(product);
      const price = variantPrice(product, selected);
      const installments = price >= 200 ? 3 : 2;
      const maxQuantity = Math.max(1, selected?.availableQuantity ?? 1);
      return <>
        <main className="sf-product-page" id="produto">
          <nav className="sf-product-breadcrumb sf-container" aria-label="Navegação estrutural"><a href="/">Início</a><span>/</span><a href={`/catalogo?category=${product.categoryId}`}>{detail.category?.name ?? 'Coleção'}</a><span>/</span><strong>{product.name}</strong></nav>
          <section className="sf-product-main sf-container">
            <ProductGallery product={product} soldOut={soldOut} />
            <div className="sf-product-panel">
              <div className="sf-product-heading"><div><span>{product.featured ? 'Edição essencial' : product.brand || 'Atelier feminino'}</span><small>Ref: {selected?.sku ?? '—'}</small></div><h1>{product.name}</h1><div className="sf-product-price">{product.promotionalPrice && <del>{money.format(Number(product.price))}</del>}<strong>{money.format(price)}</strong><span>ou {installments}x de {money.format(price / installments)} sem juros</span></div></div>
              {soldOut ? <SoldOutPanel productName={product.name} /> : <>
                <VariantSelector product={product} selected={selected} onSelect={(variant) => { setSelected(variant); setQuantity(1); setCartMessage(''); }} onOpenSizeGuide={() => setSizeGuideOpen(true)} />
                <ProductAccordions description={product.description} />
                <form className="sf-product-buy" onSubmit={addToCart}>
                  <div className="sf-product-quantity"><button type="button" aria-label="Diminuir quantidade" disabled={quantity <= 1} onClick={() => setQuantity((value) => Math.max(1, value - 1))}>−</button><output aria-label="Quantidade">{quantity}</output><button type="button" aria-label="Aumentar quantidade" disabled={quantity >= maxQuantity} onClick={() => setQuantity((value) => Math.min(maxQuantity, value + 1))}>+</button></div>
                  <button className="sf-product-add" type="submit" disabled={!selected || adding}><Icon>shopping_bag</Icon>{adding ? 'Adicionando...' : 'Adicionar à sacola'}</button>
                  <button className={`sf-product-favorite${favorite ? ' is-active' : ''}`} type="button" aria-label={favorite ? 'Remover dos favoritos' : 'Adicionar aos favoritos'} aria-pressed={favorite} onClick={() => void toggleFavorite()}><Icon>favorite</Icon></button>
                </form>
                {selected && selected.availableQuantity <= 5 && <p className="sf-product-low-stock">Últimas {selected.availableQuantity} unidades desta combinação</p>}
                {cartMessage && <p className="sf-product-cart-message" role="status">{cartMessage} {cartMessage.startsWith('Look') && <a href="/sacola">Ver sacola</a>}</p>}
                <div className="sf-product-shipping"><Icon>local_shipping</Icon><div><strong>Entrega para todo o Brasil</strong><span>Prazo e valor calculados na sacola</span></div></div>
              </>}
            </div>
          </section>
          {detail.relatedProducts.length > 0 && <section className="sf-product-related"><div className="sf-container"><div className="sf-product-related-heading"><span>✦ Curadoria para você</span><h2>Complete o seu ritual</h2><a href={`/catalogo?category=${product.categoryId}`}>Ver coleção <Icon>arrow_forward</Icon></a></div><div className="sf-product-related-grid">{detail.relatedProducts.map((item) => <CatalogProductCard product={item} key={item.id} />)}</div></div></section>}
        </main>
        {!soldOut && <div className="sf-product-mobile-buy"><div><small>Total à vista</small><strong>{money.format(price)}</strong></div><button type="button" disabled={!selected || adding} onClick={() => void addToCart()}><Icon>local_mall</Icon>{adding ? 'Adicionando...' : 'Adicionar à sacola'}</button></div>}
        {sizeGuideOpen && <SizeGuideModal onClose={() => setSizeGuideOpen(false)} />}
      </>;
    })() : null;

  return <><div className="sf-product-desktop-header"><StorefrontHeader categories={navCategories} /></div><header className="sf-product-mobile-header"><button type="button" aria-label="Voltar" onClick={() => history.back()}><Icon>arrow_back_ios_new</Icon></button><strong>Detalhes do produto</strong><button type="button" aria-label="Compartilhar" onClick={() => { if (navigator.share) void navigator.share({ title: detail.product?.name ?? 'Produto SPACE FIT', url: location.href }); else void navigator.clipboard?.writeText(location.href); }}><Icon>share</Icon></button></header>{content}</>;
}

function SoldOutPanel({ productName }: { productName: string }) {
  return <><div className="sf-product-sold-out"><Icon>notifications_active</Icon><div><h2>Esse look saiu de cena por enquanto.</h2><p>As variantes de {productName} estão esgotadas. Explore a curadoria abaixo enquanto preparamos os próximos lançamentos.</p></div></div><div className="sf-product-unavailable"><Icon>remove_shopping_cart</Icon> Item indisponível no momento</div></>;
}

function ProductLoading() { return <main className="sf-product-state sf-product-loading" aria-label="Carregando produto"><span /><div><i /><i /><i /><i /></div></main>; }
function ProductState({ icon, title, text, action }: { icon: string; title: string; text: string; action?: React.ReactNode }) { return <main className="sf-product-state"><Icon>{icon}</Icon><h1>{title}</h1><p>{text}</p>{action}<a href="/catalogo">Voltar ao catálogo</a></main>; }
