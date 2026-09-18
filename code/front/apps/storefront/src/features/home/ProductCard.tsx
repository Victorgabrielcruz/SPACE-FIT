/**
 * ProductCard.tsx
 *
 * Card de produto usado nas grades de "Lançamentos" e em outras vitrines.
 * Mostra imagem primaria/secundaria (efeito de hover), badge de promoção,
 * botao de favoritar (estado local) e preco com desconto quando aplicavel.
 */
import type { PublicProductResponse } from '@space-fit/contracts';
import { useEffect, useState } from 'react';

import { Icon } from '../../components/Icon';
import { currentReturnTo, isProductFavorite, loadProductFavorite, requireCustomer, setProductFavorite } from '../auth/customer-actions';
import { money, productImage } from '../../utils/format';

type ProductCardProps = {
  product: PublicProductResponse;
  badgeLabel?: string;
};

export function ProductCard({ product, badgeLabel }: ProductCardProps) {
  const [favorite, setFavorite] = useState(() => isProductFavorite(product.id));
  const primary = productImage(product);
  const secondary = productImage(product, true);
  const currentPrice = product.promotionalPrice ?? product.price;

  useEffect(() => {
    const controller = new AbortController();
    void loadProductFavorite(product.id, controller.signal).then((value) => {
      if (!controller.signal.aborted) setFavorite(value);
    });
    return () => controller.abort();
  }, [product.id]);

  return (
    <article className="sf-product-card">
      <div className="sf-product-media">
        <a href={`/produtos/${product.id}`} aria-label={`Ver ${product.name}`}>
          {primary ? (
            <img className="sf-product-primary" src={primary} alt={product.name} loading="lazy" />
          ) : (
            <div className="sf-image-fallback">
              <Icon>checkroom</Icon>
            </div>
          )}
          {secondary && secondary !== primary && (
            <img className="sf-product-secondary" src={secondary} alt="" loading="lazy" />
          )}
        </a>
        {(badgeLabel || product.promotionalPrice) && (
          <span className="sf-badge">{badgeLabel || 'Promoção'}</span>
        )}
        <button
          type="button"
          className={`sf-favorite${favorite ? ' is-active' : ''}`}
          onClick={() => void (async () => {
            const nextFavorite = !favorite;
            if (!await requireCustomer({ kind: 'favorite', productId: product.id, favorite: nextFavorite, returnTo: currentReturnTo() })) return;
            try {
              await setProductFavorite(product.id, nextFavorite);
              setFavorite(nextFavorite);
            } catch {
              // Keep the last server-confirmed state.
            }
          })()}
          aria-label={
            favorite ? `Remover ${product.name} dos favoritos` : `Favoritar ${product.name}`
          }
          aria-pressed={favorite}
        >
          <Icon>favorite</Icon>
        </button>
        <a className="sf-product-look" href={`/produtos/${product.id}`}>
          <Icon>shopping_bag</Icon>
          <span>Escolher meu look</span>
          <Icon>arrow_forward</Icon>
        </a>
      </div>
      {product.variants.length > 0 && (
        <div className="sf-product-swatches" aria-label="Cores disponíveis">
          {[...new Set(product.variants.map((variant) => variant.color))]
            .slice(0, 3)
            .map((color) => (
              <span key={color} title={color} style={{ backgroundColor: color }} />
            ))}
        </div>
      )}
      <a className="sf-product-name" href={`/produtos/${product.id}`}>
        {product.name}
      </a>
      <p className="sf-price">
        <strong>{money.format(Number(currentPrice))}</strong>
        {product.promotionalPrice && <del>{money.format(Number(product.price))}</del>}
      </p>
    </article>
  );
}
