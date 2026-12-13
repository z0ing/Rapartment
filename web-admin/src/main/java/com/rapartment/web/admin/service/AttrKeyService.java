package com.rapartment.web.admin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rapartment.model.entity.AttrKey;
import com.rapartment.web.admin.vo.attr.AttrKeyVo;

import java.util.List;

public interface AttrKeyService extends IService<AttrKey> {
    List<AttrKeyVo> listAttrInfo();
}
