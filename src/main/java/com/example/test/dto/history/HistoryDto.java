package com.example.test.dto.history;

import com.example.test.models.enums.Actions;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Builder
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class HistoryDto {
    @JsonIgnore
    private Long documentId;

    private Long userId;

    private Actions action;

    private String description;

    private LocalDateTime createdAt;

}
