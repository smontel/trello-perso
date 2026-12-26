package com.taskmanager.dto.column;

import com.taskmanager.dto.card.CardDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
public class ColumnWithCardsDto {

    private final Long id;
    private final Long boardId;
    private final String name;
    private final Integer position;
    private final Long version;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final List<CardDto> cards;
}
