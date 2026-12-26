package com.taskmanager.dto.column;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ColumnMoveResultDto {

    private final ColumnDto movedColumn;
    private final List<ColumnDto> boardColumns;
}
