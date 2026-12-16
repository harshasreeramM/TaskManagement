package com.tonybro.taskmanagement.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public interface UserDTO {

    record CreateUser(

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name cannot exceed 100 characters")
        String name,

        @Email(message = "E-mail validation failed")
        @NotBlank(message = "E-mail is required")
        @Size(max = 255, message = "E-mail cannot exceed 255 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 15, max = 128, message = "Password must be between 15 and 128 characters")
        @Pattern(
                regexp = "^(?=.*[0-9])(?=.*[^\\p{L}\\p{N}\\s]).+$",
                message = "Password must contain at least one number and one special character"
        )
        String password
    ) {}

    record UpdateUser(

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name cannot exceed 100 characters")
        String name,

        @Email(message = "E-mail validation failed")
        @NotBlank(message = "E-mail is required")
        @Size(max = 255, message = "E-mail cannot exceed 255 characters")
        String email

    ){}

    record UpdatePassword(

        @NotBlank(message = "Old password cannot be empty")
        String oldPassword,

        @NotBlank(message = "New password cannot be empty")
        @Size(min = 15, max = 128, message = "Password must be between 15 and 128 characters")
        @Pattern(
            regexp = "^(?=.*[0-9])(?=.*[^\\p{L}\\p{N}\\s]).+$",
                message = "Password must contain at least one number and one special character"
        )
        String newPassword
    ){}

    public record Response(
        Long user_id, String name, String email, LocalDateTime createdAt, LocalDateTime updatedAt, Boolean enabled
    ){}
}
