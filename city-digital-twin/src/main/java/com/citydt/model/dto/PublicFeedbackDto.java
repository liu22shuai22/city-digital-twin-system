package com.citydt.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PublicFeedbackDto {

    @NotNull(message = "lng 不能为空")
    private Double lng;

    @NotNull(message = "lat 不能为空")
    private Double lat;

    @NotBlank(message = "content 不能为空")
    private String content;

    @NotBlank(message = "category 不能为空")
    private String category;

    private String imageUrl;

    /** 位置文字描述（逆地理或用户确认） */
    private String address;
}
