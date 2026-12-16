package com.wyntrix.library.repository;

import com.wyntrix.library.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("""
            select u from User u
            where (:q = ''
                or lower(u.name) like lower(concat('%', :q, '%'))
                or lower(u.email) like lower(concat('%', :q, '%'))
                or lower(coalesce(u.phone, '')) like lower(concat('%', :q, '%')))
            order by u.name asc
            """)
    List<User> search(@Param("q") String q);
}
