package com.tonybro.taskmanagement.service;

import com.tonybro.taskmanagement.dto.TaskDTO;
import com.tonybro.taskmanagement.entity.Task;
import com.tonybro.taskmanagement.exception.TaskNotFoundException;
import com.tonybro.taskmanagement.repository.TaskRepository;
import com.tonybro.taskmanagement.util.TaskMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<TaskDTO.Response> getAllTasks(Pageable pageable) {
        return repository.findAll(pageable).map(TaskMapper::toTaskResponse);
    }

    @Transactional(readOnly = true)
    public TaskDTO.Response getTask(Long id) {
        return repository.findById(id).map(TaskMapper::toTaskResponse).orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + id));
    }

    @Transactional
    public TaskDTO.Response createTask(TaskDTO.CreateRequest request) {
        Task task = TaskMapper.toTaskEntity(request);
        Task saved = repository.save(task);

        return TaskMapper.toTaskResponse(saved);
    }

    @Transactional
    public TaskDTO.Response updateTask(Long id, TaskDTO.UpdateRequest request) {

        Task existingTask = repository.findById(id).orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + id));

        existingTask.setDescription(request.description());
        existingTask.setTitle(request.title());
        if (request.completed() != null) {
            existingTask.setCompleted(request.completed());
        }

        Task updated = repository.save(existingTask);
        return TaskMapper.toTaskResponse(updated);
    }

    @Transactional
    public TaskDTO.Response markCompleted(Long id) {
        int updatedRows = repository.markTaskAsCompleted(id);
        if (updatedRows == 0) {
            throw new TaskNotFoundException("Task not found with id: " + id);
        }
        return getTask(id);
    }


    @Transactional
    public void deleteTask(Long id) {
        Task task = repository.findById(id).orElseThrow(() -> new TaskNotFoundException("Task not found with id:" + id));

        repository.delete(task);
    }
}
