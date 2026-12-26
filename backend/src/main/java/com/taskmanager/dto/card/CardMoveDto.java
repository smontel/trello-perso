package com.taskmanager.dto.card;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CardMoveDto {

    @NotNull(message = "La colonne cible est obligatoire")
    private Long targetColumnId;

    private Long previousCardId;

    @NotNull(message = "La version est obligatoire")
    private Long version;
}
