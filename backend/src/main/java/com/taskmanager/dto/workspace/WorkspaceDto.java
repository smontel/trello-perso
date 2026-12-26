package com.taskmanager.dto.workspace;

import com.taskmanager.entity.WorkspaceRole;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class WorkspaceDto {

    private final Long id;
    private final String name;
    private final String description;
    private final WorkspaceRole role;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
