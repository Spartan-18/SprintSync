package com.sprintsync.dto;

import com.sprintsync.model.*;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** All request/response shapes of the REST API in one place. */
public final class Dtos {
    private Dtos() {}

    /** Empty, or a valid GitHub username (letters, digits, single hyphens inside, max 39 chars). */
    public static final String GITHUB_USERNAME = "^$|^[A-Za-z0-9](?:[A-Za-z0-9-]{0,38})$";

    // ----- auth -----
    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, message = "must be at least 8 characters") String password,
            @NotNull Role role,
            @Pattern(regexp = GITHUB_USERNAME, message = "must be a valid GitHub username, without @ or a URL") String githubUsername) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    public record UserDto(Long id, String name, String email, Role role, String githubUsername) {
        public static UserDto from(User u) {
            return u == null ? null : new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.getGithubUsername());
        }
    }

    public record AuthResponse(String token, UserDto user) {}

    public record ProfileRequest(
            @NotBlank String name,
            @Pattern(regexp = GITHUB_USERNAME, message = "must be a valid GitHub username, without @ or a URL") String githubUsername) {}

    // ----- teams -----
    public record TeamRequest(
            @NotBlank String name,
            String description,
            @Pattern(regexp = "^$|^[\\w.-]+/[\\w.-]+$", message = "must look like owner/repository") String githubRepo) {}

    public record JoinRequest(@NotBlank String joinCode) {}

    public record GithubRepoRequest(
            @Pattern(regexp = "^$|^[\\w.-]+/[\\w.-]+$", message = "must look like owner/repository") String githubRepo) {}

    public record TeamDto(Long id, String name, String description, String githubRepo, String joinCode, List<UserDto> members) {
        public static TeamDto from(Team t) {
            List<UserDto> members = t.getMembers().stream()
                    .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                    .map(UserDto::from).toList();
            return new TeamDto(t.getId(), t.getName(), t.getDescription(), t.getGithubRepo(), t.getJoinCode(), members);
        }
    }

    // ----- sprints -----
    public record SprintRequest(
            @NotBlank String name,
            String goal,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate) {}

    public record SprintStatusRequest(@NotNull SprintStatus status) {}

    public record SprintDto(Long id, Long teamId, String name, String goal, LocalDate startDate, LocalDate endDate, SprintStatus status) {
        public static SprintDto from(Sprint s) {
            return new SprintDto(s.getId(), s.getTeam().getId(), s.getName(), s.getGoal(), s.getStartDate(), s.getEndDate(), s.getStatus());
        }
    }

    // ----- tasks -----
    public record TaskRequest(
            @NotBlank String title,
            String description,
            Priority priority,
            @Min(0) @Max(100) Integer storyPoints,
            Long sprintId,
            Long assigneeId) {}

    public record TaskStatusRequest(@NotNull TaskStatus status) {}

    public record TaskDto(Long id, Long teamId, Long sprintId, String title, String description, TaskStatus status,
                          Priority priority, int storyPoints, UserDto assignee, LocalDateTime createdAt, LocalDateTime completedAt) {
        public static TaskDto from(Task t) {
            return new TaskDto(t.getId(), t.getTeam().getId(), t.getSprint() == null ? null : t.getSprint().getId(),
                    t.getTitle(), t.getDescription(), t.getStatus(), t.getPriority(), t.getStoryPoints(),
                    UserDto.from(t.getAssignee()), t.getCreatedAt(), t.getCompletedAt());
        }
    }

    // ----- reports -----
    public record BurndownPoint(LocalDate date, double ideal, Integer actual) {}

    public record BurndownResponse(Long sprintId, String sprintName, int totalPoints, List<BurndownPoint> points) {}

    public record VelocityEntry(Long sprintId, String sprintName, int committedPoints, int completedPoints) {}

    public record ContributionDto(UserDto user, int tasksAssigned, int tasksCompleted, int pointsCompleted,
                                  int commits, int pullRequests, double contributionPercent) {}

    public record ReportTask(String title, int points, LocalDateTime completedAt) {}
    public record ReportEvidence(String type, String message, LocalDateTime activityDate) {}
    public record MemberReport(UserDto user, int tasksAssigned, int tasksCompleted, double taskCompletionRate,
                               int pointsCompleted, int commits, int pullRequests, int activeDays,
                               double workSharePercent, double fairSharePercent, double shareDifferencePercent,
                               double contributionPercent, double averageCompletionDays, List<String> flags,
                               List<ReportTask> completedTasks, List<ReportEvidence> recentEvidence) {}
    public record SprintMemberPoints(String sprintName, List<Integer> pointsByMember) {}
    public record TeamReport(Long teamId, String teamName, String githubRepo, LocalDate reportDate,
                             LocalDate periodStart, LocalDate periodEnd, int committedPoints, int completedPoints,
                             double completionRate, int finishedSprints, List<MemberReport> members,
                             List<String> memberNames, List<SprintMemberPoints> sprintBreakdown, String methodNote) {}
    public record FacultyTeamOverview(Long teamId, String teamName, double completionRate,
                                      double latestVelocity, double previousVelocity, int flagCount) {}

    public record ActivityDto(String taskTitle, String changedBy, TaskStatus fromStatus, TaskStatus toStatus, LocalDateTime changedAt) {}

    public record SyncResult(int newCommits, int newPullRequests) {}
}
