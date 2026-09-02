package com.spacefit.customer.api.common;

import com.spacefit.shared.CorrelationContext;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class CustomerCorrelationId {

	public static final String HEADER_NAME = "X-Correlation-Id";

	private final CorrelationContext context;

	public CustomerCorrelationId(CorrelationContext context) {
		this.context = context;
	}

	public UUID current() {
		return context.correlationId();
	}
}
