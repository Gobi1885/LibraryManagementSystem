package com.wyntrix.library.service;

import com.wyntrix.library.dto.StatsResponse;
import com.wyntrix.library.repository.BookRepository;
import com.wyntrix.library.repository.LoanRepository;
import com.wyntrix.library.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class StatsService {

    private final BookRepository books;
    private final UserRepository users;
    private final LoanRepository loans;

    public StatsService(BookRepository books, UserRepository users, LoanRepository loans) {
        this.books = books;
        this.users = users;
        this.loans = loans;
    }

    public StatsResponse current() {
        return new StatsResponse(
                books.countByRetiredOnIsNull(),
                books.sumTotalCopies(),
                books.sumAvailableCopies(),
                users.countByRetiredOnIsNull(),
                loans.countByReturnedOnIsNull(),
                loans.countByReturnedOnIsNullAndDueOnBefore(LocalDate.now()),
                loans.countByReturnedOnIsNotNull());
    }
}
