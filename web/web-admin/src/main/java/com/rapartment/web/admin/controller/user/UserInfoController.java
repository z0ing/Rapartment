package com.rapartment.web.admin.controller.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.UserInfo;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.service.UserInfoService;
import com.rapartment.web.admin.vo.user.UserInfoQueryVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/user")
public class UserInfoController {

    @Autowired
    private UserInfoService userInfoService;

    @GetMapping("page")
    public IPage<UserInfo> page(@RequestParam long current,
                                @RequestParam long size,
                                UserInfoQueryVo queryVo) {
        LambdaQueryWrapper<UserInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(queryVo.getPhone() != null, UserInfo::getPhone, queryVo.getPhone());
        wrapper.eq(queryVo.getStatus() != null, UserInfo::getStatus, queryVo.getStatus());
        return userInfoService.page(new Page<>(current, size), wrapper);
    }

    @PostMapping("updateStatusById")
    public void updateStatusById(@RequestParam Long id, @RequestParam BaseStatus status) {
        userInfoService.updateStatus(id, status);
    }
}
