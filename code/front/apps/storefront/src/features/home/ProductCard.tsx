/**
 * ProductCard.tsx
 *
 * Card de produto usado nas grades de "Lançamentos" e em outras vitrines.
 * Mostra imagem primaria/secundaria (efeito de hover), badge de promoção,
 * botao de favoritar (estado local) e preco com desconto quando aplicavel.
 */
import type { PublicProductResponse } from '@space-fit/contracts';
import { useState } from 'react';

import { Icon } from '../../components/Icon';
import { money, productImage } from '../../utils/format';

type ProductCardProps = {
  product: PublicProductResponse;
};

export function ProductCard({ product }: ProductCardProps) {
  const [favorite, setFavorite] = useState(false);
  const primary = productImage(product);
  const secondary = productImage(product, true);
  const currentPrice = product.promotionalPrice ?? product.price;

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
        {product.promotionalPrice && <span className="sf-badge">Promoção</span>}
        <button
          type="button"
          className={`sf-favorite${favorite ? ' is-active' : ''}`}
          onClick={() => setFavorite((value) => !value)}
          aria-label={
            favorite ? `Remover ${product.name} dos favoritos` : `Favoritar ${product.name}`
          }
          aria-pressed={favorite}
        >
          <Icon>{favorite ? 'favorite' : 'favorite_border'}</Icon>
        </button>
      </div>
      <a className="sf-product-name" href={`/produtos/${product.id}`}>
        {product.name}
      </a>
      <p className="sf-price">
        <strong>{money.format(Number(currentPrice))}</strong>
        {product.promotionalPrice && <del>{money.format(Number(product.price))}</del>}
      </p>
      {product.variants.length > 0 && (
        <p className="sf-product-meta">
          {[...new Set(product.variants.map((variant) => variant.color))].slice(0, 3).join(' · ')}
        </p>
      )}
    </article>
  );
}
