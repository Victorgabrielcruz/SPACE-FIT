import { useEffect } from 'react';

import { StorefrontHeader } from '../components/layout/StorefrontHeader';
import { HomeError } from '../features/home/HomeError';
import { HomeSections } from '../features/home/HomeSections';
import { LoadingHome } from '../features/home/LoadingHome';
import { useHome } from '../features/home/useHome';

export function HomePage() {
  const { content, featuredProducts, error, retry } = useHome();

  // Links diretos, como /#musas, precisam aguardar o conteúdo assíncrono.
  useEffect(() => {
    if (!content || !window.location.hash) return;
    const anchor = window.location.hash.slice(1);
    const frame = window.requestAnimationFrame(() => {
      document.getElementById(anchor)?.scrollIntoView({ block: 'start', behavior: 'instant' });
    });
    return () => window.cancelAnimationFrame(frame);
  }, [content]);

  return (
    <>
      <a className="sf-skip-link" href="#conteudo">
        Pular para o conteúdo
      </a>
      <StorefrontHeader categories={content?.navigationCategories ?? []} />
      {error ? (
        <HomeError onRetry={retry} />
      ) : !content ? (
        <LoadingHome />
      ) : (
        <main className="sf-home-main" id="conteudo" tabIndex={-1}>
          <HomeSections {...content} featuredProducts={featuredProducts} />
        </main>
      )}
    </>
  );
}
