package com.taskmanager.dto.workspace;

import com.taskmanager.entity.WorkspaceRole;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MemberRoleUpdateDto {

    @NotNull(message = "Le rôle est obligatoire")
    private WorkspaceRole role;
}
