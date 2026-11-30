package com.stockdragon.modules.task.repository;

import com.stockdragon.modules.task.model.persistence.Task;
import com.stockdragon.modules.task.model.persistence.TaskExecution;
import com.stockdragon.modules.task.model.type.TaskExecutionStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskExecutionRepository extends JpaRepository<TaskExecution, UUID> {

    boolean existsByTaskAndStatusIn(Task task, Collection<TaskExecutionStatus> statuses);

    Optional<TaskExecution> findFirstByTaskOrderByCreatedAtDesc(Task task);

    List<TaskExecution> findByTaskOrderByCreatedAtDesc(Task task, Limit limit);

    @Query("SELECT e.cancellationRequested FROM TaskExecution e WHERE e.id = :id")
    Optional<Boolean> findCancellationRequestedById(@Param("id") UUID id);

    @Modifying
    @Query("""
        UPDATE TaskExecution e
        SET e.progressDone = :done, e.progressTotal = :total, e.updatedAt = :now
        WHERE e.id = :id
    """)
    int updateProgress(@Param("id") UUID id,
                       @Param("done") int done,
                       @Param("total") int total,
                       @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
        UPDATE TaskExecution e
        SET e.log = CONCAT(COALESCE(e.log, ''), :line), e.updatedAt = :now
        WHERE e.id = :id
    """)
    int appendLog(@Param("id") UUID id, @Param("line") String line, @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
        UPDATE TaskExecution e
        SET e.status = :newStatus, e.finishedAt = :now, e.updatedAt = :now
        WHERE e.status IN :statuses
    """)
    int updateStatusWhereStatusIn(@Param("statuses") Collection<TaskExecutionStatus> statuses,
                                  @Param("newStatus") TaskExecutionStatus newStatus,
                                  @Param("now") LocalDateTime now);
}
