package com.example.test.dto.document;

import jakarta.validation.constraints.NotBlank;

public record DocumentCreateDto(
        @NotBlank(message = "Название не должно быть пустым") String name,
        @NotBlank(message = "Автор не должен быть пустым") String author
) {
}
