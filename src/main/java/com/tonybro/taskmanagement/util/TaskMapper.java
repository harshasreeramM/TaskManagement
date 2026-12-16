package com.tonybro.taskmanagement.util;

import com.tonybro.taskmanagement.dto.TaskDTO;
import com.tonybro.taskmanagement.entity.Task;

public class TaskMapper {

    public static Task toTaskEntity(TaskDTO.CreateRequest request) {
        Task task = new Task();
        task.setTitle(request.title());
        task.setDescription(request.description());

        return task;
    }

    public static TaskDTO.Response toTaskResponse(Task task) {

        return new TaskDTO.Response(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.isCompleted(),
                task.getCreatedAt(),
                task.getUser().getUser_id());
    }
}
