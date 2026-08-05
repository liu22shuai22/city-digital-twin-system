package com.citydt.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConfigHistoryDto {
    private Long id;
    private String configKey;
    private String oldValue;
    private String newValue;
    private String modifyBy;
    private LocalDateTime modifyTime;
}
