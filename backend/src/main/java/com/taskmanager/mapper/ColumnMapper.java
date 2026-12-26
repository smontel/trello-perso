package com.taskmanager.mapper;

import com.taskmanager.dto.column.ColumnDto;
import com.taskmanager.dto.column.ColumnWithCardsDto;
import com.taskmanager.entity.Card;
import com.taskmanager.entity.TaskColumn;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ColumnMapper {

    private final CardMapper cardMapper;

    public ColumnDto toDto(TaskColumn column) {
        return new ColumnDto(
                column.getId(),
                column.getBoard().getId(),
                column.getName(),
                column.getPosition(),
                column.getVersion(),
                column.getCreatedAt(),
                column.getUpdatedAt()
        );
    }

    public ColumnWithCardsDto toWithCardsDto(TaskColumn column, List<Card> cards) {
        return new ColumnWithCardsDto(
                column.getId(),
                column.getBoard().getId(),
                column.getName(),
                column.getPosition(),
                column.getVersion(),
                column.getCreatedAt(),
                column.getUpdatedAt(),
                cards.stream().map(cardMapper::toDto).toList()
        );
    }
}
