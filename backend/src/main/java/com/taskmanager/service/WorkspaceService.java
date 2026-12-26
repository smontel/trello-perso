package com.taskmanager.service;

import com.taskmanager.dto.workspace.WorkspaceCreateDto;
import com.taskmanager.dto.workspace.WorkspaceDto;
import com.taskmanager.dto.workspace.WorkspaceUpdateDto;
import com.taskmanager.entity.User;
import com.taskmanager.entity.Workspace;
import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.WorkspaceMapper;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.repository.WorkspaceMembershipRepository;
import com.taskmanager.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository workspaceMembershipRepository;
    private final UserRepository userRepository;
    private final WorkspaceAccessGuard accessGuard;
    private final WorkspaceMapper workspaceMapper;

    public List<WorkspaceDto> listForCurrentUser(String username) {
        Long userId = currentUser(username).getId();
        return workspaceMembershipRepository.findByUserIdFetchWorkspace(userId).stream()
                .map(membership -> workspaceMapper.toDto(membership.getWorkspace(), membership.getRole()))
                .toList();
    }

    @Transactional
    public WorkspaceDto create(String username, WorkspaceCreateDto dto) {
        User user = currentUser(username);

        Workspace workspace = workspaceMapper.toEntity(dto);
        workspaceRepository.save(workspace);

        WorkspaceMembership membership = new WorkspaceMembership();
        membership.setWorkspace(workspace);
        membership.setUser(user);
        membership.setRole(WorkspaceRole.OWNER);
        workspaceMembershipRepository.save(membership);

        return workspaceMapper.toDto(workspace, WorkspaceRole.OWNER);
    }

    public WorkspaceDto get(Long workspaceId, String username) {
        Workspace workspace = findWorkspace(workspaceId);
        Long userId = currentUser(username).getId();
        WorkspaceMembership membership = accessGuard.requireMembership(workspaceId, userId);
        return workspaceMapper.toDto(workspace, membership.getRole());
    }

    @Transactional
    public WorkspaceDto update(Long workspaceId, String username, WorkspaceUpdateDto dto) {
        Workspace workspace = findWorkspace(workspaceId);
        Long userId = currentUser(username).getId();
        WorkspaceMembership membership = accessGuard.requireRole(workspaceId, userId, WorkspaceRole.ADMIN);

        workspace.setName(dto.getName());
        workspace.setDescription(dto.getDescription());

        return workspaceMapper.toDto(workspace, membership.getRole());
    }

    @Transactional
    public void delete(Long workspaceId, String username) {
        Workspace workspace = findWorkspace(workspaceId);
        Long userId = currentUser(username).getId();
        accessGuard.requireRole(workspaceId, userId, WorkspaceRole.OWNER);

        // Suppression explicite plutôt qu'un cascade JPA sur la collection : la collection en
        // mémoire du parent n'est jamais synchronisée (memberships/boards ajoutés uniquement côté
        // propriétaire de la relation), donc un cascade = CascadeType.REMOVE la trouve vide et ne
        // supprime rien, laissant un TransientPropertyValueException au flush.
        workspaceMembershipRepository.deleteAll(workspaceMembershipRepository.findByWorkspaceId(workspaceId));
        workspaceRepository.delete(workspace);
    }

    private Workspace findWorkspace(Long workspaceId) {
        return workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace introuvable"));
    }

    private User currentUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
    }
}
