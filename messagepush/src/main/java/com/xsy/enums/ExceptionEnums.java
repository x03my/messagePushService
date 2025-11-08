package com.xsy.enums;

public enum ExceptionEnums {
    /*
    *       异常状态码
     */

    SUCCESS(0, "ok"),
    PARAMS_ERROR(40000, "请求参数错误"),
    RateLimit_ERROR(40002, "限流异常"),
    TEMPLATE_STATUS_ERROR(40003, "模板状态异常"),
    PUSH_MSG_ERROR(40004, "推送消息异常"),
    SYSTEM_ERROR(50000, "系统内部异常"),
    ;


    private final int code;
    private final String msg;

    ExceptionEnums(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return msg;
    }

}
