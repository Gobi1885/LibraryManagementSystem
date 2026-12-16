package com.wyntrix.library.service;

import com.wyntrix.library.domain.Book;
import com.wyntrix.library.domain.Loan;
import com.wyntrix.library.domain.User;
import com.wyntrix.library.dto.LoanRequest;
import com.wyntrix.library.dto.LoanResponse;
import com.wyntrix.library.dto.PageResponse;
import com.wyntrix.library.repository.BookRepository;
import com.wyntrix.library.repository.LoanRepository;
import com.wyntrix.library.repository.UserRepository;
import com.wyntrix.library.error.BusinessException;
import com.wyntrix.library.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class LoanService {

    private static final int DEFAULT_LOAN_DAYS = 14;

    private final LoanRepository loans;
    private final BookRepository books;
    private final UserRepository users;

    public LoanService(LoanRepository loans, BookRepository books, UserRepository users) {
        this.loans = loans;
        this.books = books;
        this.users = users;
    }

    public PageResponse<LoanResponse> search(String status, int page, int size) {
        String mode = status == null ? "all" : status.toLowerCase(Locale.ROOT);
        if (!mode.equals("active") && !mode.equals("overdue") && !mode.equals("returned")) {
            mode = "all";
        }
        return PageResponse.from(loans.search(mode, LocalDate.now(), PageResponse.pageable(page, size))
                .map(LoanResponse::from));
    }

    /**
     * Lends one copy. The member row and the book row are locked for the length
     * of the transaction, so two tabs that try to borrow the last copy at the
     * same moment are handled one after the other and the second one is refused.
     */
    @Transactional
    public LoanResponse borrow(LoanRequest request) {
        User user = users.findByIdForUpdate(request.userId())
                .orElseThrow(() -> NotFoundException.user(request.userId()));
        Book book = books.findByIdForUpdate(request.bookId())
                .orElseThrow(() -> NotFoundException.book(request.bookId()));

        if (user.getRetiredOn() != null) {
            throw new BusinessException(user.getName() + " is retired and cannot borrow books");
        }
        if (book.getRetiredOn() != null) {
            throw new BusinessException("\"" + book.getTitle() + "\" is retired and cannot be borrowed");
        }
        int available = book.getAvailableCopies() == null ? 0 : book.getAvailableCopies();
        if (available <= 0) {
            throw new BusinessException("\"" + book.getTitle() + "\" has no copies available right now");
        }

        int days = request.dueInDays() == null ? DEFAULT_LOAN_DAYS : request.dueInDays();
        LocalDate today = LocalDate.now();
        book.setAvailableCopies(available - 1);

        Loan loan = new Loan(book, user, today, today.plusDays(days));
        return LoanResponse.from(loans.save(loan));
    }

    @Transactional
    public LoanResponse returnLoan(Long id) {
        Loan loan = loans.findByIdForUpdate(id).orElseThrow(() -> NotFoundException.loan(id));
        if (loan.isReturned()) {
            throw new BusinessException("This loan was already returned on " + loan.getReturnedOn());
        }
        Book book = books.findByIdForUpdate(loan.getBook().getId())
                .orElseThrow(() -> NotFoundException.book(loan.getBook().getId()));
        loan.setReturnedOn(LocalDate.now());

        int available = book.getAvailableCopies() == null ? 0 : book.getAvailableCopies();
        book.setAvailableCopies(Math.min(available + 1, book.getTotalCopies()));
        return LoanResponse.from(loan);
    }
}
