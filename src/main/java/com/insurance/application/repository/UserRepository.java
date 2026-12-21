package com.insurance.application.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    /** Loads the user together with roles in one query (open-in-view is disabled, so lazy loading would fail later). */
    @EntityGraph(attributePaths = "roles")
    Optional<User> findByUsername(String username);

    long countByEnabledTrueAndRoles_Name(String roleName);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "roles")
    List<User> findAllByOrderByUsername();

    @EntityGraph(attributePaths = "roles")
    List<User> findByEnabledTrueOrderByFullName();
}
