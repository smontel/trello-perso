package com.taskmanager.service;

import com.taskmanager.dto.board.BoardCreateDto;
import com.taskmanager.dto.board.BoardDetailDto;
import com.taskmanager.dto.board.BoardDto;
import com.taskmanager.dto.board.BoardUpdateDto;
import com.taskmanager.dto.column.ColumnWithCardsDto;
import com.taskmanager.entity.Board;
import com.taskmanager.entity.Card;
import com.taskmanager.entity.TaskColumn;
import com.taskmanager.entity.WorkspaceMembership;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.BoardMapper;
import com.taskmanager.mapper.ColumnMapper;
import com.taskmanager.repository.BoardRepository;
import com.taskmanager.repository.CardRepository;
import com.taskmanager.repository.TaskColumnRepository;
import com.taskmanager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardService {

    private static final List<String> DEFAULT_COLUMN_NAMES = List.of("À faire", "En cours", "Terminé");
    private static final int DEFAULT_COLUMN_GAP = 1000;

    private final BoardRepository boardRepository;
    private final TaskColumnRepository taskColumnRepository;
    private final CardRepository cardRepository;
    private final WorkspaceAccessGuard accessGuard;
    private final UserRepository userRepository;
    private final BoardMapper boardMapper;
    private final ColumnMapper columnMapper;

    public List<BoardDto> list(Long workspaceId, String username) {
        Long userId = currentUserId(username);
        accessGuard.requireMembership(workspaceId, userId);
        return boardRepository.findByWorkspaceId(workspaceId).stream()
                .map(boardMapper::toDto)
                .toList();
    }

    @Transactional
    public BoardDetailDto create(Long workspaceId, String username, BoardCreateDto dto) {
        Long userId = currentUserId(username);
        WorkspaceMembership membership = accessGuard.requireRole(workspaceId, userId, WorkspaceRole.ADMIN);

        Board board = new Board();
        board.setName(dto.getName());
        board.setWorkspace(membership.getWorkspace());
        boardRepository.save(board);

        int position = DEFAULT_COLUMN_GAP;
        for (String name : DEFAULT_COLUMN_NAMES) {
            TaskColumn column = new TaskColumn();
            column.setName(name);
            column.setPosition(position);
            column.setBoard(board);
            taskColumnRepository.save(column);
            position += DEFAULT_COLUMN_GAP;
        }
        boardRepository.flush();

        List<ColumnWithCardsDto> columns = taskColumnRepository.findByBoardIdOrderByPosition(board.getId()).stream()
                .map(column -> columnMapper.toWithCardsDto(column, List.of()))
                .toList();

        return boardMapper.toDetailDto(board, columns);
    }

    public BoardDetailDto get(Long boardId, String username) {
        Board board = boardRepository.findByIdFetchColumns(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tableau introuvable"));
        Long userId = currentUserId(username);
        accessGuard.requireMembership(board.getWorkspace().getId(), userId);

        List<Long> columnIds = board.getColumns().stream().map(TaskColumn::getId).toList();
        Map<Long, List<Card>> cardsByColumnId = columnIds.isEmpty()
                ? Map.of()
                : cardRepository.findByTaskColumnIdInOrderByPosition(columnIds).stream()
                        .collect(Collectors.groupingBy(card -> card.getTaskColumn().getId()));

        List<ColumnWithCardsDto> columns = board.getColumns().stream()
                .map(column -> columnMapper.toWithCardsDto(column, cardsByColumnId.getOrDefault(column.getId(), List.of())))
                .toList();

        return boardMapper.toDetailDto(board, columns);
    }

    @Transactional
    public BoardDto update(Long boardId, String username, BoardUpdateDto dto) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForBoard(boardId, userId, WorkspaceRole.ADMIN);

        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tableau introuvable"));
        board.setName(dto.getName());

        return boardMapper.toDto(board);
    }

    @Transactional
    public void delete(Long boardId, String username) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForBoard(boardId, userId, WorkspaceRole.ADMIN);

        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tableau introuvable"));
        boardRepository.delete(board);
    }

    private Long currentUserId(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"))
                .getId();
    }
}
