package com.rapartment.web.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rapartment.model.entity.AttrKey;
import com.rapartment.web.admin.vo.attr.AttrKeyVo;

import java.util.List;


public interface AttrKeyMapper extends BaseMapper<AttrKey> {
    List<AttrKeyVo> listAttrInfo();
}
