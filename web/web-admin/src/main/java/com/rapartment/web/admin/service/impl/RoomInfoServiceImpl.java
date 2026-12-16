package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import com.rapartment.model.entity.RoomAttrValue;
import com.rapartment.model.entity.RoomFacility;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.entity.RoomLabel;
import com.rapartment.model.entity.RoomLeaseTerm;
import com.rapartment.model.entity.RoomPaymentType;
import com.rapartment.model.enums.ItemType;
import com.rapartment.model.enums.ReleaseStatus;
import com.rapartment.web.admin.mapper.ApartmentInfoMapper;
import com.rapartment.web.admin.mapper.FacilityInfoMapper;
import com.rapartment.web.admin.mapper.GraphInfoMapper;
import com.rapartment.web.admin.mapper.LabelInfoMapper;
import com.rapartment.web.admin.mapper.RoomAttrValueMapper;
import com.rapartment.web.admin.mapper.RoomFacilityMapper;
import com.rapartment.web.admin.mapper.RoomInfoMapper;
import com.rapartment.web.admin.mapper.RoomLabelMapper;
import com.rapartment.web.admin.mapper.RoomLeaseTermMapper;
import com.rapartment.web.admin.mapper.RoomPaymentTypeMapper;
import com.rapartment.web.admin.service.RoomInfoService;
import com.rapartment.web.admin.vo.apartment.room.RoomDetailVo;
import com.rapartment.web.admin.vo.apartment.room.RoomItemVo;
import com.rapartment.web.admin.vo.apartment.room.RoomQueryVo;
import com.rapartment.web.admin.vo.apartment.room.RoomSubmitVo;
import com.rapartment.web.admin.vo.graph.GraphVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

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
    private RoomAttrValueMapper roomAttrValueMapper;
    @Autowired
    private RoomPaymentTypeMapper roomPaymentTypeMapper;
    @Autowired
    private RoomLeaseTermMapper roomLeaseTermMapper;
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

    @Override
    @Transactional
    public void saveOrUpdateRoom(RoomSubmitVo submitVo) {
        boolean isUpdate = submitVo.getId() != null;
        if (isUpdate) {
            this.updateById(submitVo);
        } else {
            this.save(submitVo);
        }

        if (isUpdate) {
            // 更新 = 清空六类关联后按入参重建，避免增量合并的漏删
            graphInfoMapper.delete(new LambdaQueryWrapper<GraphInfo>()
                    .eq(GraphInfo::getItemType, ItemType.ROOM)
                    .eq(GraphInfo::getItemId, submitVo.getId()));
            roomAttrValueMapper.delete(new LambdaQueryWrapper<RoomAttrValue>()
                    .eq(RoomAttrValue::getRoomId, submitVo.getId()));
            roomFacilityMapper.delete(new LambdaQueryWrapper<RoomFacility>()
                    .eq(RoomFacility::getRoomId, submitVo.getId()));
            roomLabelMapper.delete(new LambdaQueryWrapper<RoomLabel>()
                    .eq(RoomLabel::getRoomId, submitVo.getId()));
            roomPaymentTypeMapper.delete(new LambdaQueryWrapper<RoomPaymentType>()
                    .eq(RoomPaymentType::getRoomId, submitVo.getId()));
            roomLeaseTermMapper.delete(new LambdaQueryWrapper<RoomLeaseTerm>()
                    .eq(RoomLeaseTerm::getRoomId, submitVo.getId()));
            // 房间数据变了，详情缓存必须删，否则旧值要等 TTL 才过期
            stringRedisTemplate.delete(RedisConstant.APP_ROOM_DETAIL_PREFIX + submitVo.getId());
        }

        if (!CollectionUtils.isEmpty(submitVo.getGraphVoList())) {
            for (GraphVo graphVo : submitVo.getGraphVoList()) {
                GraphInfo graphInfo = new GraphInfo();
                graphInfo.setName(graphVo.getName());
                graphInfo.setUrl(graphVo.getUrl());
                graphInfo.setItemType(ItemType.ROOM);
                graphInfo.setItemId(submitVo.getId());
                graphInfoMapper.insert(graphInfo);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getAttrValueIds())) {
            for (Long attrValueId : submitVo.getAttrValueIds()) {
                RoomAttrValue relation = new RoomAttrValue();
                relation.setRoomId(submitVo.getId());
                relation.setAttrValueId(attrValueId);
                roomAttrValueMapper.insert(relation);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getFacilityInfoIds())) {
            for (Long facilityId : submitVo.getFacilityInfoIds()) {
                RoomFacility relation = new RoomFacility();
                relation.setRoomId(submitVo.getId());
                relation.setFacilityId(facilityId);
                roomFacilityMapper.insert(relation);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getLabelInfoIds())) {
            for (Long labelId : submitVo.getLabelInfoIds()) {
                RoomLabel relation = new RoomLabel();
                relation.setRoomId(submitVo.getId());
                relation.setLabelId(labelId);
                roomLabelMapper.insert(relation);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getPaymentTypeIds())) {
            for (Long paymentTypeId : submitVo.getPaymentTypeIds()) {
                RoomPaymentType relation = new RoomPaymentType();
                relation.setRoomId(submitVo.getId());
                relation.setPaymentTypeId(paymentTypeId);
                roomPaymentTypeMapper.insert(relation);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getLeaseTermIds())) {
            for (Long leaseTermId : submitVo.getLeaseTermIds()) {
                RoomLeaseTerm relation = new RoomLeaseTerm();
                relation.setRoomId(submitVo.getId());
                relation.setLeaseTermId(leaseTermId);
                roomLeaseTermMapper.insert(relation);
            }
        }
    }

    @Override
    public IPage<RoomItemVo> pageItem(Page<RoomItemVo> page, RoomQueryVo queryVo) {
        return baseMapper.pageItem(page, queryVo);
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
