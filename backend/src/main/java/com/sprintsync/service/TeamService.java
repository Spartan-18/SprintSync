package com.sprintsync.service;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.Role;
import com.sprintsync.model.Team;
import com.sprintsync.model.User;
import com.sprintsync.repository.TeamRepository;
import com.sprintsync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamService {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TeamRepository teams;
    private final UserRepository users;
    private final AccessService access;

    @Transactional
    public TeamDto create(TeamRequest req, User current) {
        if (current.getRole() == Role.FACULTY) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Faculty accounts are read-only");
        }
        User creator = users.findById(current.getId()).orElseThrow();
        Team team = Team.builder()
                .name(req.name().trim())
                .description(req.description())
                .githubRepo(blankToNull(req.githubRepo()))
                .joinCode(newJoinCode())
                .createdBy(creator)
                .build();
        team.getMembers().add(creator);
        return TeamDto.from(teams.save(team));
    }

    @Transactional
    public TeamDto join(String joinCode, User current) {
        if (current.getRole() == Role.FACULTY) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Faculty accounts can view teams but not join them");
        }
        Team team = teams.findByJoinCode(joinCode.trim().toUpperCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No team found for this join code"));
        User user = users.findById(current.getId()).orElseThrow();
        team.getMembers().add(user);
        return TeamDto.from(teams.save(team));
    }

    @Transactional(readOnly = true)
    public List<TeamDto> list(User current) {
        List<Team> result = current.getRole() == Role.FACULTY ? teams.findAll() : teams.findByMemberId(current.getId());
        return result.stream().map(TeamDto::from).toList();
    }

    @Transactional(readOnly = true)
    public TeamDto get(Long teamId, User current) {
        return TeamDto.from(access.requireRead(teamId, current));
    }

    @Transactional
    public TeamDto updateGithubRepo(Long teamId, String repo, User current) {
        Team team = access.requireWrite(teamId, current);
        team.setGithubRepo(blankToNull(repo));
        return TeamDto.from(teams.save(team));
    }

    private String newJoinCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (teams.existsByJoinCode(code));
        return code;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
