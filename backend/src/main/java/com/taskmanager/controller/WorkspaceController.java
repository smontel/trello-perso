package com.taskmanager.controller;

import com.taskmanager.dto.workspace.WorkspaceCreateDto;
import com.taskmanager.dto.workspace.WorkspaceDto;
import com.taskmanager.dto.workspace.WorkspaceUpdateDto;
import com.taskmanager.service.WorkspaceService;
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
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @GetMapping
    public List<WorkspaceDto> list(@AuthenticationPrincipal Jwt jwt) {
        return workspaceService.listForCurrentUser(jwt.getSubject());
    }

    @PostMapping
    public ResponseEntity<WorkspaceDto> create(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody WorkspaceCreateDto dto) {
        WorkspaceDto created = workspaceService.create(jwt.getSubject(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public WorkspaceDto get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return workspaceService.get(id, jwt.getSubject());
    }

    @PatchMapping("/{id}")
    public WorkspaceDto update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                @Valid @RequestBody WorkspaceUpdateDto dto) {
        return workspaceService.update(id, jwt.getSubject(), dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        workspaceService.delete(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
