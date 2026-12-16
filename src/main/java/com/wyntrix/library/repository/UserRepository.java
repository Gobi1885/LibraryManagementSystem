package com.wyntrix.library.repository;

import com.wyntrix.library.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            select u from User u
            where u.retiredOn is null
              and (:q = ''
                or lower(u.name) like lower(concat('%', :q, '%'))
                or lower(u.email) like lower(concat('%', :q, '%'))
                or lower(coalesce(u.phone, '')) like lower(concat('%', :q, '%')))
            order by u.name asc, u.id asc
            """,
            countQuery = """
            select count(u) from User u
            where u.retiredOn is null
              and (:q = ''
                or lower(u.name) like lower(concat('%', :q, '%'))
                or lower(u.email) like lower(concat('%', :q, '%'))
                or lower(coalesce(u.phone, '')) like lower(concat('%', :q, '%')))
            """)
    Page<User> search(@Param("q") String q, Pageable pageable);

    long countByRetiredOnIsNull();
}
