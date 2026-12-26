package com.taskmanager.dto.card;

import com.taskmanager.entity.CustomPriority;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class CardDto {

    private final Long id;
    private final Long columnId;
    private final String name;
    private final String description;
    private final Integer position;
    private final CustomPriority priority;
    private final Long version;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
