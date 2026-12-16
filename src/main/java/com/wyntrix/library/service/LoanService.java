package com.wyntrix.library.service;

import com.wyntrix.library.domain.Book;
import com.wyntrix.library.domain.Loan;
import com.wyntrix.library.domain.User;
import com.wyntrix.library.dto.LoanRequest;
import com.wyntrix.library.dto.LoanResponse;
import com.wyntrix.library.repository.BookRepository;
import com.wyntrix.library.repository.LoanRepository;
import com.wyntrix.library.repository.UserRepository;
import com.wyntrix.library.error.BusinessException;
import com.wyntrix.library.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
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

    public List<LoanResponse> search(String status) {
        String mode = status == null ? "all" : status.toLowerCase(Locale.ROOT);
        return loans.findAllDetailed().stream()
                .filter(loan -> switch (mode) {
                    case "active" -> !loan.isReturned() && !loan.isOverdue();
                    case "overdue" -> loan.isOverdue();
                    case "returned" -> loan.isReturned();
                    default -> true;
                })
                .map(LoanResponse::from)
                .toList();
    }

    @Transactional
    public LoanResponse borrow(LoanRequest request) {
        Book book = books.findById(request.bookId())
                .orElseThrow(() -> NotFoundException.book(request.bookId()));
        User user = users.findById(request.userId())
                .orElseThrow(() -> NotFoundException.user(request.userId()));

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
        Loan loan = loans.findById(id).orElseThrow(() -> NotFoundException.loan(id));
        if (loan.isReturned()) {
            throw new BusinessException("This loan was already returned on " + loan.getReturnedOn());
        }
        loan.setReturnedOn(LocalDate.now());

        Book book = loan.getBook();
        int available = book.getAvailableCopies() == null ? 0 : book.getAvailableCopies();
        book.setAvailableCopies(Math.min(available + 1, book.getTotalCopies()));
        return LoanResponse.from(loan);
    }
}
