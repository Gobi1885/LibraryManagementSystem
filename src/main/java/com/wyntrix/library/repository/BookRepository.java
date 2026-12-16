package com.wyntrix.library.repository;

import com.wyntrix.library.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbnIgnoreCase(String isbn);

    boolean existsByIsbnIgnoreCaseAndIdNot(String isbn, Long id);

    @Query("""
            select b from Book b
            where (:q = ''
                or lower(b.title) like lower(concat('%', :q, '%'))
                or lower(b.author) like lower(concat('%', :q, '%'))
                or lower(b.isbn) like lower(concat('%', :q, '%'))
                or lower(coalesce(b.category, '')) like lower(concat('%', :q, '%')))
              and (:category = '' or lower(coalesce(b.category, '')) = lower(:category))
            order by b.title asc
            """)
    List<Book> search(@Param("q") String q, @Param("category") String category);

    @Query("select distinct b.category from Book b where b.category is not null and b.category <> '' order by b.category asc")
    List<String> findCategories();

    @Query("select coalesce(sum(b.totalCopies), 0) from Book b")
    long sumTotalCopies();

    @Query("select coalesce(sum(b.availableCopies), 0) from Book b")
    long sumAvailableCopies();
}
