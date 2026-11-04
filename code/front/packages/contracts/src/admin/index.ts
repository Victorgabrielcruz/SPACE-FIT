import type { PermissionCode, RoleCode } from '../auth';
import type { Decimal, InstantString, UUID } from '../common';

export type AuditAction =
  | 'STOCK_ADJUSTED'
  | 'PRODUCT_PRICE_CHANGED'
  | 'PRODUCT_DEACTIVATED'
  | 'PRODUCT_DELETED'
  | 'PRODUCT_VARIANT_DELETED'
  | 'ORDER_CANCELLED'
  | 'ORDER_PICKUP_COMPLETED'
  | 'ORDER_MANUALLY_COMPLETED'
  | 'USER_ROLE_CHANGED'
  | 'USER_PERMISSION_CHANGED'
  | 'USER_STATUS_CHANGED'
  | 'OWNER_BOOTSTRAPPED'
  | 'COUNTER_SALE_COMPLETED'
  | 'REPORT_SUMMARIES_REBUILT'
  | 'STOREFRONT_HOME_UPDATED'
  | 'STOREFRONT_FEATURED_CATEGORIES_UPDATED'
  | 'STOREFRONT_HERO_PUBLISHED'
  | 'STOREFRONT_HERO_ARCHIVED'
  | 'STOREFRONT_MUSA_FIT_PUBLISHED'
  | 'STOREFRONT_MUSA_FIT_ARCHIVED'
  | 'STOREFRONT_MUSA_FIT_REORDERED'
  | 'STOREFRONT_MEDIA_UPLOADED'
  | 'STOREFRONT_MEDIA_REMOVED';

export type StockMovementType =
  | 'ENTRY'
  | 'ONLINE_SALE'
  | 'ONLINE_SALE_REVERSAL'
  | 'EXCHANGE_FULFILLMENT'
  | 'COUNTER_SALE'
  | 'RETURN'
  | 'MANUAL_EXIT'
  | 'DAMAGE'
  | 'ADJUSTMENT'
  | 'RESERVATION'
  | 'RESERVATION_RELEASE';

export interface PermissionResponse {
  code: PermissionCode;
}

export interface RoleResponse {
  code: RoleCode;
  description: string;
  active: boolean;
  permissions: PermissionResponse[];
}

export interface UserAdminResponse {
  id: UUID;
  email: string;
  active: boolean;
  roles: RoleCode[];
  permissions: PermissionCode[];
  lastLoginAt: InstantString | null;
  createdAt: InstantString;
  updatedAt: InstantString;
  version: number;
}

export interface UserSearchQuery {
  email?: string;
  active?: boolean;
  role?: RoleCode;
  page?: number;
  size?: number;
}

export interface UpdateUserStatusRequest {
  active: boolean;
}

export interface ReplaceUserRolesRequest {
  roles: RoleCode[];
}

export interface AuditLogResponse {
  id: UUID;
  userId: UUID;
  action: AuditAction;
  resourceType: string;
  resourceId: string;
  timestamp: InstantString;
  correlationId: UUID;
  metadata: Record<string, string>;
}

export interface AuditSearchQuery {
  userId?: UUID;
  action?: AuditAction;
  resourceType?: string;
  resourceId?: string;
  from?: InstantString;
  to?: InstantString;
  page?: number;
  size?: number;
}

export interface CustomerAdminResponse {
  id: UUID;
  userId: UUID;
  fullName: string;
  phone: string | null;
  active: boolean;
  createdAt: InstantString;
  updatedAt: InstantString;
  version: number;
}

export interface CustomerSearchQuery {
  name?: string;
  active?: boolean;
  page?: number;
  size?: number;
}

export interface AdminCategoryResponse {
  id: UUID;
  name: string;
  description: string | null;
  imageUrl: string | null;
  imageAlt: string | null;
  parentId: UUID | null;
  position: number;
  publicPath: string;
  productCount: number;
  activeProductCount: number;
  active: boolean;
  publiclyVisible: boolean;
  createdAt: InstantString;
  updatedAt: InstantString;
}

export interface AdminCategoryTreeResponse {
  id: UUID;
  name: string;
  active: boolean;
  children: AdminCategoryTreeResponse[];
}

export interface CreateCategoryRequest {
  name: string;
  description: string | null;
  imageUrl?: string | null;
  imageAlt?: string | null;
  parentId: UUID | null;
}

export type UpdateCategoryRequest = CreateCategoryRequest;
export interface MoveCategoryRequest {
  parentId: UUID | null;
}
export interface CategoryStatusRequest {
  active: boolean;
}

export interface ReorderCategoriesRequest {
  parentId: UUID | null;
  orderedCategoryIds: UUID[];
}

export interface AdminImageResponse {
  id: UUID;
  productId: UUID;
  url: string;
  position: number;
  primary: boolean;
}

export interface AddImageRequest {
  url: string;
  position: number;
}
export interface UpdateImageRequest {
  url: string;
}
export interface ReorderImagesRequest {
  imageIds: UUID[];
}

export interface AdminVariantResponse {
  id: UUID;
  productId: UUID;
  sku: string;
  color: string;
  size: string;
  barcode: string | null;
  cost: Decimal;
  price: Decimal | null;
  primary: boolean;
  active: boolean;
  version: number;
}

