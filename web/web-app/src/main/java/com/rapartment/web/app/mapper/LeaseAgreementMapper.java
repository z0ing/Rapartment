package com.rapartment.web.app.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.web.app.vo.agreement.AgreementItemVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface LeaseAgreementMapper extends BaseMapper<LeaseAgreement> {

    List<AgreementItemVo> listItem(@Param("phone") String phone);
}
