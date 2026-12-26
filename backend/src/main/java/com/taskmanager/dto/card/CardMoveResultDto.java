package com.taskmanager.dto.card;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class CardMoveResultDto {

    private final CardDto movedCard;
    private final List<CardDto> columnCards;
}
