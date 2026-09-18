package com.spacefit.order;

/** Trusted checkout boundary. The HTTP controller is a separate Order task. */
public interface OrderCheckoutApi {
	CheckoutOrderView checkout(CheckoutCommand command);
}
