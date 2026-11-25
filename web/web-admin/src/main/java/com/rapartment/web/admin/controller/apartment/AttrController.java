package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rapartment.model.entity.AttrKey;
import com.rapartment.model.entity.AttrValue;
import com.rapartment.web.admin.service.AttrKeyService;
import com.rapartment.web.admin.service.AttrValueService;
import com.rapartment.web.admin.vo.attr.AttrKeyVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/attr")
public class AttrController {

    @Autowired
    private AttrKeyService attrKeyService;

    @Autowired
    private AttrValueService attrValueService;

    @GetMapping("list")
    public List<AttrKeyVo> listAttrInfo(){
        return attrKeyService.listAttrInfo();
    }

    @PostMapping("saveOrUpdateKey")
    public void saveOrUpdateAttrKey(@RequestParam AttrKey attrKey){
        attrKeyService.saveOrUpdate(attrKey);
    }

    @PostMapping("saveOrUpdateValue")
    public void saveOrUpdateValue(@RequestParam AttrValue attrValue) {
        attrValueService.saveOrUpdate(attrValue);
    }

    @DeleteMapping("removeAttrKeyById")
    public void removeAttrKeyById(@RequestParam Long attrkeyId){
        attrKeyService.removeById(attrkeyId);
        LambdaQueryWrapper<AttrValue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttrValue::getAttrKeyId,attrkeyId);
        attrValueService.remove(wrapper);
    }

    @DeleteMapping("removeAttrValueById")
    public void removeAttrValueById(@RequestParam Long id) {
        attrValueService.removeById(id);
    }


}
