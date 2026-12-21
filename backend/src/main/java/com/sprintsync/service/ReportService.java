package com.sprintsync.service;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.*;
import com.sprintsync.repository.GithubActivityRepository;
import com.sprintsync.repository.SprintRepository;
import com.sprintsync.repository.TaskHistoryRepository;
import com.sprintsync.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {
    /** Weight of story points vs. GitHub activity in the contribution score. */
    private static final double POINTS_WEIGHT = 0.6;
    private static final double CODE_WEIGHT = 0.4;

    private final SprintRepository sprints;
    private final TaskRepository tasks;
    private final TaskHistoryRepository history;
    private final GithubActivityRepository activity;
    private final AccessService access;

    public BurndownResponse burndown(Long sprintId, User current) {
        Sprint sprint = sprints.findById(sprintId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Sprint not found"));
        access.requireRead(sprint.getTeam().getId(), current);

        List<Task> sprintTasks = tasks.findBySprintId(sprintId);
        int total = sprintTasks.stream().mapToInt(Task::getStoryPoints).sum();
        long span = ChronoUnit.DAYS.between(sprint.getStartDate(), sprint.getEndDate());
        LocalDate today = LocalDate.now();

        List<BurndownPoint> points = new ArrayList<>();
        for (int i = 0; i <= span; i++) {
            LocalDate day = sprint.getStartDate().plusDays(i);
            double ideal = span == 0 ? 0 : total * (1.0 - (double) i / span);
            Integer actual = null;
            if (!day.isAfter(today)) {
                int done = sprintTasks.stream()
                        .filter(t -> t.getStatus() == TaskStatus.DONE && t.getCompletedAt() != null
                                && !t.getCompletedAt().toLocalDate().isAfter(day))
                        .mapToInt(Task::getStoryPoints).sum();
                actual = total - done;
            }
            points.add(new BurndownPoint(day, Math.round(ideal * 10) / 10.0, actual));
        }
        return new BurndownResponse(sprint.getId(), sprint.getName(), total, points);
    }

    public List<VelocityEntry> velocity(Long teamId, User current) {
        access.requireRead(teamId, current);
        return sprints.findByTeamIdOrderByStartDateAsc(teamId).stream().map(s -> {
            List<Task> list = tasks.findBySprintId(s.getId());
            int committed = list.stream().mapToInt(Task::getStoryPoints).sum();
            int completed = list.stream().filter(t -> t.getStatus() == TaskStatus.DONE)
                    .mapToInt(Task::getStoryPoints).sum();
            return new VelocityEntry(s.getId(), s.getName(), committed, completed);
        }).toList();
    }

    /**
     * Per-member contribution. The score blends each member's share of completed story points (60%)
     * with their share of linked GitHub commits and pull requests (40%). If a team has no GitHub
     * data yet, the score is based on story points alone, and vice versa.
     */
    public List<ContributionDto> contributions(Long teamId, User current) {
        Team team = access.requireRead(teamId, current);
        List<Task> teamTasks = tasks.findByTeamIdOrderByCreatedAtDesc(teamId);
        List<GithubActivity> gh = activity.findByTeamId(teamId);

        int totalPoints = teamTasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE && t.getAssignee() != null)
                .mapToInt(Task::getStoryPoints).sum();
        long totalCode = gh.stream().filter(a -> a.getUser() != null).count();

        return team.getMembers().stream()
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .map(m -> {
                    List<Task> mine = teamTasks.stream()
                            .filter(t -> t.getAssignee() != null && t.getAssignee().getId().equals(m.getId())).toList();
                    List<Task> done = mine.stream().filter(t -> t.getStatus() == TaskStatus.DONE).toList();
                    int points = done.stream().mapToInt(Task::getStoryPoints).sum();
                    long commits = gh.stream().filter(a -> a.getType() == ActivityType.COMMIT && isUser(a, m)).count();
                    long prs = gh.stream().filter(a -> a.getType() == ActivityType.PULL_REQUEST && isUser(a, m)).count();

                    double pointsShare = totalPoints == 0 ? 0 : (double) points / totalPoints;
                    double codeShare = totalCode == 0 ? 0 : (double) (commits + prs) / totalCode;
                    double score;
                    if (totalPoints > 0 && totalCode > 0) score = POINTS_WEIGHT * pointsShare + CODE_WEIGHT * codeShare;
                    else if (totalPoints > 0) score = pointsShare;
                    else score = codeShare;

                    return new ContributionDto(UserDto.from(m), mine.size(), done.size(), points,
                            (int) commits, (int) prs, Math.round(score * 1000) / 10.0);
                }).toList();
    }

    public List<ActivityDto> recentActivity(Long teamId, User current) {
        access.requireRead(teamId, current);
        return history.findTop20ByTaskTeamIdOrderByChangedAtDesc(teamId).stream()
                .map(h -> new ActivityDto(h.getTask().getTitle(),
                        h.getChangedBy() == null ? "Unknown" : h.getChangedBy().getName(),
                        h.getFromStatus(), h.getToStatus(), h.getChangedAt()))
                .toList();
    }

    private static boolean isUser(GithubActivity a, User m) {
        return a.getUser() != null && Objects.equals(a.getUser().getId(), m.getId());
    }
}
