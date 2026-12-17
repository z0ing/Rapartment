package com.rapartment.web.app.controller.agreement;

import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.common.result.Result;
import com.rapartment.web.app.service.LeaseAgreementService;
import com.rapartment.web.app.vo.agreement.AgreementDetailVo;
import com.rapartment.web.app.vo.agreement.AgreementItemVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/app/agreement")
public class LeaseAgreementController {

    @Autowired
    private LeaseAgreementService leaseAgreementService;

    @GetMapping("listItem")
    public Result<List<AgreementItemVo>> listItem() {
        return Result.ok(leaseAgreementService.listItem(LoginUserHolder.getLoginUser().getUsername()));
    }

    @GetMapping("getDetailById")
    public Result<AgreementDetailVo> getDetailById(@RequestParam Long id) {
        return Result.ok(leaseAgreementService.getDetailById(id, LoginUserHolder.getLoginUser().getUsername()));
    }
}
