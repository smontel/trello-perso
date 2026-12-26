package com.taskmanager.dto.column;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ColumnMoveDto {

    private Long previousColumnId;

    @NotNull(message = "La version est obligatoire")
    private Long version;
}
