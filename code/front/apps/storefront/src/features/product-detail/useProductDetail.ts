import type { PublicCategoryResponse, PublicProductResponse } from '@space-fit/contracts';
import { ApiClientError, RequestAbortedError } from '@space-fit/api-client';
import { useCallback, useEffect, useState } from 'react';

import { getProductDetail } from '../../services/productDetailService';

export function useProductDetail(productId: string) {
  const [product, setProduct] = useState<PublicProductResponse | null>(null);
  const [category, setCategory] = useState<PublicCategoryResponse | null>(null);
  const [categories, setCategories] = useState<PublicCategoryResponse[]>([]);
  const [relatedProducts, setRelatedProducts] = useState<PublicProductResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [notFound, setNotFound] = useState(false);
  const [error, setError] = useState('');
  const [attempt, setAttempt] = useState(0);

  const retry = useCallback(() => setAttempt((value) => value + 1), []);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError('');
    setNotFound(false);
    getProductDetail(productId, controller.signal).then((payload) => {
      if (controller.signal.aborted) return;
      setProduct(payload.product);
      setCategory(payload.category);
      setCategories(payload.categories);
      setRelatedProducts(payload.relatedProducts);
    }).catch((cause: unknown) => {
      if (controller.signal.aborted || cause instanceof RequestAbortedError) return;
      if (cause instanceof ApiClientError && cause.status === 404) setNotFound(true);
      else setError('Não foi possível carregar este produto. Tente novamente.');
    }).finally(() => {
      if (!controller.signal.aborted) setLoading(false);
    });
    return () => controller.abort();
  }, [attempt, productId]);

  return { product, category, categories, relatedProducts, loading, notFound, error, retry };
}
