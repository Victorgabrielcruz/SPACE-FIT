import type { StorefrontMusaFitResponse } from '@space-fit/contracts';

import { EditorialImage } from '../../components/common/EditorialImage';
import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';

function MusaCard({
  feature,
  featured = false,
}: {
  feature: StorefrontMusaFitResponse;
  featured?: boolean;
}) {
  return (
    <article className={`sf-musa-card${featured ? ' sf-musa-card--featured' : ''}`}>
      <div className="sf-musa-portrait">
        <EditorialImage {...feature} imageAlt={feature.imageAlt ?? feature.name} />
        {featured && (
          <span className="sf-musa-label">
            <Icon>auto_awesome</Icon> Nossa comunidade
          </span>
        )}
      </div>
      <div className="sf-musa-story">
        <div className="sf-musa-identity">
          <h3>{feature.name}</h3>
          {feature.subtitle && <p>{feature.subtitle}</p>}
        </div>
        {featured && feature.quote && <blockquote>“{feature.quote}”</blockquote>}
        {feature.cta && (
          <a
            className="sf-text-link sf-musa-link"
            href={feature.cta.href}
            aria-label={`${feature.cta.label} de ${feature.name}`}
          >
            {feature.cta.label}
            <Icon>arrow_forward</Icon>
          </a>
        )}
      </div>
    </article>
  );
}

export function Musas({
  title,
  features,
}: {
  title: string | null;
  features: StorefrontMusaFitResponse[];
}) {
  const [lead, ...rest] = features;
  if (!lead) return null;

  return (
    <section className="sf-section sf-musas" id="musas" aria-labelledby="musas-title">
      <div className="sf-container">
        <SectionHeading
          id="musas-title"
          kicker="Comunidade & inspiração"
          title={title || 'Musas OUSE FLOW'}
          description="Nossas musas inspiram, usam e mostram que é real. Você também pode ser."
        />
        <div className={`sf-musas-editorial${rest.length ? '' : ' sf-musas-editorial--single'}`}>
          <MusaCard feature={lead} featured />
          {rest.length > 0 && (
            <div
              className={`sf-musa-collection${rest.length > 4 ? ' sf-musa-collection--scrollable' : ''}`}
              role="region"
              aria-label="Mais musas OUSE FLOW"
              tabIndex={0}
            >
              {rest.map((feature, index) => (
                <MusaCard key={`${feature.desktopImageUrl}-${index}`} feature={feature} />
              ))}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
