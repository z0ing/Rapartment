package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.model.enums.ItemType;
import com.rapartment.web.admin.service.LabelInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


import java.util.List;


@RestController
@RequestMapping("/admin/label")
public class LabelInfoController {

    @Autowired
    private LabelInfoService service;

    @GetMapping("list")
    public List<LabelInfo> list(@RequestParam(required = false) ItemType type){
        LambdaQueryWrapper<LabelInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(type!=null,LabelInfo::getType,type);
        return service.list(wrapper);
    }

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody LabelInfo labelInfo){
        service.saveOrUpdate(labelInfo);
    }

    @DeleteMapping("deleteById")
    public void deleteById(@RequestParam Long id){
        service.removeById(id);
    }


}
