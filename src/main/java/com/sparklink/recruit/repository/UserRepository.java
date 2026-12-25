package com.sparklink.recruit.repository;

import com.sparklink.recruit.domain.Role;
import com.sparklink.recruit.domain.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRole(Role role);

    @Query("select u from User u left join fetch u.club where u.username = :username")
    Optional<User> findWithClubByUsername(@Param("username") String username);
}
