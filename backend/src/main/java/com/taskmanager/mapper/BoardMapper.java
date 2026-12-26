package com.taskmanager.mapper;

import com.taskmanager.dto.board.BoardDetailDto;
import com.taskmanager.dto.board.BoardDto;
import com.taskmanager.dto.column.ColumnWithCardsDto;
import com.taskmanager.entity.Board;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BoardMapper {

    public BoardDto toDto(Board board) {
        return new BoardDto(
                board.getId(),
                board.getWorkspace().getId(),
                board.getName(),
                board.getCreatedAt(),
                board.getUpdatedAt()
        );
    }

    public BoardDetailDto toDetailDto(Board board, List<ColumnWithCardsDto> columns) {
        return new BoardDetailDto(
                board.getId(),
                board.getWorkspace().getId(),
                board.getName(),
                board.getCreatedAt(),
                board.getUpdatedAt(),
                columns
        );
    }
}
