package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.model.entity.CityInfo;
import com.rapartment.model.entity.DistrictInfo;
import com.rapartment.model.entity.ProvinceInfo;
import com.rapartment.web.admin.mapper.LabelInfoMapper;
import com.rapartment.web.admin.service.CityInfoService;
import com.rapartment.web.admin.service.DistrictInfoService;
import com.rapartment.web.admin.service.ProvinceInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/region")
public class RegionInfoController {

    @Autowired
    private ProvinceInfoService provinceInfoService;

    @Autowired
    private CityInfoService cityInfoService;

    @Autowired
    private DistrictInfoService districtInfoService;

    @GetMapping("province/list")
    public List<ProvinceInfo> list(){
        return provinceInfoService.list();
    }

    @GetMapping("city/listByProvinceId")
    public List<CityInfo> listByProvinceId(@RequestParam Long id){
        LambdaQueryWrapper<CityInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(id != null, CityInfo::getProvinceId, id);
        return cityInfoService.list(wrapper);
    }

    @GetMapping("district/listByCityId")
    public List<DistrictInfo> listByCityId(@RequestParam Long id){
        LambdaQueryWrapper<DistrictInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(id != null, DistrictInfo::getCityId, id);
        return districtInfoService.list(wrapper);
    }
}