export interface CreateVariantRequest {
  sku: string;
  color: string;
  size: string;
  barcode: string | null;
  cost: Decimal;
  price: Decimal | null;
  initialQuantity?: number;
}

export type UpdateVariantRequest = Omit<CreateVariantRequest, 'initialQuantity'>;
export interface VariantStatusRequest {
  active: boolean;
}

export interface AdminProductResponse {
  id: UUID;
  categoryId: UUID;
  name: string;
  description: string | null;
  brand: string | null;
  price: Decimal;
  promotionalPrice: Decimal | null;
  tags: string[];
  active: boolean;
  featured: boolean;
  createdAt: InstantString;
  updatedAt: InstantString;
  version: number;
  variants: AdminVariantResponse[];
  images: AdminImageResponse[];
}

export interface CreateProductRequest {
  categoryId: UUID;
  name: string;
  description: string | null;
  brand: string | null;
  price: Decimal;
  promotionalPrice: Decimal | null;
  tags: string[];
  variants: CreateVariantRequest[];
}

export type UpdateProductRequest = Omit<CreateProductRequest, 'variants'>;
export interface ProductStatusRequest {
  active: boolean;
}
export interface ProductFeaturedRequest {
  featured: boolean;
}

export interface AdminProductSearchQuery {
  query?: string;
  categoryId?: UUID;
  active?: boolean;
  featured?: boolean;
  sortBy?: 'CREATED_AT' | 'UPDATED_AT' | 'NAME' | 'PRICE';
  sortDirection?: 'ASC' | 'DESC';
  page?: number;
  size?: number;
}

export interface AdminCatalogSummaryResponse {
  totalProducts: number;
  activeProducts: number;
  featuredProducts: number;
  totalVariants: number;
  averagePrice: Decimal;
  newThisMonth: number;
}

export interface DuplicateProductRequest {
  name?: string;
}

export interface AdminStockResponse {
  id: UUID;
  productVariantId: UUID;
  quantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  minimumStock: number;
  lowStock: boolean;
  updatedAt: InstantString;
}

export type InventoryStatus = 'ALL' | 'AVAILABLE' | 'LOW' | 'OUT' | 'INACTIVE';
export type InventorySort = 'NAME_ASC' | 'QUANTITY_ASC' | 'QUANTITY_DESC' | 'UPDATED_DESC';

export interface InventorySearchQuery {
  query?: string;
  categoryId?: UUID;
  status?: InventoryStatus;
  sort?: InventorySort;
  page?: number;
  size?: number;
}

export interface AdminInventoryItemResponse {
  stockId: UUID;
  productId: UUID;
  productName: string;
  categoryId: UUID;
  categoryName: string;
  productActive: boolean;
  productPrice: Decimal;
  promotionalPrice: Decimal | null;
  variantId: UUID;
  sku: string;
  color: string;
  size: string;
  barcode: string | null;
  variantActive: boolean;
  variantPrice: Decimal | null;
  imageUrl: string | null;
  quantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  minimumStock: number;
  lowStock: boolean;
  updatedAt: InstantString;
  lastMovementAt: InstantString | null;
}

export interface AdminInventorySummaryResponse {
  physicalQuantity: number;
  reservedQuantity: number;
  totalVariants: number;
  lowStockVariants: number;
  outOfStockVariants: number;
}

export interface AdminMovementResponse {
  id: UUID;
  productVariantId: UUID;
  type: StockMovementType;
  quantity: number;
  previousQuantity: number;
  newQuantity: number;
  previousReservedQuantity: number;
  newReservedQuantity: number;
  referenceType: string | null;
  referenceId: UUID | null;
  reason: string | null;
  createdBy: UUID | null;
  createdAt: InstantString;
  originalMovementId?: UUID | null;
}

export interface MovementSearchQuery {
  variantId?: UUID;
  type?: StockMovementType;
  referenceType?: string;
  referenceId?: UUID;
  from?: InstantString;
  to?: InstantString;
  page?: number;
  size?: number;
}

export interface StockMovementRequest {
  requestId: UUID;
  expectedUpdatedAt: InstantString;
  productVariantId: UUID;
  type: StockMovementType;
  quantity: number;
  referenceType: string | null;
  referenceId: UUID | null;
  reason: string | null;
}

export interface StockAdjustmentRequest {
  requestId: UUID;
  expectedUpdatedAt: InstantString;
  productVariantId: UUID;
  targetQuantity: number;
  reason: string;
}

export interface UpdateMinimumStockRequest {
  minimumStock: number;
  expectedUpdatedAt: InstantString;
}

export interface AdminLabelResponse {
  id: UUID;
  productVariantId: UUID;
  code: string;
  barcode: string;
  active: boolean;
  createdAt: InstantString;
}

export interface LabelStatusRequest {
  active: boolean;
}

export interface LabelPrintDataResponse {
  labelId: UUID;
  code: string;
  barcode: string;
  productId: UUID;
  productName: string;
  categoryId: UUID;
  categoryName: string;
  productVariantId: UUID;
  sku: string;
  color: string;
  size: string;
  variantBarcode: string | null;
  effectivePrice: Decimal;
}
