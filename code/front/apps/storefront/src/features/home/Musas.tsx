/**
 * Musas.tsx
 *
 * Secao editorial "Musas Space Fit" (`MUSA_FIT`): um destaque principal
 * (lead) e ate 4 destaques secundarios ao lado, cada um usando `MusaImage`
 * para posicionar a imagem pelo ponto focal vindo da API.
 */
import type { StorefrontMusaFitResponse } from '@space-fit/contracts';
import type { CSSProperties } from 'react';

import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';

/** Imagem responsiva (desktop/mobile) com foco definido via CSS custom properties. */
function MusaImage({ feature }: { feature: StorefrontMusaFitResponse }) {
  const style = {
    '--focal-x': `${feature.focalPoint.x}%`,
    '--focal-y': `${feature.focalPoint.y}%`,
  } as CSSProperties;
  return (
    <picture>
      <source
        media="(max-width: 720px)"
        srcSet={feature.mobileImageUrl ?? feature.desktopImageUrl}
      />
      <img
        src={feature.desktopImageUrl}
        alt={feature.decorativeImage ? '' : (feature.imageAlt ?? feature.name)}
        style={style}
        loading="lazy"
      />
    </picture>
  );
}

type MusasProps = {
  title: string | null;
  features: StorefrontMusaFitResponse[];
};

export function Musas({ title, features }: MusasProps) {
  if (!features.length) return null;
  const [lead, ...rest] = features;
  if (!lead) return null;
  return (
    <section className="sf-section sf-musas">
      <div className="sf-container">
        <SectionHeading
          kicker="Comunidade & inspiração"
          title={title ?? 'Musas Space Fit'}
          description="Nossas musas inspiram, usam e mostram que é real. Você também pode ser."
        />
        <div className="sf-musas-grid">
          <article className="sf-musa-lead">
            <MusaImage feature={lead} />
            <div>
              <p className="sf-kicker">✦ Editorial oficial</p>
              {lead.quote && <blockquote>“{lead.quote}”</blockquote>}
              <h3>{lead.name}</h3>
              {lead.subtitle && <p>{lead.subtitle}</p>}
              {lead.cta && (
                <a className="sf-text-link" href={lead.cta.href}>
                  {lead.cta.label}
                  <Icon>arrow_forward</Icon>
                </a>
              )}
            </div>
          </article>
          <div className="sf-musa-side">
            {rest.slice(0, 4).map((feature) => (
              <article key={`${feature.name}-${feature.desktopImageUrl}`}>
                <MusaImage feature={feature} />
                <h3>{feature.name}</h3>
                {feature.subtitle && <p>{feature.subtitle}</p>}
                {feature.cta && <a href={feature.cta.href}>{feature.cta.label} →</a>}
              </article>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
