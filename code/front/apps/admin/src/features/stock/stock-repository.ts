import type {
  AdminCategoryResponse,
  AdminInventoryItemResponse,
  AdminInventorySummaryResponse,
  InventorySearchQuery,
  PageResponse,
} from '@space-fit/contracts';
import { api } from '../../app/providers/api';
import type { InventoryItem } from './stock-model';

const PRODUCT_PAGE_SIZE = 100;
export interface InventorySnapshot {
  items: InventoryItem[];
  categories: AdminCategoryResponse[];
}

function toItem(value: AdminInventoryItemResponse): InventoryItem {
  return {
    id: value.variantId,
    product: {
      id: value.productId,
      categoryId: value.categoryId,
      name: value.productName,
      description: null,
      brand: null,
      price: value.productPrice,
      promotionalPrice: value.promotionalPrice,
      tags: [],
      active: value.productActive,
      featured: false,
      createdAt: value.updatedAt,
      updatedAt: value.updatedAt,
      version: 0,
      variants: [],
      images: [],
    },
    variant: {
      id: value.variantId,
      productId: value.productId,
      sku: value.sku,
      color: value.color,
      size: value.size,
      barcode: value.barcode,
      cost: 0,
      price: value.variantPrice,
      primary: false,
      active: value.variantActive,
      version: 0,
    },
    stock: {
      id: value.stockId,
      productVariantId: value.variantId,
      quantity: value.quantity,
      reservedQuantity: value.reservedQuantity,
      availableQuantity: value.availableQuantity,
      minimumStock: value.minimumStock,
      lowStock: value.lowStock,
      updatedAt: value.updatedAt,
    },
    imageUrl: value.imageUrl,
    lastMovementAt: value.lastMovementAt,
  };
}

async function allInventory(signal?: AbortSignal): Promise<InventoryItem[]> {
  const first = await api.admin.listInventory({ page: 0, size: PRODUCT_PAGE_SIZE }, signal);
  const items = first.content.map(toItem);
  for (let page = 1; page < first.totalPages; page += 1) {
    const response = await api.admin.listInventory({ page, size: PRODUCT_PAGE_SIZE }, signal);
    items.push(...response.content.map(toItem));
  }
  return items;
}

export const inventoryRepository = {
  async getSnapshot(signal?: AbortSignal): Promise<InventorySnapshot> {
    const [items, categories] = await Promise.all([
      allInventory(signal),
      api.admin.listCategories(signal),
    ]);
    return { categories, items };
  },

  async getPage(
    query: InventorySearchQuery,
    signal?: AbortSignal,
  ): Promise<{
    page: PageResponse<InventoryItem>;
    summary: AdminInventorySummaryResponse;
    categories: AdminCategoryResponse[];
  }> {
    const [page, summary, categories] = await Promise.all([
      api.admin.listInventory(query, signal),
      api.admin.getInventorySummary(signal),
      api.admin.listCategories(signal),
    ]);
    return { page: { ...page, content: page.content.map(toItem) }, summary, categories };
  },

  async getItem(variantId: string, signal?: AbortSignal): Promise<InventoryItem> {
    return toItem(await api.admin.getInventoryItem(variantId, signal));
  },
};
