package com.sprintsync.service;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.Sprint;
import com.sprintsync.model.SprintStatus;
import com.sprintsync.model.Team;
import com.sprintsync.model.User;
import com.sprintsync.repository.SprintRepository;
import com.sprintsync.repository.TaskRepository;
import com.sprintsync.repository.PeerEvaluationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SprintService {
    private static final int MAX_SPRINT_DAYS = 90;

    private final SprintRepository sprints;
    private final AccessService access;
    private final TaskRepository tasks;
    private final PeerEvaluationRepository peerEvaluations;

    @Transactional
    public SprintDto create(Long teamId, SprintRequest req, User current) {
        Team team = access.requireWrite(teamId, current);
        long days = ChronoUnit.DAYS.between(req.startDate(), req.endDate());
        if (days < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "End date must be on or after the start date");
        }
        if (days > MAX_SPRINT_DAYS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A sprint can last at most " + MAX_SPRINT_DAYS + " days");
        }
        Sprint sprint = Sprint.builder()
                .team(team)
                .name(req.name().trim())
                .goal(req.goal())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .status(SprintStatus.PLANNED)
                .build();
        return SprintDto.from(sprints.save(sprint));
    }

    @Transactional(readOnly = true)
    public List<SprintDto> list(Long teamId, User current) {
        access.requireRead(teamId, current);
        return sprints.findByTeamIdOrderByStartDateAsc(teamId).stream().map(SprintDto::from).toList();
    }

    @Transactional
    public SprintDto updateStatus(Long sprintId, SprintStatus status, User current) {
        Sprint sprint = sprints.findById(sprintId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Sprint not found"));
        access.requireWrite(sprint.getTeam().getId(), current);
        if (status == SprintStatus.ACTIVE && sprint.getStatus() != SprintStatus.ACTIVE
                && sprints.existsByTeamIdAndStatus(sprint.getTeam().getId(), SprintStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.CONFLICT, "Another sprint is already active. Complete it first.");
        }
        sprint.setStatus(status);
        return SprintDto.from(sprints.save(sprint));
    }

    @Transactional
    public void delete(Long sprintId, User current) {
        Sprint sprint = sprints.findById(sprintId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Sprint not found"));
        access.requireWrite(sprint.getTeam().getId(), current);
        var sprintTasks = tasks.findBySprintId(sprintId);
        sprintTasks.forEach(task -> task.setSprint(null));
        tasks.saveAll(sprintTasks);
        peerEvaluations.deleteAllBySprintId(sprintId);
        sprints.delete(sprint);
    }
}
