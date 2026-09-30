package com.spacefit.order.application;

public final class InvalidDeliveryAcceptanceException extends RuntimeException {
    public InvalidDeliveryAcceptanceException() { super("Explicit acceptance of the current delivery notice is required"); }
}
