package com.rapartment.web.admin.service.impl;

import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.web.admin.custom.config.MinioProperties;
import com.rapartment.web.admin.service.FileService;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class FileServiceImpl implements FileService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Autowired
    private MinioClient minioClient;
    @Autowired
    private MinioProperties properties;

    @Override
    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }

        try {
            boolean bucketExists = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(properties.getBucket()).build());
            if (!bucketExists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(properties.getBucket()).build());
                minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                        .bucket(properties.getBucket())
                        .config(publicReadPolicy(properties.getBucket()))
                        .build());
            }

            String originalName = StringUtils.hasText(file.getOriginalFilename())
                    ? file.getOriginalFilename().replaceAll("[\\\\/]", "_")
                    : "file";
            String objectName = "images/" + LocalDate.now().format(DATE_FORMAT)
                    + "/" + UUID.randomUUID() + "-" + originalName;
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectName)
                    .contentType(file.getContentType())
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build());

            return properties.getEndpoint() + "/" + properties.getBucket() + "/" + objectName;
        } catch (Exception e) {
            throw new LeaseException(ResultCodeEnum.SERVICE_ERROR);
        }
    }

    /** 桶首次创建时只放开 images/* 匿名读：前端 <img> 直接引用返回的 URL，不能靠签名 */
    private String publicReadPolicy(String bucket) {
        return """
                {
                  "Statement" : [ {
                    "Action" : "s3:GetObject",
                    "Effect" : "Allow",
                    "Principal" : "*",
                    "Resource" : "arn:aws:s3:::%s/images/*"
                  } ],
                  "Version" : "2012-10-17"
                }
                """.formatted(bucket);
    }
}
