package com.wyntrix.library.web;

import java.util.Map;

/**
 * Error body returned by the REST API.
 *
 * @param message     a sentence the front end can show as-is
 * @param fieldErrors form field name to message, empty when the error is not about a field
 */
public record ApiError(String message, Map<String, String> fieldErrors) {

    public static ApiError of(String message) {
        return new ApiError(message, Map.of());
    }
}
