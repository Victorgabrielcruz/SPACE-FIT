import type { PublicProductResponse } from '@space-fit/contracts';
import { useEffect, useState } from 'react';

import { Icon } from '../../components/Icon';
import { orderedImages } from './product-detail-model';

export function ProductGallery({ product, soldOut }: { product: PublicProductResponse; soldOut: boolean }) {
  const images = orderedImages(product);
  const [active, setActive] = useState(0);
  const [zoomOpen, setZoomOpen] = useState(false);
  useEffect(() => setActive(0), [product.id]);
  const current = images[active];

  useEffect(() => {
    if (!zoomOpen) return;
    const close = (event: KeyboardEvent) => { if (event.key === 'Escape') setZoomOpen(false); };
    window.addEventListener('keydown', close);
    return () => window.removeEventListener('keydown', close);
  }, [zoomOpen]);

  if (!current) {
    return <div className="sf-product-gallery-empty"><Icon>checkroom</Icon><span>Imagem em preparação</span></div>;
  }

  return (
    <div className={`sf-product-gallery${soldOut ? ' is-sold-out' : ''}`}>
      <div className="sf-product-thumbnails" aria-label="Imagens do produto">
        {images.map((image, index) => (
          <button type="button" className={active === index ? 'is-active' : ''} onClick={() => setActive(index)} key={image.id} aria-label={`Ver imagem ${index + 1}`}>
            <img src={image.url} alt="" />
          </button>
        ))}
      </div>
      <button type="button" className="sf-product-main-image" onClick={() => setZoomOpen(true)} aria-label="Ampliar imagem do produto">
        <img src={current.url} alt={`${product.name} — imagem ${active + 1}`} />
        <span className="sf-product-gallery-badge">{soldOut ? 'Esgotado' : 'Lookbook atelier'}</span>
        <span className="sf-product-zoom-hint"><Icon>zoom_in</Icon> Ampliar</span>
      </button>
      {images.length > 1 && <div className="sf-product-gallery-dots" aria-hidden="true">{images.map((image, index) => <span className={active === index ? 'is-active' : ''} key={image.id} />)}</div>}
      {zoomOpen && <div className="sf-product-zoom" role="dialog" aria-modal="true" aria-label="Imagem ampliada" onMouseDown={(event) => { if (event.target === event.currentTarget) setZoomOpen(false); }}><button type="button" aria-label="Fechar imagem" onClick={() => setZoomOpen(false)}><Icon>close</Icon></button><img src={current.url} alt={`${product.name} ampliado`} /></div>}
    </div>
  );
}
