package com.spacefit.payment.api.admin;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.application.PaymentAdminFilter;
import com.spacefit.payment.application.PaymentAdminQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/payments")
@PreAuthorize("hasAuthority('PAYMENT_READ')")
public class AdminPaymentController {
	private final PaymentAdminQueryService payments;

	public AdminPaymentController(PaymentAdminQueryService payments) {
		this.payments = payments;
	}

	@GetMapping
	public ResponseEntity<PageResponse<PaymentAdminSummaryResponse>> list(
			@RequestParam(required = false) PaymentStatus status,
			@RequestParam(required = false) PaymentProviderType provider,
			@RequestParam(required = false) PaymentReferenceType referenceType,
			@RequestParam(required = false) UUID referenceId,
			@RequestParam(required = false) Instant createdFrom,
			@RequestParam(required = false) Instant createdTo,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
			return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();
		}
		var result = payments.search(new PaymentAdminFilter(status, provider, referenceType,
				referenceId, createdFrom, createdTo), page, size);
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new PageResponse<>(
				result.content().stream().map(PaymentAdminSummaryResponse::from).toList(),
				result.page(), result.size(), result.totalElements(), result.totalPages()));
	}

	@GetMapping("/{paymentId}")
	public ResponseEntity<PaymentAdminResponse> get(@PathVariable UUID paymentId) {
		return payments.detail(paymentId)
				.map(detail -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
						.body(PaymentAdminResponse.from(detail)))
				.orElseGet(() -> ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build());
	}

	public record PageResponse<T>(List<T> content, int page, int size,
			long totalElements, int totalPages) {
		public PageResponse {
			content = List.copyOf(content);
		}
	}
}
