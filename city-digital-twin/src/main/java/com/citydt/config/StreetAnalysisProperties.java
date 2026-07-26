package com.citydt.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.street-analysis")
public class StreetAnalysisProperties {
    /** 是否启用 SegFormer 语义分割服务 */
    private boolean enabled = true;
    /** Python 分析服务地址 */
    private String baseUrl = "http://127.0.0.1:8090";
    private int timeoutSeconds = 120;
    /** 远程服务不可用时是否降级为本地像素分析 */
    private boolean fallbackLocal = true;
}
