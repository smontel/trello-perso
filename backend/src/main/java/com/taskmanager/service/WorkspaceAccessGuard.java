package com.taskmanager.service;

import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.repository.WorkspaceMembershipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkspaceAccessGuard {

    private final WorkspaceMembershipRepository workspaceMembershipRepository;

    public WorkspaceMembership requireMembership(Long workspaceId, Long userId) {
        return workspaceMembershipRepository.findByUserIdAndWorkspaceId(userId, workspaceId)
                .orElseThrow(() -> new AccessDeniedException("Vous n'êtes pas membre de ce workspace"));
    }

    public WorkspaceMembership requireRole(Long workspaceId, Long userId, WorkspaceRole minRole) {
        WorkspaceMembership membership = requireMembership(workspaceId, userId);
        if (membership.getRole().ordinal() > minRole.ordinal()) {
            throw new AccessDeniedException("Rôle insuffisant pour cette opération");
        }
        return membership;
    }
}
