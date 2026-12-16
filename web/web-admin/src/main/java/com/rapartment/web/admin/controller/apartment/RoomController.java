package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.enums.ReleaseStatus;
import com.rapartment.web.admin.service.RoomInfoService;
import com.rapartment.web.admin.vo.apartment.room.RoomDetailVo;
import com.rapartment.web.admin.vo.apartment.room.RoomItemVo;
import com.rapartment.web.admin.vo.apartment.room.RoomQueryVo;
import com.rapartment.web.admin.vo.apartment.room.RoomSubmitVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/room")
public class RoomController {

    @Autowired
    private RoomInfoService roomInfoService;

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody RoomSubmitVo submitVo) {
        roomInfoService.saveOrUpdateRoom(submitVo);
    }

    @GetMapping("pageItem")
    public IPage<RoomItemVo> pageItem(@RequestParam long current,
                                      @RequestParam long size,
                                      RoomQueryVo queryVo) {
        return roomInfoService.pageItem(new Page<>(current, size), queryVo);
    }

    @GetMapping("detail")
    public RoomDetailVo detail(@RequestParam Long id) {
        return roomInfoService.getDetailById(id);
    }

    /** 上下架：数字码靠自定义 ConverterFactory 转成枚举，同时充当「写操作删缓存」的验证入口 */
    @PostMapping("release")
    public void updateReleaseStatus(@RequestParam Long id, @RequestParam ReleaseStatus releaseStatus) {
        roomInfoService.updateReleaseStatus(id, releaseStatus);
    }
}
