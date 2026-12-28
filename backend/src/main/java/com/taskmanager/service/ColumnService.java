package com.taskmanager.service;

import com.taskmanager.dto.column.ColumnCreateDto;
import com.taskmanager.dto.column.ColumnDto;
import com.taskmanager.dto.column.ColumnMoveDto;
import com.taskmanager.dto.column.ColumnMoveResultDto;
import com.taskmanager.dto.column.ColumnUpdateDto;
import com.taskmanager.entity.Board;
import com.taskmanager.entity.TaskColumn;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.exception.ConflictException;
import com.taskmanager.exception.InvalidRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.ColumnMapper;
import com.taskmanager.realtime.BoardRealtimeEvent;
import com.taskmanager.repository.BoardRepository;
import com.taskmanager.repository.TaskColumnRepository;
import com.taskmanager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.OptionalInt;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ColumnService {

    private final TaskColumnRepository taskColumnRepository;
    private final BoardRepository boardRepository;
    private final WorkspaceAccessGuard accessGuard;
    private final UserRepository userRepository;
    private final PositionAllocator positionAllocator;
    private final ColumnMapper columnMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ColumnDto create(Long boardId, String username, ColumnCreateDto dto) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForBoard(boardId, userId, WorkspaceRole.ADMIN);

        Board board = boardRepository.findByIdForUpdate(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tableau introuvable"));

        List<TaskColumn> columns = taskColumnRepository.findByBoardIdOrderByPosition(boardId);
        Integer lastPosition = columns.isEmpty() ? null : columns.get(columns.size() - 1).getPosition();
        int position = positionAllocator.calculerPosition(lastPosition, null).getAsInt();

        TaskColumn column = new TaskColumn();
        column.setName(dto.getName());
        column.setPosition(position);
        column.setBoard(board);
        taskColumnRepository.save(column);
        taskColumnRepository.flush();

        ColumnDto result = columnMapper.toDto(column);
        eventPublisher.publishEvent(new BoardRealtimeEvent(boardId, "COLUMN_CREATED", result));
        return result;
    }

    @Transactional
    public ColumnDto update(Long columnId, String username, ColumnUpdateDto dto) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForColumn(columnId, userId, WorkspaceRole.ADMIN);

        TaskColumn column = taskColumnRepository.findById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Colonne introuvable"));

        if (!dto.getVersion().equals(column.getVersion())) {
            throw new ConflictException("Version périmée");
        }

        column.setName(dto.getName());
        taskColumnRepository.flush();

        ColumnDto result = columnMapper.toDto(column);
        eventPublisher.publishEvent(new BoardRealtimeEvent(column.getBoard().getId(), "COLUMN_UPDATED", result));
        return result;
    }

    @Transactional
    public ColumnMoveResultDto move(Long columnId, String username, ColumnMoveDto dto) {
        TaskColumn movedColumn = taskColumnRepository.findById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Colonne introuvable"));

        Long userId = currentUserId(username);
        accessGuard.requireRoleForColumn(columnId, userId, WorkspaceRole.ADMIN);

        Long boardId = movedColumn.getBoard().getId();

        if (dto.getPreviousColumnId() != null && dto.getPreviousColumnId().equals(columnId)) {
            throw new InvalidRequestException("Une colonne ne peut pas être positionnée après elle-même");
        }

        if (!dto.getVersion().equals(movedColumn.getVersion())) {
            throw new ConflictException("Version périmée");
        }

        boardRepository.findByIdForUpdate(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Tableau introuvable"));

        List<TaskColumn> siblings = siblingsWithout(boardId, columnId);

        int targetIndex;
        if (dto.getPreviousColumnId() == null) {
            targetIndex = 0;
        } else {
            int previousIndex = indexOf(siblings, dto.getPreviousColumnId());
            if (previousIndex < 0) {
                throw new ConflictException("La colonne de référence n'est plus dans ce tableau");
            }
            targetIndex = previousIndex + 1;
        }

        Integer previousPosition = targetIndex == 0 ? null : siblings.get(targetIndex - 1).getPosition();
        Integer nextPosition = targetIndex >= siblings.size() ? null : siblings.get(targetIndex).getPosition();

        OptionalInt candidate = positionAllocator.calculerPosition(previousPosition, nextPosition);
        int newPosition;
        if (candidate.isPresent()) {
            newPosition = candidate.getAsInt();
        } else {
            List<Long> idsTries = siblings.stream().map(TaskColumn::getId).toList();
            positionAllocator.renumeroter(idsTries, taskColumnRepository::updatePosition);

            // clearAutomatically = true détache tout le contexte de persistance, y compris
            // movedColumn chargée plus haut : il faut aussi la recharger, sinon le setPosition
            // qui suit ne porte plus sur une entité gérée et le flush ne fait rien.
            movedColumn = taskColumnRepository.findById(columnId)
                    .orElseThrow(() -> new ResourceNotFoundException("Colonne introuvable"));
            siblings = siblingsWithout(boardId, columnId);
            previousPosition = targetIndex == 0 ? null : siblings.get(targetIndex - 1).getPosition();
            nextPosition = targetIndex >= siblings.size() ? null : siblings.get(targetIndex).getPosition();
            newPosition = positionAllocator.calculerPosition(previousPosition, nextPosition)
                    .orElseThrow(() -> new IllegalStateException("Renumérotation incohérente"));
        }

        movedColumn.setPosition(newPosition);
        taskColumnRepository.flush();

        List<ColumnDto> boardColumns = taskColumnRepository.findByBoardIdOrderByPosition(boardId).stream()
                .map(columnMapper::toDto)
                .toList();

        ColumnMoveResultDto result = new ColumnMoveResultDto(columnMapper.toDto(movedColumn), boardColumns);
        eventPublisher.publishEvent(new BoardRealtimeEvent(boardId, "COLUMN_MOVED", result));
        return result;
    }

    @Transactional
    public void delete(Long columnId, String username) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForColumn(columnId, userId, WorkspaceRole.ADMIN);

        TaskColumn column = taskColumnRepository.findById(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Colonne introuvable"));
        Long boardId = column.getBoard().getId();
        taskColumnRepository.delete(column);

        eventPublisher.publishEvent(new BoardRealtimeEvent(boardId, "COLUMN_DELETED", columnId));
    }

    private List<TaskColumn> siblingsWithout(Long boardId, Long excludedColumnId) {
        return taskColumnRepository.findByBoardIdOrderByPosition(boardId).stream()
                .filter(c -> !c.getId().equals(excludedColumnId))
                .toList();
    }

    private int indexOf(List<TaskColumn> list, Long id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private Long currentUserId(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"))
                .getId();
    }
}
