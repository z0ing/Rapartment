package com.rapartment.web.admin.controller.lease;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.model.enums.LeaseStatus;
import com.rapartment.web.admin.service.LeaseAgreementService;
import com.rapartment.web.admin.vo.agreement.AgreementQueryVo;
import com.rapartment.web.admin.vo.agreement.AgreementVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    @PostMapping("update")
    public void update(@RequestBody LeaseAgreement agreement) {
        leaseAgreementService.updateAgreement(agreement);
    }

    @GetMapping("page")
    public IPage<AgreementVo> page(@RequestParam long current,
                                   @RequestParam long size,
                                   AgreementQueryVo queryVo) {
        return leaseAgreementService.pageItem(new Page<>(current, size), queryVo);
    }

    @GetMapping("detail")
    public AgreementVo detail(@RequestParam Long id) {
        return leaseAgreementService.getAgreementById(id);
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
