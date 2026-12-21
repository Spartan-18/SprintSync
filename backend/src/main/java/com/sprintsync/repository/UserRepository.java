package com.sprintsync.repository;

import com.sprintsync.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    Optional<User> findByGithubUsernameIgnoreCase(String githubUsername);
    boolean existsByGithubUsernameIgnoreCase(String githubUsername);
    boolean existsByGithubUsernameIgnoreCaseAndIdNot(String githubUsername, Long id);
}
