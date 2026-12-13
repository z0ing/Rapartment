package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.FeeValue;
import com.rapartment.web.admin.service.FeeValueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/feeValue")
public class FeeValueController {

    @Autowired
    private FeeValueService service;

    @GetMapping("ListByTypeId")
    public List<FeeValue> listByType(@RequestParam Long id) {
        return service.list(new LambdaQueryWrapper<FeeValue>()
                .eq(FeeValue::getFeeKeyId, id));
    }

    @GetMapping("page")
    public Page<FeeValue> page(@RequestParam Long current, @RequestParam Long size) {
        return service.page(new Page<>(current, size), null);
    }

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody FeeValue feeValue) {
        service.saveOrUpdate(feeValue);
    }

    @DeleteMapping("deleteById")
    public void deleteById(@RequestParam Long id) {
        service.removeById(id);
    }
}
