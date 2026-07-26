package com.citydt.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateScenarioDto {
    @NotBlank(message = "方案名称不能为空")
    @Size(max = 150, message = "方案名称长度不能超过150个字符")
    private String name;

    @Size(max = 2000, message = "方案描述长度不能超过2000个字符")
    private String description;

    @Min(value = 0, message = "isBaseline 只能为 0 或 1")
    @Max(value = 1, message = "isBaseline 只能为 0 或 1")
    private Integer isBaseline;
}
