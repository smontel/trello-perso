package com.taskmanager.repository;

import com.taskmanager.entity.Card;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, Long> {
    List<Card> findByTaskColumnIdOrderByPosition(Long taskColumnId);

    @Query("select c from Card c where c.taskColumn.id in :columnIds order by c.taskColumn.id, c.position")
    List<Card> findByTaskColumnIdInOrderByPosition(@Param("columnIds") List<Long> columnIds);

    @Query("select c.taskColumn.board.workspace.id from Card c where c.id = :cardId")
    Optional<Long> findWorkspaceIdById(@Param("cardId") Long cardId);

    @Modifying(clearAutomatically = true)
    @Query("update Card c set c.position = :position where c.id = :id")
    void updatePosition(@Param("id") Long id, @Param("position") Integer position);
}
