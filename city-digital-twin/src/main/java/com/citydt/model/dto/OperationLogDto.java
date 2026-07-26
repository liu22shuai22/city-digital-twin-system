package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OperationLogDto {
    private Long id;
    private String adminUser;
    private String operation;
    private String targetType;
    private Long targetId;
    private String details;
    private LocalDateTime createdAt;
}
