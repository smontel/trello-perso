package com.taskmanager.repository;

import com.taskmanager.entity.TaskColumn;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskColumnRepository extends JpaRepository<TaskColumn, Long> {

    List<TaskColumn> findByBoardIdOrderByPosition(Long boardId);

    @Query("select c.board.workspace.id from TaskColumn c where c.id = :columnId")
    Optional<Long> findWorkspaceIdById(@Param("columnId") Long columnId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from TaskColumn c where c.id = :columnId")
    Optional<TaskColumn> findByIdForUpdate(@Param("columnId") Long columnId);

    @Modifying(clearAutomatically = true)
    @Query("update TaskColumn c set c.position = :position where c.id = :id")
    void updatePosition(@Param("id") Long id, @Param("position") Integer position);
}
