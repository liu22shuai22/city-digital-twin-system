package com.citydt.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /** 文件存储根目录（相对项目运行目录或绝对路径） */
    private String dir = "uploads";

    /** 单文件最大 MB */
    private int maxSizeMb = 5;

    /** 对外访问路径前缀 */
    private String publicBasePath = "/uploads";
}
