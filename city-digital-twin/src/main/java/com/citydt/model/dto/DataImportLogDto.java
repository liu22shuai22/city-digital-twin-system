package com.citydt.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DataImportLogDto {
    private Long id;
    private String tableName;
    private String sourceDesc;
    private Integer recordCount;
    private LocalDateTime importTime;
    private String status;
}
