/**
 * Social.tsx
 *
 * Grade "Siga no Instagram": mosaico com imagens ja usadas em outras secoes
 * da home (calculadas em HomePage.tsx), linkando para o perfil oficial.
 */
import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';

type SocialProps = {
  images: string[];
};

export function Social({ images }: SocialProps) {
  if (!images.length) return null;
  return (
    <section className="sf-section sf-social sf-container">
      <SectionHeading
        kicker="Siga no Instagram"
        title="@space_fit_"
        description="Compartilhe seus treinos marcando nossa tag oficial para aparecer aqui."
      />
      <div className="sf-social-grid">
        {images.slice(0, 6).map((src, index) => (
          <a
            href="https://www.instagram.com/space_fit_/"
            target="_blank"
            rel="noreferrer"
            key={`${src}-${index}`}
            aria-label="Abrir Instagram da SPACE FIT"
          >
            <img src={src} alt="" loading="lazy" />
            <span>
              <Icon>photo_camera</Icon>
            </span>
          </a>
        ))}
      </div>
    </section>
  );
}
