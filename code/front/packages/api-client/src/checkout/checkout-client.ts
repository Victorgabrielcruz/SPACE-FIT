import type {
  AddCartItemRequest,
  CartResponse,
  CheckoutResponse,
  DeliveryPolicyResponse,
  CreateCheckoutRequest,
  CreatePaymentAttemptRequest,
  OrderPaymentResponse,
  PaymentAttemptAcceptedResponse,
  UUID,
  UpdateCartItemRequest,
} from '@space-fit/contracts';

import type { HttpClient } from '../core/http-client';

export class CheckoutClient {
  constructor(private readonly http: HttpClient) {}

  getDeliveryPolicy(signal?: AbortSignal): Promise<DeliveryPolicyResponse> {
    return this.http.request('/checkout/delivery-policy', { signal });
  }

  getCart(signal?: AbortSignal): Promise<CartResponse> {
    return this.http.request('/cart', { signal });
  }

  addCartItem(body: AddCartItemRequest, signal?: AbortSignal): Promise<CartResponse> {
    return this.http.request('/cart/items', { method: 'POST', body, signal });
  }

  updateCartItem(
    itemId: UUID,
    body: UpdateCartItemRequest,
    signal?: AbortSignal,
  ): Promise<CartResponse> {
    return this.http.request(`/cart/items/${encodeURIComponent(itemId)}`, {
      method: 'PATCH', body, signal,
    });
  }

  removeCartItem(itemId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(`/cart/items/${encodeURIComponent(itemId)}`, {
      method: 'DELETE', signal,
    });
  }

  clearCart(signal?: AbortSignal): Promise<void> {
    return this.http.request('/cart', { method: 'DELETE', signal });
  }

  createCheckout(body: CreateCheckoutRequest, signal?: AbortSignal): Promise<CheckoutResponse> {
    return this.http.request('/checkout', { method: 'POST', body, signal });
  }

  getOrder(orderId: UUID, signal?: AbortSignal): Promise<OrderPaymentResponse> {
    return this.http.request(`/orders/${encodeURIComponent(orderId)}`, { signal });
  }

  createAttempt(
    orderId: UUID,
    body: CreatePaymentAttemptRequest,
    signal?: AbortSignal,
  ): Promise<PaymentAttemptAcceptedResponse> {
    return this.http.request(`/orders/${encodeURIComponent(orderId)}/payment-attempts`, {
      method: 'POST',
      body,
      signal,
    });
  }
}
