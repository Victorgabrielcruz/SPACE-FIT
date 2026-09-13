/**
 * Payment owns payment state and exposes only contracts in this package and
 * versioned event contracts in {@code payment.events}. Order and Sales may call
 * these contracts; Payment does not depend on either module or on a provider SDK.
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Payment",
		allowedDependencies = {"shared", "messaging"})
package com.spacefit.payment;
