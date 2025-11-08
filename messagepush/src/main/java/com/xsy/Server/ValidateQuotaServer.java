package com.xsy.Server;

public interface ValidateQuotaServer {

    /*
     * 校验限额信息判断请求是否允许
     */
    boolean isRequestAllowed( Long sourceId , int channel , boolean isTimeMsg);
}
