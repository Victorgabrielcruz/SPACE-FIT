import type { Decimal, InstantString, UUID } from '../common';

/** Wire format of GET /api/v1/cart and POST /api/v1/checkout. */
export interface CartItemResponse {
  itemId: UUID;
  productId: UUID;
  productVariantId: UUID;
  productName: string;
  sku: string;
  imageUrl: string | null;
  quantity: number;
  unitPrice: Decimal;
  lineTotal: Decimal;
  availableQuantity: number;
  sellable: boolean;
}

export interface CartResponse {
  id: UUID;
  items: CartItemResponse[];
  subtotal: Decimal;
  currency: 'BRL';
  updatedAt: InstantString;
  version: number;
}

export interface AddCartItemRequest {
  productVariantId: UUID;
  quantity: number;
}

export interface UpdateCartItemRequest {
  quantity: number;
}

export type FulfillmentType = 'PICKUP' | 'DELIVERY';
export type CanonicalOrderStatus = 'PENDING_PAYMENT' | 'IN_PREPARATION' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED';
/** Read compatibility only. New Orders never transition to PAID. */
export type OrderReadStatus = CanonicalOrderStatus | 'PAID';

export interface DeliveryPolicyResponse {
  policyId: string;
  version: string;
  notice: string;
  provisional: boolean;
}

export interface DeliveryAcceptanceResponse extends DeliveryPolicyResponse {
  acceptedAt: InstantString;
}

/** requestId survives a retry; no price, quantity, provider or outcome is accepted here. */
export interface CreateCheckoutRequest {
  requestId: UUID;
  cartVersion: number;
  cartItemIds: UUID[];
  fulfillmentType: FulfillmentType;
  addressId: UUID | null;
  /** Required by the server for new DELIVERY; time/content/actor are server-controlled. */
  deliveryAccepted?: boolean;
  deliveryPolicyVersion?: string;
}

export interface CheckoutResponse {
  deliveryAcceptance?: DeliveryAcceptanceResponse | null;
  inPreparationAt?: InstantString | null;
  shippedAt?: InstantString | null;
  deliveredAt?: InstantString | null;
  orderId: UUID;
  orderNumber: string;
  customerId: UUID;
  paymentId: UUID;
  reservationId: UUID;
  subtotal: Decimal;
  /** Retained for legacy checkout responses; always zero for new Orders. */
  deliveryFee: Decimal;
  total: Decimal;
  fulfillmentType: FulfillmentType;
  /** Initial creation is pending; committed retries can return the persisted later state. */
  status: OrderReadStatus;
}

export type PaymentProvider = 'FAKE' | 'MERCADO_PAGO';
export type PaymentMethod = 'FAKE' | 'CREDIT_CARD' | 'DEBIT_CARD' | 'PIX';
export type PaymentAttemptState =
  | 'QUEUED'
  | 'PROCESSING'
  | 'PENDING_PROVIDER'
  | 'APPROVED'
  | 'REJECTED'
  | 'RETRYABLE_ERROR'
  | 'CANCELLED';
export type PaymentStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED' | 'REFUNDED';

export type CreatePaymentAttemptRequest =
  | { clientRequestId: UUID; method: 'FAKE' }
  | { clientRequestId: UUID; method: 'PIX'; payer: { email: string } }
  | {
      clientRequestId: UUID;
      method: 'CREDIT_CARD' | 'DEBIT_CARD';
      cardToken: string;
      paymentMethodId: string;
      installments: number;
      payer: { email: string };
    };

export interface PaymentAttemptAcceptedResponse {
  orderId: UUID;
  paymentId: UUID;
  attemptId: UUID;
  status: PaymentAttemptState;
  statusUrl: string;
}

export interface PixInstructionsResponse {
  qrCodeBase64: string | null;
  copyAndPaste: string | null;
  ticketUrl: string | null;
  expiresAt: InstantString | null;
}

export interface OrderAttemptResponse {
  attemptId: UUID;
  method: PaymentMethod;
  status: PaymentAttemptState;
  failureCode: string | null;
  expiresAt: InstantString | null;
  lastUpdatedAt: InstantString;
  pix: PixInstructionsResponse | null;
}

export interface OrderPaymentResponse {
  /** Immutable original notice; absent/null for legacy or PICKUP, never inferred by the client. */
  deliveryAcceptance?: DeliveryAcceptanceResponse | null;
  /** Server-recorded fulfillment facts; optional for compatibility with older responses. */
  inPreparationAt?: string | null;
  shippedAt?: string | null;
  deliveredAt?: string | null;
  orderId: UUID;
  orderNumber: string;
  orderStatus: OrderReadStatus;
  total: Decimal;
  currency: 'BRL';
  paymentId: UUID;
  paymentProvider: PaymentProvider;
  paymentStatus: PaymentStatus;
  attempt: OrderAttemptResponse | null;
}
