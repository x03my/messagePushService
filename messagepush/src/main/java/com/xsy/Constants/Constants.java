package com.xsy.Constants;


/*
 *  常量
 */
public class Constants {
    // 消息存放数据库的前缀
    public final static String MYSQL_DB_PREFIX = "MessageQueue";




    // redis 渠道key
    public final static String REDIS_KEY_CHANNEL_SOURCE = "source:";
    // 消息限额
    public static final String  REDIS_KEY_RATE_LIMIT_COUNT= "mag:rate:limit:count:";
    // 定时消息单独计数限频
    public static final String  REDIS_KEY_RATE_LIMIT_COUNT_TIMER= "msg:rate:limit:count:timer:";

    // kafka 主题
    public final static String KAFKA_TOPIC = "-topic";
    // redis模板key
    public final static String REDIS_KEY_TEMPLATE = "template:";
    // redis缓存key
    public final static String REDIS_KEY_CACHE = "TimeMsg";
    // 成功code
    public final static int SUCCESS_CODE = 200;
    // 异常code
    public final static int ERROR_CODE = 500;
}
