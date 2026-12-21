package com.sprintsync.service;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.*;
import com.sprintsync.repository.GithubActivityRepository;
import com.sprintsync.repository.SprintRepository;
import com.sprintsync.repository.TaskHistoryRepository;
import com.sprintsync.repository.TaskRepository;
import com.sprintsync.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final TeamRepository teams;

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

    public TeamReport report(Long teamId, User current) {
        Team team = access.requireRead(teamId, current);
        List<Task> allTasks = tasks.findByTeamIdOrderByCreatedAtDesc(teamId);
        List<Sprint> allSprints = sprints.findByTeamIdOrderByStartDateAsc(teamId);
        List<GithubActivity> gh = activity.findByTeamId(teamId);
        List<User> members = team.getMembers().stream()
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        int teamPoints = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE && t.getAssignee() != null)
                .mapToInt(Task::getStoryPoints).sum();
        long codeCount = gh.stream().filter(a -> a.getUser() != null).count();
        List<MemberReport> memberReports = members.stream().map(m -> {
            List<Task> mine = allTasks.stream().filter(t -> t.getAssignee() != null && t.getAssignee().getId().equals(m.getId())).toList();
            List<Task> done = mine.stream().filter(t -> t.getStatus() == TaskStatus.DONE).toList();
            int points = done.stream().mapToInt(Task::getStoryPoints).sum();
            List<GithubActivity> myGh = gh.stream().filter(a -> isUser(a, m)).toList();
            int commits = (int) myGh.stream().filter(a -> a.getType() == ActivityType.COMMIT).count();
            int prs = (int) myGh.stream().filter(a -> a.getType() == ActivityType.PULL_REQUEST).count();
            long activeDays = myGh.stream().filter(a -> a.getActivityDate() != null).map(a -> a.getActivityDate().toLocalDate()).distinct().count();
            double pointsShare = teamPoints == 0 ? 0 : (double) points / teamPoints;
            double codeShare = codeCount == 0 ? 0 : (double) myGh.size() / codeCount;
            double score = teamPoints > 0 && codeCount > 0 ? POINTS_WEIGHT * pointsShare + CODE_WEIGHT * codeShare
                    : teamPoints > 0 ? pointsShare : codeShare;
            double fair = members.isEmpty() ? 0 : 100.0 / members.size();
            double share = Math.round(pointsShare * 1000) / 10.0;
            double averageDays = done.stream().filter(t -> t.getCompletedAt() != null)
                    .mapToLong(t -> ChronoUnit.SECONDS.between(t.getCreatedAt(), t.getCompletedAt())).average().orElse(0) / 86400.0;
            List<String> flags = new ArrayList<>();
            if (myGh.isEmpty()) flags.add("No linked GitHub activity");
            if (members.size() > 1 && share < fair * 0.5) flags.add("Work share is far below fair share");
            boolean lateWork = done.stream().anyMatch(t -> t.getSprint() != null && t.getCompletedAt() != null
                    && ChronoUnit.DAYS.between(t.getSprint().getStartDate(), t.getSprint().getEndDate()) > 0
                    && !t.getCompletedAt().toLocalDate().isBefore(t.getSprint().getEndDate().minusDays(
                    Math.max(1, (long) Math.ceil(ChronoUnit.DAYS.between(t.getSprint().getStartDate(), t.getSprint().getEndDate()) * 0.2)))));
            if (lateWork) flags.add("Some work completed in the final days of a sprint");
            List<ReportTask> taskEvidence = done.stream().filter(t -> t.getCompletedAt() != null)
                    .sorted(Comparator.comparing(Task::getCompletedAt).reversed())
                    .map(t -> new ReportTask(t.getTitle(), t.getStoryPoints(), t.getCompletedAt())).toList();
            List<ReportEvidence> ghEvidence = myGh.stream().filter(a -> a.getActivityDate() != null)
                    .sorted(Comparator.comparing(GithubActivity::getActivityDate).reversed()).limit(20)
                    .map(a -> new ReportEvidence(a.getType().name(), a.getMessage(), a.getActivityDate())).toList();
            return new MemberReport(UserDto.from(m), mine.size(), done.size(), mine.isEmpty() ? 0 : Math.round(1000.0 * done.size() / mine.size()) / 10.0,
                    points, commits, prs, (int) activeDays, share, Math.round(fair * 10) / 10.0,
                    Math.round((share - fair) * 10) / 10.0, Math.round(score * 1000) / 10.0, Math.round(averageDays * 10) / 10.0,
                    flags, taskEvidence, ghEvidence);
        }).toList();
        int committed = allTasks.stream().filter(t -> t.getSprint() != null).mapToInt(Task::getStoryPoints).sum();
        int completed = allTasks.stream().filter(t -> t.getSprint() != null && t.getStatus() == TaskStatus.DONE).mapToInt(Task::getStoryPoints).sum();
        List<Sprint> finished = allSprints.stream().filter(s -> s.getStatus() == SprintStatus.COMPLETED).toList();
        List<SprintMemberPoints> breakdown = allSprints.stream().map(s -> new SprintMemberPoints(s.getName(), members.stream().map(m -> allTasks.stream()
                .filter(t -> t.getSprint() != null && t.getSprint().getId().equals(s.getId()) && t.getStatus() == TaskStatus.DONE
                        && t.getAssignee() != null && t.getAssignee().getId().equals(m.getId())).mapToInt(Task::getStoryPoints).sum()).toList())).toList();
        LocalDate start = allSprints.stream().map(Sprint::getStartDate).min(LocalDate::compareTo).orElse(null);
        LocalDate end = allSprints.stream().map(Sprint::getEndDate).max(LocalDate::compareTo).orElse(null);
        return new TeamReport(team.getId(), team.getName(), team.getGithubRepo(), LocalDate.now(), start, end, committed, completed,
                committed == 0 ? 0 : Math.round(1000.0 * completed / committed) / 10.0, finished.size(), memberReports,
                members.stream().map(User::getName).toList(), breakdown,
                "Contribution score: 60% share of completed story points + 40% share of linked commits and pull requests. If either source has no team data, the other source is used alone.");
    }

    public List<FacultyTeamOverview> facultyOverview(User current) {
        if (current.getRole() != Role.FACULTY) throw new ApiException(HttpStatus.FORBIDDEN, "Faculty access required");
        return teams.findAllWithMembers().stream().map(team -> {
            TeamReport report = report(team.getId(), current);
            List<VelocityEntry> velocity = velocity(team.getId(), current);
            List<Double> finishedVelocity = sprints.findByTeamIdOrderByStartDateAsc(team.getId()).stream()
                    .filter(s -> s.getStatus() == SprintStatus.COMPLETED).map(s -> velocity.stream().filter(v -> v.sprintId().equals(s.getId())).mapToDouble(VelocityEntry::completedPoints).findFirst().orElse(0)).toList();
            double latest = finishedVelocity.isEmpty() ? 0 : finishedVelocity.get(finishedVelocity.size() - 1);
            double previous = finishedVelocity.size() < 2 ? 0 : finishedVelocity.get(finishedVelocity.size() - 2);
            return new FacultyTeamOverview(team.getId(), team.getName(), report.completionRate(), latest, previous,
                    (int) report.members().stream().mapToLong(m -> m.flags().size()).sum());
        }).toList();
    }

    private static boolean isUser(GithubActivity a, User m) {
        return a.getUser() != null && Objects.equals(a.getUser().getId(), m.getId());
    }
}
