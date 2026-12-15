package com.rapartment.common.result;

import lombok.Getter;

@Getter
public enum ResultCodeEnum {

    SUCCESS(200, "成功"),
    FAIL(201, "失败"),
    PARAM_ERROR(202, "参数不正确"),
    DATA_ERROR(204, "数据异常"),
    REPEAT_SUBMIT(206, "重复提交"),

    ADMIN_CAPTCHA_CODE_ERROR(302, "验证码错误"),
    ADMIN_CAPTCHA_CODE_EXPIRED(303, "验证码已过期"),
    ADMIN_CAPTCHA_CODE_NOT_FOUND(304, "未输入验证码"),

    ADMIN_LOGIN_AUTH(305, "未登陆"),
    ADMIN_ACCOUNT_NOT_EXIST_ERROR(306, "账号不存在"),
    ADMIN_ACCOUNT_ERROR(307, "用户名或密码错误"),
    ADMIN_ACCOUNT_DISABLED_ERROR(308, "该用户已被禁用"),

    TOKEN_EXPIRED(601, "token过期"),
    TOKEN_INVALID(602, "token非法"),

    // 70x 留给合同文件链（b5）：号段按链划分，不与登录 30x、token 60x 混用。
    // 新增只往后加，历史值不重排——305/307 那些已进截图与问答口径的码要一直对得上
    FILE_EMPTY(701, "未选择文件"),
    FILE_TYPE_NOT_SUPPORTED(702, "文件类型不在白名单"),
    FILE_TOO_LARGE(703, "文件超过大小上限"),
    CONTRACT_FILE_NOT_FOUND(704, "合同文件不存在"),
    FILE_STORAGE_ERROR(705, "对象存储不可用"),
    FILE_EXTRACT_ERROR(706, "合同正文抽取失败"),
    REVIEW_NO_REPORT(707, "审核未产出报告"),
    REVIEW_RETRY_EXCEEDED(708, "审核重试次数已达上限"),
    REVIEW_STATUS_CONFLICT(709, "审核当前状态不允许该操作"),
    REVIEW_SNAPSHOT_MISSING(710, "审核快照缺失，无法续跑"),
    REVIEW_NOT_FOUND(711, "审核报告不存在");

    private Integer code;
    private String message;

    ResultCodeEnum(Integer code, String message){
        this.code = code;
        this.message = message;
    }
}
