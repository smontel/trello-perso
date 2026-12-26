package com.taskmanager.dto.board;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class BoardDto {

    private final Long id;
    private final Long workspaceId;
    private final String name;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
