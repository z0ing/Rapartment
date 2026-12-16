package com.rapartment.web.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.web.admin.vo.agreement.AgreementQueryVo;
import com.rapartment.web.admin.vo.agreement.AgreementVo;
import org.apache.ibatis.annotations.Param;

public interface LeaseAgreementMapper extends BaseMapper<LeaseAgreement> {

    IPage<AgreementVo> pageItem(Page<AgreementVo> page, @Param("queryVo") AgreementQueryVo queryVo);
}
