package com.xsy.Consumer.poll;



import com.xsy.Config.Parameter.ParameterConfig;
import com.xsy.Constants.Constants;
import com.xsy.Manager.DealMessageManagerServer;
import com.xsy.Manager.SendMessageManagerServer;
import com.xsy.Mapper.*;
import com.xsy.enums.MessageStatus;
import com.xsy.enums.PriorityEnums;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.dto.MessageQueue.MessageQueueHigh;
import com.xsy.model.dto.MessageQueue.MessageQueueLow;
import com.xsy.model.dto.MessageQueue.MessageQueueMiddle;
import com.xsy.model.dto.MessageQueue.MessageQueueRetry;
import com.xsy.model.dto.MessageRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/*
    mysql消息轮询任务
 */
@Slf4j
@Component
public class MysqlMsgPollTask {

    @Autowired
    private ParameterConfig parameterConfig;

    @Autowired
    private DealMessageManagerServer dealMessageManagerServer;
    @Autowired
    private MessageQueueMiddleMapper messageQueueMiddleMapper;
    @Autowired
    private MessageQueueHighMapper messageQueueHighMapper;
    @Autowired
    private MessageQueueLowMapper messageQueueLowMapper;
    @Autowired
    private MessageQueueRetryMapper messageQueueRetryMapper;
    @Autowired
    private MessageRecordMapper messageRecordMapper;

    @Autowired
    private SendMessageManagerServer sendMessageManagerServer;

    // 异步处理消息
    @Async("MysqlMessageDealPool")
    public void asyncHandleMsg(SendMessage message){

        String tableName = Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(message.getPriority());
        try{
            // 发送消息
            dealMessageManagerServer.DealOneMsg(message);
            // 发送成功，更新消息状态
            updateMsgStatus(message,tableName , MessageStatus.Succeed.getStatus());
        }catch (Exception e){
            // 发送失败，更新消息状态
            if (message.getPriority() != PriorityEnums.PRIORITY_RETRY.getPriority()){
                updateMsgStatus(message,tableName , MessageStatus.Failed.getStatus());
            }

        }
        // 处理重试队列
        dealRetryMysqlQueue(message);

    }

    /*
     * 处理重试队列
     */
    public void dealRetryMysqlQueue(SendMessage sq){
        // 获取消息记录
        MessageRecord messageRecord = messageRecordMapper.selectById(sq.getMessageId());
        String tableName = Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_RETRY.getPriority());

        if ( messageRecord == null){
            return;
        }

        //  判断消息是否到达最大上限
        if (messageRecord.getRetryCount() > 0 && messageRecord.getRetryCount() >= parameterConfig.getMaxRetryCount()) {
            // 当前消息重发次数到达最大上限
            log.info("当前消息重发次数到达最大上限，消息id:{}", sq.getMessageId());
            // 更新消息状态为失败
            MessageRecord msg = new MessageRecord();
            msg.setMsgId(sq.getMessageId());
            msg.setStatus(MessageStatus.Failed.getStatus());
            messageRecordMapper.updateById(msg);
            // 更新重试队列的数据
            updateMsgStatus(sq , tableName , MessageStatus.Failed.getStatus());
            return;
        }
        // 增加重试次数
        int newCount = messageRecord.getRetryCount() + 1;
        updateMsgStatus(sq , tableName , newCount);

        // 判断队列是否存在
        boolean isExist = getMsg(sq , tableName);
        if( !isExist){
            // 不存在
            // 添加到重试队列
            sq.setPriority(PriorityEnums.PRIORITY_RETRY.getPriority());
            sendMessageManagerServer.sendMessageToMq(sq);
        }else{
            // 存在，更新状态
            updateMsgStatus(sq , tableName , MessageStatus.Pending.getStatus());
        }
        log.info("消息id:{} - 已加入mysql重试队列，当前重试次数:{}", sq.getMessageId(), newCount);


    }


    // 根据表明更新消息状态
    private void updateMsgStatus(SendMessage message,String tableName , int status){
        if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_LOW.getPriority()))){
            MessageQueueLow msg = new MessageQueueLow();
            msg.setMsgId(message.getMessageId());
            msg.setStatus(status);
            messageQueueLowMapper.updateById(msg);

        }else if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_MIDDLE.getPriority()))){
            MessageQueueMiddle msg = new MessageQueueMiddle();
            msg.setMsgId(message.getMessageId());
            msg.setStatus(status);
            messageQueueMiddleMapper.updateById(msg);
        }else if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_HIGH.getPriority()))){
            MessageQueueHigh msg = new MessageQueueHigh();
            msg.setMsgId(message.getMessageId());
            msg.setStatus(status);
            messageQueueHighMapper.updateById(msg);
        }else if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_RETRY.getPriority()))){
            MessageQueueRetry msg = new MessageQueueRetry();
            msg.setMsgId(message.getMessageId());
            msg.setStatus(status);
            messageQueueRetryMapper.updateById(msg);
        }
    }


    private boolean getMsg(SendMessage message,String tableName){
        if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_LOW.getPriority()))){
           return messageQueueLowMapper.selectById(message.getMessageId()) != null;

        }else if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_MIDDLE.getPriority()))){
            return messageQueueMiddleMapper.selectById(message.getMessageId()) != null;
        }else if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_HIGH.getPriority()))){
            return messageQueueHighMapper.selectById(message.getMessageId()) != null;
        }else if(tableName.equals(Constants.MYSQL_DB_PREFIX + PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_RETRY.getPriority()))){
            return messageQueueRetryMapper.selectById(message.getMessageId()) != null;
        }
        return false;
    }



}
