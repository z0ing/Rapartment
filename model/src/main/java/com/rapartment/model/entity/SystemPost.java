package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.rapartment.model.enums.BaseStatus;
import lombok.Data;

@Data
@TableName("system_post")
public class SystemPost extends BaseEntity {
    private String code;
    private String name;
    private String description;
    private BaseStatus status;
}
