package com.rapartment.web.admin.controller.system;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.SystemPost;
import com.rapartment.model.enums.BaseStatus;
import com.rapartment.web.admin.service.SystemPostService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/system/post")
public class SystemPostController {

    @Autowired
    private SystemPostService systemPostService;

    @GetMapping("page")
    public IPage<SystemPost> page(@RequestParam long current, @RequestParam long size) {
        return systemPostService.page(new Page<>(current, size));
    }

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody SystemPost systemPost) {
        systemPostService.saveOrUpdate(systemPost);
    }

    @DeleteMapping("deleteById")
    public void deleteById(@RequestParam Long id) {
        systemPostService.removeById(id);
    }

    @GetMapping("getById")
    public SystemPost getById(@RequestParam Long id) {
        return systemPostService.getById(id);
    }

    @GetMapping("list")
    public List<SystemPost> list() {
        return systemPostService.list();
    }

    @PostMapping("updateStatusByPostId")
    public void updateStatusByPostId(@RequestParam Long id, @RequestParam BaseStatus status) {
        systemPostService.updateStatus(id, status);
    }
}
