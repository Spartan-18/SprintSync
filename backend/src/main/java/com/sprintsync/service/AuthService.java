package com.sprintsync.service;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.GithubActivity;
import com.sprintsync.model.User;
import com.sprintsync.repository.GithubActivityRepository;
import com.sprintsync.repository.UserRepository;
import com.sprintsync.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final String GITHUB_TAKEN = "This GitHub username is already used by another account";

    private final UserRepository users;
    private final GithubActivityRepository activity;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        String gh = blankToNull(req.githubUsername());
        if (gh != null && users.existsByGithubUsernameIgnoreCase(gh)) {
            throw new ApiException(HttpStatus.CONFLICT, GITHUB_TAKEN);
        }
        User user = users.save(User.builder()
                .name(req.name().trim())
                .email(email)
                .passwordHash(encoder.encode(req.password()))
                .role(req.role())
                .githubUsername(gh)
                .build());
        return new AuthResponse(jwt.generateToken(user.getEmail(), user.getRole().name()), UserDto.from(user));
    }

    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email().trim().toLowerCase())
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect email or password"));
        return new AuthResponse(jwt.generateToken(user.getEmail(), user.getRole().name()), UserDto.from(user));
    }

    /** Updates name and GitHub username, then re-links already-synced GitHub activity to match. */
    @Transactional
    public UserDto updateProfile(User current, ProfileRequest req) {
        User user = users.findById(current.getId()).orElseThrow();
        String gh = blankToNull(req.githubUsername());
        if (gh != null && users.existsByGithubUsernameIgnoreCaseAndIdNot(gh, user.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, GITHUB_TAKEN);
        }
        user.setName(req.name().trim());
        user.setGithubUsername(gh);
        users.save(user);
        relinkActivity(user);
        return UserDto.from(user);
    }

    /**
     * A sync skips items it has already stored, so after a username change the stored rows must be
     * re-matched here: drop links that no longer match, and claim unlinked rows by the new username.
     */
    private void relinkActivity(User user) {
        String gh = user.getGithubUsername();
        for (GithubActivity a : activity.findByUserId(user.getId())) {
            if (gh == null || !gh.equalsIgnoreCase(a.getAuthorLogin())) {
                a.setUser(null);
                activity.save(a);
            }
        }
        if (gh == null) return;
        for (GithubActivity a : activity.findByUserIsNullAndAuthorLoginIgnoreCase(gh)) {
            boolean member = a.getTeam().getMembers().stream().anyMatch(m -> m.getId().equals(user.getId()));
            if (member) {
                a.setUser(user);
                activity.save(a);
            }
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
