import type { PublicCatalogColorFacetResponse, PublicCategoryResponse, PublicProductResponse } from '@space-fit/contracts';
import { useEffect, useMemo, useState } from 'react';

import { getCatalog, RequestAbortedError } from '../../services/catalogService';
import {
  EMPTY_FILTERS,
  filterAndSortProducts,
  type CatalogFilters,
  type CatalogSort,
} from './catalog-model';

function initialRequest() {
  const params = new URLSearchParams(window.location.search);
  return {
    query: params.get('q')?.trim() || undefined,
    categoryId: params.get('category') || params.get('categoryId') || undefined,
    section: params.get('secao')?.trim() || undefined,
    sort: (params.get('sort') === 'latest' ? 'latest' : 'latest') as CatalogSort,
  };
}

export function useCatalog() {
  const request = useMemo(initialRequest, []);
  const [products, setProducts] = useState<PublicProductResponse[]>([]);
  const [categories, setCategories] = useState<PublicCategoryResponse[]>([]);
  const [colors, setColors] = useState<PublicCatalogColorFacetResponse[]>([]);
  const [filters, setFilters] = useState<CatalogFilters>(() => ({
    ...EMPTY_FILTERS,
    categoryIds: request.categoryId ? [request.categoryId] : [],
  }));
  const [sort, setSort] = useState<CatalogSort>(request.sort);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError(false);
    void getCatalog(request.query, undefined, controller.signal)
      .then((payload) => {
        if (controller.signal.aborted) return;
        setProducts(payload.products);
        setCategories(payload.categories);
        setColors(payload.colors);
        if (!request.categoryId && request.section && request.section !== 'novo') {
          const requestedSection = normalizeSection(request.section);
          const category = payload.categories.find(
            (item) => normalizeSection(item.name) === requestedSection,
          );
          if (category) setFilters((current) => ({ ...current, categoryIds: [category.id] }));
        }
      })
      .catch((cause: unknown) => {
        if (!controller.signal.aborted && !(cause instanceof RequestAbortedError)) setError(true);
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [attempt, request.categoryId, request.query, request.section]);

  const visibleProducts = useMemo(
    () => filterAndSortProducts(products, filters, sort),
    [filters, products, sort],
  );

  return {
    categories,
    colors,
    products: visibleProducts,
    totalProducts: products.length,
    filters,
    setFilters,
    sort,
    setSort,
    query: request.query,
    loading,
    error,
    retry: () => setAttempt((value) => value + 1),
  };
}

function normalizeSection(value: string) {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();
}
