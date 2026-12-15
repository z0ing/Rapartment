package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rapartment.common.constant.RedisConstant;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.model.entity.GraphInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.model.entity.RoomFacility;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.entity.RoomLabel;
import com.rapartment.model.enums.ItemType;
import com.rapartment.model.enums.ReleaseStatus;
import com.rapartment.web.admin.mapper.ApartmentInfoMapper;
import com.rapartment.web.admin.mapper.FacilityInfoMapper;
import com.rapartment.web.admin.mapper.GraphInfoMapper;
import com.rapartment.web.admin.mapper.LabelInfoMapper;
import com.rapartment.web.admin.mapper.RoomFacilityMapper;
import com.rapartment.web.admin.mapper.RoomInfoMapper;
import com.rapartment.web.admin.mapper.RoomLabelMapper;
import com.rapartment.web.admin.service.RoomInfoService;
import com.rapartment.web.admin.vo.apartment.room.RoomDetailVo;
import com.rapartment.web.admin.vo.apartment.room.RoomListItemVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RoomInfoServiceImpl extends ServiceImpl<RoomInfoMapper, RoomInfo> implements RoomInfoService {

    /** 空值标记：用一个真值占位，才能把「缓存里说没有」和「缓存里没有这个键」区分开 */
    private static final String NULL_MARKER = "__NULL__";

    @Autowired
    private ApartmentInfoMapper apartmentInfoMapper;
    @Autowired
    private RoomLabelMapper roomLabelMapper;
    @Autowired
    private LabelInfoMapper labelInfoMapper;
    @Autowired
    private RoomFacilityMapper roomFacilityMapper;
    @Autowired
    private FacilityInfoMapper facilityInfoMapper;
    @Autowired
    private GraphInfoMapper graphInfoMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public RoomDetailVo getDetailById(Long id) {
        String cacheKey = RedisConstant.APP_ROOM_DETAIL_PREFIX + id;
        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            if (NULL_MARKER.equals(cached)) {
                return null;
            }
            try {
                return objectMapper.readValue(cached, RoomDetailVo.class);
            } catch (JsonProcessingException e) {
                // 反序列化不了就当脏数据：删掉键，往下按未命中回源重建，不让一条坏缓存把接口打死
                stringRedisTemplate.delete(cacheKey);
            }
        }

        RoomDetailVo vo = loadDetailFromDb(id);
        if (vo == null) {
            // 防穿透：不存在也占个位，短 TTL，避免同一个坏 id 反复打库
            stringRedisTemplate.opsForValue().set(cacheKey, NULL_MARKER,
                    RedisConstant.APP_ROOM_NULL_TTL_SEC, TimeUnit.SECONDS);
            return null;
        }

        stringRedisTemplate.opsForValue().set(cacheKey, toJson(vo),
                randomTtlMinutes(), TimeUnit.MINUTES);
        return vo;
    }

    @Override
    public List<RoomListItemVo> listRoomItems() {
        List<RoomInfo> rooms = this.list(new LambdaQueryWrapper<RoomInfo>().orderByAsc(RoomInfo::getId));
        if (rooms.isEmpty()) return Collections.emptyList();

        // 列表页固定三次查询：房间、涉及的公寓、房间图首张。缓存只在详情接口，列表不做逐行 N+1
        Map<Long, ApartmentInfo> apartments = apartmentMap(rooms);
        Map<Long, String> covers = coverMap();

        List<RoomListItemVo> items = new ArrayList<>(rooms.size());
        for (RoomInfo room : rooms) {
            RoomListItemVo vo = new RoomListItemVo();
            vo.setId(room.getId());
            vo.setRoomNumber(room.getRoomNumber());
            vo.setRent(room.getRent());
            vo.setIsRelease(room.getIsRelease());
            vo.setApartmentId(room.getApartmentId());
            ApartmentInfo apartment = apartments.get(room.getApartmentId());
            if (apartment != null) {
                vo.setApartmentName(apartment.getName());
                vo.setCityName(apartment.getCityName());
                vo.setDistrictName(apartment.getDistrictName());
                vo.setAddressDetail(apartment.getAddressDetail());
            }
            vo.setCoverUrl(covers.get(room.getId()));
            items.add(vo);
        }
        return items;
    }

    private Map<Long, ApartmentInfo> apartmentMap(List<RoomInfo> rooms) {
        List<Long> ids = rooms.stream().map(RoomInfo::getApartmentId)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) return Collections.emptyMap();
        return apartmentInfoMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ApartmentInfo::getId, Function.identity()));
    }

    private Map<Long, String> coverMap() {
        List<GraphInfo> graphs = graphInfoMapper.selectList(new LambdaQueryWrapper<GraphInfo>()
                .eq(GraphInfo::getItemType, ItemType.ROOM)
                .orderByAsc(GraphInfo::getId));
        Map<Long, String> covers = new HashMap<>();
        for (GraphInfo graph : graphs) {
            covers.putIfAbsent(graph.getItemId(), graph.getUrl());
        }
        return covers;
    }

    @Override
    public void updateReleaseStatus(Long id, ReleaseStatus releaseStatus) {
        // 先更新库，再删缓存；反过来并发下会把旧值回填进缓存
        LambdaUpdateWrapper<RoomInfo> wrapper = new LambdaUpdateWrapper<RoomInfo>()
                .eq(RoomInfo::getId, id)
                .set(RoomInfo::getIsRelease, releaseStatus);
        boolean updated = this.update(wrapper);
        if (!updated) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        stringRedisTemplate.delete(RedisConstant.APP_ROOM_DETAIL_PREFIX + id);
    }

    /**
     * TTL 加随机抖动，防止同一批写入的键在同一分钟集体失效。
     * 固定 TTL 的雪崩不是理论风险，是每次整点导入后都会发生一次的事实。
     */
    private long randomTtlMinutes() {
        return RedisConstant.APP_ROOM_TTL_MINUTES
                + ThreadLocalRandom.current().nextInt(RedisConstant.APP_ROOM_TTL_JITTER_MINUTES);
    }

    private RoomDetailVo loadDetailFromDb(Long id) {
        RoomInfo roomInfo = this.getById(id);
        if (roomInfo == null) {
            return null;
        }

        RoomDetailVo vo = new RoomDetailVo();
        vo.setId(roomInfo.getId());
        vo.setRoomNumber(roomInfo.getRoomNumber());
        vo.setRent(roomInfo.getRent());
        vo.setIsRelease(roomInfo.getIsRelease());
        vo.setApartmentId(roomInfo.getApartmentId());

        ApartmentInfo apartmentInfo = apartmentInfoMapper.selectById(roomInfo.getApartmentId());
        if (apartmentInfo != null) {
            // 逐字段赋值而不是整体 copyProperties：两张表都有 id / isRelease，整拷会把房间值盖成公寓值
            vo.setApartmentName(apartmentInfo.getName());
            vo.setIntroduction(apartmentInfo.getIntroduction());
            vo.setProvinceName(apartmentInfo.getProvinceName());
            vo.setCityName(apartmentInfo.getCityName());
            vo.setDistrictName(apartmentInfo.getDistrictName());
            vo.setAddressDetail(apartmentInfo.getAddressDetail());
            vo.setLatitude(apartmentInfo.getLatitude());
            vo.setLongitude(apartmentInfo.getLongitude());
        }

        vo.setLabelInfoList(listLabels(id));
        vo.setFacilityInfoList(listFacilities(id));
        vo.setGraphInfoList(graphInfoMapper.selectList(new LambdaQueryWrapper<GraphInfo>()
                .eq(GraphInfo::getItemType, ItemType.ROOM)
                .eq(GraphInfo::getItemId, id)));
        return vo;
    }

    private List<LabelInfo> listLabels(Long roomId) {
        List<Long> labelIds = roomLabelMapper.selectList(
                        new LambdaQueryWrapper<RoomLabel>().eq(RoomLabel::getRoomId, roomId))
                .stream().map(RoomLabel::getLabelId).toList();
        return labelIds.isEmpty() ? Collections.emptyList() : labelInfoMapper.selectBatchIds(labelIds);
    }

    private List<FacilityInfo> listFacilities(Long roomId) {
        List<Long> facilityIds = roomFacilityMapper.selectList(
                        new LambdaQueryWrapper<RoomFacility>().eq(RoomFacility::getRoomId, roomId))
                .stream().map(RoomFacility::getFacilityId).toList();
        return facilityIds.isEmpty() ? Collections.emptyList() : facilityInfoMapper.selectBatchIds(facilityIds);
    }

    private String toJson(RoomDetailVo vo) {
        try {
            return objectMapper.writeValueAsString(vo);
        } catch (JsonProcessingException e) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
    }
}
