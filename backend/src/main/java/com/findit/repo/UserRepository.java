package com.findit.repo;

import com.findit.model.Role;
import com.findit.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRole(Role role);
    long countByEnabledTrue();
    List<User> findByRole(Role role);
    List<User> findAllByOrderByCreatedAtDesc();
}
