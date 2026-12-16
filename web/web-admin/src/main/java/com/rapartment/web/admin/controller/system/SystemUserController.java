package com.rapartment.web.admin.controller.system;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.SystemUser;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.service.SystemUserService;
import com.rapartment.web.admin.vo.system.user.SystemUserItemVo;
import com.rapartment.web.admin.vo.system.user.SystemUserQueryVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/system/user")
public class SystemUserController {

    @Autowired
    private SystemUserService systemUserService;

    @GetMapping("page")
    public IPage<SystemUserItemVo> page(@RequestParam long current,
                                        @RequestParam long size,
                                        SystemUserQueryVo queryVo) {
        return systemUserService.pageItem(new Page<>(current, size), queryVo);
    }

    @GetMapping("getById")
    public SystemUserItemVo getById(@RequestParam Long id) {
        return systemUserService.getDetailById(id);
    }

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody SystemUser systemUser) {
        systemUserService.saveOrUpdateUser(systemUser);
    }

    @GetMapping("isUserNameAvailable")
    public boolean isUserNameAvailable(@RequestParam String username) {
        return systemUserService.isUsernameAvailable(username);
    }

    @DeleteMapping("deleteById")
    public void deleteById(@RequestParam Long id) {
        systemUserService.removeById(id);
    }

    @PostMapping("updateStatusByUserId")
    public void updateStatusByUserId(@RequestParam Long id, @RequestParam BaseStatus status) {
        systemUserService.updateStatus(id, status);
    }
}
