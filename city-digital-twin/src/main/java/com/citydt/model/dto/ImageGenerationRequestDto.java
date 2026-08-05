package com.citydt.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ImageGenerationRequestDto {

    @NotBlank(message = "请输入画面描述")
    @Size(max = 200, message = "描述不要超过 200 字")
    private String prompt;

    private String negativePrompt;

    private String imageSize = "1024x1024";

    /** 可选：基于本人街拍做图生图（改造想象） */
    private Long photoId;
}
