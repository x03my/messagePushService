package com.xsy.Consumer;



/*
mysql消费者
 */

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.xsy.Config.Parameter.ParameterConfig;
import com.xsy.Consumer.poll.MysqlMsgPollTask;
import com.xsy.Manager.SendMessageManagerServer;
import com.xsy.Mapper.*;
import com.xsy.enums.MessageStatus;
import com.xsy.model.HasStatus;
import com.xsy.model.Message.SendMessage;
import com.xsy.model.dto.MessageQueue.*;
import com.xsy.tools.JsonUtils;
import com.xsy.tools.ReentrantDistributeLock;
import com.xsy.enums.PriorityEnums;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
@EnableScheduling
@Slf4j
public class MysqlMsgConsumer {

    @Autowired
    private MessageQueueMiddleMapper messageQueueMiddleMapper;
    @Autowired
    private MessageQueueHighMapper messageQueueHighMapper;
    @Autowired
    private MessageQueueLowMapper messageQueueLowMapper;
    @Autowired
    private MessageQueueRetryMapper messageQueueRetryMapper;


    @Autowired
    private ParameterConfig parameterConfig;

    @Autowired
    private MysqlMsgPollTask mysqlMsgPollTask;


    @Autowired
    private MessageRecordMapper messageRecordMapper;

    @Autowired
    private SendMessageManagerServer sendMessageManagerServer;

    @Autowired
    private ReentrantDistributeLock reentrantDistributeLock;


    @Autowired
    private RedissonClient redissonClient;

    private static final int LOOK_RETRY_INTERVAL_SECONDS = 10;

    private static HashMap<PriorityEnums , Boolean> isLeaderMap = new HashMap<>();

    /*
     *  每隔一秒执行
     */
    @Scheduled( fixedRate = 1000)
    public void consumeLow() throws InterruptedException{
        consumeMySQLMsgWithLeaderCheck(PriorityEnums.PRIORITY_LOW , 10);
        consumeMySQLMsgWithLeaderCheck(PriorityEnums.PRIORITY_MIDDLE , 30);
        consumeMySQLMsgWithLeaderCheck(PriorityEnums.PRIORITY_HIGH , 60);
        consumeMySQLMsgWithLeaderCheck(PriorityEnums.PRIORITY_RETRY , 10);

    }


    /*
     *  成为主节点
     */
    private void consumeMySQLMsgWithLeaderCheck(PriorityEnums priorityEnums , int pullNum){
        log.error("处理数据 ：consumeMySQLMsgWithLeaderCheck ");

        if (isLeaderMap != null && !isLeaderMap.isEmpty()
                && isLeaderMap.get(priorityEnums) != null
                && isLeaderMap.get(priorityEnums))  {
            // 当前优先级有值，并且value为true
            // 执行发送消息逻辑
            consumeMysqlMsg(priorityEnums , pullNum);
        }else {
            // 定期获取锁成为主节点
            log.info("当前节点:{} -不是主节点，尝试获取锁成为主节点" , PriorityEnums.getPriorityStr(priorityEnums.getPriority()));
            try{
                Thread.sleep(LOOK_RETRY_INTERVAL_SECONDS * 1000);
            } catch (Exception e) {
                log.error("当前节点:{} - 定时异常" , PriorityEnums.getPriorityStr(priorityEnums.getPriority()));
            }

            boolean isLeader = tryBeLeader(priorityEnums); // 是否获得锁
            log.error("处理数据 ：consumeMySQLMsgWithLeaderCheck   isLeader :{} ", isLeader);
            if ( isLeader ) {
                log.info("当前节点:{} - 成功获取锁成为主节点" , PriorityEnums.getPriorityStr(priorityEnums.getPriority()));
                // 获得锁将当前的优先级存入map
                isLeaderMap.put(priorityEnums , true);
            }
        }
    }

