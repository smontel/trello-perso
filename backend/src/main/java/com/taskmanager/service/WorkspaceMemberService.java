package com.taskmanager.service;

import com.taskmanager.dto.workspace.MemberAddDto;
import com.taskmanager.dto.workspace.MemberDto;
import com.taskmanager.dto.workspace.MemberRoleUpdateDto;
import com.taskmanager.entity.User;
import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.exception.ConflictException;
import com.taskmanager.exception.DuplicateResourceException;
import com.taskmanager.exception.InvalidRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.WorkspaceMemberMapper;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.repository.WorkspaceMembershipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceMemberService {

    private static final String PROTECTION_OWNER_MESSAGE =
            "Le propriétaire du workspace ne peut être ni retiré ni rétrogradé";

    private final WorkspaceMembershipRepository workspaceMembershipRepository;
    private final UserRepository userRepository;
    private final WorkspaceAccessGuard accessGuard;
    private final WorkspaceMemberMapper memberMapper;

    public List<MemberDto> list(Long workspaceId, String username) {
        Long userId = currentUser(username).getId();
        accessGuard.requireMembership(workspaceId, userId);
        return workspaceMembershipRepository.findByWorkspaceId(workspaceId).stream()
                .map(memberMapper::toDto)
                .toList();
    }

    @Transactional
    public MemberDto add(Long workspaceId, String username, MemberAddDto dto) {
        Long userId = currentUser(username).getId();
        WorkspaceMembership callerMembership = accessGuard.requireRole(workspaceId, userId, WorkspaceRole.ADMIN);

        User target = userRepository.findByUsername(dto.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        if (workspaceMembershipRepository.findByUserIdAndWorkspaceId(target.getId(), workspaceId).isPresent()) {
            throw new DuplicateResourceException("Cet utilisateur est déjà membre du workspace");
        }

        WorkspaceMembership membership = new WorkspaceMembership();
        membership.setWorkspace(callerMembership.getWorkspace());
        membership.setUser(target);
        membership.setRole(WorkspaceRole.MEMBER);
        workspaceMembershipRepository.save(membership);

        return memberMapper.toDto(membership);
    }

    @Transactional
    public MemberDto updateRole(Long workspaceId, String username, Long membershipId, MemberRoleUpdateDto dto) {
        Long userId = currentUser(username).getId();
        WorkspaceMembership callerMembership = accessGuard.requireMembership(workspaceId, userId);

        if (dto.getRole() == WorkspaceRole.OWNER) {
            throw new InvalidRequestException("Le rôle OWNER ne peut pas être attribué");
        }

        WorkspaceMembership target = findMembershipInWorkspace(membershipId, workspaceId);

        if (callerMembership.getRole().ordinal() > WorkspaceRole.ADMIN.ordinal()) {
            throw new AccessDeniedException("Rôle insuffisant pour cette opération");
        }

        if (target.getRole() == WorkspaceRole.OWNER) {
            throw new ConflictException(PROTECTION_OWNER_MESSAGE);
        }

        target.setRole(dto.getRole());
        return memberMapper.toDto(target);
    }

    @Transactional
    public void remove(Long workspaceId, String username, Long membershipId) {
        User currentUser = currentUser(username);
        WorkspaceMembership callerMembership = accessGuard.requireMembership(workspaceId, currentUser.getId());

        WorkspaceMembership target = findMembershipInWorkspace(membershipId, workspaceId);

        boolean selfRemoval = target.getUser().getId().equals(currentUser.getId());
        if (!selfRemoval && callerMembership.getRole().ordinal() > WorkspaceRole.ADMIN.ordinal()) {
            throw new AccessDeniedException("Rôle insuffisant pour cette opération");
        }

        if (target.getRole() == WorkspaceRole.OWNER) {
            throw new ConflictException(PROTECTION_OWNER_MESSAGE);
        }

        workspaceMembershipRepository.delete(target);
    }

    private WorkspaceMembership findMembershipInWorkspace(Long membershipId, Long workspaceId) {
        WorkspaceMembership membership = workspaceMembershipRepository.findById(membershipId)
                .orElseThrow(() -> new ResourceNotFoundException("Membre introuvable"));
        if (!membership.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException("Membre introuvable");
        }
        return membership;
    }

    private User currentUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
    }
}
