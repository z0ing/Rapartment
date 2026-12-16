package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.ApartmentFacility;
import com.rapartment.model.entity.ApartmentFeeValue;
import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.ApartmentLabel;
import com.rapartment.model.entity.FacilityInfo;
import com.rapartment.model.entity.FeeKey;
import com.rapartment.model.entity.FeeValue;
import com.rapartment.model.entity.GraphInfo;
import com.rapartment.model.entity.LabelInfo;
import com.rapartment.model.enums.ItemType;
import com.rapartment.web.admin.mapper.ApartmentFacilityMapper;
import com.rapartment.web.admin.mapper.ApartmentFeeValueMapper;
import com.rapartment.web.admin.mapper.ApartmentInfoMapper;
import com.rapartment.web.admin.mapper.ApartmentLabelMapper;
import com.rapartment.web.admin.mapper.FacilityInfoMapper;
import com.rapartment.web.admin.mapper.FeeKeyMapper;
import com.rapartment.web.admin.mapper.FeeValueMapper;
import com.rapartment.web.admin.mapper.GraphInfoMapper;
import com.rapartment.web.admin.mapper.LabelInfoMapper;
import com.rapartment.web.admin.service.ApartmentInfoService;
import com.rapartment.web.admin.vo.apartment.ApartmentDetailVo;
import com.rapartment.web.admin.vo.apartment.ApartmentItemVo;
import com.rapartment.web.admin.vo.apartment.ApartmentQueryVo;
import com.rapartment.web.admin.vo.apartment.ApartmentSubmitVo;
import com.rapartment.web.admin.vo.fee.FeeValueVo;
import com.rapartment.web.admin.vo.graph.GraphVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ApartmentInfoServiceImpl extends ServiceImpl<ApartmentInfoMapper, ApartmentInfo>
        implements ApartmentInfoService {

    @Autowired
    private ApartmentInfoMapper apartmentInfoMapper;
    @Autowired
    private GraphInfoMapper graphInfoMapper;
    @Autowired
    private ApartmentFacilityMapper apartmentFacilityMapper;
    @Autowired
    private ApartmentLabelMapper apartmentLabelMapper;
    @Autowired
    private ApartmentFeeValueMapper apartmentFeeValueMapper;
    @Autowired
    private LabelInfoMapper labelInfoMapper;
    @Autowired
    private FacilityInfoMapper facilityInfoMapper;
    @Autowired
    private FeeValueMapper feeValueMapper;
    @Autowired
    private FeeKeyMapper feeKeyMapper;

    @Override
    @Transactional
    public void saveOrUpdateApartment(ApartmentSubmitVo submitVo) {
        boolean isUpdate = submitVo.getId() != null;
        if (isUpdate) {
            this.updateById(submitVo);
        } else {
            this.save(submitVo);
        }

        if (isUpdate) {
            // 更新 = 先清空四类关联，再按入参整体重建，避免增量合并的漏删
            graphInfoMapper.delete(new LambdaQueryWrapper<GraphInfo>()
                    .eq(GraphInfo::getItemType, ItemType.APARTMENT)
                    .eq(GraphInfo::getItemId, submitVo.getId()));
            apartmentFacilityMapper.delete(new LambdaQueryWrapper<ApartmentFacility>()
                    .eq(ApartmentFacility::getApartmentId, submitVo.getId()));
            apartmentLabelMapper.delete(new LambdaQueryWrapper<ApartmentLabel>()
                    .eq(ApartmentLabel::getApartmentId, submitVo.getId()));
            apartmentFeeValueMapper.delete(new LambdaQueryWrapper<ApartmentFeeValue>()
                    .eq(ApartmentFeeValue::getApartmentId, submitVo.getId()));
        }

        if (!CollectionUtils.isEmpty(submitVo.getGraphVoList())) {
            for (GraphVo graphVo : submitVo.getGraphVoList()) {
                GraphInfo graphInfo = new GraphInfo();
                graphInfo.setName(graphVo.getName());
                graphInfo.setUrl(graphVo.getUrl());
                graphInfo.setItemType(ItemType.APARTMENT);
                graphInfo.setItemId(submitVo.getId());
                graphInfoMapper.insert(graphInfo);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getFacilityInfoIds())) {
            for (Long facilityId : submitVo.getFacilityInfoIds()) {
                ApartmentFacility relation = new ApartmentFacility();
                relation.setApartmentId(submitVo.getId());
                relation.setFacilityId(facilityId);
                apartmentFacilityMapper.insert(relation);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getLabelIds())) {
            for (Long labelId : submitVo.getLabelIds()) {
                ApartmentLabel relation = new ApartmentLabel();
                relation.setApartmentId(submitVo.getId());
                relation.setLabelId(labelId);
                apartmentLabelMapper.insert(relation);
            }
        }

        if (!CollectionUtils.isEmpty(submitVo.getFeeValueIds())) {
            for (Long feeValueId : submitVo.getFeeValueIds()) {
                ApartmentFeeValue relation = new ApartmentFeeValue();
                relation.setApartmentId(submitVo.getId());
                relation.setFeeValueId(feeValueId);
                apartmentFeeValueMapper.insert(relation);
            }
        }
    }

    @Override
    public IPage<ApartmentItemVo> pageItem(Page<ApartmentItemVo> page, ApartmentQueryVo queryVo) {
        return apartmentInfoMapper.pageItem(page, queryVo);
    }

    @Override
    public ApartmentDetailVo getDetailById(Long id) {
        ApartmentInfo apartmentInfo = this.getById(id);
        if (apartmentInfo == null) {
            return null;
        }

        ApartmentDetailVo detailVo = new ApartmentDetailVo();
        BeanUtils.copyProperties(apartmentInfo, detailVo);
        detailVo.setGraphVoList(listGraphs(id));
        detailVo.setLabelInfoList(listLabels(id));
        detailVo.setFacilityInfoList(listFacilities(id));
        detailVo.setFeeValueVoList(listFeeValues(id));
        return detailVo;
    }

    private List<GraphVo> listGraphs(Long apartmentId) {
        return graphInfoMapper.selectList(new LambdaQueryWrapper<GraphInfo>()
                        .eq(GraphInfo::getItemType, ItemType.APARTMENT)
                        .eq(GraphInfo::getItemId, apartmentId))
                .stream().map(graphInfo -> {
                    GraphVo graphVo = new GraphVo();
                    graphVo.setName(graphInfo.getName());
                    graphVo.setUrl(graphInfo.getUrl());
                    return graphVo;
                }).toList();
    }

    private List<LabelInfo> listLabels(Long apartmentId) {
        List<Long> labelIds = apartmentLabelMapper.selectList(new LambdaQueryWrapper<ApartmentLabel>()
                        .eq(ApartmentLabel::getApartmentId, apartmentId))
                .stream().map(ApartmentLabel::getLabelId).toList();
        return labelIds.isEmpty() ? Collections.emptyList() : labelInfoMapper.selectBatchIds(labelIds);
    }

    private List<FacilityInfo> listFacilities(Long apartmentId) {
        List<Long> facilityIds = apartmentFacilityMapper.selectList(new LambdaQueryWrapper<ApartmentFacility>()
                        .eq(ApartmentFacility::getApartmentId, apartmentId))
                .stream().map(ApartmentFacility::getFacilityId).toList();
        return facilityIds.isEmpty() ? Collections.emptyList() : facilityInfoMapper.selectBatchIds(facilityIds);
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
            FeeValueVo feeValueVo = new FeeValueVo();
            BeanUtils.copyProperties(feeValue, feeValueVo);
            feeValueVo.setFeeKeyName(feeKeyNames.get(feeValue.getFeeKeyId()));
            return feeValueVo;
        }).toList();
    }
}
