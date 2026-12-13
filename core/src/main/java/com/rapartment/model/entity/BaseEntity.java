package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class BaseEntity implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)          // 主键，数据库自增
    private Long id;

    @TableField(value = "create_time", fill = FieldFill.INSERT)  // 插入时自动填充（填充器 M1 后补）
    @JsonIgnore                                          // 序列化时隐藏，前端不需要
    private Date createTime;

    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    @JsonIgnore
    private Date updateTime;

    @TableLogic                                          // 逻辑删除标记：删=改标志位，不出真删
    @TableField(value = "is_deleted",fill = FieldFill.INSERT)
    private Byte isDeleted;
}