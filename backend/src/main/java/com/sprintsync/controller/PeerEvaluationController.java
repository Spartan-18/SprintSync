package com.sprintsync.controller;

import com.sprintsync.dto.PeerEvaluationDtos.*;
import com.sprintsync.model.User;
import com.sprintsync.service.PeerEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PeerEvaluationController {
    private final PeerEvaluationService peerEvaluations;

    @GetMapping("/sprints/{sprintId}/peer-evaluations/mine")
    public MineResponse mine(@PathVariable Long sprintId, @AuthenticationPrincipal User user) {
        return peerEvaluations.mine(sprintId, user);
    }

    @PutMapping("/sprints/{sprintId}/peer-evaluations")
    public MineResponse save(@PathVariable Long sprintId, @RequestBody SaveRequest request,
                             @AuthenticationPrincipal User user) {
        return peerEvaluations.save(sprintId, request, user);
    }

    @GetMapping("/sprints/{sprintId}/peer-evaluations/summary")
    public SummaryResponse sprintSummary(@PathVariable Long sprintId, @AuthenticationPrincipal User user) {
        return peerEvaluations.sprintSummary(sprintId, user);
    }

    @GetMapping("/teams/{teamId}/peer-evaluations/summary")
    public SummaryResponse teamSummary(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return peerEvaluations.teamSummary(teamId, user);
    }
}
