package com.taskmanager.service;

import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.BoardRepository;
import com.taskmanager.repository.CardRepository;
import com.taskmanager.repository.TaskColumnRepository;
import com.taskmanager.repository.WorkspaceMembershipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkspaceAccessGuard {

    private final WorkspaceMembershipRepository workspaceMembershipRepository;
    private final BoardRepository boardRepository;
    private final TaskColumnRepository taskColumnRepository;
    private final CardRepository cardRepository;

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

    public WorkspaceMembership requireRoleForBoard(Long boardId, Long userId, WorkspaceRole minRole) {
        Long workspaceId = boardRepository.findWorkspaceIdById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tableau introuvable"));
        return requireRole(workspaceId, userId, minRole);
    }

    public WorkspaceMembership requireRoleForColumn(Long columnId, Long userId, WorkspaceRole minRole) {
        Long workspaceId = taskColumnRepository.findWorkspaceIdById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Colonne introuvable"));
        return requireRole(workspaceId, userId, minRole);
    }

    public WorkspaceMembership requireRoleForCard(Long cardId, Long userId, WorkspaceRole minRole) {
        Long workspaceId = cardRepository.findWorkspaceIdById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Carte introuvable"));
        return requireRole(workspaceId, userId, minRole);
    }
}
