package com.wyntrix.library.repository;

import com.wyntrix.library.domain.Loan;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Loan l where l.id = :id")
    Optional<Loan> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            select l from Loan l join fetch l.book join fetch l.user
            where (:status = 'all'
                or (:status = 'active' and l.returnedOn is null and l.dueOn >= :today)
                or (:status = 'overdue' and l.returnedOn is null and l.dueOn < :today)
                or (:status = 'returned' and l.returnedOn is not null))
            order by l.borrowedOn desc, l.id desc
            """,
            countQuery = """
            select count(l) from Loan l
            where (:status = 'all'
                or (:status = 'active' and l.returnedOn is null and l.dueOn >= :today)
                or (:status = 'overdue' and l.returnedOn is null and l.dueOn < :today)
                or (:status = 'returned' and l.returnedOn is not null))
            """)
    Page<Loan> search(@Param("status") String status,
                      @Param("today") LocalDate today,
                      Pageable pageable);

    long countByReturnedOnIsNull();

    long countByReturnedOnIsNullAndDueOnBefore(LocalDate date);

    long countByReturnedOnIsNotNull();

    long countByBookIdAndReturnedOnIsNull(Long bookId);

    long countByUserIdAndReturnedOnIsNull(Long userId);

    @Query("select l.user.id, count(l) from Loan l where l.returnedOn is null group by l.user.id")
    List<Object[]> countActiveLoansByUser();
}
