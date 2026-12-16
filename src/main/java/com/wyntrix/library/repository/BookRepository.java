package com.wyntrix.library.repository;

import com.wyntrix.library.domain.Book;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbnIgnoreCase(String isbn);

    boolean existsByIsbnIgnoreCaseAndIdNot(String isbn, Long id);

    /**
     * Reads the book and locks the row until the transaction ends. Two requests
     * that touch the same book (borrow, return, edit, retire) wait for each other
     * instead of both reading the same free-copy count.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id = :id")
    Optional<Book> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            select b from Book b
            where b.retiredOn is null
              and (:q = ''
                or lower(b.title) like lower(concat('%', :q, '%'))
                or lower(b.author) like lower(concat('%', :q, '%'))
                or lower(b.isbn) like lower(concat('%', :q, '%'))
                or lower(coalesce(b.category, '')) like lower(concat('%', :q, '%')))
              and (:category = '' or lower(coalesce(b.category, '')) = lower(:category))
              and (:availability = 'all'
                or (:availability = 'available' and b.availableCopies > 0)
                or (:availability = 'unavailable' and b.availableCopies <= 0))
            order by b.title asc, b.id asc
            """,
            countQuery = """
            select count(b) from Book b
            where b.retiredOn is null
              and (:q = ''
                or lower(b.title) like lower(concat('%', :q, '%'))
                or lower(b.author) like lower(concat('%', :q, '%'))
                or lower(b.isbn) like lower(concat('%', :q, '%'))
                or lower(coalesce(b.category, '')) like lower(concat('%', :q, '%')))
              and (:category = '' or lower(coalesce(b.category, '')) = lower(:category))
              and (:availability = 'all'
                or (:availability = 'available' and b.availableCopies > 0)
                or (:availability = 'unavailable' and b.availableCopies <= 0))
            """)
    Page<Book> search(@Param("q") String q,
                      @Param("category") String category,
                      @Param("availability") String availability,
                      Pageable pageable);

    @Query("select distinct b.category from Book b where b.category is not null and b.category <> '' and b.retiredOn is null order by b.category asc")
    List<String> findCategories();

    long countByRetiredOnIsNull();

    @Query("select coalesce(sum(b.totalCopies), 0) from Book b where b.retiredOn is null")
    long sumTotalCopies();

    @Query("select coalesce(sum(b.availableCopies), 0) from Book b where b.retiredOn is null")
    long sumAvailableCopies();
}
