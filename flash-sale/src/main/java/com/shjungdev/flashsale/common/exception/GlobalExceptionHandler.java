package com.shjungdev.flashsale.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Reusable method to build error response
    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            HttpStatus status,
            String error,
            String message) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("timestamp", Instant.now());
        errorResponse.put("status", status.value());
        errorResponse.put("error", error);
        errorResponse.put("message", message);

        return ResponseEntity.status(status).body(errorResponse);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<?> handleProductNotFound(ProductNotFoundException ex) {
        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                "Product Not Found",
                ex.getMessage());
    }

    @ExceptionHandler(DuplicateSkuException.class)
    public ResponseEntity<?> handleDuplicateSku(DuplicateSkuException ex) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "Duplicate SKU",
                ex.getMessage());
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<?> handleEmailExists(EmailAlreadyExistsException ex) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "Email Already Exists",
                ex.getMessage());
    }

    @ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class)
    public ResponseEntity<?> handleBadCredentials(
            org.springframework.security.authentication.BadCredentialsException ex) {

        return buildErrorResponse(
                HttpStatus.UNAUTHORIZED,
                "Invalid Credentials",
                ex.getMessage());
    }

    @ExceptionHandler(InSufficientStockException.class)
    public ResponseEntity<?> handleInSufficientStock(InSufficientStockException ex) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "Insufficient stock",
                ex.getMessage());
    }

    @ExceptionHandler(ProductUpdateConflictException.class)
    public ResponseEntity<?> handleProductUpdateConflict(ProductUpdateConflictException ex) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "Product Update Conflict",
                ex.getMessage());
    }
}
