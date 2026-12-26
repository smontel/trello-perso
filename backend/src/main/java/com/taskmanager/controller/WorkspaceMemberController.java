package com.taskmanager.controller;

import com.taskmanager.dto.workspace.MemberAddDto;
import com.taskmanager.dto.workspace.MemberDto;
import com.taskmanager.dto.workspace.MemberRoleUpdateDto;
import com.taskmanager.service.WorkspaceMemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/members")
@RequiredArgsConstructor
public class WorkspaceMemberController {

    private final WorkspaceMemberService workspaceMemberService;

    @GetMapping
    public List<MemberDto> list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long workspaceId) {
        return workspaceMemberService.list(workspaceId, jwt.getSubject());
    }

    @PostMapping
    public ResponseEntity<MemberDto> add(@AuthenticationPrincipal Jwt jwt, @PathVariable Long workspaceId,
                                          @Valid @RequestBody MemberAddDto dto) {
        MemberDto created = workspaceMemberService.add(workspaceId, jwt.getSubject(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{membershipId}")
    public MemberDto updateRole(@AuthenticationPrincipal Jwt jwt, @PathVariable Long workspaceId,
                                 @PathVariable Long membershipId, @Valid @RequestBody MemberRoleUpdateDto dto) {
        return workspaceMemberService.updateRole(workspaceId, jwt.getSubject(), membershipId, dto);
    }

    @DeleteMapping("/{membershipId}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long workspaceId,
                                        @PathVariable Long membershipId) {
        workspaceMemberService.remove(workspaceId, jwt.getSubject(), membershipId);
        return ResponseEntity.noContent().build();
    }
}
