package com.rapartment.web.app.controller.history;

import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.common.result.Result;
import com.rapartment.web.app.service.HistoryService;
import com.rapartment.web.app.vo.history.HistoryItemVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/app/history")
public class HistoryController {

    @Autowired
    private HistoryService historyService;

    @GetMapping("list")
    public Result<List<HistoryItemVo>> list() {
        return Result.ok(historyService.listHistory(LoginUserHolder.getLoginUser().getUserId()));
    }
}
