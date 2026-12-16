package com.wyntrix.library.error;

/** Thrown when a requested record does not exist. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException book(Long id) {
        return new NotFoundException("Book " + id + " was not found");
    }

    public static NotFoundException user(Long id) {
        return new NotFoundException("User " + id + " was not found");
    }

    public static NotFoundException loan(Long id) {
        return new NotFoundException("Loan " + id + " was not found");
    }
}
