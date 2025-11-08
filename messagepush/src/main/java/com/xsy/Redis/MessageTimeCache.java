package com.xsy.Redis;

import com.xsy.Constants.Constants;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/*
    定时消息缓存
 */
@Component
public class MessageTimeCache {

    @Resource
    private RedisTemplate<String , Object> redisTemplate;


    // 添加消息发送时间到redis  当时间到时取数据库取出数据
    public void sendTimeMessageCache(Long sendTime){
        redisTemplate.opsForZSet().add(Constants.REDIS_KEY_CACHE , sendTime , sendTime);
    }

    // 从缓存中获取准时消息
    public List<Long> getOnTimePointsFromCache(){
        try {
            List<Long> list= executeScript(Constants.REDIS_KEY_CACHE , 0l , System.currentTimeMillis() / 1000);
            return list;
        }catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }

    // 获取需要发送的消息的lua脚本
    private List<Long> executeScript(String key , Long startTime , Long endTime){
        String script =
                // 根据key（KEYS[1]）查找  ARGV[1] - ARGV[2]之间的数据
                "local elements = redis.call('ZRANGEBYSCORE', KEYS[1], ARGV[1] , ARGV[2])" +
                        // 循环遍历删除这些数据
                        "for i,elem in ipairs(elements) do" +
                        // 要删除的KEYS[1]里的值elem
                        "redis.call('ZREM',KEYS[1] , elem)" +
                        "end" +
                        "return elements";


        return redisTemplate.execute(
                new DefaultRedisScript<>(script, List.class), // 执行脚本 返回类型
                Collections.singletonList(key),  // keys[1] 的值
                startTime, // ARGV[1] 的值
                endTime  // ARGV[2] 的值
        );

    }


}
