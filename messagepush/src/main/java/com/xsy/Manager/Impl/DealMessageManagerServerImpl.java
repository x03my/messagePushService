package com.xsy.Manager.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsy.Manager.DealMessageManagerServer;
import com.xsy.Mapper.*;
import com.xsy.MessagePush.Impl.EmailMessagePushServerImpl;
import com.xsy.MessagePush.Impl.LarkMessagePushServerImpl;
import com.xsy.MessagePush.Impl.SMSMessagePushServerImpl;
import com.xsy.MessagePush.MessagePushServer;
import com.xsy.MessagePush.base.PushMessageModel;
import com.xsy.Server.TemplateServer;
import com.xsy.enums.ChannelEnums;
import com.xsy.enums.MessageStatus;
import com.xsy.enums.PriorityEnums;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.dto.MessageQueue.MessageQueueHigh;
import com.xsy.model.dto.MessageQueue.MessageQueueLow;
import com.xsy.model.dto.MessageQueue.MessageQueueMiddle;
import com.xsy.model.dto.MessageQueue.MessageQueueRetry;
import com.xsy.model.dto.MessageRecord;
import com.xsy.model.dto.Template;
import com.xsy.tools.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class DealMessageManagerServerImpl implements DealMessageManagerServer {

    public static Map<Integer, MessagePushServer> channelStrategyMap = new HashMap<>();
    @Autowired
    private MessageQueueMiddleMapper messageQueueMiddleMapper;
    @Autowired
    private MessageQueueHighMapper messageQueueHighMapper;
    @Autowired
    private MessageQueueLowMapper messageQueueLowMapper;
    @Autowired
    private MessageQueueRetryMapper messageQueueRetryMapper;

    @Autowired
    private TemplateServer templateServer;
    @Autowired
    private EmailMessagePushServerImpl emailServiceImpl;
    @Autowired
    private LarkMessagePushServerImpl larkServiceImpl;
    @Autowired
    private SMSMessagePushServerImpl SMSServiceImpl;
    @Autowired
    private MessageRecordMapper msgRecordMapper;

    // 初始化各种推送策略服务 Email|Lark|SMS
    @PostConstruct
    public void initChannelStrategyMap() {
        channelStrategyMap.put(ChannelEnums.Channel_EMAIL.getChannel(), emailServiceImpl);
        channelStrategyMap.put(ChannelEnums.Channel_LARK.getChannel(), larkServiceImpl);
        channelStrategyMap.put(ChannelEnums.Channel_SMS.getChannel(), SMSServiceImpl);
    }


    public void DealOneMsg(SendMessage message) {



        // 1. 查找模板
        Template temp = templateServer.getTemplateWithCache(message.getTemplateId());
        // 2.替换模板中的变量
        String content = replaceStr(temp.getContent(), message.getTemplateData());
        // 3. 构建推送消息的基本参数
        PushMessageModel push = new PushMessageModel();
        push.setTo(message.getTo());
        push.setContent(content);
        push.setTemplateId(message.getTemplateId());
        push.setTemplateData(message.getTemplateData());
        push.setSubject(message.getSubject());
        push.setPriority(message.getPriority());

        // 4. 根据渠道，获取具体的推送策略 Email|Lark|SMS
        MessagePushServer messagePushServer = channelStrategyMap.get(temp.getChannel());

        // 5. 调用具体策略服务去推送消息
        messagePushServer.pushMessage(push);
        // 6. 修改消息发送记录
        try{
            getMsgRecord( message,  temp , MessageStatus.Succeed.getStatus());
            // 更行优先级表状态为成功
            setListStatus(PriorityEnums.getPriorityStr(push.getPriority()) ,message );

        }catch (Exception e){
            log.error("存储消息发送记录失败,消息id:{}",message.getMessageId());
        }
    }


    private String replaceStr(String template, Map<String,String> paramsMap) {
        String remark = template;
        for (Map.Entry<String, String> entry : paramsMap.entrySet()) {
            remark = StringUtils.replace(remark, "${" + entry.getKey() + "}", entry.getValue());
        }
        return remark;
    }

    private void getMsgRecord(SendMessage message, Template temp, Integer status) {
        LambdaQueryWrapper<MessageRecord> lqw = new LambdaQueryWrapper<>();
        lqw.eq(MessageRecord::getMsgId, message.getMessageId());
        MessageRecord messageRecord = msgRecordMapper.selectOne(lqw);
        if( messageRecord != null){
            LambdaUpdateWrapper<MessageRecord> uw = new LambdaUpdateWrapper<>();
            uw.set(MessageRecord::getStatus,status);
            uw.eq(MessageRecord::getMsgId, message.getMessageId());
            msgRecordMapper.update(uw);
            return;
        }

        // 不存在插入数据
        MessageRecord record = new MessageRecord();
        record.setMsgId(message.getMessageId());
        record.setTo(message.getTo());
        record.setTemplateId(message.getTemplateId());
        record.setSubject(message.getSubject());
        record.setTemplateData(JsonUtils.toJsonString(message.getTemplateData()));
        record.setChannel(temp.getChannel());
        record.setSourceId(temp.getSourceId());
        record.setStatus(status);
        try{
            msgRecordMapper.insert(record);
        }catch (Exception e){
            log.error("存储消息发送记录失败,消息id:{}",message.getMessageId());
        }

    }


    private void setListStatus(String tableName ,SendMessage sendMessage){
        if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_LOW.getPriority()))){

            UpdateStatus(messageQueueLowMapper , MessageQueueLow.class, sendMessage);


        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_MIDDLE.getPriority()))){

            UpdateStatus(messageQueueMiddleMapper , MessageQueueMiddle.class, sendMessage);


        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_HIGH.getPriority()))){

            UpdateStatus(messageQueueHighMapper , MessageQueueHigh.class, sendMessage);

        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_RETRY.getPriority()))){

            UpdateStatus(messageQueueRetryMapper , MessageQueueRetry.class, sendMessage);

        }
    }

    private <T> void UpdateStatus(BaseMapper<T> mapper , Class<T> entityClass , SendMessage sendMessage){

        UpdateWrapper<T> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("msg_id" , sendMessage.getMessageId());
        updateWrapper.eq("status",MessageStatus.Processiong.getStatus());
        updateWrapper.set("status" , MessageStatus.Succeed.getStatus());

        // 批量更新状态
        mapper.update(updateWrapper);
    }

}
