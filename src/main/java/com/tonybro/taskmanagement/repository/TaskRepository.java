package com.tonybro.taskmanagement.repository;

import com.tonybro.taskmanagement.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("select task from Task task where task.user.user_id = :userId")
    Page<Task> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("select task from Task task where task.id = :taskId and task.user.user_id = :userId")
    Optional<Task> findByIdAndUserId(@Param("taskId") Long taskId, @Param("userId") Long userId);
}
