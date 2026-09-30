package com.spacefit.order.application;

public final class OrderFulfillmentConflictException extends RuntimeException {
    public OrderFulfillmentConflictException() { super("Order fulfillment transition conflicts with current state"); }
}
