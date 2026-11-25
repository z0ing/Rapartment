package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.FeeKey;
import com.rapartment.web.admin.service.FeeKeyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/fee")
public class FeeController {

    @Autowired
    private FeeKeyService service;

    @GetMapping("page")
    public Page<FeeKey> page(@RequestParam Long current, @RequestParam Long size) {
        return service.page(new Page<>(current, size), null);
    }

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestParam FeeKey feeKey) {
        service.saveOrUpdate(feeKey);
    }

    @DeleteMapping("deleteById")
    public void deleteById(@RequestParam Long id) {
        service.removeById(id);
    }

}
