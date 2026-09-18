package com.spacefit.payment.application;

import com.spacefit.payment.PaymentView;

import java.util.List;

public record PaymentAdminPage(List<PaymentView> content, int page, int size,
		long totalElements, int totalPages) {
	public PaymentAdminPage {
		content = List.copyOf(content);
	}
}
