package com.xsy.Config.Parameter;



/*
    根据配置文件参数配置
 */

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component

public class ParameterConfig {

    /*
     * 是否开启mysql作为中转
     */
    @Value("${ParameterConfig.mysqlAsMq}")
    private boolean mysqlAsMq;

    /*
     * 是否开启缓存
     */
    @Value("${ParameterConfig.openCache}")
    private boolean openCache;


    /*
     * 最大重试次数
     */
    @Value("${ParameterConfig.maxRetryCount}")
    private int maxRetryCount;

    /*
     * 发送端邮箱账号
     */
    @Value("${ParameterConfig.emailAccount}")
    private String emailAccount;


    /*
     * 发送端邮箱密钥
     */
    @Value("${ParameterConfig.emailAuthCode}")
    private String emailAuthCode;

    /*
     * 邮箱服务器地址
     */
    @Value("${ParameterConfig.emailHost}")
    private String emailHost;

    /*
     * 邮箱服务器端口
     */
    @Value("${ParameterConfig.emailPort}")
    private String emailPort;


    /*
     * 锁等待时间
     */
    @Value("${ParameterConfig.lockWaitTime}")
    private Long lockWaitTime;

    /*
     * 锁持有时间
     */
    @Value("${ParameterConfig.lockHoldTime}")
    private Long lockHoldTime;
    /*
     * 锁的单位
     */
    @Value("${ParameterConfig.lockUnit}")
    private TimeUnit lockUnit;

    public Long getLockWaitTime() {
        return lockWaitTime;
    }

    public void setLockWaitTime(Long lockWaitTime) {
        this.lockWaitTime = lockWaitTime;
    }

    public Long getLockHoldTime() {
        return lockHoldTime;
    }

    public void setLockHoldTime(Long lockHoldTime) {
        this.lockHoldTime = lockHoldTime;
    }

    public TimeUnit getLockUnit() {
        return lockUnit;
    }

    public void setLockUnit(TimeUnit lockUnit) {
        this.lockUnit = lockUnit;
    }


    public boolean isOpenCache(){
        return openCache;
    }

    public boolean isMysqlAsMq() {
        return mysqlAsMq;
    }

    public void setMysqlAsMq(boolean mysqlAsMq) {
        this.mysqlAsMq = mysqlAsMq;
    }

    public String getEmailAccount() {
        return emailAccount;
    }

    public void setEmailAccount(String emailAccount) {
        this.emailAccount = emailAccount;
    }

    public String getEmailAuthCode() {
        return emailAuthCode;
    }

    public void setEmailAuthCode(String emailAuthCode) {
        this.emailAuthCode = emailAuthCode;
    }

    public String getEmailHost() {
        return emailHost;
    }

    public void setEmailHost(String emailHost) {
        this.emailHost = emailHost;
    }

    public String getEmailPort() {
        return emailPort;
    }

    public void setEmailPort(String emailPort) {
        this.emailPort = emailPort;
    }


    public void setOpenCache(boolean openCache) {
        this.openCache = openCache;
    }

    public int getMaxRetryCount() {
        return maxRetryCount;
    }

    public void setMaxRetryCount(int maxRetryCount) {
        this.maxRetryCount = maxRetryCount;
    }

}
