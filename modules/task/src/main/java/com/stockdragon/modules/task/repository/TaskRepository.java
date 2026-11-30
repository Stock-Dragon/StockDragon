package com.stockdragon.modules.task.repository;

import com.stockdragon.modules.task.model.persistence.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    Optional<Task> findByKey(String key);

    List<Task> findAllByOrderByNameAsc();
}
