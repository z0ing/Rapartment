package com.rapartment.web.app.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.web.app.vo.agreement.AgreementDetailVo;
import com.rapartment.web.app.vo.agreement.AgreementItemVo;

import java.util.List;

public interface LeaseAgreementService extends IService<LeaseAgreement> {

    List<AgreementItemVo> listItem(String phone);

    AgreementDetailVo getDetailById(Long id, String phone);
}
