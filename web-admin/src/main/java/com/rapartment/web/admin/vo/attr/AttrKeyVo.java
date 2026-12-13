package com.rapartment.web.admin.vo.attr;

import com.rapartment.model.entity.AttrKey;
import com.rapartment.model.entity.AttrValue;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class AttrKeyVo extends AttrKey {
    private List<AttrValue> attrValueList;
}
