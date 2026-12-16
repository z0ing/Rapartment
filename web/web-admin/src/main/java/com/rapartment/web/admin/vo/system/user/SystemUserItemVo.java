package com.rapartment.web.admin.vo.system.user;

import com.rapartment.model.entity.SystemUser;
import lombok.Data;

@Data
public class SystemUserItemVo extends SystemUser {
    private String postName;
}
