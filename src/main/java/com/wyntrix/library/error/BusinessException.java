package com.wyntrix.library.error;

/** Thrown when a request is valid but breaks a library rule. */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
