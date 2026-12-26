package com.taskmanager.dto.card;

import com.taskmanager.entity.CustomPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CardUpdateDto {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 200, message = "Le nom ne doit pas dépasser 200 caractères")
    private String name;

    @Size(max = 10000, message = "La description ne doit pas dépasser 10000 caractères")
    private String description;

    private CustomPriority priority;

    @NotNull(message = "La version est obligatoire")
    private Long version;
}
