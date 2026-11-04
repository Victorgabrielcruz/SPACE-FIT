package com.spacefit.order.api;

import com.spacefit.order.application.OrderNotFoundException;
import com.spacefit.order.application.OrderPaymentConflictException;
import com.spacefit.payment.PaymentApiException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

@RestControllerAdvice(basePackages = "com.spacefit.order.api")
final class OrderPaymentExceptionHandler {
    @ExceptionHandler(InvalidCancellationRequestException.class)
    ResponseEntity<Map<String, String>> invalidCancellation() {
        return error(HttpStatus.BAD_REQUEST, "INVALID_CANCELLATION_REQUEST");
    }

    @ExceptionHandler(com.spacefit.order.application.CancellationConflictException.class)
    ResponseEntity<Map<String, String>> cancellationConflict() {
        return error(HttpStatus.CONFLICT, "ORDER_CANCELLATION_CONFLICT");
    }
	@ExceptionHandler({InvalidAttemptRequestException.class,
			HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
	ResponseEntity<Map<String, String>> invalid(Exception exception) {
		return error(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_ATTEMPT");
	}

	@ExceptionHandler(InvalidCheckoutRequestException.class)
	ResponseEntity<Map<String, String>> invalidCheckout() {
		return error(HttpStatus.BAD_REQUEST, "INVALID_CHECKOUT");
	}

	@ExceptionHandler(com.spacefit.order.application.InvalidDeliveryAcceptanceException.class)
	ResponseEntity<Map<String, String>> invalidAcceptance() {
		return error(HttpStatus.BAD_REQUEST, "INVALID_DELIVERY_ACCEPTANCE");
	}

	@ExceptionHandler(UnauthenticatedOrderException.class)
	ResponseEntity<Map<String, String>> unauthenticated() {
		return error(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED");
	}

	@ExceptionHandler(OrderNotFoundException.class)
	ResponseEntity<Map<String, String>> notFound() {
		return error(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND");
	}

	@ExceptionHandler(OrderPaymentConflictException.class)
	ResponseEntity<Map<String, String>> conflict(Exception exception) {
		return error(HttpStatus.CONFLICT, "ORDER_PAYMENT_CONFLICT");
	}

	@ExceptionHandler(com.spacefit.order.application.OrderFulfillmentConflictException.class)
	ResponseEntity<Map<String, String>> fulfillmentConflict() {
		return error(HttpStatus.CONFLICT, "ORDER_FULFILLMENT_CONFLICT");
	}

	@ExceptionHandler(PaymentApiException.class)
	ResponseEntity<Map<String, String>> payment(PaymentApiException exception) {
		return exception.invalidInput() ? error(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_ATTEMPT")
				: error(HttpStatus.CONFLICT, "ORDER_PAYMENT_CONFLICT");
	}

	private static ResponseEntity<Map<String, String>> error(HttpStatus status, String code) {
		return ResponseEntity.status(status).cacheControl(CacheControl.noStore())
				.body(Map.of("error", code));
	}
}
