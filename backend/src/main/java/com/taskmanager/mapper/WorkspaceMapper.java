package com.taskmanager.mapper;

import com.taskmanager.dto.workspace.WorkspaceCreateDto;
import com.taskmanager.dto.workspace.WorkspaceDto;
import com.taskmanager.entity.Workspace;
import com.taskmanager.entity.WorkspaceRole;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceMapper {

    public WorkspaceDto toDto(Workspace workspace, WorkspaceRole currentUserRole) {
        return new WorkspaceDto(
                workspace.getId(),
                workspace.getName(),
                workspace.getDescription(),
                currentUserRole,
                workspace.getCreatedAt(),
                workspace.getUpdatedAt()
        );
    }

    public Workspace toEntity(WorkspaceCreateDto dto) {
        Workspace workspace = new Workspace();
        workspace.setName(dto.getName());
        workspace.setDescription(dto.getDescription());
        return workspace;
    }
}
