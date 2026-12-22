package com.sprintsync.controller;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.model.User;
import com.sprintsync.service.SprintService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SprintController {
    private final SprintService sprints;

    @PostMapping("/teams/{teamId}/sprints")
    @ResponseStatus(HttpStatus.CREATED)
    public SprintDto create(@PathVariable Long teamId, @Valid @RequestBody SprintRequest req,
                            @AuthenticationPrincipal User user) {
        return sprints.create(teamId, req, user);
    }

    @GetMapping("/teams/{teamId}/sprints")
    public List<SprintDto> list(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return sprints.list(teamId, user);
    }

    @PatchMapping("/sprints/{sprintId}/status")
    public SprintDto updateStatus(@PathVariable Long sprintId, @Valid @RequestBody SprintStatusRequest req,
                                  @AuthenticationPrincipal User user) {
        return sprints.updateStatus(sprintId, req.status(), user);
    }

    @DeleteMapping("/sprints/{sprintId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long sprintId, @AuthenticationPrincipal User user) {
        sprints.delete(sprintId, user);
    }
}
