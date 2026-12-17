package com.rapartment.web.app.controller.region;

import com.rapartment.common.result.Result;
import com.rapartment.model.entity.CityInfo;
import com.rapartment.model.entity.DistrictInfo;
import com.rapartment.model.entity.ProvinceInfo;
import com.rapartment.web.app.service.RegionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/app/region")
public class RegionController {

    @Autowired
    private RegionService regionService;

    @GetMapping("province/list")
    public Result<List<ProvinceInfo>> listProvince() {
        return Result.ok(regionService.listProvinces());
    }

    @GetMapping("city/listByProvinceId")
    public Result<List<CityInfo>> listCityByProvinceId(@RequestParam Long id) {
        return Result.ok(regionService.listCitiesByProvinceId(id));
    }

    @GetMapping("district/listByCityId")
    public Result<List<DistrictInfo>> listDistrictByCityId(@RequestParam Long id) {
        return Result.ok(regionService.listDistrictsByCityId(id));
    }
}
