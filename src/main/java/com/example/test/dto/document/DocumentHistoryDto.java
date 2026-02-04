package com.example.test.dto.document;

import com.example.test.dto.history.HistoryDto;
import com.example.test.models.enums.Status;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Builder
@Getter
public class DocumentHistoryDto {
    private String name;
    private String author;
    private Status status;
    private LocalDateTime createdAt;
    private List<HistoryDto> histories;
}
