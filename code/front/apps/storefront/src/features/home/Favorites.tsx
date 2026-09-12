import type { PublicProductResponse } from '@space-fit/contracts';

import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';
import { productImage } from '../../utils/format';
import { ProductCard } from './ProductCard';

/** Curadoria mantida pelo campo “destaque” do catálogo, sem inferir um ranking de vendas. */
export function Favorites({ products }: { products: PublicProductResponse[] }) {
  const [lead, ...rest] = products;
  if (!lead) return null;
  const image = productImage(lead);

  return (
    <section
      className="sf-section sf-favorites"
      id="favoritos-delas"
      aria-labelledby="favoritos-title"
    >
      <div className="sf-container sf-favorites-editorial">
        <a
          className="sf-favorites-cover"
          href={`/produtos/${lead.id}`}
          aria-label={`Conhecer ${lead.name}`}
        >
          {image ? (
            <img src={image} alt={lead.name} loading="lazy" />
          ) : (
            <div className="sf-image-fallback">
              <Icon>checkroom</Icon>
            </div>
          )}
          <span className="sf-favorites-label">✦ Seleção OUSE FLOW</span>
          <div className="sf-favorites-caption">
            <span>Seu próximo favorito</span>
            <h3>{lead.name}</h3>
            <span>
              Conhecer a peça <Icon>arrow_forward</Icon>
            </span>
          </div>
        </a>
        <div className="sf-favorites-content">
          <SectionHeading
            id="favoritos-title"
            kicker="Peças em destaque"
            title="Os favoritos delas"
            description="A curadoria que traduz nosso jeito de vestir o movimento. Descubra os looks selecionados pela OUSE FLOW para acompanhar sua rotina."
          />
          {rest.length > 0 && (
            <div className="sf-favorites-products">
              {rest.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          )}
          <a className="sf-text-link" href="/catalogo?featured=true">
            Conhecer os favoritos <Icon>north_east</Icon>
          </a>
        </div>
      </div>
    </section>
  );
}
