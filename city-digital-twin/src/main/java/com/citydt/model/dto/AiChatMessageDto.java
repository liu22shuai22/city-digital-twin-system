package com.citydt.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiChatMessageDto {

    @NotBlank(message = "消息角色不能为空")
    @Pattern(regexp = "user|assistant", message = "角色仅支持 user 或 assistant")
    private String role;

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 2000, message = "单条消息过长")
    private String content;
}
