package com.shjungdev.flashsale.common.exception;

public class InSufficientStockException extends RuntimeException {
    public InSufficientStockException(String message) {
        super(message);
    }
}
