package com.taskmanager.controller;

import com.taskmanager.dto.column.ColumnCreateDto;
import com.taskmanager.dto.column.ColumnDto;
import com.taskmanager.dto.column.ColumnMoveDto;
import com.taskmanager.dto.column.ColumnMoveResultDto;
import com.taskmanager.dto.column.ColumnUpdateDto;
import com.taskmanager.service.ColumnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ColumnController {

    private final ColumnService columnService;

    @PostMapping("/api/boards/{boardId}/columns")
    public ResponseEntity<ColumnDto> create(@AuthenticationPrincipal Jwt jwt, @PathVariable Long boardId,
                                             @Valid @RequestBody ColumnCreateDto dto) {
        ColumnDto created = columnService.create(boardId, jwt.getSubject(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/api/columns/{id}")
    public ColumnDto update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                             @Valid @RequestBody ColumnUpdateDto dto) {
        return columnService.update(id, jwt.getSubject(), dto);
    }

    @PatchMapping("/api/columns/{id}/move")
    public ColumnMoveResultDto move(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                     @Valid @RequestBody ColumnMoveDto dto) {
        return columnService.move(id, jwt.getSubject(), dto);
    }

    @DeleteMapping("/api/columns/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        columnService.delete(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
