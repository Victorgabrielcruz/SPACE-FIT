import type { PublicProductResponse, StorefrontHomeResponse } from '@space-fit/contracts';
import { useEffect, useMemo, useState } from 'react';

import {
  getFeaturedProducts,
  getStorefrontHome,
  RequestAbortedError,
} from '../../services/storefrontHomeService';
import { getHomeContent } from './home-model';

export function useHome() {
  const [home, setHome] = useState<StorefrontHomeResponse | null>(null);
  const [featuredProducts, setFeaturedProducts] = useState<PublicProductResponse[]>([]);
  const [error, setError] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setError(false);
    void getStorefrontHome(controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) setHome(value);
      })
      .catch((cause: unknown) => {
        if (!controller.signal.aborted && !(cause instanceof RequestAbortedError)) setError(true);
      });
    // A indisponibilidade de uma vitrine complementar não impede a leitura da home.
    void getFeaturedProducts(controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) setFeaturedProducts(value);
      })
      .catch(() => {
        if (!controller.signal.aborted) setFeaturedProducts([]);
      });
    return () => controller.abort();
  }, [attempt]);

  const content = useMemo(() => (home ? getHomeContent(home) : null), [home]);
  return { content, featuredProducts, error, retry: () => setAttempt((value) => value + 1) };
}
