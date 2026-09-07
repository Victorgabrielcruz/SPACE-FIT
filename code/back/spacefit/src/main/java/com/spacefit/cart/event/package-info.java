/**
 * Cart event policy.
 *
 * <p>The MVP deliberately exposes no Cart event. Cart mutations have no active
 * asynchronous consumer, and checkout conversion is a synchronous command through
 * {@link com.spacefit.cart.CartCheckoutApi} because it participates in the Order
 * transaction. Add a concrete event here only together with a real consumer and
 * an explicit delivery contract.</p>
 */
package com.spacefit.cart.event;
