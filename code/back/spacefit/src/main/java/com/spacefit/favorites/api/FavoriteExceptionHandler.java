package com.spacefit.favorites.api;

import com.spacefit.favorites.application.FavoriteProductNotFoundException;
import com.spacefit.favorites.application.UnauthenticatedFavoriteException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

/** Tradução segura das falhas próprias da API de favoritos. */
@RestControllerAdvice(basePackages = "com.spacefit.favorites.api")
class FavoriteExceptionHandler {
	@ExceptionHandler(FavoriteProductNotFoundException.class)
	ResponseEntity<Map<String, Object>> missing(FavoriteProductNotFoundException exception) {
		return response(HttpStatus.NOT_FOUND, "FAVORITE_PRODUCT_NOT_FOUND", exception.getMessage());
	}

	@ExceptionHandler(UnauthenticatedFavoriteException.class)
	ResponseEntity<Map<String, Object>> unauthenticated(UnauthenticatedFavoriteException exception) {
		return response(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", exception.getMessage());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	ResponseEntity<Map<String, Object>> invalid(IllegalArgumentException exception) {
		return response(HttpStatus.BAD_REQUEST, "INVALID_FAVORITE_REQUEST", exception.getMessage());
	}

	private static ResponseEntity<Map<String, Object>> response(HttpStatus status, String error,
			String message) {
		return ResponseEntity.status(status).body(Map.of("timestamp", Instant.now(), "status",
				status.value(), "error", error, "message", message));
	}
}
