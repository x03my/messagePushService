package com.xsy.Server.Impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSON;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsy.Config.Parameter.ParameterConfig;
import com.xsy.Config.Snowflake.SnowflakeConfig;
import com.xsy.Exception.MessageException;
import com.xsy.Manager.SendMessageManagerServer;
import com.xsy.Mapper.*;
import com.xsy.Server.SendMessageServer;
import com.xsy.Server.TemplateServer;
import com.xsy.Server.ValidateQuotaServer;
import com.xsy.enums.ExceptionEnums;
import com.xsy.enums.MessageStatus;
import com.xsy.enums.PriorityEnums;
import com.xsy.enums.TemplateStatus;
import com.xsy.model.HasStatus;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.dto.MessageQueue.MessageQueueHigh;
import com.xsy.model.dto.MessageQueue.MessageQueueLow;
import com.xsy.model.dto.MessageQueue.MessageQueueMiddle;
import com.xsy.model.dto.MessageQueue.MessageQueueRetry;
import com.xsy.model.dto.MessageRecord;
import com.xsy.model.dto.Template;
import com.xsy.tools.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import static com.xsy.enums.TemplateStatus.TEMPLATE_STATUS_NORMAL;


@Service
@Slf4j
public class SendMessageServerImpl implements SendMessageServer   {

    @Autowired
    private TemplateServer templateServer;
    /*
        校验限额信息
     */
    @Autowired
    private ValidateQuotaServer validateQuotaServer;

    /*
        获取参数配置
     */
    @Autowired
    private ParameterConfig parameterConfig;

    /*
        消息管理者服务
     */
    @Autowired
    private SendMessageManagerServer sendMessageManagerServer;

    /*
        消息记录mapper
     */
    @Autowired
    private MessageRecordMapper messageRecordMapper;

    @Autowired
    private SnowflakeConfig snowflakeConfig;

    @Autowired
    private MessageQueueMiddleMapper messageQueueMiddleMapper;
    @Autowired
    private MessageQueueHighMapper messageQueueHighMapper;
    @Autowired
    private MessageQueueLowMapper messageQueueLowMapper;
    @Autowired
    private MessageQueueRetryMapper messageQueueRetryMapper;



    @Override
    public Long sendMessage(SendMessage message) {
        // 1.校验发送参数（略)
        if (message == null){
            log.error("SendMessageServerImpl-sendMessage()" + "发送消息为空");
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "发送消息为空");
        }
        // 2.校验消息主题
        if (message.getSubject() == null || message.getSubject().equals("")) {
            log.error("SendMessageServerImpl-sendMessage()" + "消息主题为空");
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "消息主题为空");
        }
        /*// 发送时间
        if (message.getSendTimestamp() == null){
            log.error("SendMessageServerImpl-sendMessage()" + "发送时间为空");
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "发送时间为空");
        }*/
        // 校验信息id
        if (message.getMessageId() == null){
            message.setMessageId(snowflakeConfig.snowflake().nextId());

        }

        // 消息内容
        if ( message.getTemplateData() == null){
            log.error("SendMessageServerImpl-sendMessage()" + "消息内容为空");
            throw new MessageException(ExceptionEnums.PARAMS_ERROR , "消息内容为空");
        }

        // 2.查询模板&校验模板状态 是否为正常状态
        // 2.1 根据模板id查询模板详情
        Long templateId = message.getTemplateId();
        Template templateWithCache = templateServer.getTemplateWithCache(templateId);
        // 2.2 判断当前模板状态是否为正常状态
        if ( templateWithCache.getStatus() != TemplateStatus.TEMPLATE_STATUS_NORMAL.getStatus()){
            throw new MessageException(ExceptionEnums.TEMPLATE_STATUS_ERROR, "模板状态异常");
        }
        //判断是否为定时消息
        boolean isTimeMsg = false;
        if ( message.getSendTimestamp() != null){
            isTimeMsg = true;
        }
        // 3.校验发送配额
        // 传入渠道id，推送渠道 是否使用缓存

        boolean requestAllowed = validateQuotaServer.isRequestAllowed(templateWithCache.getSourceId(), templateWithCache.getChannel(), isTimeMsg);
        if ( requestAllowed == false){
            // 业务配额超限
            log.error("SendMessageServerImpl-sendMessage()-SourceId:{} - Channel:{} - ISCache:{}" + "业务配额超限", templateWithCache.getSourceId(), templateWithCache.getChannel(), isTimeMsg);
            throw new MessageException(ExceptionEnums.RateLimit_ERROR, "业务配额超限");
        }
        // 3.发送到缓冲区 定时｜Mysql 缓冲｜MQ 缓冲

        // 3.1 判断是否是定时消息
        if (isTimeMsg == true){
            return sendMessageManagerServer.sendTimeMessage(message);
        }
        // 3.2 不是定时消息发送消息
        Long msgId;
        // 是否使用mysql作为中转

