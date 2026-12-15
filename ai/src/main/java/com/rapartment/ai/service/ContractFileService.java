package com.rapartment.ai.service;

import com.rapartment.model.entity.ContractFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ContractFileService {

    /** 校验 → 落桶 → 落库，返回登记行（含 id 与 objectKey，后续抽取与审核都按 id 寻址） */
    ContractFile upload(MultipartFile file);

    ContractFile requireById(Long id);

    /** 最近 20 条登记（b9④ 合同审核页选择对象用）；不列桶内对象，避免暴露对象键全集 */
    List<ContractFile> listRecent();

    /** 从桶里取回原件字节，抽成正文（b5⑤）；b5⑦ 的装配阶段调的就是它 */
    String extractText(Long id);
}
