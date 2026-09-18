import { createSpaceFitApiClient } from '@space-fit/api-client';
import type { PublicCategoryResponse, PublicProductResponse } from '@space-fit/contracts';

const api = createSpaceFitApiClient({ fetchFn: (input, init) => fetch(input, init) });

export type ProductDetailPayload = {
  product: PublicProductResponse;
  category: PublicCategoryResponse;
  categories: PublicCategoryResponse[];
  relatedProducts: PublicProductResponse[];
};

export async function getProductDetail(productId: string, signal: AbortSignal): Promise<ProductDetailPayload> {
  const product = await api.catalog.getProduct(productId, signal);
  const [category, facets, related] = await Promise.all([
    api.catalog.getCategory(product.categoryId, signal),
    api.catalog.getFacets(signal),
    api.catalog.listProducts({ categoryId: product.categoryId, page: 0, size: 8 }, signal),
  ]);

  return {
    product,
    category,
    categories: facets.categories,
    relatedProducts: related.content.filter((item) => item.id !== product.id).slice(0, 4),
  };
}

export function addProductToCart(productVariantId: string, quantity: number, signal?: AbortSignal) {
  return api.checkout.addCartItem({ productVariantId, quantity }, signal);
}
