import type {
  AddImageRequest,
  AdminCategoryResponse,
  AdminCategoryTreeResponse,
  AdminCatalogSummaryResponse,
  AdminImageResponse,
  AdminInventoryItemResponse,
  AdminInventorySummaryResponse,
  AdminLabelResponse,
  AdminMovementResponse,
  AdminProductResponse,
  AdminProductSearchQuery,
  AdminStockResponse,
  AdminVariantResponse,
  AuditLogResponse,
  AuditSearchQuery,
  CategoryStatusRequest,
  CreateCategoryRequest,
  CreateProductRequest,
  CreateVariantRequest,
  CustomerAdminResponse,
  CustomerSearchQuery,
  DuplicateProductRequest,
  LabelPrintDataResponse,
  LabelStatusRequest,
  MovementSearchQuery,
  InventorySearchQuery,
  CreateHeroRequest,
  CreateMusaFitRequest,
  ExpectedVersionRequest,
  HeroAdminResponse,
  HomeConfigurationAdminResponse,
  MusaFitAdminResponse,
  PublicationRequest,
  ReorderMusaFitRequest,
  SetFeaturedCategoriesRequest,
  StorefrontHomeResponse,
  StorefrontMediaAdminResponse,
  UpdateHeroRequest,
  UpdateHomeSectionsRequest,
  UpdateMusaFitRequest,
  MoveCategoryRequest,
  ReorderCategoriesRequest,
  PageResponse,
  ProductFeaturedRequest,
  ProductStatusRequest,
  ReorderImagesRequest,
  ReplaceUserRolesRequest,
  RoleResponse,
  StockAdjustmentRequest,
  StockMovementRequest,
  UpdateCategoryRequest,
  UpdateImageRequest,
  UpdateMinimumStockRequest,
  UpdateProductRequest,
  UpdateUserStatusRequest,
  UpdateVariantRequest,
  UserAdminResponse,
  UserSearchQuery,
  UUID,
  VariantStatusRequest,
} from '@space-fit/contracts';

import type { HttpClient } from '../core/http-client';

const ADMIN = '/admin';

export class AdminClient {
  constructor(private readonly http: HttpClient) {}

  listUsers(
    query: UserSearchQuery = {},
    signal?: AbortSignal,
  ): Promise<PageResponse<UserAdminResponse>> {
    return this.http.request(`${ADMIN}/users`, { query, signal });
  }

  getUser(userId: UUID, signal?: AbortSignal): Promise<UserAdminResponse> {
    return this.http.request(`${ADMIN}/users/${encodeURIComponent(userId)}`, { signal });
  }

