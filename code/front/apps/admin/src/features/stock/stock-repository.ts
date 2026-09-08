import type { AdminCategoryResponse, AdminProductResponse, AdminStockResponse } from '@space-fit/contracts';
import { api } from '../../app/providers/api';
import type { InventoryItem } from './stock-model';

const PRODUCT_PAGE_SIZE = 100;
const STOCK_BATCH_SIZE = 500;

export interface InventorySnapshot {
  items: InventoryItem[];
  categories: AdminCategoryResponse[];
}

async function allProducts(signal?: AbortSignal): Promise<AdminProductResponse[]> {
  const first = await api.admin.listProducts({ page: 0, size: PRODUCT_PAGE_SIZE, sortBy: 'NAME' }, signal);
  const products = [...first.content];
  for (let page = 1; page < first.totalPages; page += 1) {
    const response = await api.admin.listProducts(
      { page, size: PRODUCT_PAGE_SIZE, sortBy: 'NAME' },
      signal,
    );
    products.push(...response.content);
  }
  return products;
}

export const inventoryRepository = {
  async getSnapshot(signal?: AbortSignal): Promise<InventorySnapshot> {
    const [products, categories] = await Promise.all([
      allProducts(signal),
      api.admin.listCategories(signal),
    ]);
    const variants = products.flatMap((product) =>
      product.variants.map((variant) => ({ product, variant })),
    );
    const stocks: AdminStockResponse[] = [];
    for (let start = 0; start < variants.length; start += STOCK_BATCH_SIZE) {
      const ids = variants.slice(start, start + STOCK_BATCH_SIZE).map(({ variant }) => variant.id);
      if (ids.length) stocks.push(...(await api.admin.listStocks(ids, signal)));
    }
    const byVariant = new Map(stocks.map((stock) => [stock.productVariantId, stock]));
    return {
      categories,
      items: variants.map(({ product, variant }) => ({
        id: variant.id,
        product,
        variant,
        stock: byVariant.get(variant.id) ?? null,
        imageUrl: product.images.find((image) => image.primary)?.url ?? product.images[0]?.url ?? null,
      })),
    };
  },
};
