package com.xsy.Manager.Impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSON;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONNull;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xsy.Config.Snowflake.SnowflakeConfig;
import com.xsy.Constants.Constants;
import com.xsy.Manager.SendMessageManagerServer;
import com.xsy.Mapper.*;
import com.xsy.Redis.MessageTimeCache;
import com.xsy.enums.MessageStatus;
import com.xsy.enums.PriorityEnums;
import com.xsy.enums.TemplateStatus;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.dto.MessageQueue.*;
import com.xsy.model.dto.Template;
import com.xsy.tools.JsonUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
public class SendMessageManagerServerImpl<T> implements SendMessageManagerServer {
    @Autowired
    private MessageQueueHighMapper messageQueueHighMapper;

    @Autowired
    private MessageQueueLowMapper messageQueueLowMapper;

    @Autowired
    private MessageQueueMiddleMapper messageQueueMiddleMapper;
    @Autowired
    private MessageQueueRetryMapper messageQueueRetryMapper;
    @Autowired
    private MessageTimeQueueMapper messageTimeQueueMapper;

    @Autowired
    private MessageTimeCache messageTimeCache;
    @Autowired
    private SnowflakeConfig snowflakeConfig;
    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private TemplateMapper templateMapper;

    @Override
    public Long sendMessageToMysql(SendMessage message) {
        // 更具优先级确定创建的实体对象
        int priority = message.getPriority();
        MessageQueueModel model = new MessageQueueModel();
        // 将message中的数据放入实体对象中
        // 消息接收者
        model.setTo(message.getTo());
        // 消息主题
        model.setSubject(message.getSubject());
        // 消息优先级
        model.setPriority(priority);
        // 消息模板id
        model.setTemplateId(message.getTemplateId());
        LambdaQueryWrapper<Template> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Template::getTemplateId, message.getTemplateId());
        Template template = templateMapper.selectOne(queryWrapper);

        // 设置渠道
        model.setChannel(template.getChannel());


        // 消息模板参数
        model.setTemplateData(JsonUtils.toJsonString(message.getTemplateData()));
        // 消息id
        if ( message.getMessageId() == null) {
            // 生成消息id
            model.setMsgId(snowflakeConfig.snowflake().nextId());
        }else {
            model.setMsgId(message.getMessageId());
        }
        // 消息状态
        model.setStatus(MessageStatus.Pending.getStatus());

        // 根据优先级确定放入数据库
        if (priority == PriorityEnums.PRIORITY_LOW.getPriority()) {

            // 低级
            MessageQueueLow low = BeanUtil.copyProperties(model, MessageQueueLow.class);
            messageQueueLowMapper.insert(low);
            return low.getMsgId();

        }else if (priority == PriorityEnums.PRIORITY_MIDDLE.getPriority()) {

            // 中级
            MessageQueueMiddle middle = BeanUtil.copyProperties(model, MessageQueueMiddle.class);
            messageQueueMiddleMapper.insert(middle);
            return middle.getMsgId() ;

        }else if (priority == PriorityEnums.PRIORITY_HIGH.getPriority()) {

            // 高级
            MessageQueueHigh high = BeanUtil.copyProperties(model, MessageQueueHigh.class);
            messageQueueHighMapper.insert(high);
            return high.getMsgId();
        }else if (priority == PriorityEnums.PRIORITY_RETRY.getPriority()) {

            // 重试
            MessageQueueRetry retry = BeanUtil.copyProperties(model, MessageQueueRetry.class);
            messageQueueRetryMapper.insert(retry);
            return retry.getMsgId();
        }
        return snowflakeConfig.snowflake().nextId();
    }

    @Override
    public Long sendMessageToMq(SendMessage message) {

        long id = 0L;
        if (message.getMessageId() == null) {
            // 生成消息id
            id = snowflakeConfig.snowflake().nextId();
            message.setMessageId(id);
        }

        // 将消息序列化
        String data = JSONUtil.toJsonStr(message);
        // 设置kafka的topic
        String topic = PriorityEnums.getPriorityStr(message.getPriority()) + Constants.KAFKA_TOPIC;
        // 发送消息
        kafkaTemplate.send(topic,data);
        // 返回消息id
        return id;
    }

    @Override
    public Long sendTimeMessage(SendMessage message) {
        MessageTimeQueue messageTimeQueue = new MessageTimeQueue();

        long id = 0L;
        if (message.getMessageId() == null) {
            // 生成消息id
            id= snowflakeConfig.snowflake().nextId();
            message.setMessageId(id);
        }
        // 将消息序列化
        String data = JSONUtil.toJsonStr(message);


        // 将message中的数据放入实体对象中
        messageTimeQueue.setMsgId(id);  // 消息id
        messageTimeQueue.setReq(data);   // 消息内容
        messageTimeQueue.setSendTimestamp(message.getSendTimestamp());   // 发送时间
        messageTimeQueue.setStatus(MessageStatus.Pending.getStatus());   // 消息状态

        // 将消息入库
        messageTimeQueueMapper.insert(messageTimeQueue);
        // 将消息放入缓存 zset
        messageTimeCache.sendTimeMessageCache(message.getSendTimestamp());
        return id;
    }
}
