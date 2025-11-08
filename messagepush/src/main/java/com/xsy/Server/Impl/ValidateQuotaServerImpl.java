package com.xsy.Server.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xsy.Config.Parameter.ParameterConfig;
import com.xsy.Constants.Constants;
import com.xsy.Mapper.GlobalQuotaMapper;
import com.xsy.Mapper.SourceQuotaMapper;
import com.xsy.Server.ValidateQuotaServer;
import com.xsy.model.dto.GlobalQuota;
import com.xsy.model.dto.SourceQuota;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.time.Duration;
import java.util.concurrent.TimeUnit;


@Service
@Slf4j
public class ValidateQuotaServerImpl implements ValidateQuotaServer {

    @Autowired
    private GlobalQuotaMapper globalQuotaMapper;
    @Autowired
    private SourceQuotaMapper sourceQuotaMapper;
    @Autowired
    private ParameterConfig parameterConfig;



    @Resource
    private RedisTemplate<String , String> redisTemplate;



    /*
     * 校验限额信息判断请求是否允许
     */
    @Override
    public boolean isRequestAllowed(Long sourceId, int channel, boolean isTimeMsg) {
        int num = 0 , unit = 0;

        // 获取渠道配额信息
        String quotaConfWithCache = getQuotaConfWithCache(sourceId, channel, isTimeMsg);

        num = Integer.parseInt(quotaConfWithCache.split("_")[0]);
        unit = Integer.parseInt(quotaConfWithCache.split("_")[1]);

        // 非定时限额
        String keyId = Constants.REDIS_KEY_RATE_LIMIT_COUNT + sourceId + ":" + channel;
        if(isTimeMsg){
            // 定时消息单独计数限频
            keyId = Constants.REDIS_KEY_RATE_LIMIT_COUNT_TIMER + sourceId + ":" + channel;
        }
        return checkAllowed(keyId,num,unit);
    }

    private String getQuotaConfWithCache(Long sourceId, int channel, boolean isTimeMsg) {
        String key = Constants.REDIS_KEY_CHANNEL_SOURCE + sourceId + ":" + channel;

        String quotaStr = "";
        if ( parameterConfig.isOpenCache()){
            String quota = redisTemplate.opsForValue().get(key);
            if (!StringUtils.isEmpty(quota)){
                return quota;
            }
        }
        // 从数据库获取数据
        // 先从渠道限额查询
        LambdaQueryWrapper<SourceQuota> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SourceQuota::getSourceId , sourceId);
        lqw.eq(SourceQuota::getChannel , channel);
        SourceQuota sourceQuota = sourceQuotaMapper.selectOne(lqw);
        if (sourceQuota != null){
            // 渠道限额存在
            quotaStr = sourceQuota.getNum() + "_" + sourceQuota.getUnit();

        }else {
            LambdaQueryWrapper<GlobalQuota> uw = new LambdaQueryWrapper<>();
           /* uw.eq(GlobalQuota::getSourceId , sourceId);*/
            uw.eq(GlobalQuota::getChannel , channel);
            GlobalQuota globalQuota = globalQuotaMapper.selectOne(uw);
            if (globalQuota != null){
                // 全局限额存在
                quotaStr = globalQuota.getNum() + "_" + globalQuota.getUnit();
            }
        }

        // 缓存起来
        if(parameterConfig.isOpenCache() && !StringUtils.isEmpty(quotaStr)){
            redisTemplate.opsForValue().set(key,quotaStr, Duration.ofSeconds(30));
        }

        return quotaStr;
    }
    private boolean checkAllowed(String keyId, int numLimit, int unit) {
        // 窗口大小
        Long windowTime = System.currentTimeMillis() / unit;
        // 构造key查询
        String key = keyId + ":" + windowTime;

        // 自增
        Long count = redisTemplate.opsForValue().increment(key, 1);
        // 如果计数器增加失败，记录错误日志并返回false
        if (count == null){
            log.error("增加计数失败");
            return  false;
        }
        // 如果是第一次累加，则设置一个超时时间
        if (count == 1) {
            long expireSeconds = unit / 1000;
            redisTemplate.expire(key, expireSeconds, TimeUnit.SECONDS);
        }
        // 比较检查是否超过限制次数limit
        return count <= numLimit;
    }
}
