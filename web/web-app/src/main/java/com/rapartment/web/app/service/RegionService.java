package com.rapartment.web.app.service;

import com.rapartment.model.entity.CityInfo;
import com.rapartment.model.entity.DistrictInfo;
import com.rapartment.model.entity.ProvinceInfo;

import java.util.List;

public interface RegionService {

    List<ProvinceInfo> listProvinces();

    List<CityInfo> listCitiesByProvinceId(Long provinceId);

    List<DistrictInfo> listDistrictsByCityId(Long cityId);
}
