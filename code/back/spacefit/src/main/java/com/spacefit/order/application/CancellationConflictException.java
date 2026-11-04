package com.spacefit.order.application;

public final class CancellationConflictException extends RuntimeException {
    public CancellationConflictException() { super("Order does not accept a cancellation intention"); }
}
