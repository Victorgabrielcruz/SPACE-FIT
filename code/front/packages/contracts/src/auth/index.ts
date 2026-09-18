import type { UUID } from '../common';

export type RoleCode = 'CUSTOMER' | 'OWNER' | 'EMPLOYEE' | 'MANAGER';

export type PermissionCode =
  | 'CATALOG_READ'
  | 'CATEGORY_CREATE'
  | 'CATEGORY_UPDATE'
  | 'CATEGORY_ACTIVATE'
  | 'CATEGORY_DEACTIVATE'
  | 'CATEGORY_DELETE'
  | 'PRODUCT_CREATE'
  | 'PRODUCT_UPDATE'
  | 'PRODUCT_ACTIVATE'
  | 'PRODUCT_DEACTIVATE'
  | 'PRODUCT_DELETE'
  | 'VARIANT_MANAGE'
  | 'IMAGE_MANAGE'
  | 'LABEL_MANAGE'
  | 'STOCK_READ'
  | 'STOCK_ENTRY'
  | 'STOCK_EXIT'
  | 'STOCK_ADJUST'
  | 'STOCK_MOVEMENT_READ'
  | 'CUSTOMER_READ_OWN'
  | 'CUSTOMER_UPDATE_OWN'
  | 'ADDRESS_MANAGE_OWN'
  | 'CUSTOMER_READ_ALL'
  | 'CART_MANAGE_OWN'
  | 'FAVORITE_MANAGE_OWN'
  | 'ORDER_CREATE'
  | 'ORDER_READ_OWN'
  | 'ORDER_READ_ALL'
  | 'ORDER_UPDATE_STATUS'
  | 'ORDER_CANCEL_OWN'
  | 'ORDER_CANCEL'
  | 'ORDER_PICKUP_VALIDATE'
  | 'ORDER_MANUAL_COMPLETE'
  | 'SALE_CREATE'
  | 'SALE_READ'
  | 'PAYMENT_READ'
  | 'PAYMENT_REFUND'
  | 'REPORT_READ'
  | 'USER_MANAGE'
  | 'AUDIT_READ'
  | 'STOREFRONT_CONTENT_READ'
  | 'STOREFRONT_CONTENT_MANAGE'
  | 'STOREFRONT_CONTENT_PUBLISH'
  | 'STOREFRONT_MEDIA_MANAGE';

export type CustomerRegistrationStatus = 'NOT_APPLICABLE' | 'PENDING' | 'ACTIVE' | 'FAILED';

export interface CsrfResponse {
  token: string;
  headerName: string;
  parameterName: string;
}

export interface RegisterCustomerRequest {
  email: string;
  password: string;
  fullName: string;
  phone: string | null;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface CustomerRegistrationResponse {
  requestId: UUID;
  userId: UUID;
  customerId: UUID | null;
  status: CustomerRegistrationStatus;
}

export interface AuthSessionResponse {
  userId: UUID | null;
  customerId: UUID | null;
  roles: RoleCode[];
  permissions: PermissionCode[];
  authenticated: boolean;
}
