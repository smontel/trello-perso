package com.taskmanager.repository;

import com.taskmanager.entity.Board;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BoardRepository extends JpaRepository<Board, Long> {

    List<Board> findByWorkspaceId(Long WorkspaceId);

    @Query("select b.workspace.id from Board b where b.id = :boardId")
    Optional<Long> findWorkspaceIdById(@Param("boardId") Long boardId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Board b where b.id = :boardId")
    Optional<Board> findByIdForUpdate(@Param("boardId") Long boardId);

    @Query("select distinct b from Board b left join fetch b.columns where b.id = :boardId")
    Optional<Board> findByIdFetchColumns(@Param("boardId") Long boardId);
}
