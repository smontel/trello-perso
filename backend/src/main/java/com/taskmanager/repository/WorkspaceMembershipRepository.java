package com.taskmanager.repository;


import com.taskmanager.entity.WorkspaceMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMembershipRepository extends JpaRepository<WorkspaceMembership, Long> {

    List<WorkspaceMembership> findByUserId(Long userId);

    Optional<WorkspaceMembership> findByUserIdAndWorkspaceId(Long userId, Long workspaceId);

    List<WorkspaceMembership> findByWorkspaceId(Long workspaceId);

    @Query("select m from WorkspaceMembership m join fetch m.workspace where m.user.id = :userId")
    List<WorkspaceMembership> findByUserIdFetchWorkspace(@Param("userId") Long userId);

}