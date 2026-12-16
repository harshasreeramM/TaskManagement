package com.tonybro.taskmanagement.service;

import com.tonybro.taskmanagement.dto.TaskDTO;
import com.tonybro.taskmanagement.entity.Task;
import com.tonybro.taskmanagement.exception.TaskNotFoundException;
import com.tonybro.taskmanagement.exception.UserNotFoundException;
import com.tonybro.taskmanagement.repository.TaskRepository;
import com.tonybro.taskmanagement.repository.UserRepository;
import com.tonybro.taskmanagement.util.TaskMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskRepository repository;
    private final UserRepository userRepository;

    public TaskService(TaskRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<TaskDTO.Response> getAllTasks(Long userId, Pageable pageable) {
        requireUserExists(userId);
        return repository.findByUserId(userId, pageable).map(TaskMapper::toTaskResponse);
    }

    @Transactional(readOnly = true)
    public TaskDTO.Response getTask(Long userId, Long taskId) {
        return TaskMapper.toTaskResponse(findTaskForUserOrThrow(userId, taskId));
    }

    @Transactional
    public TaskDTO.Response createTask(TaskDTO.CreateRequest request) {
        Task task = TaskMapper.toTaskEntity(request);
        task.setUser(userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException("User not found with id:" + request.userId())));
        Task saved = repository.save(task);

        return TaskMapper.toTaskResponse(saved);
    }

    @Transactional
    public TaskDTO.Response updateTask(Long userId, Long taskId, TaskDTO.UpdateRequest request) {
        Task existingTask = findTaskForUserOrThrow(userId, taskId);
        existingTask.setDescription(request.description());
        existingTask.setTitle(request.title());
        if (request.completed() != null) {
            existingTask.setCompleted(request.completed());
        }

        return TaskMapper.toTaskResponse(repository.save(existingTask));
    }

    @Transactional
    public TaskDTO.Response markCompleted(Long userId, Long taskId) {
        Task task = findTaskForUserOrThrow(userId, taskId);
        task.setCompleted(true);
        return TaskMapper.toTaskResponse(repository.save(task));
    }

    @Transactional
    public void deleteTask(Long userId, Long taskId) {
        repository.delete(findTaskForUserOrThrow(userId, taskId));
    }

    private Task findTaskForUserOrThrow(Long userId, Long taskId) {
        requireUserExists(userId);
        return repository.findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new TaskNotFoundException(
                        "Task not found with id:" + taskId + " for user:" + userId));
    }

    private void requireUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException("User not found with id:" + userId);
        }
    }
}
