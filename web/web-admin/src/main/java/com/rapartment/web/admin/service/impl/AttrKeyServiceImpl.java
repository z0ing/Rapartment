package com.rapartment.web.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rapartment.model.entity.AttrKey;
import com.rapartment.web.admin.mapper.AttrKeyMapper;
import com.rapartment.web.admin.service.AttrKeyService;
import com.rapartment.web.admin.vo.attr.AttrKeyVo;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttrKeyServiceImpl extends ServiceImpl<AttrKeyMapper, AttrKey> implements AttrKeyService {
    public List<AttrKeyVo> listAttrInfo(){
        return baseMapper.listAttrInfo();
    }

}
