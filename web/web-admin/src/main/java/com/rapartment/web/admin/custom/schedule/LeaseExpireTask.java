package com.rapartment.web.admin.custom.schedule;

import com.rapartment.web.admin.service.LeaseAgreementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LeaseExpireTask {

    @Autowired
    private LeaseAgreementService leaseAgreementService;

    /**
     * 每天 03:00 扫到期租约。
     * 漏扫不需要补偿逻辑：条件是「状态=已签约 且 结束日 < 今天」，下一轮自然把错过的补上。
     * 重复执行不会重复改：状态一改，第二轮条件就匹配不到，影响 0 行。
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void expireOverdueAgreements() {
        leaseAgreementService.scanExpired();
    }
}
