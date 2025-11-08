package com.xsy.Consumer;



/*
定时消费者
 */

import ch.qos.logback.classic.Logger;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xsy.Consumer.poll.TimerMsgResendPollTask;
import com.xsy.Mapper.MessageTimeQueueMapper;
import com.xsy.Redis.MessageTimeCache;
import com.xsy.enums.MessageStatus;
import com.xsy.model.dto.MessageQueue.MessageTimeQueue;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
@EnableScheduling
@Slf4j
public class TimerMsgConsumer {

    @Autowired
    private MessageTimeCache messageTimeCache;
    @Autowired
    private MessageTimeQueueMapper messageTimeQueueMapper;
    @Autowired
    private TimerMsgResendPollTask timerMsgResendPollTask;

    private boolean isLeader = false;
    private static final int LOCK_TIMER_RETRY_INTERVAL_SECONDS = 10;



    @Scheduled(fixedRate = 100)
    public void consume() throws InterruptedException {
        if(isLeader){
            consumeTimerMsgs();
        }else{
            log.info("定时消费者作为备用节点，等待成为主节点");
            Thread.sleep(LOCK_TIMER_RETRY_INTERVAL_SECONDS);
            isLeader = tryBeLeader();
            if(isLeader){
                log.info("定时消费者从备用节点升级为主节点");
            }
        }
    }


    private boolean tryBeLeader(){

        return true;
    }

    private void consumeTimerMsgs(){
        // 从redis获取到时间的数据
        List<Long> times = messageTimeCache.getOnTimePointsFromCache();
        if( times == null || times.size() == 0){
            return;
        }

        // 查询具体到点的消息
        LambdaQueryWrapper<MessageTimeQueue> queryWrapper = new LambdaQueryWrapper<>();

        queryWrapper.eq( MessageTimeQueue::getStatus , MessageStatus.Pending.getStatus());
        queryWrapper.le(MessageTimeQueue::getSendTimestamp , new Date().getTime());
        List<MessageTimeQueue> messageTimeQueues = messageTimeQueueMapper.selectList(queryWrapper);
        if ( messageTimeQueues == null || messageTimeQueues.size() == 0){
            return;
        }


        // 将数据状态修改为执行中
        List<Long> collect = messageTimeQueues.stream().map(MessageTimeQueue::getId).collect(Collectors.toList());


        UpdateWrapper<MessageTimeQueue> updateWrapper = new UpdateWrapper<>();
        updateWrapper.in("id",collect);
        updateWrapper.set("status",MessageStatus.Processiong.getStatus());

        messageTimeQueueMapper.update(updateWrapper);


        // 处理到点消息
        for (MessageTimeQueue messageTimeQueue : messageTimeQueues) {
            // 线程池异步处理
            timerMsgResendPollTask.asyncHandleMsg(messageTimeQueue.getReq());
        }

    }


}
