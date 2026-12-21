package com.sprintsync.service;

import com.sprintsync.exception.ApiException;
import com.sprintsync.model.Role;
import com.sprintsync.model.Team;
import com.sprintsync.model.User;
import com.sprintsync.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Central place for "who may see / change this team" rules. */
@Service
@RequiredArgsConstructor
public class AccessService {
    private final TeamRepository teams;

    /** Team members and all faculty may read a team. */
    public Team requireRead(Long teamId, User user) {
        Team team = teams.findById(teamId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team not found"));
        if (user.getRole() == Role.FACULTY) {
            return team;
        }
        boolean member = team.getMembers().stream().anyMatch(m -> m.getId().equals(user.getId()));
        if (!member) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not a member of this team");
        }
        return team;
    }

    /** Only student members may change a team's data. Faculty accounts are read-only. */
    public Team requireWrite(Long teamId, User user) {
        if (user.getRole() == Role.FACULTY) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Faculty accounts are read-only");
        }
        return requireRead(teamId, user);
    }
}
