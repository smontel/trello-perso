package com.taskmanager.dto.board;

import com.taskmanager.dto.column.ColumnWithCardsDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
public class BoardDetailDto {

    private final Long id;
    private final Long workspaceId;
    private final String name;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final List<ColumnWithCardsDto> columns;
}
