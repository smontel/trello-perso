package com.taskmanager.controller;

import com.taskmanager.dto.board.BoardCreateDto;
import com.taskmanager.dto.board.BoardDetailDto;
import com.taskmanager.dto.board.BoardDto;
import com.taskmanager.dto.board.BoardUpdateDto;
import com.taskmanager.service.BoardService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @GetMapping("/api/workspaces/{workspaceId}/boards")
    public List<BoardDto> list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long workspaceId) {
        return boardService.list(workspaceId, jwt.getSubject());
    }

    @PostMapping("/api/workspaces/{workspaceId}/boards")
    public ResponseEntity<BoardDetailDto> create(@AuthenticationPrincipal Jwt jwt, @PathVariable Long workspaceId,
                                                  @Valid @RequestBody BoardCreateDto dto) {
        BoardDetailDto created = boardService.create(workspaceId, jwt.getSubject(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/api/boards/{id}")
    public BoardDetailDto get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return boardService.get(id, jwt.getSubject());
    }

    @PatchMapping("/api/boards/{id}")
    public BoardDto update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                            @Valid @RequestBody BoardUpdateDto dto) {
        return boardService.update(id, jwt.getSubject(), dto);
    }

    @DeleteMapping("/api/boards/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        boardService.delete(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
