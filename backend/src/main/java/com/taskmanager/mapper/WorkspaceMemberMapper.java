package com.taskmanager.mapper;

import com.taskmanager.dto.workspace.MemberDto;
import com.taskmanager.entity.WorkspaceMembership;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceMemberMapper {

    public MemberDto toDto(WorkspaceMembership membership) {
        return new MemberDto(
                membership.getId(),
                membership.getUser().getId(),
                membership.getUser().getUsername(),
                membership.getUser().getFirstName(),
                membership.getUser().getLastName(),
                membership.getRole()
        );
    }
}
