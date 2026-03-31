package com.social.network.domain.repository;

import com.social.network.domain.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    Page<User> findByIdNot(Long excludedUserId, Pageable pageable);

    @Query("""
            SELECT u FROM User u
            WHERE u.id <> :excludedUserId
              AND (
               LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            """)
        Page<User> searchByNameOrUsernamePaged(@Param("search") String search, @Param("excludedUserId") Long excludedUserId, Pageable pageable);

        @Query("""
            SELECT u FROM User u
            WHERE LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
            ORDER BY u.fullName ASC
            """)
        List<User> searchByNameOrUsername(@Param("search") String search);
}
