package com.wyntrix.library.dto;

import com.wyntrix.library.domain.Loan;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record LoanResponse(
        Long id,
        Long bookId,
        String bookTitle,
        String bookAuthor,
        Long userId,
        String userName,
        String userEmail,
        LocalDate borrowedOn,
        LocalDate dueOn,
        LocalDate returnedOn,
        String status,
        long daysOverdue) {

    public static LoanResponse from(Loan loan) {
        String status = loan.isReturned() ? "RETURNED" : loan.isOverdue() ? "OVERDUE" : "ACTIVE";
        long daysOverdue = loan.isOverdue() ? ChronoUnit.DAYS.between(loan.getDueOn(), LocalDate.now()) : 0;
        return new LoanResponse(
                loan.getId(),
                loan.getBook().getId(),
                loan.getBook().getTitle(),
                loan.getBook().getAuthor(),
                loan.getUser().getId(),
                loan.getUser().getName(),
                loan.getUser().getEmail(),
                loan.getBorrowedOn(),
                loan.getDueOn(),
                loan.getReturnedOn(),
                status,
                daysOverdue);
    }
}
