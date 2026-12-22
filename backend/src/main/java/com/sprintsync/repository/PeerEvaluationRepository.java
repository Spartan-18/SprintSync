package com.sprintsync.repository;

import com.sprintsync.model.PeerEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PeerEvaluationRepository extends JpaRepository<PeerEvaluation, Long> {
    List<PeerEvaluation> findBySprintId(Long sprintId);
    Optional<PeerEvaluation> findBySprintIdAndRaterIdAndRateeId(Long sprintId, Long raterId, Long rateeId);
    void deleteAllBySprintId(Long sprintId);
}
