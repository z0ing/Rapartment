package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.model.enums.ItemType;
import com.rapartment.web.admin.service.FacilityInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/facility")
public class FacilityInfoController {

    @Autowired
    private FacilityInfoService service;

    @GetMapping("list")
    public List<FacilityInfo> list(@RequestParam(required = false) ItemType type){
        LambdaQueryWrapper<FacilityInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(type != null, FacilityInfo::getType, type);
        return service.list(wrapper);
    }

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody FacilityInfo facilityInfo){
        service.saveOrUpdate(facilityInfo);
    }

    @DeleteMapping("deleteById")
    public void deleteById(@RequestParam Long id){
        service.removeById(id);
    }

}
