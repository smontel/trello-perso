package com.taskmanager.mapper;

import com.taskmanager.dto.card.CardCreateDto;
import com.taskmanager.dto.card.CardDto;
import com.taskmanager.entity.Card;
import org.springframework.stereotype.Component;

@Component
public class CardMapper {

    public CardDto toDto(Card card) {
        return new CardDto(
                card.getId(),
                card.getTaskColumn().getId(),
                card.getName(),
                card.getDescription(),
                card.getPosition(),
                card.getPriority(),
                card.getVersion(),
                card.getCreatedAt(),
                card.getUpdatedAt()
        );
    }

    public Card toEntity(CardCreateDto dto) {
        Card card = new Card();
        card.setName(dto.getName());
        card.setDescription(dto.getDescription());
        card.setPriority(dto.getPriority());
        return card;
    }
}
