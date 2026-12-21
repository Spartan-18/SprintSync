package com.sprintsync.controller;

import com.sprintsync.dto.Dtos.*;
import com.sprintsync.model.User;
import com.sprintsync.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService tasks;

    @PostMapping("/teams/{teamId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskDto create(@PathVariable Long teamId, @Valid @RequestBody TaskRequest req,
                          @AuthenticationPrincipal User user) {
        return tasks.create(teamId, req, user);
    }

    @GetMapping("/teams/{teamId}/tasks")
    public List<TaskDto> list(@PathVariable Long teamId, @RequestParam(required = false) Long sprintId,
                              @AuthenticationPrincipal User user) {
        return tasks.list(teamId, sprintId, user);
    }

    @PutMapping("/tasks/{taskId}")
    public TaskDto update(@PathVariable Long taskId, @Valid @RequestBody TaskRequest req,
                          @AuthenticationPrincipal User user) {
        return tasks.update(taskId, req, user);
    }

    @PatchMapping("/tasks/{taskId}/status")
    public TaskDto updateStatus(@PathVariable Long taskId, @Valid @RequestBody TaskStatusRequest req,
                                @AuthenticationPrincipal User user) {
        return tasks.updateStatus(taskId, req.status(), user);
    }

    @DeleteMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long taskId, @AuthenticationPrincipal User user) {
        tasks.delete(taskId, user);
    }
}