//        System.out.println(parameterConfig.isMysqlAsMq());
        if ( parameterConfig.isMysqlAsMq()){
            // 发送到mysql
            msgId = sendMessageManagerServer.sendMessageToMysql(message);
        }else{
            // 发送到mq
            msgId = sendMessageManagerServer.sendMessageToMq(message);
        }

        // 记录消息
        MessageRecord messageRecord = new MessageRecord();
        messageRecord.setMsgId(msgId);  // 消息id
        messageRecord.setTo(message.getTo());  // 接收者
        messageRecord.setSubject(message.getSubject());   // 主题
        messageRecord.setTemplateId(message.getTemplateId());  // 模板id
        messageRecord.setTemplateData(JSONUtil.toJsonStr(message.getTemplateData()));  // 模板数据
        messageRecord.setSourceId(templateWithCache.getSourceId()); // 业务id
        messageRecord.setChannel(templateWithCache.getChannel()); // 渠道
        // 处理中
        messageRecord.setStatus(MessageStatus.Processiong.getStatus()); // 状态
        messageRecordMapper.insert(messageRecord);

        return msgId;
    }

    @Override
    public SendMessage queryMessage(SendMessage message) {
        SendMessage sendMessage = null;

        // 首先从记录表查询
        LambdaQueryWrapper<MessageRecord> uw = new LambdaQueryWrapper<>();
        uw.eq(MessageRecord::getMsgId , message.getMessageId());
        MessageRecord messageRecord = messageRecordMapper.selectOne(uw);
        if (messageRecord != null){
            sendMessage = BeanUtil.copyProperties(messageRecord, SendMessage.class);
            sendMessage.setMessageId(messageRecord.getMsgId());
            return sendMessage;
        }

        //

        String priorityStr = PriorityEnums.getPriorityStr(message.getPriority());


        if(priorityStr.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_LOW.getPriority()))){

            sendMessage = getSendMessage(messageQueueLowMapper ,MessageQueueLow.class, message.getMessageId());


        }else if(priorityStr.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_MIDDLE.getPriority()))){

            sendMessage = getSendMessage(messageQueueMiddleMapper ,MessageQueueMiddle.class, message.getMessageId());


        }else if(priorityStr.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_HIGH.getPriority()))){

            sendMessage = getSendMessage(messageQueueHighMapper ,MessageQueueHigh.class, message.getMessageId());

        }else if(priorityStr.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_RETRY.getPriority()))){
            sendMessage = getSendMessage(messageQueueLowMapper ,MessageQueueLow.class, message.getMessageId());

        }
        return sendMessage;
    }

    private <T extends HasStatus> SendMessage getSendMessage(BaseMapper<T> mapper , Class<T> clazz , Long msgId){
        SendMessage sendMessage = new SendMessage();
        LambdaQueryWrapper<T> uw = new LambdaQueryWrapper<>();
        uw.eq(T::getMsgId, msgId);
        T t = mapper.selectOne(uw);
        BeanUtil.copyProperties(t, sendMessage);
        sendMessage.setMessageId(msgId);
        return sendMessage;

    }


}