  updateUserStatus(
    userId: UUID,
    body: UpdateUserStatusRequest,
    signal?: AbortSignal,
  ): Promise<UserAdminResponse> {
    return this.http.request(`${ADMIN}/users/${encodeURIComponent(userId)}/status`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  replaceUserRoles(
    userId: UUID,
    body: ReplaceUserRolesRequest,
    signal?: AbortSignal,
  ): Promise<UserAdminResponse> {
    return this.http.request(`${ADMIN}/users/${encodeURIComponent(userId)}/roles`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  listRoles(signal?: AbortSignal): Promise<RoleResponse[]> {
    return this.http.request(`${ADMIN}/roles`, { signal });
  }

  searchAuditLogs(
    query: AuditSearchQuery = {},
    signal?: AbortSignal,
  ): Promise<PageResponse<AuditLogResponse>> {
    return this.http.request(`${ADMIN}/audit-logs`, { query, signal });
  }

  listCustomers(
    query: CustomerSearchQuery = {},
    signal?: AbortSignal,
  ): Promise<PageResponse<CustomerAdminResponse>> {
    return this.http.request(`${ADMIN}/customers`, { query, signal });
  }

  getCustomer(customerId: UUID, signal?: AbortSignal): Promise<CustomerAdminResponse> {
    return this.http.request(`${ADMIN}/customers/${encodeURIComponent(customerId)}`, { signal });
  }

  listCategories(signal?: AbortSignal): Promise<AdminCategoryResponse[]> {
    return this.http.request(`${ADMIN}/categories`, { signal });
  }

  getCategoryTree(signal?: AbortSignal): Promise<AdminCategoryTreeResponse[]> {
    return this.http.request(`${ADMIN}/categories/tree`, { signal });
  }

  getCategory(categoryId: UUID, signal?: AbortSignal): Promise<AdminCategoryResponse> {
    return this.http.request(`${ADMIN}/categories/${encodeURIComponent(categoryId)}`, { signal });
  }

  createCategory(
    body: CreateCategoryRequest,
    signal?: AbortSignal,
  ): Promise<AdminCategoryResponse> {
    return this.http.request(`${ADMIN}/categories`, { method: 'POST', body, signal });
  }

  updateCategory(
    categoryId: UUID,
    body: UpdateCategoryRequest,
    signal?: AbortSignal,
  ): Promise<AdminCategoryResponse> {
    return this.http.request(`${ADMIN}/categories/${encodeURIComponent(categoryId)}`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  uploadCategoryImage(
    categoryId: UUID,
    file: File,
    imageAlt: string,
    signal?: AbortSignal,
  ): Promise<AdminCategoryResponse> {
    const formData = new FormData();
    formData.append('file', file, file.name);
    formData.append('imageAlt', imageAlt);
    return this.http.request(`${ADMIN}/categories/${encodeURIComponent(categoryId)}/image/upload`, {
      method: 'POST',
      formData,
      signal,
      timeoutMs: 30_000,
    });
  }

  moveCategory(
    categoryId: UUID,
    body: MoveCategoryRequest,
    signal?: AbortSignal,
  ): Promise<AdminCategoryResponse> {
    return this.http.request(`${ADMIN}/categories/${encodeURIComponent(categoryId)}/move`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  reorderCategories(
    body: ReorderCategoriesRequest,
    signal?: AbortSignal,
  ): Promise<AdminCategoryResponse[]> {
    return this.http.request(`${ADMIN}/categories/order`, { method: 'PUT', body, signal });
  }

  updateCategoryStatus(
    categoryId: UUID,
    body: CategoryStatusRequest,
    signal?: AbortSignal,
  ): Promise<AdminCategoryResponse> {
    return this.http.request(`${ADMIN}/categories/${encodeURIComponent(categoryId)}/status`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  deleteCategory(categoryId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(`${ADMIN}/categories/${encodeURIComponent(categoryId)}`, {
      method: 'DELETE',
      signal,
    });
  }

  listProducts(
    query: AdminProductSearchQuery = {},
    signal?: AbortSignal,
  ): Promise<PageResponse<AdminProductResponse>> {
    return this.http.request(`${ADMIN}/products`, { query, signal });
  }

  getProduct(productId: UUID, signal?: AbortSignal): Promise<AdminProductResponse> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}`, { signal });
  }

  getCatalogSummary(signal?: AbortSignal): Promise<AdminCatalogSummaryResponse> {
    return this.http.request(`${ADMIN}/products/summary`, { signal });
  }

  duplicateProduct(
    productId: UUID,
    body: DuplicateProductRequest = {},
    signal?: AbortSignal,
  ): Promise<AdminProductResponse> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/duplicate`, {
      method: 'POST',
      body,
      signal,
    });
  }

  deleteProduct(productId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}`, {
      method: 'DELETE',
      signal,
    });
  }

  createProduct(body: CreateProductRequest, signal?: AbortSignal): Promise<AdminProductResponse> {
    return this.http.request(`${ADMIN}/products`, { method: 'POST', body, signal });
  }

  updateProduct(
    productId: UUID,
    body: UpdateProductRequest,
    signal?: AbortSignal,
  ): Promise<AdminProductResponse> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  updateProductStatus(
    productId: UUID,
    body: ProductStatusRequest,
    signal?: AbortSignal,
  ): Promise<AdminProductResponse> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/status`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  updateProductFeatured(
    productId: UUID,
    body: ProductFeaturedRequest,
    signal?: AbortSignal,
  ): Promise<AdminProductResponse> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/featured`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  addVariant(
    productId: UUID,
    body: CreateVariantRequest,
    signal?: AbortSignal,
  ): Promise<AdminVariantResponse> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/variants`, {
      method: 'POST',
      body,
      signal,
    });
  }

  updateVariant(
    variantId: UUID,
    body: UpdateVariantRequest,
    signal?: AbortSignal,
  ): Promise<AdminVariantResponse> {
    return this.http.request(`${ADMIN}/variants/${encodeURIComponent(variantId)}`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  deleteVariant(variantId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(`${ADMIN}/variants/${encodeURIComponent(variantId)}`, {
      method: 'DELETE',
      signal,
    });
  }

  updateVariantStatus(
    variantId: UUID,
    body: VariantStatusRequest,
    signal?: AbortSignal,
  ): Promise<AdminVariantResponse> {
    return this.http.request(`${ADMIN}/variants/${encodeURIComponent(variantId)}/status`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  getVariantBySku(sku: string, signal?: AbortSignal): Promise<AdminVariantResponse> {
    return this.http.request(`${ADMIN}/variants/by-sku/${encodeURIComponent(sku)}`, { signal });
  }

  listImages(productId: UUID, signal?: AbortSignal): Promise<AdminImageResponse[]> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/images`, {
      signal,
    });
  }

  addImage(
    productId: UUID,
    body: AddImageRequest,
    signal?: AbortSignal,
  ): Promise<AdminImageResponse> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/images`, {
      method: 'POST',
      body,
      signal,
    });
  }

  uploadImage(
    productId: UUID,
    file: File,
    position: number,
    signal?: AbortSignal,
  ): Promise<AdminImageResponse> {
    const formData = new FormData();
    formData.append('file', file, file.name);
    formData.append('position', String(position));
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/images/upload`, {
      method: 'POST',
      formData,
      signal,
      timeoutMs: 30_000,
    });
  }

  updateImage(
    productId: UUID,
    imageId: UUID,
    body: UpdateImageRequest,
    signal?: AbortSignal,
  ): Promise<AdminImageResponse> {
    return this.http.request(
      `${ADMIN}/products/${encodeURIComponent(productId)}/images/${encodeURIComponent(imageId)}`,
      {
        method: 'PUT',
        body,
        signal,
      },
    );
  }

  reorderImages(
    productId: UUID,
    body: ReorderImagesRequest,
    signal?: AbortSignal,
  ): Promise<AdminImageResponse[]> {
    return this.http.request(`${ADMIN}/products/${encodeURIComponent(productId)}/images/order`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  setPrimaryImage(
    productId: UUID,
    imageId: UUID,
    signal?: AbortSignal,
  ): Promise<AdminImageResponse> {
    return this.http.request(
      `${ADMIN}/products/${encodeURIComponent(productId)}/images/${encodeURIComponent(imageId)}/primary`,
      {
        method: 'PATCH',
        signal,
      },
    );
  }

  removeImage(productId: UUID, imageId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(
      `${ADMIN}/products/${encodeURIComponent(productId)}/images/${encodeURIComponent(imageId)}`,
      {
        method: 'DELETE',
        signal,
      },
    );
  }

  getStock(variantId: UUID, signal?: AbortSignal): Promise<AdminStockResponse> {
    return this.http.request(`${ADMIN}/stock/variants/${encodeURIComponent(variantId)}`, {
      signal,
    });
  }

  listInventory(
    query: InventorySearchQuery = {},
    signal?: AbortSignal,
  ): Promise<PageResponse<AdminInventoryItemResponse>> {
    return this.http.request(`${ADMIN}/stock`, { query, signal });
  }

  getInventoryItem(variantId: UUID, signal?: AbortSignal): Promise<AdminInventoryItemResponse> {
    return this.http.request(`${ADMIN}/stock/items/${encodeURIComponent(variantId)}`, { signal });
  }

  getInventorySummary(signal?: AbortSignal): Promise<AdminInventorySummaryResponse> {
    return this.http.request(`${ADMIN}/stock/summary`, { signal });
  }

  listStocks(variantIds: readonly UUID[], signal?: AbortSignal): Promise<AdminStockResponse[]> {
    return this.http.request(`${ADMIN}/stock/variants`, {
      query: { variantId: variantIds },
      signal,
    });
  }

  listLowStock(signal?: AbortSignal): Promise<AdminStockResponse[]> {
    return this.http.request(`${ADMIN}/stock/low`, { signal });
  }

  listStockMovements(
    query: MovementSearchQuery = {},
    signal?: AbortSignal,
  ): Promise<PageResponse<AdminMovementResponse>> {
    return this.http.request(`${ADMIN}/stock/movements`, { query, signal });
  }

  recordStockMovement(
    body: StockMovementRequest,
    signal?: AbortSignal,
  ): Promise<AdminMovementResponse> {
    return this.http.request(`${ADMIN}/stock/movements`, { method: 'POST', body, signal });
  }

  adjustStock(body: StockAdjustmentRequest, signal?: AbortSignal): Promise<AdminMovementResponse> {
    return this.http.request(`${ADMIN}/stock/adjustments`, { method: 'POST', body, signal });
  }

  updateMinimumStock(
    variantId: UUID,
    body: UpdateMinimumStockRequest,
    signal?: AbortSignal,
  ): Promise<AdminStockResponse> {
    return this.http.request(`${ADMIN}/stock/variants/${encodeURIComponent(variantId)}/minimum`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  generateLabel(variantId: UUID, signal?: AbortSignal): Promise<AdminLabelResponse> {
    return this.http.request(`${ADMIN}/variants/${encodeURIComponent(variantId)}/label`, {
      method: 'POST',
      signal,
    });
  }

  getLabelByVariant(variantId: UUID, signal?: AbortSignal): Promise<AdminLabelResponse> {
    return this.http.request(`${ADMIN}/variants/${encodeURIComponent(variantId)}/label`, {
      signal,
    });
  }

  getLabel(labelId: UUID, signal?: AbortSignal): Promise<AdminLabelResponse> {
    return this.http.request(`${ADMIN}/labels/${encodeURIComponent(labelId)}`, { signal });
  }

  getLabelByCode(code: string, signal?: AbortSignal): Promise<AdminLabelResponse> {
    return this.http.request(`${ADMIN}/labels/by-code/${encodeURIComponent(code)}`, { signal });
  }

  getLabelByBarcode(barcode: string, signal?: AbortSignal): Promise<AdminLabelResponse> {
    return this.http.request(`${ADMIN}/labels/by-barcode/${encodeURIComponent(barcode)}`, {
      signal,
    });
  }

  updateLabelStatus(
    labelId: UUID,
    body: LabelStatusRequest,
    signal?: AbortSignal,
  ): Promise<AdminLabelResponse> {
    return this.http.request(`${ADMIN}/labels/${encodeURIComponent(labelId)}/status`, {
      method: 'PATCH',
      body,
      signal,
    });
  }

  getLabelPrintData(labelId: UUID, signal?: AbortSignal): Promise<LabelPrintDataResponse> {
    return this.http.request(`${ADMIN}/labels/${encodeURIComponent(labelId)}/print-data`, {
      signal,
    });
  }

  getLabelsPrintData(
    labelIds: readonly UUID[],
    signal?: AbortSignal,
  ): Promise<LabelPrintDataResponse[]> {
    return this.http.request(`${ADMIN}/labels/print-data`, {
      query: { labelId: labelIds },
      signal,
    });
  }

  getStorefrontHomeConfiguration(signal?: AbortSignal): Promise<HomeConfigurationAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/home`, { signal });
  }

  updateStorefrontHomeSections(
    body: UpdateHomeSectionsRequest,
    signal?: AbortSignal,
  ): Promise<HomeConfigurationAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/home/sections`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  setStorefrontFeaturedCategories(
    body: SetFeaturedCategoriesRequest,
    signal?: AbortSignal,
  ): Promise<HomeConfigurationAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/home/featured-categories`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  previewStorefrontHome(at?: string, signal?: AbortSignal): Promise<StorefrontHomeResponse> {
    return this.http.request(`${ADMIN}/storefront-content/home/preview`, {
      query: { at },
      signal,
    });
  }

  listHeroes(signal?: AbortSignal): Promise<HeroAdminResponse[]> {
    return this.http.request(`${ADMIN}/storefront-content/heroes`, { signal });
  }

  getHero(heroId: UUID, signal?: AbortSignal): Promise<HeroAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/heroes/${encodeURIComponent(heroId)}`, {
      signal,
    });
  }

  createHero(body: CreateHeroRequest, signal?: AbortSignal): Promise<HeroAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/heroes`, {
      method: 'POST',
      body,
      signal,
    });
  }

  updateHero(
    heroId: UUID,
    body: UpdateHeroRequest,
    signal?: AbortSignal,
  ): Promise<HeroAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/heroes/${encodeURIComponent(heroId)}`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  publishHero(
    heroId: UUID,
    body: PublicationRequest,
    signal?: AbortSignal,
  ): Promise<HeroAdminResponse> {
    return this.http.request(
      `${ADMIN}/storefront-content/heroes/${encodeURIComponent(heroId)}/publish`,
      {
        method: 'PATCH',
        body,
        signal,
      },
    );
  }

  archiveHero(
    heroId: UUID,
    body: ExpectedVersionRequest,
    signal?: AbortSignal,
  ): Promise<HeroAdminResponse> {
    return this.http.request(
      `${ADMIN}/storefront-content/heroes/${encodeURIComponent(heroId)}/archive`,
      {
        method: 'PATCH',
        body,
        signal,
      },
    );
  }

  listMusaFit(signal?: AbortSignal): Promise<MusaFitAdminResponse[]> {
    return this.http.request(`${ADMIN}/storefront-content/musas`, { signal });
  }

  getMusaFit(featureId: UUID, signal?: AbortSignal): Promise<MusaFitAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/musas/${encodeURIComponent(featureId)}`, {
      signal,
    });
  }

  createMusaFit(body: CreateMusaFitRequest, signal?: AbortSignal): Promise<MusaFitAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/musas`, { method: 'POST', body, signal });
  }

  updateMusaFit(
    featureId: UUID,
    body: UpdateMusaFitRequest,
    signal?: AbortSignal,
  ): Promise<MusaFitAdminResponse> {
    return this.http.request(`${ADMIN}/storefront-content/musas/${encodeURIComponent(featureId)}`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  reorderMusaFit(
    body: ReorderMusaFitRequest,
    signal?: AbortSignal,
  ): Promise<MusaFitAdminResponse[]> {
    return this.http.request(`${ADMIN}/storefront-content/musas/order`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  publishMusaFit(
    featureId: UUID,
    body: PublicationRequest,
    signal?: AbortSignal,
  ): Promise<MusaFitAdminResponse> {
    return this.http.request(
      `${ADMIN}/storefront-content/musas/${encodeURIComponent(featureId)}/publish`,
      {
        method: 'PATCH',
        body,
        signal,
      },
    );
  }

  archiveMusaFit(
    featureId: UUID,
    body: ExpectedVersionRequest,
    signal?: AbortSignal,
  ): Promise<MusaFitAdminResponse> {
    return this.http.request(
      `${ADMIN}/storefront-content/musas/${encodeURIComponent(featureId)}/archive`,
      {
        method: 'PATCH',
        body,
        signal,
      },
    );
  }

  unarchiveMusaFit(
    featureId: UUID,
    body: ExpectedVersionRequest,
    signal?: AbortSignal,
  ): Promise<MusaFitAdminResponse> {
    return this.http.request(
      `${ADMIN}/storefront-content/musas/${encodeURIComponent(featureId)}/unarchive`,
      {
        method: 'PATCH',
        body,
        signal,
      },
    );
  }

  deleteMusaFit(
    featureId: UUID,
    expectedVersion: number,
    signal?: AbortSignal,
  ): Promise<void> {
    return this.http.request(
      `${ADMIN}/storefront-content/musas/${encodeURIComponent(featureId)}?expectedVersion=${encodeURIComponent(String(expectedVersion))}`,
      { method: 'DELETE', signal },
    );
  }

  listStorefrontMedia(signal?: AbortSignal): Promise<StorefrontMediaAdminResponse[]> {
    return this.http.request(`${ADMIN}/storefront-content/media`, { signal });
  }

  storefrontMediaContentUrl(mediaId: UUID): string {
    return `${this.http.baseUrl}${ADMIN}/storefront-content/media/${encodeURIComponent(mediaId)}/content`;
  }

  uploadStorefrontMedia(file: File, signal?: AbortSignal): Promise<StorefrontMediaAdminResponse> {
    const formData = new FormData();
    formData.append('file', file, file.name);
    return this.http.request(`${ADMIN}/storefront-content/media/upload`, {
      method: 'POST',
      formData,
      signal,
      timeoutMs: 30_000,
    });
  }

  deleteStorefrontMedia(mediaId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(`${ADMIN}/storefront-content/media/${encodeURIComponent(mediaId)}`, {
      method: 'DELETE',
      signal,
    });
  }
}
