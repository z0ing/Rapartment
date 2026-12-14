package com.rapartment.model.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rapartment.model.entity.ContractReview;

/** ai 写入、后台人审列表读取，与 ContractFileMapper 同处 core（跨进程共用） */
public interface ContractReviewMapper extends BaseMapper<ContractReview> {
}
