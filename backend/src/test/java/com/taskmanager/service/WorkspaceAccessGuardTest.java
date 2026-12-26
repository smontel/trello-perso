package com.taskmanager.service;

import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.repository.WorkspaceMembershipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkspaceAccessGuardTest {

    @Mock
    private WorkspaceMembershipRepository workspaceMembershipRepository;

    private WorkspaceAccessGuard accessGuard;

    @BeforeEach
    void setUp() {
        accessGuard = new WorkspaceAccessGuard(workspaceMembershipRepository);
    }

    @Test
    void requireMembership_403SiAucuneMembership() {
        when(workspaceMembershipRepository.findByUserIdAndWorkspaceId(1L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accessGuard.requireMembership(1L, 1L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void requireMembership_renvoieLaMembershipSiPresente() {
        WorkspaceMembership membership = membership(WorkspaceRole.MEMBER);
        when(workspaceMembershipRepository.findByUserIdAndWorkspaceId(1L, 1L)).thenReturn(Optional.of(membership));

        assertThat(accessGuard.requireMembership(1L, 1L)).isEqualTo(membership);
    }

    @Test
    void requireRole_OwnerPeutLesActionsAdminEtMember() {
        when(workspaceMembershipRepository.findByUserIdAndWorkspaceId(1L, 1L))
                .thenReturn(Optional.of(membership(WorkspaceRole.OWNER)));

        assertThat(accessGuard.requireRole(1L, 1L, WorkspaceRole.OWNER)).isNotNull();
        assertThat(accessGuard.requireRole(1L, 1L, WorkspaceRole.ADMIN)).isNotNull();
        assertThat(accessGuard.requireRole(1L, 1L, WorkspaceRole.MEMBER)).isNotNull();
    }

    @Test
    void requireRole_AdminPeutLesActionsMemberMaisPasOwner() {
        when(workspaceMembershipRepository.findByUserIdAndWorkspaceId(1L, 1L))
                .thenReturn(Optional.of(membership(WorkspaceRole.ADMIN)));

        assertThat(accessGuard.requireRole(1L, 1L, WorkspaceRole.MEMBER)).isNotNull();
        assertThatThrownBy(() -> accessGuard.requireRole(1L, 1L, WorkspaceRole.OWNER))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void requireRole_403SiRoleInsuffisant() {
        when(workspaceMembershipRepository.findByUserIdAndWorkspaceId(1L, 1L))
                .thenReturn(Optional.of(membership(WorkspaceRole.MEMBER)));

        assertThatThrownBy(() -> accessGuard.requireRole(1L, 1L, WorkspaceRole.ADMIN))
                .isInstanceOf(AccessDeniedException.class);
    }

    private WorkspaceMembership membership(WorkspaceRole role) {
        WorkspaceMembership membership = new WorkspaceMembership();
        membership.setRole(role);
        return membership;
    }
}
