package com.rapartment.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.login.LoginUserHolder;
import com.rapartment.model.entity.ApartmentFeeValue;
import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.ApartmentLabel;
import com.rapartment.model.entity.AttrKey;
import com.rapartment.model.entity.AttrValue;
import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.model.entity.FeeKey;
import com.rapartment.model.entity.FeeValue;
import com.rapartment.model.entity.GraphInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.model.entity.LeaseTerm;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.model.entity.RoomAttrValue;
import com.rapartment.model.entity.RoomFacility;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.entity.RoomLabel;
import com.rapartment.model.entity.RoomLeaseTerm;
import com.rapartment.model.entity.RoomPaymentType;
import com.rapartment.model.enums.ItemType;
import com.rapartment.model.enums.ReleaseStatus;
import com.rapartment.web.app.mapper.ApartmentFeeValueMapper;
import com.rapartment.web.app.mapper.ApartmentInfoMapper;
import com.rapartment.web.app.mapper.ApartmentLabelMapper;
import com.rapartment.web.app.mapper.AttrKeyMapper;
import com.rapartment.web.app.mapper.AttrValueMapper;
import com.rapartment.web.app.mapper.FacilityInfoMapper;
import com.rapartment.web.app.mapper.FeeKeyMapper;
import com.rapartment.web.app.mapper.FeeValueMapper;
import com.rapartment.web.app.mapper.GraphInfoMapper;
import com.rapartment.web.app.mapper.LabelInfoMapper;
import com.rapartment.web.app.mapper.LeaseTermMapper;
import com.rapartment.web.app.mapper.PaymentTypeMapper;
import com.rapartment.web.app.mapper.RoomAttrValueMapper;
import com.rapartment.web.app.mapper.RoomFacilityMapper;
import com.rapartment.web.app.mapper.RoomInfoMapper;
import com.rapartment.web.app.mapper.RoomLabelMapper;
import com.rapartment.web.app.mapper.RoomLeaseTermMapper;
import com.rapartment.web.app.mapper.RoomPaymentTypeMapper;
import com.rapartment.web.app.service.HistoryService;
import com.rapartment.web.app.service.RoomInfoService;
import com.rapartment.web.app.vo.apartment.ApartmentItemVo;
import com.rapartment.web.app.vo.attr.AttrValueVo;
import com.rapartment.web.app.vo.fee.FeeValueVo;
import com.rapartment.web.app.vo.graph.GraphVo;
import com.rapartment.web.app.vo.room.RoomDetailVo;
import com.rapartment.web.app.vo.room.RoomItemVo;
import com.rapartment.web.app.vo.room.RoomQueryVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class RoomInfoServiceImpl extends ServiceImpl<RoomInfoMapper, RoomInfo> implements RoomInfoService {

    @Autowired
    private ApartmentInfoMapper apartmentInfoMapper;
    @Autowired
    private GraphInfoMapper graphInfoMapper;
    @Autowired
    private LabelInfoMapper labelInfoMapper;
    @Autowired
    private RoomLabelMapper roomLabelMapper;
    @Autowired
    private ApartmentLabelMapper apartmentLabelMapper;
    @Autowired
    private FacilityInfoMapper facilityInfoMapper;
    @Autowired
    private RoomFacilityMapper roomFacilityMapper;
    @Autowired
    private RoomAttrValueMapper roomAttrValueMapper;
    @Autowired
    private AttrValueMapper attrValueMapper;
    @Autowired
    private AttrKeyMapper attrKeyMapper;
    @Autowired
    private ApartmentFeeValueMapper apartmentFeeValueMapper;
    @Autowired
    private FeeValueMapper feeValueMapper;
    @Autowired
    private FeeKeyMapper feeKeyMapper;
    @Autowired
    private RoomPaymentTypeMapper roomPaymentTypeMapper;
    @Autowired
    private PaymentTypeMapper paymentTypeMapper;
    @Autowired
    private RoomLeaseTermMapper roomLeaseTermMapper;
    @Autowired
    private LeaseTermMapper leaseTermMapper;
    @Autowired
    private HistoryService historyService;

    @Override
    public IPage<RoomItemVo> pageItem(Page<RoomItemVo> page, RoomQueryVo queryVo) {
        return baseMapper.pageItem(page, queryVo);
    }

    @Override
    public IPage<RoomItemVo> pageItemByApartmentId(Page<RoomItemVo> page, Long apartmentId) {
        return baseMapper.pageItemByApartmentId(page, apartmentId);
    }

    @Override
    public RoomDetailVo getDetailById(Long id) {
        RoomInfo roomInfo = this.getById(id);
        if (roomInfo == null) {
            return null;
        }

        RoomDetailVo vo = new RoomDetailVo();
        BeanUtils.copyProperties(roomInfo, vo);
        vo.setApartmentItemVo(getApartmentItemVo(roomInfo.getApartmentId()));
        vo.setGraphVoList(listGraphs(ItemType.ROOM, id));
        vo.setAttrValueVoList(listAttrValues(id));
        vo.setFacilityInfoList(listFacilities(id));
        vo.setLabelInfoList(listLabels(id));
        vo.setPaymentTypeList(listPaymentTypes(id));
        vo.setFeeValueVoList(listFeeValues(roomInfo.getApartmentId()));
        vo.setLeaseTermList(listLeaseTerms(id));
        // 打开详情即产生浏览记录，userId 由拦截器塞进 ThreadLocal
        historyService.saveHistory(LoginUserHolder.getLoginUser().getUserId(), id);
        return vo;
    }

    private ApartmentItemVo getApartmentItemVo(Long apartmentId) {
        ApartmentInfo apartmentInfo = apartmentInfoMapper.selectById(apartmentId);
        if (apartmentInfo == null) {
            return null;
        }
        ApartmentItemVo vo = new ApartmentItemVo();
        BeanUtils.copyProperties(apartmentInfo, vo);
        vo.setGraphVoList(listGraphs(ItemType.APARTMENT, apartmentId));
        vo.setLabelInfoList(listApartmentLabels(apartmentId));
        vo.setMinRent(getMinRent(apartmentId));
        return vo;
    }

    /** 最低租金只统计在租房源，否则已租房间的低价会误导列表页的「起租价」 */
    private BigDecimal getMinRent(Long apartmentId) {
        return baseMapper.selectList(new LambdaQueryWrapper<RoomInfo>()
                        .select(RoomInfo::getRent)
                        .eq(RoomInfo::getApartmentId, apartmentId)
                        .eq(RoomInfo::getIsRelease, ReleaseStatus.RELEASE))
                .stream().map(RoomInfo::getRent).filter(Objects::nonNull)
                .min(BigDecimal::compareTo).orElse(null);
    }

    private List<GraphVo> listGraphs(ItemType itemType, Long itemId) {
        return graphInfoMapper.selectList(new LambdaQueryWrapper<GraphInfo>()
                        .eq(GraphInfo::getItemType, itemType)
                        .eq(GraphInfo::getItemId, itemId))
                .stream().map(graphInfo -> new GraphVo(graphInfo.getName(), graphInfo.getUrl())).toList();
    }

    private List<LabelInfo> listLabels(Long roomId) {
        List<Long> labelIds = roomLabelMapper.selectList(new LambdaQueryWrapper<RoomLabel>()
                        .eq(RoomLabel::getRoomId, roomId))
                .stream().map(RoomLabel::getLabelId).toList();
        return labelIds.isEmpty() ? Collections.emptyList() : labelInfoMapper.selectBatchIds(labelIds);
    }

    private List<LabelInfo> listApartmentLabels(Long apartmentId) {
        List<Long> labelIds = apartmentLabelMapper.selectList(new LambdaQueryWrapper<ApartmentLabel>()
                        .eq(ApartmentLabel::getApartmentId, apartmentId))
                .stream().map(ApartmentLabel::getLabelId).toList();
        return labelIds.isEmpty() ? Collections.emptyList() : labelInfoMapper.selectBatchIds(labelIds);
    }

    private List<FacilityInfo> listFacilities(Long roomId) {
        List<Long> facilityIds = roomFacilityMapper.selectList(new LambdaQueryWrapper<RoomFacility>()
                        .eq(RoomFacility::getRoomId, roomId))
                .stream().map(RoomFacility::getFacilityId).toList();
        return facilityIds.isEmpty() ? Collections.emptyList() : facilityInfoMapper.selectBatchIds(facilityIds);
    }

    private List<PaymentType> listPaymentTypes(Long roomId) {
        List<Long> paymentTypeIds = roomPaymentTypeMapper.selectList(new LambdaQueryWrapper<RoomPaymentType>()
                        .eq(RoomPaymentType::getRoomId, roomId))
                .stream().map(RoomPaymentType::getPaymentTypeId).toList();
        return paymentTypeIds.isEmpty() ? Collections.emptyList() : paymentTypeMapper.selectBatchIds(paymentTypeIds);
    }

    private List<LeaseTerm> listLeaseTerms(Long roomId) {
        List<Long> leaseTermIds = roomLeaseTermMapper.selectList(new LambdaQueryWrapper<RoomLeaseTerm>()
                        .eq(RoomLeaseTerm::getRoomId, roomId))
                .stream().map(RoomLeaseTerm::getLeaseTermId).toList();
        return leaseTermIds.isEmpty() ? Collections.emptyList() : leaseTermMapper.selectBatchIds(leaseTermIds);
    }

    private List<AttrValueVo> listAttrValues(Long roomId) {
        List<Long> attrValueIds = roomAttrValueMapper.selectList(new LambdaQueryWrapper<RoomAttrValue>()
                        .eq(RoomAttrValue::getRoomId, roomId))
                .stream().map(RoomAttrValue::getAttrValueId).toList();
        if (attrValueIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<AttrValue> attrValues = attrValueMapper.selectBatchIds(attrValueIds);
        List<Long> attrKeyIds = attrValues.stream().map(AttrValue::getAttrKeyId).distinct().toList();
        Map<Long, String> attrKeyNames = attrKeyIds.isEmpty() ? Collections.emptyMap()
                : attrKeyMapper.selectBatchIds(attrKeyIds).stream()
                .collect(Collectors.toMap(AttrKey::getId, AttrKey::getName));

        return attrValues.stream().map(attrValue -> {
            AttrValueVo vo = new AttrValueVo();
            BeanUtils.copyProperties(attrValue, vo);
            vo.setAttrKeyName(attrKeyNames.get(attrValue.getAttrKeyId()));
            return vo;
        }).toList();
    }

    private List<FeeValueVo> listFeeValues(Long apartmentId) {
        List<Long> feeValueIds = apartmentFeeValueMapper.selectList(new LambdaQueryWrapper<ApartmentFeeValue>()
                        .eq(ApartmentFeeValue::getApartmentId, apartmentId))
                .stream().map(ApartmentFeeValue::getFeeValueId).toList();
        if (feeValueIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<FeeValue> feeValues = feeValueMapper.selectBatchIds(feeValueIds);
        List<Long> feeKeyIds = feeValues.stream().map(FeeValue::getFeeKeyId).distinct().toList();
        Map<Long, String> feeKeyNames = feeKeyIds.isEmpty() ? Collections.emptyMap()
                : feeKeyMapper.selectBatchIds(feeKeyIds).stream()
                .collect(Collectors.toMap(FeeKey::getId, FeeKey::getName));

        return feeValues.stream().map(feeValue -> {
            FeeValueVo vo = new FeeValueVo();
            BeanUtils.copyProperties(feeValue, vo);
            vo.setFeeKeyName(feeKeyNames.get(feeValue.getFeeKeyId()));
            return vo;
        }).toList();
    }
}
