package com.tonybro.taskmanagement.util;

import com.tonybro.taskmanagement.dto.TaskDTO;
import com.tonybro.taskmanagement.entity.Task;
import org.springframework.stereotype.Component;

@Component
public class TaskMapper {

    public static Task toTaskEntity(TaskDTO.CreateRequest request) {
        Task task = new Task();
        task.setTitle(request.title());
        task.setDescription(request.description());

        return task;
    }

    public static Task toTaskEntity(TaskDTO.UpdateRequest request) {
        Task task = new Task();
        task.setDescription(request.description());
        task.setTitle(request.title());
        task.setCompleted(request.completed());

        return task;
    }

    public static TaskDTO.Response toTaskResponse(Task task) {

        return new TaskDTO.Response(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.isCompleted(),
                task.getCreatedAt());
    }
}
