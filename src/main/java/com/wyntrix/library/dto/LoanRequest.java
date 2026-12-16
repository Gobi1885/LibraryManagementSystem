package com.wyntrix.library.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Payload for borrowing a book. */
public record LoanRequest(
        @NotNull(message = "Select a book") Long bookId,
        @NotNull(message = "Select a member") Long userId,
        @Min(value = 1, message = "Loan period must be at least 1 day")
        @Max(value = 365, message = "Loan period cannot exceed 365 days") Integer dueInDays) {
}
