package com.taskmanager.controller;

import com.taskmanager.dto.card.CardCreateDto;
import com.taskmanager.dto.card.CardDto;
import com.taskmanager.dto.card.CardMoveDto;
import com.taskmanager.dto.card.CardMoveResultDto;
import com.taskmanager.dto.card.CardUpdateDto;
import com.taskmanager.service.CardService;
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

@RestController
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @PostMapping("/api/columns/{columnId}/cards")
    public ResponseEntity<CardDto> create(@AuthenticationPrincipal Jwt jwt, @PathVariable Long columnId,
                                           @Valid @RequestBody CardCreateDto dto) {
        CardDto created = cardService.create(columnId, jwt.getSubject(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/api/cards/{id}")
    public CardDto get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return cardService.get(id, jwt.getSubject());
    }

    @PatchMapping("/api/cards/{id}")
    public CardDto update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                           @Valid @RequestBody CardUpdateDto dto) {
        return cardService.update(id, jwt.getSubject(), dto);
    }

    @PatchMapping("/api/cards/{id}/move")
    public CardMoveResultDto move(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                   @Valid @RequestBody CardMoveDto dto) {
        return cardService.move(id, jwt.getSubject(), dto);
    }

    @DeleteMapping("/api/cards/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        cardService.delete(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
