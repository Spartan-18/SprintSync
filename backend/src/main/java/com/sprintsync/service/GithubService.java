package com.sprintsync.service;

import com.sprintsync.dto.Dtos.SyncResult;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.ActivityType;
import com.sprintsync.model.GithubActivity;
import com.sprintsync.model.Team;
import com.sprintsync.model.User;
import com.sprintsync.repository.GithubActivityRepository;
import com.sprintsync.repository.TeamRepository;
import com.sprintsync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

/** Pulls commits and pull requests of a team's linked GitHub repository. */
@Service
@RequiredArgsConstructor
public class GithubService {
    private static final Logger log = LoggerFactory.getLogger(GithubService.class);
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST_OF_MAPS = new ParameterizedTypeReference<>() {};

    private final TeamRepository teams;
    private final UserRepository users;
    private final GithubActivityRepository activity;
    private final AccessService access;

    @Value("${app.github-token:}")
    private String token;

    @Transactional
    public SyncResult syncForUser(Long teamId, User current) {
        return sync(access.requireWrite(teamId, current));
    }

    /** Hourly background sync for every team that has a linked repository. */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void syncAll() {
        for (Team team : teams.findAll()) {
            if (team.getGithubRepo() == null || team.getGithubRepo().isBlank()) continue;
            try {
                sync(team);
            } catch (Exception e) {
                log.warn("GitHub sync failed for team {}: {}", team.getId(), e.getMessage());
            }
        }
    }

    private SyncResult sync(Team team) {
        String repo = team.getGithubRepo();
        if (repo == null || repo.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Link a GitHub repository to this team first");
        }
        String[] parts = repo.split("/");
        try {
            int commits = syncCommits(team, parts[0], parts[1]);
            int prs = syncPullRequests(team, parts[0], parts[1]);
            return new SyncResult(commits, prs);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "GitHub could not find " + repo + ". Check the name, or add a GITHUB_TOKEN if the repo is private.");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GitHub responded with status " + e.getStatusCode().value());
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not reach GitHub");
        }
    }

    @SuppressWarnings("unchecked")
    private int syncCommits(Team team, String owner, String name) {
        List<Map<String, Object>> items = client().get()
                .uri("/repos/{owner}/{name}/commits?per_page=100", owner, name)
                .retrieve().body(LIST_OF_MAPS);
        int added = 0;
        if (items == null) return 0;
        for (Map<String, Object> item : items) {
            String sha = (String) item.get("sha");
            if (sha == null || activity.existsByTeamIdAndRef(team.getId(), sha)) continue;
            Map<String, Object> commit = (Map<String, Object>) item.get("commit");
            Map<String, Object> author = (Map<String, Object>) commit.get("author");
            Map<String, Object> ghUser = (Map<String, Object>) item.get("author");
            String login = ghUser == null ? null : (String) ghUser.get("login");
            activity.save(GithubActivity.builder()
                    .team(team).user(matchMember(team, login)).authorLogin(login)
                    .type(ActivityType.COMMIT).ref(sha)
                    .message(firstLine((String) commit.get("message")))
                    .activityDate(parseDate((String) author.get("date")))
                    .build());
            added++;
        }
        return added;
    }

    @SuppressWarnings("unchecked")
    private int syncPullRequests(Team team, String owner, String name) {
        List<Map<String, Object>> items = client().get()
                .uri("/repos/{owner}/{name}/pulls?state=all&per_page=100", owner, name)
                .retrieve().body(LIST_OF_MAPS);
        int added = 0;
        if (items == null) return 0;
        for (Map<String, Object> item : items) {
            String ref = "pr-" + item.get("number");
            if (activity.existsByTeamIdAndRef(team.getId(), ref)) continue;
            Map<String, Object> ghUser = (Map<String, Object>) item.get("user");
            String login = ghUser == null ? null : (String) ghUser.get("login");
            activity.save(GithubActivity.builder()
                    .team(team).user(matchMember(team, login)).authorLogin(login)
                    .type(ActivityType.PULL_REQUEST).ref(ref)
                    .message(firstLine((String) item.get("title")))
                    .activityDate(parseDate((String) item.get("created_at")))
                    .build());
            added++;
        }
        return added;
    }

    private User matchMember(Team team, String login) {
        if (login == null) return null;
        return users.findByGithubUsernameIgnoreCase(login)
                .filter(u -> team.getMembers().stream().anyMatch(m -> m.getId().equals(u.getId())))
                .orElse(null);
    }

    private RestClient client() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28");
        if (token != null && !token.isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + token);
        }
        return builder.build();
    }

    private static LocalDateTime parseDate(String iso) {
        return iso == null ? null : LocalDateTime.ofInstant(Instant.parse(iso), ZoneOffset.UTC);
    }

    private static String firstLine(String text) {
        if (text == null) return null;
        String line = text.split("\\R", 2)[0];
        return line.length() > 500 ? line.substring(0, 500) : line;
    }
}
