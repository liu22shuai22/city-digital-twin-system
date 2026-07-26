package com.citydt.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateFeedbackStatusDto {
    @NotBlank(message = "反馈状态不能为空")
    @Pattern(regexp = "open|reviewed|closed", message = "反馈状态仅支持 open、reviewed、closed")
    private String status;

    private String resultDesc;
}
