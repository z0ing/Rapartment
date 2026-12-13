package com.rapartment.model.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rapartment.model.entity.ContractFile;

/**
 * 合同链专用 Mapper：这张表被 ai（写入）与 web-admin（人审读取）两个进程共用，
 * 所以随实体一起放 core；后台业务表的 Mapper 仍留在 web-admin。
 */
public interface ContractFileMapper extends BaseMapper<ContractFile> {
}
