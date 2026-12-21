package com.sprintsync.service;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.*;
import com.sprintsync.repository.SprintRepository;
import com.sprintsync.repository.TaskHistoryRepository;
import com.sprintsync.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskRepository tasks;
    private final TaskHistoryRepository history;
    private final SprintRepository sprints;
    private final AccessService access;

    @Transactional
    public TaskDto create(Long teamId, TaskRequest req, User current) {
        Team team = access.requireWrite(teamId, current);
        Task task = Task.builder()
                .team(team)
                .title(req.title().trim())
                .description(req.description())
                .status(TaskStatus.TODO)
                .priority(req.priority() == null ? Priority.MEDIUM : req.priority())
                .storyPoints(req.storyPoints() == null ? 1 : req.storyPoints())
                .createdAt(LocalDateTime.now())
                .build();
        applyRelations(task, team, req);
        return TaskDto.from(tasks.save(task));
    }

    @Transactional(readOnly = true)
    public List<TaskDto> list(Long teamId, Long sprintId, User current) {
        access.requireRead(teamId, current);
        List<Task> result = sprintId == null
                ? tasks.findByTeamIdOrderByCreatedAtDesc(teamId)
                : tasks.findBySprintId(sprintId).stream().filter(t -> t.getTeam().getId().equals(teamId)).toList();
        return result.stream().map(TaskDto::from).toList();
    }

    @Transactional
    public TaskDto update(Long taskId, TaskRequest req, User current) {
        Task task = find(taskId);
        Team team = access.requireWrite(task.getTeam().getId(), current);
        task.setTitle(req.title().trim());
        task.setDescription(req.description());
        if (req.priority() != null) task.setPriority(req.priority());
        if (req.storyPoints() != null) task.setStoryPoints(req.storyPoints());
        applyRelations(task, team, req);
        return TaskDto.from(tasks.save(task));
    }

    @Transactional
    public TaskDto updateStatus(Long taskId, TaskStatus newStatus, User current) {
        Task task = find(taskId);
        access.requireWrite(task.getTeam().getId(), current);
        TaskStatus old = task.getStatus();
        if (old == newStatus) {
            return TaskDto.from(task);
        }
        task.setStatus(newStatus);
        if (newStatus == TaskStatus.DONE) {
            task.setCompletedAt(LocalDateTime.now());
        } else if (old == TaskStatus.DONE) {
            task.setCompletedAt(null);
        }
        history.save(TaskHistory.builder()
                .task(task).changedBy(current).fromStatus(old).toStatus(newStatus)
                .changedAt(LocalDateTime.now()).build());
        return TaskDto.from(tasks.save(task));
    }

    @Transactional
    public void delete(Long taskId, User current) {
        Task task = find(taskId);
        access.requireWrite(task.getTeam().getId(), current);
        tasks.delete(task);
    }

    private Task find(Long id) {
        return tasks.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Task not found"));
    }

    /** Sets sprint and assignee, making sure both belong to the task's team. */
    private void applyRelations(Task task, Team team, TaskRequest req) {
        if (req.sprintId() == null) {
            task.setSprint(null);
        } else {
            Sprint sprint = sprints.findById(req.sprintId())
                    .filter(s -> s.getTeam().getId().equals(team.getId()))
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Sprint does not belong to this team"));
            task.setSprint(sprint);
        }
        if (req.assigneeId() == null) {
            task.setAssignee(null);
        } else {
            User assignee = team.getMembers().stream()
                    .filter(m -> m.getId().equals(req.assigneeId()))
                    .findFirst()
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Assignee is not a member of this team"));
            task.setAssignee(assignee);
        }
    }
}
