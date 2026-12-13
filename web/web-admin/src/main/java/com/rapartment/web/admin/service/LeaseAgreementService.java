package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.model.enums.LeaseStatus;

public interface LeaseAgreementService extends IService<LeaseAgreement> {

    Long saveAgreement(LeaseAgreement agreement);

    void transferStatus(Long id, LeaseStatus target);

    /** 到期扫描：条件更新，返回影响行数；重跑第二次必定是 0，这就是幂等的证据 */
    int scanExpired();
}
