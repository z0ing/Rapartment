package com.rapartment.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.rapartment.model.enums.BaseStatus;
import lombok.Data;

@Data
@TableName("system_user")
public class SystemUser extends BaseEntity{

    private String username;

    /** 只接收不返回：新增/改密能传入口令，查询接口不会把哈希带出去 */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private String name;

    private Integer type;

    private String phone;

    private String avatarUrl;

    private String additionalInfo;

    private Long postId;

    private BaseStatus status;

}
