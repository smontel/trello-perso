package com.taskmanager.dto.column;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ColumnDto {

    private final Long id;
    private final Long boardId;
    private final String name;
    private final Integer position;
    private final Long version;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
