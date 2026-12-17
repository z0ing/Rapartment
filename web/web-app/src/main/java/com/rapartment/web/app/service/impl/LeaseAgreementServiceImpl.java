package com.rapartment.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import com.rapartment.model.entity.ApartmentInfo;
import com.rapartment.model.entity.GraphInfo;
import com.rapartment.model.entity.LeaseAgreement;
import com.rapartment.model.entity.LeaseTerm;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.model.entity.RoomInfo;
import com.rapartment.model.enums.ItemType;
import com.rapartment.web.app.mapper.ApartmentInfoMapper;
import com.rapartment.web.app.mapper.GraphInfoMapper;
import com.rapartment.web.app.mapper.LeaseAgreementMapper;
import com.rapartment.web.app.mapper.LeaseTermMapper;
import com.rapartment.web.app.mapper.PaymentTypeMapper;
import com.rapartment.web.app.mapper.RoomInfoMapper;
import com.rapartment.web.app.service.LeaseAgreementService;
import com.rapartment.web.app.vo.agreement.AgreementDetailVo;
import com.rapartment.web.app.vo.agreement.AgreementItemVo;
import com.rapartment.web.app.vo.graph.GraphVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class LeaseAgreementServiceImpl extends ServiceImpl<LeaseAgreementMapper, LeaseAgreement>
        implements LeaseAgreementService {

    @Autowired
    private ApartmentInfoMapper apartmentInfoMapper;
    @Autowired
    private RoomInfoMapper roomInfoMapper;
    @Autowired
    private GraphInfoMapper graphInfoMapper;
    @Autowired
    private PaymentTypeMapper paymentTypeMapper;
    @Autowired
    private LeaseTermMapper leaseTermMapper;

    @Override
    public List<AgreementItemVo> listItem(String phone) {
        return baseMapper.listItem(phone);
    }

    @Override
    public AgreementDetailVo getDetailById(Long id, String phone) {
        LeaseAgreement agreement = this.getById(id);
        // 租约以手机号归属，跨用户查别人的单子按不存在处理
        if (agreement == null || !Objects.equals(agreement.getPhone(), phone)) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }

        AgreementDetailVo vo = new AgreementDetailVo();
        BeanUtils.copyProperties(agreement, vo);

        ApartmentInfo apartmentInfo = apartmentInfoMapper.selectById(agreement.getApartmentId());
        RoomInfo roomInfo = roomInfoMapper.selectById(agreement.getRoomId());
        PaymentType paymentType = paymentTypeMapper.selectById(agreement.getPaymentTypeId());
        LeaseTerm leaseTerm = leaseTermMapper.selectById(agreement.getLeaseTermId());

        vo.setApartmentName(apartmentInfo == null ? null : apartmentInfo.getName());
        vo.setRoomNumber(roomInfo == null ? null : roomInfo.getRoomNumber());
        vo.setApartmentGraphVoList(listGraphs(ItemType.APARTMENT, agreement.getApartmentId()));
        vo.setRoomGraphVoList(listGraphs(ItemType.ROOM, agreement.getRoomId()));
        vo.setPaymentTypeName(paymentType == null ? null : paymentType.getName());
        if (leaseTerm != null) {
            vo.setLeaseTermMonthCount(leaseTerm.getMonthCount());
            vo.setLeaseTermUnit(leaseTerm.getUnit());
        }
        return vo;
    }

    private List<GraphVo> listGraphs(ItemType itemType, Long itemId) {
        return graphInfoMapper.selectList(new LambdaQueryWrapper<GraphInfo>()
                        .eq(GraphInfo::getItemType, itemType)
                        .eq(GraphInfo::getItemId, itemId))
                .stream().map(graphInfo -> new GraphVo(graphInfo.getName(), graphInfo.getUrl())).toList();
    }
}
