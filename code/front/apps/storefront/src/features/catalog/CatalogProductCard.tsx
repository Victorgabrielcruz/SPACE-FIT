import type { PublicProductResponse } from '@space-fit/contracts';
import { useEffect, useState } from 'react';

import { Icon } from '../../components/Icon';
import { currentReturnTo, isProductFavorite, loadProductFavorite, requireCustomer, setProductFavorite } from '../auth/customer-actions';
import { money, productImage } from '../../utils/format';
import { colorValue, currentPrice, productColors } from './catalog-model';

export function CatalogProductCard({ product }: { product: PublicProductResponse }) {
  const [favorite, setFavorite] = useState(() => isProductFavorite(product.id));
  const image = productImage(product);
  const price = currentPrice(product);
  const installmentCount = price >= 200 ? 3 : 2;
  const badge = product.promotionalPrice ? 'Oferta' : product.featured ? 'Lançamento' : product.tags[0];

  useEffect(() => {
    const controller = new AbortController();
    void loadProductFavorite(product.id, controller.signal).then((value) => {
      if (!controller.signal.aborted) setFavorite(value);
    });
    return () => controller.abort();
  }, [product.id]);

  return (
    <article className="sf-catalog-card">
      <div className="sf-catalog-card-media">
        <a href={`/produtos/${product.id}`} aria-label={`Ver ${product.name}`}>
          {image ? (
            <img src={image} alt={product.name} loading="lazy" />
          ) : (
            <span className="sf-catalog-image-fallback"><Icon>checkroom</Icon></span>
          )}
        </a>
        {badge ? <span className="sf-catalog-badge">{badge}</span> : null}
        <button
          type="button"
          className={`sf-catalog-favorite${favorite ? ' is-active' : ''}`}
          aria-label={favorite ? `Remover ${product.name} dos favoritos` : `Favoritar ${product.name}`}
          aria-pressed={favorite}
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
        >
          <Icon>favorite</Icon>
        </button>
      </div>
      <div className="sf-catalog-card-copy">
        <a href={`/produtos/${product.id}`}>{product.name}</a>
        <strong>{money.format(price)}</strong>
        <small>{installmentCount}x de {money.format(price / installmentCount)}</small>
        <div className="sf-catalog-swatches" aria-label="Cores disponíveis">
          {productColors(product).slice(0, 4).map((color, index) => (
            <span
              className={index === 0 ? 'is-selected' : ''}
              key={color}
              title={color}
              style={{ backgroundColor: colorValue(color) }}
            />
          ))}
        </div>
      </div>
    </article>
  );
}
