package com.xsy.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsy.model.dto.MessageQueue.MessageQueueHigh;
import com.xsy.model.dto.MessageQueue.MessageTimeQueue;
import org.apache.ibatis.annotations.Mapper;


@Mapper
public interface MessageTimeQueueMapper extends BaseMapper<MessageTimeQueue> {
}
