package com.rapartment.web.admin.custom.converter;

import com.rapartment.model.enums.BaseEnum;          // 注意：包名是我们的，不是参考的
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.converter.ConverterFactory;
import org.springframework.stereotype.Component;

@Component
public class StringToBaseEnumConverterFactory implements ConverterFactory<String, BaseEnum> {

    @Override
    public <T extends BaseEnum> Converter<String, T> getConverter(Class<T> targetType) {
        return code -> {
            if(code == null || code.trim().isEmpty()){
                return null;
            }
            for(T value: targetType.getEnumConstants()){
                if(value.getCode().toString().equals(code)){
                    return value;
                }
            }
            throw new IllegalArgumentException("非法枚举值：" + code);
        };
    }
}