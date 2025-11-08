package com.xsy.Consumer.poll;


/*
    定时消息重试轮询任务
 */

import cn.hutool.json.JSONUtil;
import com.xsy.Config.Parameter.ParameterConfig;
import com.xsy.Exception.MessageException;
import com.xsy.Manager.SendMessageManagerServer;
import com.xsy.Mapper.MessageRecordMapper;
import com.xsy.Mapper.MessageTimeQueueMapper;
import com.xsy.Server.TemplateServer;
import com.xsy.enums.ExceptionEnums;
import com.xsy.enums.MessageStatus;
import com.xsy.enums.TemplateStatus;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.dto.MessageQueue.MessageTimeQueue;
import com.xsy.model.dto.MessageRecord;
import com.xsy.model.dto.Template;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TimerMsgResendPollTask {

    @Autowired
    private TemplateServer templateServer;

    @Autowired
    private ParameterConfig parameterConfig;

    @Autowired
    private SendMessageManagerServer sendMessageManagerServer;


    @Autowired
    private MessageTimeQueueMapper messageTimeQueueMapper;
    @Autowired
    private MessageRecordMapper messageRecordMapper;


    @Async("TimeMessagePool")
    public void asyncHandleMsg(String message){
        SendMessage sendMessage = JSONUtil.toBean(message, SendMessage.class);
        if ( sendMessage == null){
            return;
        }
        // 获取模板
        Template templateWithCache = templateServer.getTemplateWithCache(sendMessage.getTemplateId());
        // 判断模板状态
        if (templateWithCache == null || templateWithCache.getStatus() != TemplateStatus.TEMPLATE_STATUS_NORMAL.getStatus()){
            throw new MessageException(ExceptionEnums.TEMPLATE_STATUS_ERROR, "模板不存在或模板状态异常");
        }
        boolean success = false;
        try {
            if( parameterConfig.isMysqlAsMq()){
                // 发送到mysql
                sendMessageManagerServer.sendMessageToMysql(sendMessage);
            }else{
                // 发送到mq
                sendMessageManagerServer.sendMessageToMq(sendMessage);
            }
            success = true;

        }catch (Exception e){
            // 在重试
            if( parameterConfig.isMysqlAsMq()){
                // 发送到mysql
                sendMessageManagerServer.sendMessageToMysql(sendMessage);
            }else{
                // 发送到mq
                sendMessageManagerServer.sendMessageToMq(sendMessage);
            }
            success = true;
        }
        // 更新消息记录状态
        MessageRecord messageRecord = messageRecordMapper.selectById(sendMessage.getMessageId());
        // 当数据库不存在该业务id的消息时插入数据
        if (messageRecord == null){
            // 插入数据
            messageRecord = insertMessageRecord(sendMessage, templateWithCache);
            try{
                // 插入该条消息到数据库的消息记录表
                messageRecordMapper.insert(messageRecord);
            }catch (Exception e){
                log.error("存储消息ID:{}失败",sendMessage.getMessageId());
            }
        }else{
            if (success){
                try{
                    messageRecord.setMsgId(sendMessage.getMessageId());
                    messageRecord.setStatus(MessageStatus.Pending.getStatus());
                    // 更新状态为待处理
                    messageRecordMapper.updateById(messageRecord);
                }catch (Exception e){
                    log.error("更新消息ID:{}发送记录状态：{}失败",sendMessage.getMessageId(),MessageStatus.Pending.getStatus());
                }

            }else{
                try{
                    messageRecord.setMsgId(sendMessage.getMessageId());
                    messageRecord.setStatus(MessageStatus.Failed.getStatus());
                    // 更新状态为失败
                    messageRecordMapper.updateById(messageRecord);
                }catch (Exception e){
                    log.error("更新消息ID:{}发送记录状态：{}失败",sendMessage.getMessageId(),MessageStatus.Failed.getStatus());
                }

            }
        }



        // 更改消息为处理中
        MessageTimeQueue messageTimeQueue = new MessageTimeQueue();
        messageTimeQueue.setId(sendMessage.getMessageId());
        messageTimeQueue.setStatus(MessageStatus.Processiong.getStatus());
        messageTimeQueueMapper.updateById(messageTimeQueue);

    }

    private MessageRecord insertMessageRecord(SendMessage sendMessage , Template templateWithCache){
        MessageRecord messageRecord = new MessageRecord();
        messageRecord.setMsgId(sendMessage.getMessageId());  // 消息id
        messageRecord.setTo(sendMessage.getTo());  // 接收者
        messageRecord.setSubject(sendMessage.getSubject());   // 主题
        messageRecord.setTemplateId(sendMessage.getTemplateId());  // 模板id
        messageRecord.setTemplateData(JSONUtil.toJsonStr(sendMessage.getTemplateData()));  // 模板数据
        messageRecord.setSourceId(templateWithCache.getSourceId()); // 业务id
        messageRecord.setChannel(templateWithCache.getChannel()); // 渠道

        return messageRecord;
    }
}
