package com.sprintsync.repository;

import com.sprintsync.model.Sprint;
import com.sprintsync.model.SprintStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SprintRepository extends JpaRepository<Sprint, Long> {
    List<Sprint> findByTeamIdOrderByStartDateAsc(Long teamId);
    boolean existsByTeamIdAndStatus(Long teamId, SprintStatus status);
}
