import type { StorefrontHeroResponse } from '@space-fit/contracts';
import type { CSSProperties } from 'react';

import { Icon } from '../../components/Icon';

type HeroProps = {
  hero: StorefrontHeroResponse | null;
};

export function Hero({ hero }: HeroProps) {
  const content = hero ?? {
    eyebrow: 'Nova coleção',
    title: 'Seu treino começa no look.',
    description:
      'Peças que unem conforto, estilo e confiança para acompanhar você em todos os movimentos.',
    desktopImageUrl: '',
    mobileImageUrl: null,
    imageAlt: null,
    decorativeImage: true,
    focalPoint: { x: 50, y: 50 },
    cta: { label: 'Ver novidades', href: '/catalogo?sort=latest' },
  };
  const imageStyle = {
    '--focal-x': `${content.focalPoint.x}%`,
    '--focal-y': `${content.focalPoint.y}%`,
  } as CSSProperties;

  return (
    <section className={`sf-hero${content.desktopImageUrl ? '' : ' sf-hero--empty'}`}>
      {content.desktopImageUrl && (
        <picture className="sf-hero-media">
          {content.mobileImageUrl && (
            <source media="(max-width: 720px)" srcSet={content.mobileImageUrl} />
          )}
          <img
            src={content.desktopImageUrl}
            alt={content.decorativeImage ? '' : (content.imageAlt ?? '')}
            style={imageStyle}
            fetchPriority="high"
          />
        </picture>
      )}
      <div className="sf-hero-overlay" />
      <div className="sf-container sf-hero-content">
        {content.eyebrow && <p className="sf-kicker">✦ {content.eyebrow}</p>}
        <h1>{content.title}</h1>
        {content.description && <p className="sf-hero-copy">{content.description}</p>}
        {content.cta && (
          <div className="sf-hero-actions">
            <a className="sf-button sf-button--inverse" href={content.cta.href}>
              {content.cta.label}
              <Icon>arrow_forward</Icon>
            </a>
            <a className="sf-hero-secondary-action" href="#categorias">
              Explorar linhas <span aria-hidden="true">✦</span>
            </a>
          </div>
        )}
        <dl className="sf-hero-values">
          <div>
            <dt>Zero</dt>
            <dd>Transparência</dd>
          </div>
          <div>
            <dt>100%</dt>
            <dd>Toque sensorial</dd>
          </div>
          <div>
            <dt>Brasil</dt>
            <dd>Envio nacional</dd>
          </div>
        </dl>
      </div>
    </section>
  );
}
