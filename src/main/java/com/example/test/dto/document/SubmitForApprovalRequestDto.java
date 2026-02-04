package com.example.test.dto.document;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SubmitForApprovalRequestDto(
        @NotNull @Size(min = 1, max = 1000, message = "Список id должен содержать от 1 до 1000 элементов")
        List<Long> ids
) {
}
