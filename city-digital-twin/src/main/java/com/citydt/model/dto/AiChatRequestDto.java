package com.citydt.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class AiChatRequestDto {

    /** 当前 H5 页面路径，用于上下文提示 */
    private String routePath;

    /**
     * 自定义系统提示词。仅内部服务调用生效；公开 /ai/chat 接口会忽略该字段。
     */
    private String systemPrompt;

    /** 当前用户位置（可选，用于上下文感知） */
    private LocationDto currentLocation;

    @NotEmpty(message = "messages 不能为空")
    @Size(max = 24, message = "对话条数过多")
    @Valid
    private List<AiChatMessageDto> messages;

    @Data
    public static class LocationDto {
        private Double lng;
        private Double lat;
        private String address;
    }
}
