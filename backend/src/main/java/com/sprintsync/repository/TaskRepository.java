package com.sprintsync.repository;

import com.sprintsync.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByTeamIdOrderByCreatedAtDesc(Long teamId);
    List<Task> findBySprintId(Long sprintId);
}
