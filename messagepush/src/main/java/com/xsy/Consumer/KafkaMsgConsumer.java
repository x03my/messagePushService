package com.xsy.Consumer;



/*
kafka消费者
 */

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xsy.Config.Parameter.ParameterConfig;
import com.xsy.Manager.DealMessageManagerServer;
import com.xsy.Manager.SendMessageManagerServer;
import com.xsy.Mapper.MessageRecordMapper;
import com.xsy.enums.MessageStatus;
import com.xsy.enums.PriorityEnums;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.dto.MessageRecord;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Slf4j
public class KafkaMsgConsumer {

    // 消息流转管理 根据不同策略流转到不同服务上
    @Autowired
    private SendMessageManagerServer sendMessageManagerServer;
    // 参数配置
    @Autowired
    private ParameterConfig parameterConfig;

    // 消息记录
    @Autowired
    private MessageRecordMapper messageRecordMapper;

    // 向用户发送消息
    @Autowired
    private DealMessageManagerServer dealMessageManagerServer;


    @KafkaListener(topics = "low-topic" , groupId = "TEST_GROUP" , concurrency = "1" , containerFactory = "kafkaManualAckListenerContainerFactory")
    public void consumeLow(ConsumerRecord<? ,?> record , Acknowledgment ack , @Header(KafkaHeaders.RECEIVED_TOPIC) String topic){
        handleMQMsg(record , ack , topic);
    }
    @KafkaListener(topics = "middle-topic" , groupId = "TEST_GROUP" , concurrency = "3" , containerFactory = "kafkaManualAckListenerContainerFactory")
    public void consumeMiddle(ConsumerRecord<? ,?> record , Acknowledgment ack , @Header(KafkaHeaders.RECEIVED_TOPIC) String topic){
        handleMQMsg(record , ack , topic);
    }
    @KafkaListener(topics = "high-topic" , groupId = "TEST_GROUP" , concurrency = "6" , containerFactory = "kafkaManualAckListenerContainerFactory")
    public void consumeHigh(ConsumerRecord<? ,?> record , Acknowledgment ack , @Header(KafkaHeaders.RECEIVED_TOPIC) String topic){
        handleMQMsg(record , ack , topic);
    }
    @KafkaListener(topics = "retry-topic" , groupId = "TEST_GROUP" , concurrency = "1" , containerFactory = "kafkaManualAckListenerContainerFactory")
    public void consumeRetry(ConsumerRecord<? ,?> record , Acknowledgment ack , @Header(KafkaHeaders.RECEIVED_TOPIC) String topic){
        handleMQMsg(record , ack , topic);
    }


    public void handleMQMsg(ConsumerRecord<? ,?> record , Acknowledgment ack , @Header(KafkaHeaders.RECEIVED_TOPIC) String topic){

        Optional message = Optional.ofNullable(record.value());
        if( message.isPresent()){
            Object msg = message.get();
            SendMessage sendMessage = null;
            try{
                sendMessage = JSONUtil.parseObj(msg).toBean(SendMessage.class);
                dealMessageManagerServer.DealOneMsg(sendMessage);
                log.info("Kafka消息消费成功 - Topic : {} , Message : {}", topic , msg);

            }catch (Exception e){

                // 判断重试
                if( sendMessage != null){
                    handleMqRetryAfterFailure(sendMessage);
                }
                e.printStackTrace();
                log.error("Kafka消息消费失败 - Topic : {} , Message : {}", topic , msg);

            }finally {
                // 手动ack
                ack.acknowledge();
            }
        }

    }


    private void handleMqRetryAfterFailure(SendMessage sendMessage){
        // 查询当条记录
        LambdaQueryWrapper<MessageRecord> lqw = new LambdaQueryWrapper<>();
        lqw.eq(MessageRecord::getMsgId , sendMessage.getMessageId());
        MessageRecord messageRecord = messageRecordMapper.selectOne(lqw);
        // 判断当前消息达到上限没有
        if( messageRecord.getRetryCount() >= parameterConfig.getMaxRetryCount()) {
            // 达到上限
            log.info("ID:{} - 消息ID:{} , 达到上限取消重试 ,重试次数: {}次", messageRecord.getId() ,messageRecord.getMsgId(), messageRecord.getRetryCount() );
            LambdaUpdateWrapper<MessageRecord> updateStatus = new LambdaUpdateWrapper<>();
            updateStatus.eq(MessageRecord::getId , messageRecord.getId());
            updateStatus.set(MessageRecord::getStatus, MessageStatus.Failed.getStatus()); // 更新状态为失败
            messageRecordMapper.update(updateStatus);
            return;
        }
        int id = messageRecord.getRetryCount() + 1;
        // 没有达到上限，更新重试次数
        LambdaUpdateWrapper<MessageRecord> updateStatus = new LambdaUpdateWrapper<>();
        updateStatus.eq(MessageRecord::getId , messageRecord.getId());
        updateStatus.set(MessageRecord::getRetryCount, id); // 更新重试次数
        messageRecordMapper.update(updateStatus);

        // 将消息重新发送到重试队列
        sendMessage.setPriority(PriorityEnums.PRIORITY_RETRY.getPriority());


        sendMessageManagerServer.sendMessageToMq(sendMessage);


    }

}







