package com.tonybro.taskmanagement.controller;

import com.tonybro.taskmanagement.dto.TaskDTO;
import com.tonybro.taskmanagement.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping({"/api/tasks"})
public class TaskController {

    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Page<TaskDTO.Response>> getAllTasks(
            @RequestParam Long userId,
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(service.getAllTasks(userId, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskDTO.Response> getTask(@PathVariable Long id, @RequestParam Long userId) {
        return ResponseEntity.ok(service.getTask(userId, id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskDTO.Response> createTask(@Valid @RequestBody TaskDTO.CreateRequest request) {

        TaskDTO.Response created = service.createTask(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskDTO.Response> updateTask(
            @PathVariable Long id,
            @RequestParam Long userId,
            @Valid @RequestBody TaskDTO.UpdateRequest request) {
        return ResponseEntity.ok(service.updateTask(userId, id, request));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<TaskDTO.Response> markComplete(@PathVariable Long id, @RequestParam Long userId) {
        return ResponseEntity.ok(service.markCompleted(userId, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id, @RequestParam Long userId) {
        service.deleteTask(userId, id);
        return ResponseEntity.noContent().build();
    }

}
