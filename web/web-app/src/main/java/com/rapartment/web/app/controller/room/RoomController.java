package com.rapartment.web.app.controller.room;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.common.result.Result;
import com.rapartment.web.app.service.RoomInfoService;
import com.rapartment.web.app.vo.room.RoomDetailVo;
import com.rapartment.web.app.vo.room.RoomItemVo;
import com.rapartment.web.app.vo.room.RoomQueryVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/app/room")
public class RoomController {

    @Autowired
    private RoomInfoService roomInfoService;

    @GetMapping("pageItem")
    public Result<IPage<RoomItemVo>> pageItem(@RequestParam long current,
                                              @RequestParam long size,
                                              RoomQueryVo queryVo) {
        return Result.ok(roomInfoService.pageItem(new Page<>(current, size), queryVo));
    }

    @GetMapping("pageItemByApartmentId")
    public Result<IPage<RoomItemVo>> pageItemByApartmentId(@RequestParam long current,
                                                           @RequestParam long size,
                                                           @RequestParam Long id) {
        return Result.ok(roomInfoService.pageItemByApartmentId(new Page<>(current, size), id));
    }

    @GetMapping("getDetailById")
    public Result<RoomDetailVo> getDetailById(@RequestParam Long id) {
        return Result.ok(roomInfoService.getDetailById(id));
    }
}
