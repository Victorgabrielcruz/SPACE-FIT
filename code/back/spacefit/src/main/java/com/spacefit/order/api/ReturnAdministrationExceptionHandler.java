package com.spacefit.order.api;

import com.spacefit.order.application.ReturnConflictException;
import com.spacefit.order.application.ReturnNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.util.Map;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = ReturnAdministrationController.class)
class ReturnAdministrationExceptionHandler {
    @ExceptionHandler({IllegalArgumentException.class,
            HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<Map<String, String>> invalid() { return error(HttpStatus.BAD_REQUEST, "INVALID_RETURN_OPERATION"); }

    @ExceptionHandler(ReturnNotFoundException.class)
    ResponseEntity<Map<String, String>> notFound() { return error(HttpStatus.NOT_FOUND, "RETURN_NOT_FOUND"); }

    @ExceptionHandler(ReturnConflictException.class)
    ResponseEntity<Map<String, String>> conflict() { return error(HttpStatus.CONFLICT, "RETURN_OPERATION_CONFLICT"); }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String code) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(Map.of("error", code));
    }
}
