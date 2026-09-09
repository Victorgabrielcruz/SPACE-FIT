import { createSpaceFitApiClient, RequestAbortedError } from '@space-fit/api-client';
import type {
  PublicProductResponse,
  StorefrontFeaturedCategoryResponse,
  StorefrontHomeResponse,
  StorefrontMusaFitResponse,
  StorefrontNewArrivalsResponse,
  StorefrontSectionResponse,
} from '@space-fit/contracts';
import { type CSSProperties, useEffect, useMemo, useState } from 'react';

import { Icon } from '../components/Icon';
import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { Hero } from '../features/home/Hero';

import '../styles/storefront.css';

const api = createSpaceFitApiClient({ fetchFn: (input, init) => fetch(input, init) });
const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

function SectionHeading({
  kicker,
  title,
  description,
}: {
  kicker: string;
  title: string;
  description?: string;
}) {
  return (
    <header className="sf-section-heading">
      <p className="sf-kicker">✦ {kicker}</p>
      <h2>{title}</h2>
      {description && <p>{description}</p>}
    </header>
  );
}

function Categories({
  title,
  categories,
}: {
  title: string | null;
  categories: StorefrontFeaturedCategoryResponse[];
}) {
  if (!categories.length) return null;
  return (
    <section className="sf-section sf-categories" id="categorias">
      <div className="sf-container">
      <div className="sf-category-heading-row">
        <SectionHeading
          kicker="Catálogo exclusivo"
          title={title ?? 'Explore por categoria'}
          description="Cortes arquitetônicos estruturados para esculpir a silhueta em cinco universos de design."
        />
      </div>
      <div className="sf-category-grid">
        {categories.slice(0, 5).map((category, index) => (
          <a className="sf-category" href={category.publicPath} key={category.id}>
            <div className="sf-category-media">
              {category.imageUrl ? (
                <img
                  src={category.imageUrl}
                  alt={category.imageAlt ?? category.name}
                  loading="lazy"
                />
              ) : (
                <div className="sf-image-fallback">
                  <Icon>category</Icon>
                </div>
              )}
              <span>{String(index + 1).padStart(2, '0')}</span>
            </div>
            <div className="sf-category-copy">
              <strong>{category.name}</strong>
              <Icon>arrow_forward</Icon>
              <small>{categoryTagline(category.name)}</small>
            </div>
          </a>
        ))}
      </div>
      </div>
    </section>
  );
}

function categoryTagline(name: string) {
  const taglines: Record<string, string> = {
    Conjuntos: 'Duo harmônico',
    Macacões: 'Linha inteira',
    Tops: 'Sustentação pura',
    Leggings: 'Cintura alta e zero transparência',
    Shorts: 'Liberdade para o movimento',
  };
  return taglines[name] ?? 'Essenciais do movimento';
}

function productImage(product: PublicProductResponse, secondary = false) {
  const ordered = [...product.images].sort(
    (a, b) => Number(b.primary) - Number(a.primary) || a.position - b.position,
  );
  return ordered[secondary ? 1 : 0]?.url ?? ordered[0]?.url ?? null;
}

