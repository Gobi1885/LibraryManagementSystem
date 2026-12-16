package com.wyntrix.library.service;

import com.wyntrix.library.domain.Book;
import com.wyntrix.library.dto.BookRequest;
import com.wyntrix.library.dto.BookResponse;
import com.wyntrix.library.repository.BookRepository;
import com.wyntrix.library.repository.LoanRepository;
import com.wyntrix.library.error.BusinessException;
import com.wyntrix.library.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository books;
    private final LoanRepository loans;

    public BookService(BookRepository books, LoanRepository loans) {
        this.books = books;
        this.loans = loans;
    }

    public List<BookResponse> search(String q, String category, String availability) {
        String mode = availability == null ? "all" : availability.toLowerCase(Locale.ROOT);
        return books.search(text(q), text(category)).stream()
                .filter(book -> switch (mode) {
                    case "available" -> book.getAvailableCopies() > 0;
                    case "unavailable" -> book.getAvailableCopies() <= 0;
                    default -> true;
                })
                .map(BookResponse::from)
                .toList();
    }

    public BookResponse get(Long id) {
        return BookResponse.from(find(id));
    }

    public List<String> categories() {
        return books.findCategories();
    }

    @Transactional
    public BookResponse create(BookRequest request) {
        String isbn = request.isbn().trim();
        if (books.existsByIsbnIgnoreCase(isbn)) {
            throw new BusinessException("A book with ISBN " + isbn + " already exists");
        }
        Book book = new Book();
        apply(book, request);
        book.setAvailableCopies(request.totalCopies());
        return BookResponse.from(books.save(book));
    }

    @Transactional
    public BookResponse update(Long id, BookRequest request) {
        Book book = find(id);
        String isbn = request.isbn().trim();
        if (books.existsByIsbnIgnoreCaseAndIdNot(isbn, id)) {
            throw new BusinessException("A book with ISBN " + isbn + " already exists");
        }
        long onLoan = loans.countByBookIdAndReturnedOnIsNull(id);
        if (request.totalCopies() < onLoan) {
            throw new BusinessException("Total copies cannot be lower than the "
                    + onLoan + " copy/copies currently on loan");
        }
        apply(book, request);
        book.setAvailableCopies((int) (request.totalCopies() - onLoan));
        return BookResponse.from(books.save(book));
    }

    @Transactional
    public void delete(Long id) {
        Book book = find(id);
        long onLoan = loans.countByBookIdAndReturnedOnIsNull(id);
        if (onLoan > 0) {
            throw new BusinessException("\"" + book.getTitle() + "\" cannot be deleted while "
                    + onLoan + " copy/copies are on loan");
        }
        loans.deleteByBookId(id);
        books.delete(book);
    }

    private Book find(Long id) {
        return books.findById(id).orElseThrow(() -> NotFoundException.book(id));
    }

    private void apply(Book book, BookRequest request) {
        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setIsbn(request.isbn().trim());
        book.setCategory(blankToNull(request.category()));
        book.setPublisher(blankToNull(request.publisher()));
        book.setPublishedYear(request.publishedYear());
        book.setTotalCopies(request.totalCopies());
        book.setDescription(blankToNull(request.description()));
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
