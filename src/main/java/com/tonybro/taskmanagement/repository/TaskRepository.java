package com.tonybro.taskmanagement.repository;

import com.tonybro.taskmanagement.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Task t SET t.completed = true WHERE t.id= :id ")
    int markTaskAsCompleted(@Param("id") Long id);
}
