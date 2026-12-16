package com.rapartment.web.admin.custom.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {
    private String endpoint;
    private String bucket;
    private String accessKey;
    private String secretKey;
}
