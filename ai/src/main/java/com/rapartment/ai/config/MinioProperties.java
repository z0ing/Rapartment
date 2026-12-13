package com.rapartment.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 对象存储连接参数：endpoint 与桶名是标识符，明文进 application.yml；
 * 密钥两行只进被 gitignore 的 application-local.yml。
 */
@Data
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {
    private String endpoint;
    private String accessKey;
    private String secretKey;
    private String bucketName;
}
