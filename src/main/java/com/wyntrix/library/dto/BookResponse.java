package com.wyntrix.library.dto;

import com.wyntrix.library.domain.Book;

public record BookResponse(
        Long id,
        String title,
        String author,
        String isbn,
        String category,
        String publisher,
        Integer publishedYear,
        Integer totalCopies,
        Integer availableCopies,
        String description,
        boolean available) {

    public static BookResponse from(Book book) {
        int available = book.getAvailableCopies() == null ? 0 : book.getAvailableCopies();
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getCategory(),
                book.getPublisher(),
                book.getPublishedYear(),
                book.getTotalCopies(),
                available,
                book.getDescription(),
                available > 0);
    }
}
