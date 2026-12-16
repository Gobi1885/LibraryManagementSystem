package com.wyntrix.library.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Payload used for creating and updating a book. */
public record BookRequest(
        @NotBlank(message = "Title is required") @Size(max = 200, message = "Title is too long") String title,
        @NotBlank(message = "Author is required") @Size(max = 150, message = "Author is too long") String author,
        @NotBlank(message = "ISBN is required") @Size(max = 20, message = "ISBN is too long") String isbn,
        @Size(max = 80, message = "Category is too long") String category,
        @Size(max = 120, message = "Publisher is too long") String publisher,
        @Min(value = 0, message = "Year must be valid") @Max(value = 2100, message = "Year must be valid") Integer publishedYear,
        @NotNull(message = "Total copies is required") @Min(value = 1, message = "Total copies must be at least 1")
        @Max(value = 10000, message = "Total copies is too high") Integer totalCopies,
        @Size(max = 1000, message = "Description is too long") String description) {

    /** Trims pasted values before validation, so trailing spaces do not count against the limits. */
    public BookRequest {
        title = title == null ? null : title.trim();
        author = author == null ? null : author.trim();
        isbn = isbn == null ? null : isbn.trim();
        category = category == null ? null : category.trim();
        publisher = publisher == null ? null : publisher.trim();
        description = description == null ? null : description.trim();
    }
}
