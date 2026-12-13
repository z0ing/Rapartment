package com.rapartment.web.admin.controller.lease;

import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.model.enums.LeaseStatus;
import com.rapartment.web.admin.service.LeaseAgreementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/agreement")
public class LeaseAgreementController {

    @Autowired
    private LeaseAgreementService leaseAgreementService;

    /** 路径落在 knife4j 的「租赁信息管理」分组里（/admin/agreement/**） */
    @PostMapping("save")
    public Long save(@RequestBody LeaseAgreement agreement) {
        return leaseAgreementService.saveAgreement(agreement);
    }

    /** 状态码走数字，靠 b4 的 ConverterFactory 转成 LeaseStatus */
    @PostMapping("status")
    public void transfer(@RequestParam Long id, @RequestParam LeaseStatus status) {
        leaseAgreementService.transferStatus(id, status);
    }

    /** 手动触发一次到期扫描，验证幂等用；定时任务是同一个方法 */
    @PostMapping("scan-expired")
    public int scanExpired() {
        return leaseAgreementService.scanExpired();
    }
}
