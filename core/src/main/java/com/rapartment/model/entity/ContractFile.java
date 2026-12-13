package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 合同原件在对象存储里的登记行：桶名 + 对象键 + 元信息，字节本身不在库里。
 * 放 core 而不是 ai，是因为 b7 的人工复核列表要由 web-admin 读同一张表。
 */
@Data
@TableName("contract_file")
public class ContractFile extends BaseEntity {
    private String originalName;
    private String bucket;
    private String objectKey;
    /** 小写后缀，白名单校验后落库，决定正文抽取分支 */
    private String fileExt;
    /** 客户端申报的 MIME，不可信，仅作记录 */
    private String contentType;
    private Long fileSize;
}
