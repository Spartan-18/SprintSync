package com.sprintsync.controller;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.model.User;
import com.sprintsync.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reports;

    @GetMapping("/sprints/{sprintId}/burndown")
    public BurndownResponse burndown(@PathVariable Long sprintId, @AuthenticationPrincipal User user) {
        return reports.burndown(sprintId, user);
    }

    @GetMapping("/teams/{teamId}/velocity")
    public List<VelocityEntry> velocity(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return reports.velocity(teamId, user);
    }

    @GetMapping("/teams/{teamId}/contributions")
    public List<ContributionDto> contributions(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return reports.contributions(teamId, user);
    }

    @GetMapping("/teams/{teamId}/activity")
    public List<ActivityDto> activity(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return reports.recentActivity(teamId, user);
    }

    @GetMapping("/teams/{teamId}/report")
    public TeamReport report(@PathVariable Long teamId, @AuthenticationPrincipal User user) {
        return reports.report(teamId, user);
    }

    @GetMapping("/faculty/overview")
    public List<FacultyTeamOverview> facultyOverview(@AuthenticationPrincipal User user) {
        return reports.facultyOverview(user);
    }
}
