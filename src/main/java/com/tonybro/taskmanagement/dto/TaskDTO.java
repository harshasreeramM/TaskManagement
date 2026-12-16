package com.tonybro.taskmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public interface TaskDTO {

    record CreateRequest(
            @NotBlank(message = "Title is required")
            String title,

            @Size(max = 500, message = "Description cannot exceed 500 characters")
            String description,

            @NotNull(message = "User ID is required")
            Long userId) {
    }

    record UpdateRequest(
            @NotBlank(message = "Title is required")
            String title,

            @Size(max = 500, message = "Description cannot exceed 500 characters")
            String description,

            Boolean completed) {
    }

    record Response(Long id, String title, String description, Boolean completed, LocalDateTime createdAt,
                    Long userId) {
    }
}
