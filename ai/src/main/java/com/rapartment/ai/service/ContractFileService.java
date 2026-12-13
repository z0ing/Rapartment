package com.rapartment.ai.service;

import com.rapartment.model.entity.ContractFile;
import org.springframework.web.multipart.MultipartFile;

public interface ContractFileService {

    /** 校验 → 落桶 → 落库，返回登记行（含 id 与 objectKey，后续抽取与审核都按 id 寻址） */
    ContractFile upload(MultipartFile file);

    ContractFile requireById(Long id);
}
