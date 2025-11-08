package com.xsy.Config.Snowflake;


import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.net.NetUtil;
import cn.hutool.core.util.IdUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*

    配置雪花算法
 */

@Configuration
public class SnowflakeConfig {

    @Bean
    public Snowflake snowflake(){
        long workerId = NetUtil.ipv4ToLong(NetUtil.getLocalhostStr()) % 32;
        long datacenterId = 1;
        return IdUtil.createSnowflake(workerId,datacenterId);
    }
}