    private void consumeMysqlMsg(PriorityEnums priorityEnums , int pullNum){
        log.error("封装数据 ：consumeMysqlMsg ");

        // 确定需要从那个表获取数据
        String tableName =  PriorityEnums.getPriorityStr(priorityEnums.getPriority());
        List<MessageQueueModel> msgList = null;
        msgList = getMsgList(msgList , tableName , pullNum);

        // 校验是否存在消息
        if ( msgList == null || msgList.size() == 0 ) {
            return;
        }

        // 修改消息状态

        List<Long> idList = msgList.stream().map(MessageQueueModel::getMsgId).collect(Collectors.toList());

        // 修改状态为处理中
        setListStatus(tableName , idList);

        // 处理这批消息
        for (MessageQueueModel msg : msgList) {
            // 封装消息
            SendMessage sendMessage = getSendMessage(msg);
            mysqlMsgPollTask.asyncHandleMsg(sendMessage);
            log.error("异步处理数据 ：consumeMysqlMsg  sendMessage :{} ", sendMessage);


        }

    }


    private boolean tryBeLeader(PriorityEnums priorityEnums){

        // 实现分布式锁

        // 1 设置锁的粒度  更具不同的优先级

        String lockKey = PriorityEnums.getPriorityStr(priorityEnums.getPriority()) + "_leader";
        // 2 尝试获取锁
        RLock lock = redissonClient.getLock(lockKey);
        boolean isLeader = false;
        try{
            isLeader = lock.tryLock(parameterConfig.getLockWaitTime() , parameterConfig.getLockHoldTime() , parameterConfig.getLockUnit());
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        if( !isLeader){
            log.warn("timer consumer get lock failed 当前节点:{} - 获取锁失败" , PriorityEnums.getPriorityStr(priorityEnums.getPriority()));
            return false;
        }

        return true;
    }

    private List<MessageQueueModel> getMsgList(List<MessageQueueModel> msgList , String tableName , int pullNum){
        if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_LOW.getPriority()))){

            return queryAndConvertLow( pullNum);

        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_MIDDLE.getPriority()))){

            return queryAndConvertMiddle(pullNum);

        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_HIGH.getPriority()))){

            return queryAndConvertHigh( pullNum);

        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_RETRY.getPriority()))){

            return queryAndConvertRetry(pullNum);
        }
        return msgList;
    }



    private void setListStatus(String tableName , List<Long> list){
        if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_LOW.getPriority()))){

            UpdateStatus(messageQueueLowMapper ,MessageQueueLow.class, list);


        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_MIDDLE.getPriority()))){

            UpdateStatus(messageQueueMiddleMapper ,MessageQueueMiddle.class, list);


        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_HIGH.getPriority()))){

            UpdateStatus(messageQueueHighMapper ,MessageQueueHigh.class, list);

        }else if(tableName.equals(PriorityEnums.getPriorityStr(PriorityEnums.PRIORITY_RETRY.getPriority()))){

            UpdateStatus(messageQueueRetryMapper ,MessageQueueRetry.class, list);

        }
    }


    private <T> void UpdateStatus(BaseMapper<T> mapper , Class<T> entityClass , List<Long> list){
        if ( list == null || list.size() == 0 ) {
            return ;
        }
        UpdateWrapper<T> updateWrapper = new UpdateWrapper<>();
        updateWrapper.in("msg_id" , list);
        updateWrapper.set("status" , MessageStatus.Processiong.getStatus());

        // 批量更新状态
        mapper.update(updateWrapper);
    }

    private SendMessage getSendMessage(MessageQueueModel msg){
        SendMessage sendMessage = new SendMessage();
        sendMessage.setMessageId(msg.getMsgId());
        sendMessage.setPriority(msg.getPriority());
        sendMessage.setTemplateId(msg.getTemplateId());
        sendMessage.setTo(msg.getTo());
        sendMessage.setSubject(msg.getSubject());
        Map<String , String> templateData = JsonUtils.parseMap(msg.getTemplateData(),String.class , String.class);
        sendMessage.setTemplateData(templateData);
        return sendMessage;
    }


    private List<MessageQueueModel> queryAndConvertLow( int pullNum){
        LambdaQueryWrapper<MessageQueueLow> lqw = new LambdaQueryWrapper<>();
        lqw.eq(MessageQueueLow::getStatus , MessageStatus.Pending.getStatus());
        lqw.last("limit " + pullNum);

        List<MessageQueueLow> list = messageQueueLowMapper.selectList(lqw);
        List<MessageQueueModel> msgList = new ArrayList<>();
        msgList =   list.stream().map(source -> {
            MessageQueueModel model = new MessageQueueModel();
            try{
                BeanUtil.copyProperties(source , model);
            }catch (Exception e){
                throw new RuntimeException( "消息队列数据转换失败,实体类 " , e);
            }
            return model;
        }).collect(Collectors.toList());

        return msgList;
    }

    private List<MessageQueueModel> queryAndConvertMiddle( int pullNum){
        LambdaQueryWrapper<MessageQueueMiddle> lqw = new LambdaQueryWrapper<>();
        lqw.eq(MessageQueueMiddle::getStatus , MessageStatus.Pending.getStatus());
        lqw.last("limit " + pullNum);

        List<MessageQueueMiddle> list = messageQueueMiddleMapper.selectList(lqw);
        List<MessageQueueModel> msgList = new ArrayList<>();
        msgList =   list.stream().map(source -> {
            MessageQueueModel model = new MessageQueueModel();
            try{
                BeanUtil.copyProperties(source , model);
            }catch (Exception e){
                throw new RuntimeException( "消息队列数据转换失败,实体类 " , e);
            }
            return model;
        }).collect(Collectors.toList());

        return msgList;
    }
    private List<MessageQueueModel> queryAndConvertHigh( int pullNum){
        LambdaQueryWrapper<MessageQueueHigh> lqw = new LambdaQueryWrapper<>();
        lqw.eq(MessageQueueHigh::getStatus , MessageStatus.Pending.getStatus());
        lqw.last("limit " + pullNum);

        List<MessageQueueHigh> list = messageQueueHighMapper.selectList(lqw);
        List<MessageQueueModel> msgList = new ArrayList<>();
        msgList =   list.stream().map(source -> {
            MessageQueueModel model = new MessageQueueModel();
            try{
                BeanUtil.copyProperties(source , model);
            }catch (Exception e){
                throw new RuntimeException( "消息队列数据转换失败,实体类 " , e);
            }
            return model;
        }).collect(Collectors.toList());

        return msgList;
    }

    private List<MessageQueueModel> queryAndConvertRetry( int pullNum){
        LambdaQueryWrapper<MessageQueueRetry> lqw = new LambdaQueryWrapper<>();
        lqw.eq(MessageQueueRetry::getStatus , MessageStatus.Pending.getStatus());
        lqw.last("limit " + pullNum);

        List<MessageQueueRetry> list = messageQueueRetryMapper.selectList(lqw);
        List<MessageQueueModel> msgList = new ArrayList<>();
        msgList =   list.stream().map(source -> {
            MessageQueueModel model = new MessageQueueModel();
            try{
                BeanUtil.copyProperties(source , model);
            }catch (Exception e){
                throw new RuntimeException( "消息队列数据转换失败,实体类 " , e);
            }
            return model;
        }).collect(Collectors.toList());

        return msgList;
    }

    /*
             * 查询并转换数据   lqw.eq(T::getStatus , MessageStatus.Pending.getStatus());报错
     */
    private <T extends HasStatus> List<MessageQueueModel> queryAndConvert(BaseMapper<T> mapper , Class<T> entityClass , int pullNum){
        LambdaQueryWrapper<T> lqw = new LambdaQueryWrapper<>();
        lqw.eq(T::getStatus , MessageStatus.Pending.getStatus());
        lqw.last("limit " + pullNum);

        List<T> list = mapper.selectList(lqw);
        List<MessageQueueModel> msgList = new ArrayList<>();
        msgList =   list.stream().map(source -> {
            MessageQueueModel model = new MessageQueueModel();
            try{
                BeanUtil.copyProperties(source , model);
            }catch (Exception e){
                throw new RuntimeException( "消息队列数据转换失败,实体类 " + entityClass.getName() , e);
            }
            return model;
        }).collect(Collectors.toList());

        return msgList;
    }


}
