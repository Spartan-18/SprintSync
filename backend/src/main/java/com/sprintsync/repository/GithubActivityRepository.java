package com.sprintsync.repository;

import com.sprintsync.model.GithubActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GithubActivityRepository extends JpaRepository<GithubActivity, Long> {
    boolean existsByTeamIdAndRef(Long teamId, String ref);
    List<GithubActivity> findByTeamId(Long teamId);
    List<GithubActivity> findByUserId(Long userId);
    List<GithubActivity> findByUserIsNullAndAuthorLoginIgnoreCase(String authorLogin);
}
