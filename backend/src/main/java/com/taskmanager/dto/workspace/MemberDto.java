package com.taskmanager.dto.workspace;

import com.taskmanager.entity.WorkspaceRole;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MemberDto {

    private final Long membershipId;
    private final Long userId;
    private final String username;
    private final String firstName;
    private final String lastName;
    private final WorkspaceRole role;
}
