package com.wyntrix.library.repository;

import com.wyntrix.library.domain.Loan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    @Query("select l from Loan l join fetch l.book join fetch l.user order by l.borrowedOn desc, l.id desc")
    List<Loan> findAllDetailed();

    long countByReturnedOnIsNull();

    long countByReturnedOnIsNullAndDueOnBefore(LocalDate date);

    long countByReturnedOnIsNotNull();

    long countByBookIdAndReturnedOnIsNull(Long bookId);

    long countByUserIdAndReturnedOnIsNull(Long userId);

    @Query("select l.user.id, count(l) from Loan l where l.returnedOn is null group by l.user.id")
    List<Object[]> countActiveLoansByUser();

    @Modifying
    @Query("delete from Loan l where l.book.id = :bookId")
    void deleteByBookId(Long bookId);

    @Modifying
    @Query("delete from Loan l where l.user.id = :userId")
    void deleteByUserId(Long userId);
}
