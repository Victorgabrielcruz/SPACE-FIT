/**
 * Favorites.tsx
 *
 * Vitrine "Os favoritos delas": dois produtos em destaque, com layout
 * assimetrico (feature--1 / feature--2 definidos em manifesto-favorites.css).
 */
import type { PublicProductResponse } from '@space-fit/contracts';

import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';
import { money, productImage } from '../../utils/format';

type FavoritesProps = {
  products: PublicProductResponse[];
};

export function Favorites({ products }: FavoritesProps) {
  if (!products.length) return null;
  return (
    <section className="sf-section sf-favorites sf-container">
      <SectionHeading
        kicker="Preferência absoluta"
        title="Os favoritos delas"
        description="Peças selecionadas por caimento, conforto e presença — com a técnica que acompanha o movimento."
      />
      <div className="sf-favorites-grid">
        {products.slice(0, 2).map((product, index) => (
          <article
            className={`sf-favorite-feature sf-favorite-feature--${index + 1}`}
            key={product.id}
          >
            <a href={`/produtos/${product.id}`} className="sf-favorite-image">
              {productImage(product) ? (
                <img src={productImage(product)!} alt={product.name} loading="lazy" />
              ) : (
                <div className="sf-image-fallback">
                  <Icon>checkroom</Icon>
                </div>
              )}
            </a>
            <p>{index === 0 ? 'Top escolha' : 'Exclusivo'}</p>
            <h3>{product.name}</h3>
            <strong>{money.format(Number(product.promotionalPrice ?? product.price))}</strong>
            <a className="sf-text-link" href={`/produtos/${product.id}`}>
              Comprar look <Icon>arrow_forward</Icon>
            </a>
          </article>
        ))}
      </div>
    </section>
  );
}
