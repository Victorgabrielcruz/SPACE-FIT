/**
 * HomePage.tsx
 *
 * Pagina inicial da storefront. Responsavel por:
 *  - buscar os dados da home via `storefrontHomeService` (camada de service);
 *  - derivar listas auxiliares (produtos de lançamento, imagens para o
 *    mosaico do Instagram, categorias de navegação) a partir da resposta;
 *  - decidir qual estado renderizar (carregando, erro ou conteudo);
 *  - montar as secoes da home na ordem definida pelo backend (`position`).
 *
 * Os componentes visuais de cada secao ficam em `features/home/*`.
 */
import type { StorefrontHomeResponse, StorefrontSectionResponse } from '@space-fit/contracts';
import { useEffect, useMemo, useState } from 'react';

import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { Benefits } from '../features/home/Benefits';
import { Categories } from '../features/home/Categories';
import { Favorites } from '../features/home/Favorites';
import { Hero } from '../features/home/Hero';
import { HomeError } from '../features/home/HomeError';
import { LoadingHome } from '../features/home/LoadingHome';
import { Manifesto } from '../features/home/Manifesto';
import { Musas } from '../features/home/Musas';
import { NewArrivals } from '../features/home/NewArrivals';
import { Newsletter } from '../features/home/Newsletter';
import { Social } from '../features/home/Social';
import { getStorefrontHome, RequestAbortedError } from '../services/storefrontHomeService';

/** Renderiza o componente correspondente ao tipo de secao vindo da API. */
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

export function HomePage() {
  const [home, setHome] = useState<StorefrontHomeResponse | null>(null);
  const [error, setError] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    getStorefrontHome(controller.signal)
      .then(setHome)
      .catch((cause: unknown) => {
        if (!(cause instanceof RequestAbortedError)) setError(true);
      });
    return () => controller.abort();
  }, []);

  // Lista "achatada" dos produtos de lançamento, usada na secao Favoritos.
  const products = useMemo(
    () =>
      home?.sections.flatMap((section) =>
        section.type === 'NEW_ARRIVALS' ? section.payload.newArrivals.products : [],
      ) ?? [],
    [home],
  );

  // Reaproveita imagens de produtos, musas e categorias para o mosaico do Instagram.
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

  return (
    <>
      <StorefrontHeader categories={navigationCategories} />

      {error && <HomeError />}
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
    </>
  );
}
