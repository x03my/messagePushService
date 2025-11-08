package com.xsy.Config.pool;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/*
    配置消息推送线程池
    使用Bean将其注入spring容器
 */
@Configuration
public class MessageAsynPool {



    @Bean(name = "TimeMessagePool")
    public Executor TimerMsgPool(){
        /*
            配置定时消息的线程池
            使用 ThreadPoolTaskExecutor 是spring提供的是通过对ThreadPoolExecutor的封装，整合spring特性

         */
        ThreadPoolTaskExecutor threadPoolTaskExecutor = new ThreadPoolTaskExecutor();
        // 核心线程数
        threadPoolTaskExecutor.setCorePoolSize(10);
        // 最大线程数
        threadPoolTaskExecutor.setMaxPoolSize(20);
        // 队列容量
        threadPoolTaskExecutor.setQueueCapacity(1000);
        // 线程前缀
        threadPoolTaskExecutor.setThreadNamePrefix("TimerMsgPool-");
        // 拒绝策略   当线程池满了，并且队列也满了，那么就会执行拒绝策略  调用线程执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 初始化线程池
        threadPoolTaskExecutor.initialize();
        return threadPoolTaskExecutor;
    }


    @Bean(name = "MysqlMessageDealPool")
    public Executor mysqlMsgDealPool(){

        ThreadPoolTaskExecutor threadPoolTaskExecutor = new ThreadPoolTaskExecutor();
        // 核心线程数
        threadPoolTaskExecutor.setCorePoolSize(10);
        // 最大线程数
        threadPoolTaskExecutor.setMaxPoolSize(20);
        // 队列容量
        threadPoolTaskExecutor.setQueueCapacity(5000);
        // 线程前缀
        threadPoolTaskExecutor.setThreadNamePrefix("MysqlMsgDealPool-");
        // 拒绝策略   当线程池满了，并且队列也满了，那么就会执行拒绝策略  调用线程执行
        threadPoolTaskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 初始化线程池
        threadPoolTaskExecutor.initialize();
        return threadPoolTaskExecutor;
    }



}
