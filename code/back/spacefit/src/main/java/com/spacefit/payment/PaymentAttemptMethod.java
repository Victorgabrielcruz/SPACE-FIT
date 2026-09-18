package com.spacefit.payment;

/** Method exposed to trusted modules without exposing the Payment aggregate package. */
public enum PaymentAttemptMethod { FAKE, CREDIT_CARD, DEBIT_CARD, PIX }
