package com.sprintsync.controller;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.model.User;
import com.sprintsync.service.GithubService;
import com.sprintsync.service.TeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {
    private final TeamService teams;
    private final GithubService github;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamDto create(@Valid @RequestBody TeamRequest req, @AuthenticationPrincipal User user) {
        return teams.create(req, user);
    }

    @PostMapping("/join")
    public TeamDto join(@Valid @RequestBody JoinRequest req, @AuthenticationPrincipal User user) {
        return teams.join(req.joinCode(), user);
    }

    @GetMapping
    public List<TeamDto> list(@AuthenticationPrincipal User user) {
        return teams.list(user);
    }

    @GetMapping("/{teamId}")
    public TeamDto get(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return teams.get(teamId, user);
    }

    @PutMapping("/{teamId}/github")
    public TeamDto linkRepo(@PathVariable Long teamId, @Valid @RequestBody GithubRepoRequest req,
                            @AuthenticationPrincipal User user) {
        return teams.updateGithubRepo(teamId, req.githubRepo(), user);
    }

    @PostMapping("/{teamId}/github/sync")
    public SyncResult sync(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return github.syncForUser(teamId, user);
    }
}
