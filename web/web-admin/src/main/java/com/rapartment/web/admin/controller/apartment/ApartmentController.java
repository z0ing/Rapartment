package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.web.admin.service.ApartmentInfoService;
import com.rapartment.web.admin.vo.apartment.ApartmentDetailVo;
import com.rapartment.web.admin.vo.apartment.ApartmentItemVo;
import com.rapartment.web.admin.vo.apartment.ApartmentQueryVo;
import com.rapartment.web.admin.vo.apartment.ApartmentSubmitVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/apartment")
public class ApartmentController {

    @Autowired
    private ApartmentInfoService apartmentInfoService;

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody ApartmentSubmitVo submitVo) {
        apartmentInfoService.saveOrUpdateApartment(submitVo);
    }

    @GetMapping("pageItem")
    public IPage<ApartmentItemVo> pageItem(@RequestParam long current,
                                           @RequestParam long size,
                                           ApartmentQueryVo queryVo) {
        return apartmentInfoService.pageItem(new Page<>(current, size), queryVo);
    }

    @GetMapping("getDetailById")
    public ApartmentDetailVo getDetailById(@RequestParam Long id) {
        return apartmentInfoService.getDetailById(id);
    }
}
