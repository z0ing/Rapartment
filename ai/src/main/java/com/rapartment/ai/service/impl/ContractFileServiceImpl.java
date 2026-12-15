package com.rapartment.ai.service.impl;

import com.rapartment.ai.config.MinioProperties;
import com.rapartment.ai.service.ContractFileService;
import com.rapartment.ai.service.ContractTextExtractor;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ContractFile;
import com.rapartment.model.mapper.ContractFileMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ContractFileServiceImpl implements ContractFileService {

    private static final Logger log = LoggerFactory.getLogger(ContractFileServiceImpl.class);

    /** 白名单与 b5⑤ 的抽取分支一一对应：docx 走 POI、pdf 走 PDFBox、md/txt 直读。收了别的后缀也抽不出正文 */
    private static final Set<String> ALLOWED_EXT = Set.of("pdf", "docx", "md", "txt");
    /** 对象键的目录前缀，和图片（graph_info 走根目录/日期）分开，桶里能一眼认出哪批是要审核的合同 */
    private static final String OBJECT_DIR = "contract";

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private MinioProperties properties;

    @Autowired
    private ContractFileMapper contractFileMapper;

    @Autowired
    private ContractTextExtractor extractor;

    @Override
    public ContractFile upload(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new LeaseException(ResultCodeEnum.FILE_EMPTY);
        String originalName = file.getOriginalFilename();
        String ext = extOf(originalName);
        if (!ALLOWED_EXT.contains(ext)) throw new LeaseException(ResultCodeEnum.FILE_TYPE_NOT_SUPPORTED);

        // 键里只放 UUID 不放原文件名：原名可能带姓名或身份证，不该出现在可枚举的对象路径上；原名另存库
        String objectKey = OBJECT_DIR + "/" + new SimpleDateFormat("yyyyMMdd").format(new Date())
                + "/" + UUID.randomUUID() + "." + ext;
        putToBucket(file, objectKey);

        ContractFile record = new ContractFile();
        record.setOriginalName(originalName);
        record.setBucket(properties.getBucketName());
        record.setObjectKey(objectKey);
        record.setFileExt(ext);
        record.setContentType(file.getContentType());
        record.setFileSize(file.getSize());
        try {
            contractFileMapper.insert(record);   // create_time / is_deleted 由 core 的填充器补齐
        } catch (Exception e) {
            // 库里没这行，对象就是没人认领的孤儿。留键便于手清，不自动删：补偿动作自己也可能失败，
            // 删错比留着更糟。顺序反过来（先落库再传桶）会更糟——库里留下一条指向不存在对象的死行
            log.error("合同登记入库失败，孤儿对象待清理 objectKey={}", objectKey, e);
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        return record;
    }

    @Override
    public ContractFile requireById(Long id) {
        ContractFile record = contractFileMapper.selectById(id);
        if (record == null) throw new LeaseException(ResultCodeEnum.CONTRACT_FILE_NOT_FOUND);
        return record;
    }

    @Override
    public List<ContractFile> listRecent() {
        return contractFileMapper.selectList(new LambdaQueryWrapper<ContractFile>()
                .orderByDesc(ContractFile::getId)
                .last("limit 20"));
    }

    @Override
    public String extractText(Long id) {
        ContractFile record = requireById(id);
        return extractor.extract(record.getFileExt(), readFromBucket(record));
    }

    /** 桶是私有的，取字节只能带着密钥走 SDK——这也是④里不给匿名读策略的代价与回报 */
    private byte[] readFromBucket(ContractFile record) {
        try (InputStream in = minioClient.getObject(GetObjectArgs.builder()
                .bucket(record.getBucket())
                .object(record.getObjectKey())
                .build())) {
            return in.readAllBytes();
        } catch (Exception e) {
            log.error("对象存储读取失败 bucket={} objectKey={}", record.getBucket(), record.getObjectKey(), e);
            throw new LeaseException(ResultCodeEnum.FILE_STORAGE_ERROR);
        }
    }

    private void putToBucket(MultipartFile file, String objectKey) {
        String bucket = properties.getBucketName();
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                // 只建桶，不下发匿名读策略：合同含身份证与手机号，桶保持私有（demo-05 给图片配公开读，这里刻意不照搬）
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .contentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType())
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build());
        } catch (Exception e) {
            // SDK 全是受检异常；原因写日志，响应只给 705，不把内网地址与凭据错误抛给调用方
            log.error("对象存储写入失败 bucket={} objectKey={}", bucket, objectKey, e);
            throw new LeaseException(ResultCodeEnum.FILE_STORAGE_ERROR);
        }
    }

    private static String extOf(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase();
    }
}