function ProductCard({ product }: { product: PublicProductResponse }) {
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

function NewArrivals({ value }: { value: StorefrontNewArrivalsResponse }) {
  if (!value.products.length) return null;
  return (
    <section className="sf-section sf-arrivals">
      <div className="sf-container">
      <SectionHeading
        kicker="Curadoria semanal"
        title={value.title || 'Lançamentos da semana'}
        description="Modelagens anatômicas pensadas para desenhar e sustentar com naturalidade."
      />
      <div className="sf-filter-chips" aria-label="Filtros de novidades">
        {['Todos', 'Conjuntos', 'Macacões', 'Tops', 'Leggings'].map((filter, index) => (
          <span className={index === 0 ? 'is-selected' : ''} key={filter}>
            {filter}
          </span>
        ))}
      </div>
      <div className="sf-product-grid">
        {value.products.slice(0, 4).map((product) => (
          <ProductCard key={product.id} product={product} />
        ))}
      </div>
      <div className="sf-section-action">
        <a className="sf-text-link" href="/catalogo?sort=latest">
          Ver todos os lançamentos <Icon>north_east</Icon>
        </a>
      </div>
      </div>
    </section>
  );
}

function Manifesto() {
  return (
    <aside className="sf-manifesto">
      <span aria-hidden="true">✦</span>
      <blockquote>
        “Academia não é desfile de moda.
        <br />
        Pois aqui a gente vai como se fosse.”
      </blockquote>
      <p>SPACE FIT · MODA FITNESS FEMININA</p>
    </aside>
  );
}

function Favorites({ products }: { products: PublicProductResponse[] }) {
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

function Musas({
  title,
  features,
}: {
  title: string | null;
  features: StorefrontMusaFitResponse[];
}) {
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

function Social({ images }: { images: string[] }) {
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

function Benefits() {
  const benefits = [
    [
      'lock',
      'Compra fácil & segura',
      'Navegação clara e uma jornada de compra simples do início ao fim.',
    ],
    [
      'straighten',
      'Escolha do seu look',
      'Modelagens pensadas para o corpo feminino e suporte para escolher com confiança.',
    ],
    [
      'local_shipping',
      'Enviamos para todo o Brasil',
      'Acompanhe sua entrega com praticidade em todo o território nacional.',
    ],
  ];
  return (
    <section className="sf-benefits sf-container" aria-label="Benefícios da loja">
      {benefits.map(([icon, title, copy]) => (
        <article key={title}>
          <Icon>{icon!}</Icon>
          <h3>{title}</h3>
          <p>{copy}</p>
        </article>
      ))}
    </section>
  );
}

function Newsletter() {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  return (
    <section className="sf-newsletter">
      <div className="sf-container sf-newsletter-inner">
        <div>
          <p className="sf-kicker">✦ Convite exclusivo</p>
          <h2>Faça parte do universo Space Fit</h2>
          <p>Receba em primeira mão novidades sobre coleções exclusivas e lançamentos limitados.</p>
        </div>
        {sent ? (
          <p className="sf-newsletter-success" role="status">
            E-mail validado. O cadastro da newsletter será habilitado em breve.
          </p>
        ) : (
          <form
            onSubmit={(event) => {
              event.preventDefault();
              if (email.trim()) setSent(true);
            }}
          >
            <label htmlFor="newsletter-email">Seu melhor e-mail</label>
            <div>
              <input
                id="newsletter-email"
                type="email"
                required
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="voce@exemplo.com"
              />
              <button type="submit">
                Cadastrar <Icon>mail</Icon>
              </button>
            </div>
            <small>Respeitamos sua privacidade. Cancele sua inscrição quando quiser.</small>
          </form>
        )}
      </div>
    </section>
  );
}

function FooterLinks({ title, links }: { title: string; links: string[] }) {
  return (
    <div>
      <h3>{title}</h3>
      <ul>
        {links.map((link) => (
          <li key={link}>
            <a href={`/catalogo?secao=${encodeURIComponent(link.toLowerCase())}`}>{link}</a>
          </li>
        ))}
      </ul>
    </div>
  );
}

function Footer() {
  return (
    <footer className="sf-footer">
      <div className="sf-container sf-footer-grid">
        <div className="sf-footer-brand">
          <a className="sf-logo sf-logo--footer" href="/">
            <span>SPACE</span>
            <b>✦</b>
            <span>FIT</span>
          </a>
          <p>O melhor pré treino é sempre um look novo.</p>
          <small>Moda activewear boutique para o movimento consciente feminino.</small>
        </div>
        <FooterLinks
          title="Shop"
          links={['Novo', 'Conjuntos', 'Macacões', 'Tops', 'Leggings', 'Shorts']}
        />
        <FooterLinks
          title="Ajuda"
          links={['Atendimento', 'Guia de medidas', 'Trocas e devoluções', 'Fale conosco']}
        />
        <div>
          <h3>Social</h3>
          <a href="https://www.instagram.com/space_fit_/" target="_blank" rel="noreferrer">
            @space_fit_
          </a>
          <p className="sf-shipping">
            <Icon>local_shipping</Icon> Enviamos para todo o Brasil
          </p>
        </div>
      </div>
      <div className="sf-container sf-footer-bottom">
        <span>© {new Date().getFullYear()} SPACE FIT Boutique</span>
        <span>Design editorial · Alta alfaiataria esportiva</span>
      </div>
    </footer>
  );
}

function LoadingHome() {
  return (
    <main aria-busy="true">
      <div className="sf-hero sf-skeleton" />
      <div className="sf-container sf-loading-copy">Preparando sua curadoria SPACE FIT…</div>
    </main>
  );
}

export function App() {
  const [home, setHome] = useState<StorefrontHomeResponse | null>(null);
  const [error, setError] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    api.storefront
      .getHome(controller.signal)
      .then(setHome)
      .catch((cause: unknown) => {
        if (!(cause instanceof RequestAbortedError)) setError(true);
      });
    return () => controller.abort();
  }, []);
  const products = useMemo(
    () =>
      home?.sections.flatMap((section) =>
        section.type === 'NEW_ARRIVALS' ? section.payload.newArrivals.products : [],
      ) ?? [],
    [home],
  );
  const socialImages = useMemo(
    () =>
      home
        ? [
            ...new Set(
              home.sections.flatMap((section) => {
                if (section.type === 'NEW_ARRIVALS')
                  return section.payload.newArrivals.products.flatMap((product) =>
                    product.images.map((image) => image.url),
                  );
                if (section.type === 'MUSA_FIT')
                  return section.payload.features.map((feature) => feature.desktopImageUrl);
                if (section.type === 'FEATURED_CATEGORIES')
                  return section.payload.categories.flatMap((category) =>
                    category.imageUrl ? [category.imageUrl] : [],
                  );
                return [];
              }),
            ),
          ]
        : [],
    [home],
  );
  const hasNewArrivals = home?.sections.some((section) => section.type === 'NEW_ARRIVALS') ?? false;
  const navigationCategories = useMemo(
    () =>
      home?.sections
        .flatMap((section) =>
          section.type === 'FEATURED_CATEGORIES' ? section.payload.categories : [],
        )
        .slice(0, 4) ?? [],
    [home],
  );
  function renderSection(section: StorefrontSectionResponse) {
    switch (section.type) {
      case 'HERO':
        return <Hero key={section.type} hero={section.payload.hero} />;
      case 'FEATURED_CATEGORIES':
        return (
          <Categories
            key={section.type}
            title={section.title}
            categories={section.payload.categories}
          />
        );
      case 'NEW_ARRIVALS':
        return <NewArrivals key={section.type} value={section.payload.newArrivals} />;
      case 'MUSA_FIT':
        return (
          <Musas key={section.type} title={section.title} features={section.payload.features} />
        );
    }
  }
  return (
    <div className="sf-page">
      <StorefrontHeader categories={navigationCategories} />
      {error && (
        <main className="sf-error">
          <p className="sf-kicker">SPACE FIT</p>
          <h1>Não conseguimos carregar a vitrine.</h1>
          <p>Tente atualizar a página em alguns instantes.</p>
          <button className="sf-button" onClick={() => window.location.reload()}>
            Tentar novamente
          </button>
        </main>
      )}
      {!error && !home && <LoadingHome />}
      {!error && home && (
        <main className="sf-home-main">
          {[...home.sections]
            .sort((a, b) => a.position - b.position)
            .map((section) => (
              <div className="sf-section-slot" key={section.type}>
                {renderSection(section)}
                {section.type === 'NEW_ARRIVALS' && (
                  <>
                    <Manifesto />
                    <Favorites products={products} />
                  </>
                )}
              </div>
            ))}
          {!hasNewArrivals && <Manifesto />}
          <Social images={socialImages} />
          <Benefits />
          <Newsletter />
        </main>
      )}
      <Footer />
    </div>
  );
}
