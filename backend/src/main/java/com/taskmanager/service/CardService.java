package com.taskmanager.service;

import com.taskmanager.dto.card.CardCreateDto;
import com.taskmanager.dto.card.CardDto;
import com.taskmanager.dto.card.CardMoveDto;
import com.taskmanager.dto.card.CardMoveResultDto;
import com.taskmanager.dto.card.CardUpdateDto;
import com.taskmanager.entity.Card;
import com.taskmanager.entity.TaskColumn;
import com.taskmanager.entity.WorkspaceRole;
import com.taskmanager.exception.ConflictException;
import com.taskmanager.exception.InvalidRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.CardMapper;
import com.taskmanager.realtime.BoardRealtimeEvent;
import com.taskmanager.repository.CardRepository;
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
public class CardService {

    private final CardRepository cardRepository;
    private final TaskColumnRepository taskColumnRepository;
    private final WorkspaceAccessGuard accessGuard;
    private final UserRepository userRepository;
    private final PositionAllocator positionAllocator;
    private final CardMapper cardMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public CardDto create(Long columnId, String username, CardCreateDto dto) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForColumn(columnId, userId, WorkspaceRole.MEMBER);

        TaskColumn column = taskColumnRepository.findByIdForUpdate(columnId)
                .orElseThrow(() -> new ResourceNotFoundException("Colonne introuvable"));

        List<Card> cards = cardRepository.findByTaskColumnIdOrderByPosition(columnId);
        Integer lastPosition = cards.isEmpty() ? null : cards.get(cards.size() - 1).getPosition();
        int position = positionAllocator.calculerPosition(lastPosition, null).getAsInt();

        Card card = cardMapper.toEntity(dto);
        card.setPosition(position);
        card.setTaskColumn(column);
        cardRepository.save(card);
        cardRepository.flush();

        CardDto result = cardMapper.toDto(card);
        eventPublisher.publishEvent(new BoardRealtimeEvent(column.getBoard().getId(), "CARD_CREATED", result));
        return result;
    }

    public CardDto get(Long cardId, String username) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Carte introuvable"));
        Long userId = currentUserId(username);
        accessGuard.requireRoleForCard(cardId, userId, WorkspaceRole.MEMBER);

        return cardMapper.toDto(card);
    }

    @Transactional
    public CardDto update(Long cardId, String username, CardUpdateDto dto) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForCard(cardId, userId, WorkspaceRole.MEMBER);

        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Carte introuvable"));

        if (!dto.getVersion().equals(card.getVersion())) {
            throw new ConflictException("Version périmée");
        }

        card.setName(dto.getName());
        card.setDescription(dto.getDescription());
        card.setPriority(dto.getPriority());
        cardRepository.flush();

        CardDto result = cardMapper.toDto(card);
        eventPublisher.publishEvent(new BoardRealtimeEvent(card.getTaskColumn().getBoard().getId(), "CARD_UPDATED", result));
        return result;
    }

    @Transactional
    public void delete(Long cardId, String username) {
        Long userId = currentUserId(username);
        accessGuard.requireRoleForCard(cardId, userId, WorkspaceRole.MEMBER);

        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Carte introuvable"));
        Long boardId = card.getTaskColumn().getBoard().getId();
        cardRepository.delete(card);

        eventPublisher.publishEvent(new BoardRealtimeEvent(boardId, "CARD_DELETED", cardId));
    }

    @Transactional
    public CardMoveResultDto move(Long cardId, String username, CardMoveDto dto) {
        Card movedCard = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Carte introuvable"));

        Long userId = currentUserId(username);
        accessGuard.requireRoleForCard(cardId, userId, WorkspaceRole.MEMBER);

        TaskColumn targetColumn = taskColumnRepository.findById(dto.getTargetColumnId())
                .orElseThrow(() -> new ResourceNotFoundException("Colonne cible introuvable"));

        Long sourceBoardId = movedCard.getTaskColumn().getBoard().getId();
        if (!targetColumn.getBoard().getId().equals(sourceBoardId)) {
            throw new InvalidRequestException("La colonne cible doit appartenir au même tableau");
        }
        if (dto.getPreviousCardId() != null && dto.getPreviousCardId().equals(cardId)) {
            throw new InvalidRequestException("Une carte ne peut pas être positionnée après elle-même");
        }

        if (!dto.getVersion().equals(movedCard.getVersion())) {
            throw new ConflictException("Version périmée");
        }

        Long targetColumnId = dto.getTargetColumnId();
        taskColumnRepository.findByIdForUpdate(targetColumnId)
                .orElseThrow(() -> new ResourceNotFoundException("Colonne cible introuvable"));

        List<Card> siblings = siblingsWithout(targetColumnId, cardId);

        int targetIndex;
        if (dto.getPreviousCardId() == null) {
            targetIndex = 0;
        } else {
            int previousIndex = indexOf(siblings, dto.getPreviousCardId());
            if (previousIndex < 0) {
                throw new ConflictException("La carte de référence n'est plus dans cette colonne");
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
            List<Long> idsTries = siblings.stream().map(Card::getId).toList();
            positionAllocator.renumeroter(idsTries, cardRepository::updatePosition);

            // clearAutomatically = true détache tout le contexte de persistance : movedCard doit
            // être rechargée aussi, sinon le setPosition/setTaskColumn qui suit ne porte plus sur
            // une entité gérée et le flush ne persiste rien.
            movedCard = cardRepository.findById(cardId)
                    .orElseThrow(() -> new ResourceNotFoundException("Carte introuvable"));
            siblings = siblingsWithout(targetColumnId, cardId);
            previousPosition = targetIndex == 0 ? null : siblings.get(targetIndex - 1).getPosition();
            nextPosition = targetIndex >= siblings.size() ? null : siblings.get(targetIndex).getPosition();
            newPosition = positionAllocator.calculerPosition(previousPosition, nextPosition)
                    .orElseThrow(() -> new IllegalStateException("Renumérotation incohérente"));
        }

        movedCard.setTaskColumn(targetColumn);
        movedCard.setPosition(newPosition);
        cardRepository.flush();

        List<CardDto> columnCards = cardRepository.findByTaskColumnIdOrderByPosition(targetColumnId).stream()
                .map(cardMapper::toDto)
                .toList();

        CardMoveResultDto result = new CardMoveResultDto(cardMapper.toDto(movedCard), columnCards);
        eventPublisher.publishEvent(new BoardRealtimeEvent(targetColumn.getBoard().getId(), "CARD_MOVED", result));
        return result;
    }

    private List<Card> siblingsWithout(Long columnId, Long excludedCardId) {
        return cardRepository.findByTaskColumnIdOrderByPosition(columnId).stream()
                .filter(c -> !c.getId().equals(excludedCardId))
                .toList();
    }

    private int indexOf(List<Card> list, Long id) {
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
